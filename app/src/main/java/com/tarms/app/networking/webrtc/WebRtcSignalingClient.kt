package com.tarms.app.networking.webrtc

import android.content.Intent
import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.WebRtcIceServerConfig
import com.tarms.app.domain.model.WebRtcPeerConnectionState
import com.tarms.app.domain.model.WebRtcSignalingState
import com.tarms.app.domain.repository.AdvancedManagementRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates the real owner-consented WebRTC screen-share pipeline:
 *
 * `MediaProjection Consent` → [WebRtcMediaBackend] (`VirtualDisplay` + video encoder +
 * `VideoTrack` + `PeerConnection`) → `GET /v1/webrtc/ice-config` → `POST /v1/webrtc/sessions/offer`
 * (real SDP only — static synthetic SDP generation removed in Phase 6) → Answer & ICE trickle
 * polling → authenticated viewer → graceful disconnect & deterministic resource cleanup.
 */
@Singleton
class WebRtcSignalingClient @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
    private val mediaBackend: WebRtcMediaBackend,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(WebRtcSignalingState())
    val state: StateFlow<WebRtcSignalingState> = _state.asStateFlow()

    private val pendingLocalIce = Collections.synchronizedList(mutableListOf<LocalIceCandidatePayload>())
    private val appliedRemoteCandidateIds = Collections.synchronizedSet(mutableSetOf<String>())

    @Volatile
    private var answerApplied = false

    @Volatile
    private var iceRestartAttempts = 0

    @Volatile
    private var pollingJob: Job? = null

    @Volatile
    private var activeSessionId: String = ""

    @Volatile
    private var isStopping = false

    suspend fun loadIceConfiguration(): AppResult<WebRtcSignalingState> {
        return when (val res = advancedRepository.fetchWebRtcIceConfig()) {
            is AppResult.Success -> {
                val (turnConfigured, iceServers) = res.data
                val updated = _state.value.copy(
                    turnConfigured = turnConfigured,
                    iceServers = iceServers,
                )
                _state.value = updated
                AppResult.Success(updated)
            }
            is AppResult.Failure -> res
        }
    }

    /**
     * Legacy entrypoint preserved for ViewModel compatibility.
     * Refuses to synthesize a fake/static SDP offer (`c=IN IP4 0.0.0.0` removed in Phase 6).
     */
    suspend fun startSignalingSession(sessionId: String, consentGranted: Boolean): AppResult<WebRtcSignalingState> {
        if (!consentGranted) {
            return AppResult.Failure("CONSENT_REQUIRED", "MediaProjection owner consent must be active.")
        }
        val currentOffer = _state.value.offerSdp
        if (currentOffer.isBlank() || _state.value.peerState == WebRtcPeerConnectionState.IDLE) {
            return AppResult.Failure(
                "LIVE_CAPTURE_REQUIRED",
                "Start live screen capture via MediaProjection so the native WebRTC engine generates a real SDP offer.",
            )
        }
        return registerRealOffer(sessionId, currentOffer)
    }

    /**
     * Starts genuine native WebRTC screen capture + encoding + signaling negotiation.
     * Must be invoked only after explicit Android `MediaProjection` consent inside the
     * `mediaProjection` foreground service.
     */
    suspend fun startLiveSession(
        sessionId: String,
        consentGranted: Boolean,
        projectionData: Intent?,
        profile: CaptureProfile = CaptureProfile(),
    ): AppResult<WebRtcSignalingState> {
        if (!consentGranted || projectionData == null) {
            return AppResult.Failure("CONSENT_REQUIRED", "Explicit MediaProjection owner consent Intent is required.")
        }
        if (sessionId.isBlank()) {
            return AppResult.Failure("SESSION_REQUIRED", "Active authorized support session ID is required.")
        }

        // Reset any previous session cleanly before starting a new one.
        stopSignalingSession("Starting new screen-share session")
        isStopping = false
        activeSessionId = sessionId
        answerApplied = false
        iceRestartAttempts = 0
        pendingLocalIce.clear()
        appliedRemoteCandidateIds.clear()

        val iceResult = loadIceConfiguration()
        val iceServers: List<WebRtcIceServerConfig>
        val turnConfigured: Boolean
        when (iceResult) {
            is AppResult.Success -> {
                iceServers = iceResult.data.iceServers
                turnConfigured = iceResult.data.turnConfigured
            }
            is AppResult.Failure -> {
                // Fail honestly on signaling/auth failure; never fabricate a connected session.
                _state.value = WebRtcSignalingState(
                    sessionId = sessionId,
                    state = "FAILED",
                    peerState = WebRtcPeerConnectionState.FAILED,
                    isLiveVideoStreaming = false,
                    lastError = "Unable to load ICE config: ${iceResult.message}",
                )
                return iceResult
            }
        }

        _state.value = WebRtcSignalingState(
            sessionId = sessionId,
            state = "STARTING_CAPTURE",
            peerState = WebRtcPeerConnectionState.INITIALIZING,
            isLiveVideoStreaming = false,
            turnConfigured = turnConfigured,
            iceServers = iceServers,
        )

        mediaBackend.startCaptureAndCreateOffer(
            projectionData = projectionData,
            iceServers = iceServers,
            profile = profile,
            callbacks = object : WebRtcMediaCallbacks {
                override fun onLocalOfferCreated(offerSdp: String) {
                    if (isStopping) return
                    scope.launch {
                        registerRealOffer(sessionId, offerSdp)
                    }
                }

                override fun onLocalIceCandidate(candidate: LocalIceCandidatePayload) {
                    if (isStopping) return
                    val currentId = _state.value.webrtcId
                    if (currentId.isBlank()) {
                        pendingLocalIce.add(candidate)
                    } else {
                        scope.launch {
                            advancedRepository.postIceCandidate(
                                webrtcId = currentId,
                                candidateSdp = candidate.candidate,
                                sdpMid = candidate.sdpMid,
                                sdpMLineIndex = candidate.sdpMLineIndex,
                            )
                        }
                    }
                }

                override fun onPeerConnectionStateChanged(state: WebRtcPeerConnectionState) {
                    if (isStopping && state != WebRtcPeerConnectionState.CLOSED) return
                    val current = _state.value
                    _state.value = current.copy(
                        peerState = state,
                        isLiveVideoStreaming = state == WebRtcPeerConnectionState.CONNECTED,
                        lastError = if (state == WebRtcPeerConnectionState.CONNECTED) null else current.lastError,
                    )
                    if (state == WebRtcPeerConnectionState.RECONNECTING && iceRestartAttempts < MAX_ICE_RESTARTS) {
                        iceRestartAttempts++
                        mediaBackend.restartIce()
                    } else if (state == WebRtcPeerConnectionState.CONNECTED) {
                        iceRestartAttempts = 0
                    } else if (state == WebRtcPeerConnectionState.FAILED) {
                        stopPolling()
                    }
                }

                override fun onError(message: String) {
                    _state.value = _state.value.copy(
                        state = "ERROR",
                        peerState = WebRtcPeerConnectionState.FAILED,
                        isLiveVideoStreaming = false,
                        lastError = message,
                    )
                }

                override fun onProjectionStopped() {
                    scope.launch {
                        stopSignalingSession("MediaProjection consent revoked by system or owner")
                    }
                }
            },
        )

        return AppResult.Success(_state.value)
    }

    private suspend fun registerRealOffer(sessionId: String, realOfferSdp: String): AppResult<WebRtcSignalingState> {
        if (!realOfferSdp.contains("v=0")) {
            val err = "Invalid SDP offer generated by native WebRTC engine."
            _state.value = _state.value.copy(
                state = "ERROR",
                peerState = WebRtcPeerConnectionState.FAILED,
                lastError = err,
            )
            return AppResult.Failure("INVALID_SDP_OFFER", err)
        }
        return when (val res = advancedRepository.createWebRtcOffer(sessionId, true, realOfferSdp)) {
            is AppResult.Success -> {
                val merged = res.data.copy(
                    peerState = _state.value.peerState,
                    isLiveVideoStreaming = _state.value.isLiveVideoStreaming,
                    iceServers = _state.value.iceServers.ifEmpty { res.data.iceServers },
                    lastError = null,
                )
                _state.value = merged
                flushPendingLocalCandidates(merged.webrtcId)
                startSignalingPolling()
                AppResult.Success(merged)
            }
            is AppResult.Failure -> {
                _state.value = _state.value.copy(
                    state = "OFFER_FAILED",
                    peerState = WebRtcPeerConnectionState.FAILED,
                    isLiveVideoStreaming = false,
                    lastError = res.message,
                )
                res
            }
        }
    }

    private suspend fun flushPendingLocalCandidates(webrtcId: String) {
        val snapshot = synchronized(pendingLocalIce) {
            val copy = pendingLocalIce.toList()
            pendingLocalIce.clear()
            copy
        }
        for (cand in snapshot) {
            advancedRepository.postIceCandidate(
                webrtcId = webrtcId,
                candidateSdp = cand.candidate,
                sdpMid = cand.sdpMid,
                sdpMLineIndex = cand.sdpMLineIndex,
            )
        }
    }

    private fun startSignalingPolling() {
        stopPolling()
        pollingJob = scope.launch {
            while (isActive && !isStopping && _state.value.webrtcId.isNotBlank()) {
                val res = refreshSignalingSession()
                if (res is AppResult.Success && res.data.state == "CLOSED") {
                    stopSignalingSession(res.data.closedReason.ifBlank { "Closed by remote viewer or session expiry" })
                    break
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    suspend fun refreshSignalingSession(): AppResult<WebRtcSignalingState> {
        val id = _state.value.webrtcId
        if (id.isBlank()) {
            return AppResult.Failure("NO_SIGNALING_SESSION", "No active WebRTC signaling session.")
        }
        return when (val res = advancedRepository.pollWebRtcSession(id)) {
            is AppResult.Success -> {
                val incoming = res.data
                if (!answerApplied && incoming.answerSdp.isNotBlank()) {
                    val ok = mediaBackend.applyRemoteAnswer(incoming.answerSdp)
                    if (ok) {
                        answerApplied = true
                    }
                }
                for (cand in incoming.iceCandidates) {
                    if (cand.senderRole.equals("VIEWER", ignoreCase = true) ||
                        cand.senderRole.equals("OPERATOR", ignoreCase = true)
                    ) {
                        if (cand.candidate.isNotBlank() && appliedRemoteCandidateIds.add(cand.candidateId)) {
                            mediaBackend.addRemoteIceCandidate(
                                LocalIceCandidatePayload(
                                    sdpMid = cand.sdpMid,
                                    sdpMLineIndex = cand.sdpMLineIndex,
                                    candidate = cand.candidate,
                                ),
                            )
                        }
                    }
                }
                val current = _state.value
                val merged = incoming.copy(
                    iceServers = current.iceServers.ifEmpty { incoming.iceServers },
                    peerState = current.peerState,
                    isLiveVideoStreaming = current.isLiveVideoStreaming,
                    lastError = current.lastError,
                )
                _state.value = merged
                AppResult.Success(merged)
            }
            is AppResult.Failure -> res
        }
    }

    suspend fun stopSignalingSession(reason: String = "Stopped by device owner"): AppResult<Unit> {
        isStopping = true
        stopPolling()
        val id = _state.value.webrtcId
        pendingLocalIce.clear()
        appliedRemoteCandidateIds.clear()
        answerApplied = false
        activeSessionId = ""
        mediaBackend.stopAndRelease()
        if (id.isNotBlank()) {
            runCatching { advancedRepository.closeWebRtcSession(id, reason) }
        }
        _state.value = WebRtcSignalingState(
            state = "CLOSED",
            peerState = WebRtcPeerConnectionState.CLOSED,
            isLiveVideoStreaming = false,
            closedReason = reason,
        )
        return AppResult.Success(Unit)
    }

    companion object {
        private const val POLL_INTERVAL_MS = 1_500L
        private const val MAX_ICE_RESTARTS = 2
    }
}
