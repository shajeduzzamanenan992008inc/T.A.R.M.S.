package com.tarms.app.presentation.screens.session

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.config.AppConfig
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingDiagnosticRequest
import com.tarms.app.domain.model.PendingUninstallRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.SessionTimelineItem
import com.tarms.app.domain.model.SignedDiagnosticReport
import com.tarms.app.domain.model.UninstallOutcome
import com.tarms.app.domain.model.WebRtcSignalingState
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.networking.webrtc.WebRtcSignalingClient
import com.tarms.app.security.validation.AuthorizationDecision
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.service.ScreenShareController
import com.tarms.app.service.ScreenShareState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

data class RemoteSessionUiState(
    val consent: ConsentRecord = ConsentRecord(),
    val pairingState: PairingState = PairingState.Unpaired,
    val sessionState: RemoteSessionState = RemoteSessionState(),
    val screenShareState: ScreenShareState = ScreenShareState(),
    val pendingDiagnosticRequest: PendingDiagnosticRequest? = null,
    val pendingUninstallRequest: PendingUninstallRequest? = null,
    val authorizationDecision: AuthorizationDecision = AuthorizationDecision.Denied(
        code = "DEVICE_NOT_PAIRED",
        reason = "Fail-closed: device is not actively paired.",
    ),
    val effectiveRemainingSeconds: Long = 0L,
    val selectedScopes: Set<ManagedScope> = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val isErrorFeedback: Boolean = false,
    val webrtcState: WebRtcSignalingState = WebRtcSignalingState(),
    val reports: List<SignedDiagnosticReport> = emptyList(),
    val lastReportVerified: Boolean? = null,
    val timeline: List<SessionTimelineItem> = emptyList(),
    val showApprovalSheet: Boolean = false,
)

@HiltViewModel
class RemoteSessionViewModel private constructor(
    consentRepository: ConsentRepository,
    private val pairingRepository: PairingRepository,
    private val revokeSessionUseCase: RevokeSessionUseCase,
    private val screenShareController: ScreenShareController,
    private val securityValidator: SecurityValidator,
    private val advancedRepository: AdvancedManagementRepository?,
    private val webRtcSignalingClient: WebRtcSignalingClient?,
    private val timeProvider: TimeProvider,
    @Suppress("UNUSED_PARAMETER") internalMarker: Int,
) : ViewModel() {

    @Inject
    constructor(
        consentRepository: ConsentRepository,
        pairingRepository: PairingRepository,
        revokeSessionUseCase: RevokeSessionUseCase,
        screenShareController: ScreenShareController,
        securityValidator: SecurityValidator,
        advancedRepository: AdvancedManagementRepository,
        webRtcSignalingClient: WebRtcSignalingClient,
        timeProvider: TimeProvider,
    ) : this(
        consentRepository = consentRepository,
        pairingRepository = pairingRepository,
        revokeSessionUseCase = revokeSessionUseCase,
        screenShareController = screenShareController,
        securityValidator = securityValidator,
        advancedRepository = advancedRepository as AdvancedManagementRepository?,
        webRtcSignalingClient = webRtcSignalingClient as WebRtcSignalingClient?,
        timeProvider = timeProvider,
        internalMarker = 0,
    )

    constructor(
        consentRepository: ConsentRepository,
        pairingRepository: PairingRepository,
        revokeSessionUseCase: RevokeSessionUseCase,
        screenShareController: ScreenShareController,
        securityValidator: SecurityValidator,
        timeProvider: TimeProvider,
    ) : this(
        consentRepository = consentRepository,
        pairingRepository = pairingRepository,
        revokeSessionUseCase = revokeSessionUseCase,
        screenShareController = screenShareController,
        securityValidator = securityValidator,
        advancedRepository = null,
        webRtcSignalingClient = null,
        timeProvider = timeProvider,
        internalMarker = 0,
    )

    private val localState = MutableStateFlow(LocalSessionControls(nowEpochMs = timeProvider.nowEpochMs()))

    init {
        viewModelScope.launch {
            pairingRepository.remoteSessionState
                .map { it.isActive }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (active) {
                        while (coroutineContext.isActive) {
                            delay(1_000L)
                            localState.update { it.copy(nowEpochMs = timeProvider.nowEpochMs()) }
                        }
                    }
                }
        }
        viewModelScope.launch {
            pairingRepository.remoteSessionState
                .map { it.isActive }
                .distinctUntilChanged()
                .collectLatest { active ->
                    if (active) {
                        while (coroutineContext.isActive) {
                            delay(AppConfig.DEFAULT_HEARTBEAT_INTERVAL_MS)
                            pairingRepository.sendHeartbeat()
                        }
                    }
                }
        }
    }

    val uiState: StateFlow<RemoteSessionUiState> = combine(
        consentRepository.consentRecord,
        pairingRepository.pairingState,
        pairingRepository.remoteSessionState,
        combine(
            pairingRepository.pendingDiagnosticRequest,
            pairingRepository.pendingUninstallRequest,
        ) { pendingDiagnostic, pendingUninstall -> pendingDiagnostic to pendingUninstall },
        combine(
            screenShareController.state,
            webRtcSignalingClient?.state ?: MutableStateFlow(WebRtcSignalingState()),
            localState,
        ) { shareState, rtcState, local -> Triple(shareState, rtcState, local) },
    ) { consent, pairing, session, (pendingDiagnostic, pendingUninstall), (shareState, rtcState, local) ->
        val now = local.nowEpochMs
        val decision = securityValidator.evaluateSessionAccess(
            consent = consent,
            pairingState = pairing,
            nowEpochMs = now,
            sessionState = session,
        )
        val expiresAt = session.expiresAtEpochMs ?: (pairing as? PairingState.Paired)?.expiresAtEpochMs
        val remainingSeconds = if (expiresAt != null) {
            val effectiveNow = session.effectiveNow(now)
            ((expiresAt - effectiveNow) / 1000L).coerceAtLeast(0L)
        } else {
            0L
        }
        RemoteSessionUiState(
            consent = consent,
            pairingState = pairing,
            sessionState = session,
            screenShareState = shareState,
            pendingDiagnosticRequest = pendingDiagnostic,
            pendingUninstallRequest = pendingUninstall,
            authorizationDecision = decision,
            effectiveRemainingSeconds = remainingSeconds,
            selectedScopes = local.selectedScopes,
            isBusy = local.isBusy,
            feedbackMessage = local.feedbackMessage,
            isErrorFeedback = local.isErrorFeedback,
            webrtcState = rtcState,
            reports = local.reports,
            lastReportVerified = local.lastReportVerified,
            timeline = local.timeline,
            showApprovalSheet = local.showApprovalSheet,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RemoteSessionUiState(),
    )

    fun toggleScope(scope: ManagedScope) {
        localState.update { current ->
            val updated = if (scope in current.selectedScopes) {
                current.selectedScopes - scope
            } else {
                current.selectedScopes + scope
            }
            current.copy(selectedScopes = updated, feedbackMessage = null)
        }
    }

    fun setApprovalSheetVisible(visible: Boolean) {
        localState.update { it.copy(showApprovalSheet = visible) }
    }

    private fun acquireBusy(): Boolean {
        var acquired = false
        localState.update { current ->
            if (current.isBusy) {
                current
            } else {
                acquired = true
                current.copy(isBusy = true, feedbackMessage = null)
            }
        }
        return acquired
    }

    fun startSession() {
        if (!acquireBusy()) return
        val scopes = localState.value.selectedScopes
        viewModelScope.launch {
            when (val result = pairingRepository.startSupportSession(scopes)) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            nowEpochMs = timeProvider.nowEpochMs(),
                            feedbackMessage = result.data.statusMessage,
                            isErrorFeedback = false,
                            showApprovalSheet = false,
                        )
                    }
                    refreshAdvancedArtifacts()
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = result.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun sendHeartbeat() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = pairingRepository.sendHeartbeat()) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            nowEpochMs = timeProvider.nowEpochMs(),
                            feedbackMessage = result.data.statusMessage,
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = result.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun refreshSessionStatus() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = pairingRepository.refreshSessionStatus()) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            nowEpochMs = timeProvider.nowEpochMs(),
                            feedbackMessage = result.data.statusMessage,
                            isErrorFeedback = false,
                        )
                    }
                    refreshAdvancedArtifacts()
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = result.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun refreshSessionToken() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = pairingRepository.refreshSessionToken()) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            nowEpochMs = timeProvider.nowEpochMs(),
                            feedbackMessage = result.data.statusMessage,
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = result.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun loadIceConfig() {
        val rtc = webRtcSignalingClient ?: return
        viewModelScope.launch {
            when (val res = rtc.loadIceConfiguration()) {
                is AppResult.Success -> localState.update {
                    it.copy(feedbackMessage = "Loaded ${res.data.iceServers.size} STUN/TURN ICE server entries.", isErrorFeedback = false)
                }
                is AppResult.Failure -> localState.update {
                    it.copy(feedbackMessage = res.message, isErrorFeedback = true)
                }
            }
        }
    }

    fun startWebRtcSignaling() {
        val rtc = webRtcSignalingClient ?: return
        val current = uiState.value
        val sessionId = current.sessionState.sessionId.orEmpty()
        if (sessionId.isBlank()) {
            localState.update { it.copy(feedbackMessage = "Start an authorized support session before initiating WebRTC signaling.", isErrorFeedback = true) }
            return
        }
        viewModelScope.launch {
            when (val res = rtc.startSignalingSession(sessionId, current.screenShareState.isSharing)) {
                is AppResult.Success -> localState.update {
                    it.copy(feedbackMessage = "WebRTC SDP offer registered (${res.data.webrtcId}).", isErrorFeedback = false)
                }
                is AppResult.Failure -> localState.update {
                    it.copy(feedbackMessage = res.message, isErrorFeedback = true)
                }
            }
        }
    }

    fun pollWebRtcSignaling() {
        val rtc = webRtcSignalingClient ?: return
        viewModelScope.launch {
            when (val res = rtc.refreshSignalingSession()) {
                is AppResult.Success -> localState.update {
                    it.copy(feedbackMessage = "WebRTC state: ${res.data.state} (${res.data.iceCandidateCount} ICE candidates).", isErrorFeedback = false)
                }
                is AppResult.Failure -> localState.update {
                    it.copy(feedbackMessage = res.message, isErrorFeedback = true)
                }
            }
        }
    }

    fun generateSignedReport() {
        val repo = advancedRepository ?: return
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val res = repo.generateSignedReport("ON_DEMAND")) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            lastReportVerified = null,
                            feedbackMessage = "Signed canonical JSON diagnostic report generated (${res.data.runId}).",
                            isErrorFeedback = false,
                        )
                    }
                    refreshAdvancedArtifacts()
                }
                is AppResult.Failure -> {
                    localState.update { it.copy(isBusy = false, feedbackMessage = res.message, isErrorFeedback = true) }
                }
            }
        }
    }

    fun verifyLatestReport(runId: String) {
        val repo = advancedRepository ?: return
        viewModelScope.launch {
            when (val res = repo.verifySignedReport(runId)) {
                is AppResult.Success -> localState.update {
                    it.copy(
                        lastReportVerified = res.data,
                        feedbackMessage = if (res.data) "Report ECDSA signature verified against backend key." else "Report signature verification failed!",
                        isErrorFeedback = !res.data,
                    )
                }
                is AppResult.Failure -> localState.update {
                    it.copy(feedbackMessage = res.message, isErrorFeedback = true)
                }
            }
        }
    }

    fun refreshAdvancedArtifacts() {
        val repo = advancedRepository ?: return
        viewModelScope.launch {
            val sid = uiState.value.sessionState.sessionId.orEmpty()
            val tl = repo.fetchTimeline(sessionId = sid)
            val rp = repo.fetchReports()
            localState.update {
                it.copy(
                    timeline = (tl as? AppResult.Success)?.data ?: it.timeline,
                    reports = (rp as? AppResult.Success)?.data ?: it.reports,
                )
            }
        }
    }

    fun onScreenShareConsentResult(resultCode: Int, data: Intent?) {
        val current = uiState.value
        val sessionId = current.sessionState.sessionId.orEmpty()
        if (current.authorizationDecision !is AuthorizationDecision.Authorized ||
            !current.sessionState.isActive ||
            !current.sessionState.isAuthorizedByServer ||
            ManagedScope.GUIDED_SCREEN_SHARE !in current.sessionState.activeScopes
        ) {
            localState.update {
                it.copy(
                    feedbackMessage = "Enable GUIDED_SCREEN_SHARE on an active authorized session before starting screen share.",
                    isErrorFeedback = true,
                )
            }
            return
        }
        val started = screenShareController.startSharing(resultCode, data, sessionId)
        if (!started) {
            localState.update {
                it.copy(
                    feedbackMessage = "Android system screen capture consent was cancelled or denied.",
                    isErrorFeedback = true,
                )
            }
            return
        }
        viewModelScope.launch {
            when (val sync = pairingRepository.reportScreenShareState(active = true)) {
                is AppResult.Success -> {
                    webRtcSignalingClient?.loadIceConfiguration()
                    localState.update {
                        it.copy(
                            feedbackMessage = if (screenShareController.state.value.isSharing) {
                                "Guided screen share active with foreground notification (zero disk storage)."
                            } else {
                                "Starting guided screen share foreground session (zero disk storage)…"
                            },
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    screenShareController.stopSharing(sync.message)
                    localState.update {
                        it.copy(
                            feedbackMessage = sync.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun stopScreenShare() {
        screenShareController.stopSharing("Guided screen share stopped by device owner.")
        viewModelScope.launch {
            webRtcSignalingClient?.stopSignalingSession("Guided screen share stopped by device owner")
            pairingRepository.reportScreenShareState(active = false)
            localState.update {
                it.copy(
                    feedbackMessage = "Guided screen share stopped immediately.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    fun approveDiagnosticRequest(requestId: String) {
        if (!acquireBusy()) return
        viewModelScope.launch {
            when (val result = pairingRepository.approveDiagnosticRequest(requestId)) {
                is AppResult.Success -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = "Read-only diagnostic snapshot approved and submitted securely.",
                            isErrorFeedback = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    localState.update {
                        it.copy(
                            isBusy = false,
                            feedbackMessage = result.message,
                            isErrorFeedback = true,
                        )
                    }
                }
            }
        }
    }

    fun denyDiagnosticRequest(requestId: String) {
        if (!acquireBusy()) return
        viewModelScope.launch {
            pairingRepository.denyDiagnosticRequest(requestId)
            localState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = "Diagnostic request denied. No diagnostic data was shared.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    fun prepareSystemUninstallLaunch(requestId: String) {
        localState.update {
            it.copy(
                lastLaunchedUninstallRequestId = requestId,
                feedbackMessage = "Uninstall requested — final status unconfirmed. Approve Android's system uninstall dialog on this phone to remove T.A.R.M.S.",
                isErrorFeedback = false,
            )
        }
        viewModelScope.launch {
            pairingRepository.reportUninstallOutcome(
                requestId = requestId,
                outcome = UninstallOutcome.UNINSTALL_REQUESTED_UNCONFIRMED,
                detail = "Android system uninstall dialog launched for com.tarms.app",
            )
        }
    }

    fun onSystemUninstallDialogReturned() {
        var consumedRequestId: String? = null
        localState.update { current ->
            consumedRequestId = current.lastLaunchedUninstallRequestId
            if (consumedRequestId == null) {
                current
            } else {
                current.copy(
                    lastLaunchedUninstallRequestId = null,
                    feedbackMessage = "System uninstall dialog cancelled — T.A.R.M.S. remains installed.",
                    isErrorFeedback = false,
                )
            }
        }
        val requestId = consumedRequestId ?: return
        viewModelScope.launch {
            pairingRepository.reportUninstallOutcome(
                requestId = requestId,
                outcome = UninstallOutcome.CANCELLED_BY_USER,
                detail = "User cancelled or dismissed Android system uninstall confirmation; T.A.R.M.S. remains installed.",
            )
        }
    }

    fun onSystemUninstallLaunchFailed(requestId: String, reason: String) {
        val safeReason = securityValidator.redactSecrets(reason).ifBlank { "System package installer unavailable" }
        localState.update { current ->
            current.copy(
                lastLaunchedUninstallRequestId = if (current.lastLaunchedUninstallRequestId == requestId) {
                    null
                } else {
                    current.lastLaunchedUninstallRequestId
                },
                feedbackMessage = "Unable to open Android system uninstall dialog ($safeReason). T.A.R.M.S. remains installed.",
                isErrorFeedback = true,
            )
        }
        viewModelScope.launch {
            pairingRepository.reportUninstallOutcome(
                requestId = requestId,
                outcome = UninstallOutcome.REJECTED_INVALID,
                detail = "Android system uninstall launcher failed: $safeReason",
            )
        }
    }

    fun cancelPendingUninstall(requestId: String) {
        if (!acquireBusy()) return
        localState.update { current ->
            if (current.lastLaunchedUninstallRequestId == requestId) {
                current.copy(lastLaunchedUninstallRequestId = null)
            } else {
                current
            }
        }
        viewModelScope.launch {
            pairingRepository.reportUninstallOutcome(
                requestId = requestId,
                outcome = UninstallOutcome.CANCELLED_BY_USER,
                detail = "Owner cancelled remote uninstall request in T.A.R.M.S. UI; app remains installed.",
            )
            localState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = "Remote uninstall request cancelled — T.A.R.M.S. remains installed.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    fun stopSession() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            webRtcSignalingClient?.stopSignalingSession("Support session ended by device owner")
            screenShareController.stopSharing("Support session ended by device owner")
            pairingRepository.stopSupportSession("Support session ended by device owner")
            localState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = "Remote support session terminated.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    fun revokeEverything() {
        if (!acquireBusy()) return
        viewModelScope.launch {
            webRtcSignalingClient?.stopSignalingSession("Emergency revocation")
            screenShareController.stopSharing("Emergency revocation from Remote Support Session screen")
            revokeSessionUseCase("Emergency revocation from Remote Support Session screen")
            localState.update {
                it.copy(
                    isBusy = false,
                    feedbackMessage = "Session stopped and pairing revoked.",
                    isErrorFeedback = false,
                )
            }
        }
    }

    private data class LocalSessionControls(
        val selectedScopes: Set<ManagedScope> = setOf(
            ManagedScope.DIAGNOSTICS_READ_ONLY,
            ManagedScope.SESSION_STATUS_SYNC,
        ),
        val isBusy: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
        val nowEpochMs: Long = System.currentTimeMillis(),
        val lastLaunchedUninstallRequestId: String? = null,
        val reports: List<SignedDiagnosticReport> = emptyList(),
        val lastReportVerified: Boolean? = null,
        val timeline: List<SessionTimelineItem> = emptyList(),
        val showApprovalSheet: Boolean = false,
    )
}
