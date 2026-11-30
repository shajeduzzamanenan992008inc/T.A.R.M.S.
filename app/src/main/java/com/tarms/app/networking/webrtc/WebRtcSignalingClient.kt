package com.tarms.app.networking.webrtc

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.WebRtcSignalingState
import com.tarms.app.domain.repository.AdvancedManagementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates consented WebRTC screen-share signaling handshake (STUN/TURN REST config,
 * SDP offer/answer exchange, ICE candidate trickle, and session-scoped closure) against
 * the authenticated T.A.R.M.S. backend.
 */
@Singleton
class WebRtcSignalingClient @Inject constructor(
    private val advancedRepository: AdvancedManagementRepository,
    private val timeProvider: TimeProvider,
) {
    private val _state = MutableStateFlow(WebRtcSignalingState())
    val state: StateFlow<WebRtcSignalingState> = _state.asStateFlow()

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

    suspend fun startSignalingSession(sessionId: String, consentGranted: Boolean): AppResult<WebRtcSignalingState> {
        if (!consentGranted) {
            return AppResult.Failure("CONSENT_REQUIRED", "MediaProjection owner consent must be active.")
        }
        val ts = timeProvider.nowEpochMs()
        val offerSdp = buildSignalingOfferSdp(ts)
        return when (val res = advancedRepository.createWebRtcOffer(sessionId, true, offerSdp)) {
            is AppResult.Success -> {
                _state.value = res.data
                AppResult.Success(res.data)
            }
            is AppResult.Failure -> res
        }
    }

    suspend fun refreshSignalingSession(): AppResult<WebRtcSignalingState> {
        val id = _state.value.webrtcId
        if (id.isBlank()) {
            return AppResult.Failure("NO_SIGNALING_SESSION", "No active WebRTC signaling session.")
        }
        return when (val res = advancedRepository.pollWebRtcSession(id)) {
            is AppResult.Success -> {
                val merged = res.data.copy(iceServers = _state.value.iceServers.ifEmpty { res.data.iceServers })
                _state.value = merged
                AppResult.Success(merged)
            }
            is AppResult.Failure -> res
        }
    }

    suspend fun stopSignalingSession(reason: String = "Stopped by device owner"): AppResult<Unit> {
        val id = _state.value.webrtcId
        if (id.isNotBlank()) {
            advancedRepository.closeWebRtcSession(id, reason)
        }
        _state.value = WebRtcSignalingState()
        return AppResult.Success(Unit)
    }

    private fun buildSignalingOfferSdp(epochMs: Long): String = listOf(
        "v=0",
        "o=tarms-android $epochMs 1 IN IP4 127.0.0.1",
        "s=T.A.R.M.S. Guided Screen Share Signaling",
        "t=0 0",
        "m=video 9 UDP/TLS/RTP/SAVPF 96",
        "c=IN IP4 0.0.0.0",
        "a=mid:0",
        "a=sendonly",
        "a=rtpmap:96 VP8/90000",
    ).joinToString("\r\n", postfix = "\r\n")
}
