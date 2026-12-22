package com.tarms.app.presentation.screens.intelligence

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.net.toUri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.control.capture.CameraLens
import com.tarms.app.control.capture.DeviceCaptureManager
import com.tarms.app.control.capture.DeviceCaptureState
import com.tarms.app.control.capture.MicrophoneRecorderManager
import com.tarms.app.control.capture.MicrophoneRecorderState
import com.tarms.app.control.controllers.AccessibilityController
import com.tarms.app.control.controllers.AuthorizedFileEntry
import com.tarms.app.control.controllers.FileManagementController
import com.tarms.app.control.controllers.PendingSafUiAction
import com.tarms.app.control.controllers.PhoneCallController
import com.tarms.app.control.controllers.PhoneCallState
import com.tarms.app.control.controllers.ScreenSessionController
import com.tarms.app.control.controllers.SystemSettingsController
import com.tarms.app.command.TelegramCommandPoller
import com.tarms.app.control.delivery.TelegramCommandCoordinator
import com.tarms.app.control.delivery.TelegramListenerState
import com.tarms.app.control.dispatch.AndroidActionDispatcher
import com.tarms.app.control.dispatch.NaturalLanguageCommandEnvelope
import com.tarms.app.control.dispatch.PendingOwnerCommandApproval
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.registry.ExecutedCommandLedgerEntry
import com.tarms.app.control.registry.RegisteredActionSpec
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.command.AutomationWorkflowEngine
import com.tarms.app.command.DataStoreWorkflowCheckpointStore
import com.tarms.app.command.FailureRecoveryEngine
import com.tarms.app.command.TaskMonitoringHub
import com.tarms.app.command.TaskSource
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.ConversationContextTracker
import com.tarms.app.intelligence.UnifiedAiOrchestrator
import com.tarms.app.service.ScreenShareController
import com.tarms.app.temporal.TemporalActionController
import com.tarms.app.temporal.TemporalConversationContext
import com.tarms.app.voice.VoiceIntelligenceController
import com.tarms.app.voice.VoiceLanguageOption
import com.tarms.app.voice.VoiceUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class CommandIntelligenceUiState(
    val commandInput: String = "",
    val isRunning: Boolean = false,
    val lastResult: ActionExecutionResult? = null,
    val statusNotice: String? = null,
    val pendingApprovals: List<PendingOwnerCommandApproval> = emptyList(),
    val ledgerEntries: List<ExecutedCommandLedgerEntry> = emptyList(),
    val authorizedFiles: List<AuthorizedFileEntry> = emptyList(),
    val listenerState: TelegramListenerState = TelegramListenerState(),
    val accessibilityEnabled: Boolean = false,
    val bluetoothPermissionGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val isScreenSharing: Boolean = false,
    val isScreenSharePending: Boolean = false,
    val isLocalScreenCapture: Boolean = false,
    val screenShareStatus: String = "",
    val screenShareError: String? = null,
    val screenShareFrames: Long = 0L,
    val screenShareResolution: String? = null,
    val activeSessionId: String? = null,
    val pendingSafAction: PendingSafUiAction? = null,
    val pendingScreenSharePrompt: Boolean = false,
    val currentVolumePercent: Int = -1,
    val currentBrightnessPercent: Int = -1,
    val registeredActions: List<RegisteredActionSpec> = emptyList(),
    val voiceState: VoiceUiState = VoiceUiState(),
    val temporalState: TemporalUiState = TemporalUiState(),
    val captureState: DeviceCaptureState = DeviceCaptureState(),
    val micRecorderState: MicrophoneRecorderState = MicrophoneRecorderState(),
    val phoneCallState: PhoneCallState = PhoneCallState(),
)

private data class ControlCapabilityRefresh(
    val accessibilityEnabled: Boolean = false,
    val bluetoothPermissionGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val volumePct: Int = -1,
    val brightnessPct: Int = -1,
)

@HiltViewModel
class CommandIntelligenceViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val actionDispatcher: AndroidActionDispatcher,
    private val actionRegistry: AndroidActionRegistry,
    private val ledger: CommandExecutionLedger,
    private val systemController: SystemSettingsController,
    private val accessibilityController: AccessibilityController,
    private val fileController: FileManagementController,
    private val screenController: ScreenSessionController,
    private val screenShareController: ScreenShareController,
    private val pairingRepository: PairingRepository,
    private val telegramCommandPoller: TelegramCommandPoller,
    private val telegramCommandCoordinator: TelegramCommandCoordinator,
    private val voiceController: VoiceIntelligenceController,
    private val temporalController: TemporalActionController,
    private val temporalContext: TemporalConversationContext,
    private val deviceCaptureManager: DeviceCaptureManager,
    private val microphoneRecorderManager: MicrophoneRecorderManager,
    private val phoneCallController: PhoneCallController,
    private val timeProvider: TimeProvider,
    private val orchestrator: UnifiedAiOrchestrator,
    private val workflowEngine: AutomationWorkflowEngine,
    private val workflowCheckpointStore: DataStoreWorkflowCheckpointStore,
    private val contextTracker: ConversationContextTracker,
    private val taskMonitoringHub: TaskMonitoringHub,
    private val failureRecoveryEngine: FailureRecoveryEngine,
) : ViewModel() {

    private val commandInputState = MutableStateFlow("")
    private val runningState = MutableStateFlow(false)
    private val lastResultState = MutableStateFlow<ActionExecutionResult?>(null)
    private val noticeState = MutableStateFlow<String?>(null)
    private val capabilityState = MutableStateFlow(readCapabilitiesSnapshot())
    private val notificationPermState = MutableStateFlow(temporalController.hasNotificationPermission())
    private val memoryRefreshTick = MutableStateFlow(0L)

    val orchestrationState: StateFlow<OrchestrationUiState> = combine(
        orchestrator.activePlan,
        orchestrator.lastResult,
        workflowEngine.workflows,
        workflowEngine.progress,
        combine(
            taskMonitoringHub.snapshot,
            failureRecoveryEngine.recoveryHistory,
            memoryRefreshTick,
        ) { taskSnap, recovery, _ ->
            Triple(taskSnap, recovery, contextTracker.inspectMemory())
        },
    ) { plan, lastOrch, workflows, wfProgress, triple ->
        OrchestrationUiState(
            activePlan = plan,
            lastSummary = lastOrch?.summary,
            workflows = workflows,
            workflowProgress = wfProgress,
            taskSnapshot = triple.first,
            recoveryHistory = triple.second,
            memorySnapshot = triple.third,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OrchestrationUiState(
            workflows = workflowEngine.workflows.value,
            memorySnapshot = contextTracker.inspectMemory(),
        ),
    )

    init {
        voiceController.attachHost(
            scope = viewModelScope,
            onTranscript = { transcript, languageHint ->
                commandInputState.value = transcript
                executeNaturalLanguageCommand(
                    rawText = transcript,
                    languageHint = languageHint,
                    fromVoice = true,
                )
            },
        )
        voiceController.updateMicPermission(hasMicPermission())
        workflowEngine.checkpointStore = workflowCheckpointStore
        viewModelScope.launch {
            workflowCheckpointStore.hydrate()
        }
    }

    private val baseFlow = combine(
        commandInputState,
        runningState,
        lastResultState,
        noticeState,
        capabilityState,
    ) { input, isRunning, lastResult, notice, caps ->
        CommandIntelligenceUiState(
            commandInput = input,
            isRunning = isRunning,
            lastResult = lastResult,
            statusNotice = notice,
            accessibilityEnabled = caps.accessibilityEnabled,
            bluetoothPermissionGranted = caps.bluetoothPermissionGranted,
            writeSettingsGranted = caps.writeSettingsGranted,
            currentVolumePercent = caps.volumePct,
            currentBrightnessPercent = caps.brightnessPct,
            registeredActions = actionRegistry.allSpecs(),
        )
    }

    private val runtimeStreamsFlow = combine(
        actionDispatcher.pendingOwnerApprovals,
        ledger.entriesFlow,
        fileController.authorizedFilesFlow,
        telegramCommandCoordinator.listenerState,
        screenShareController.state,
    ) { approvals, entries, files, listener, shareState ->
        RuntimeStreamsSnapshot(approvals, entries, files, listener, shareState)
    }

    private val voiceAndSessionFlow = combine(
        pairingRepository.remoteSessionState,
        fileController.pendingUiAction,
        screenController.pendingScreenSharePrompt,
        voiceController.state,
    ) { sessionState, safAction, sharePrompt, voiceState ->
        VoiceAndSessionSnapshot(
            activeSessionId = sessionState.takeIf { it.isActive }?.sessionId,
            pendingSafAction = safAction,
            pendingScreenSharePrompt = sharePrompt,
            voiceState = voiceState,
        )
    }

    private val temporalFlow = combine(
        notificationPermState,
        temporalController.activeTimersFlow,
        temporalController.activeRemindersFlow,
        temporalContext.pendingFollowUpFlow,
        temporalContext.pendingConfirmationFlow,
    ) { notifGranted, timers, reminders, followUp, confirm ->
        TemporalUiState(
            notificationPermissionGranted = notifGranted,
            activeTimers = timers,
            upcomingReminders = reminders,
            pendingFollowUp = followUp,
            pendingConfirmation = confirm,
        )
    }

    private val mediaHardwareFlow = combine(
        deviceCaptureManager.state,
        microphoneRecorderManager.state,
        phoneCallController.state,
    ) { capture, mic, phone ->
        MediaHardwareSnapshot(capture, mic, phone)
    }

    val uiState: StateFlow<CommandIntelligenceUiState> = combine(
        baseFlow,
        runtimeStreamsFlow,
        voiceAndSessionFlow,
        temporalFlow,
        mediaHardwareFlow,
    ) { base, runtime, extra, temporal, media ->
        base.copy(
            pendingApprovals = runtime.approvals,
            ledgerEntries = runtime.entries,
            authorizedFiles = runtime.files,
            listenerState = runtime.listener,
            isScreenSharing = runtime.shareState.isSharing,
            isScreenSharePending = runtime.shareState.isPendingStart,
            isLocalScreenCapture = runtime.shareState.isLocalCaptureOnly,
            screenShareStatus = runtime.shareState.statusText,
            screenShareError = runtime.shareState.lastError,
            screenShareFrames = runtime.shareState.capturedFrames,
            screenShareResolution = runtime.shareState.captureResolution,
            activeSessionId = extra.activeSessionId,
            pendingSafAction = extra.pendingSafAction,
            pendingScreenSharePrompt = extra.pendingScreenSharePrompt,
            voiceState = extra.voiceState,
            temporalState = temporal,
            captureState = media.capture,
            micRecorderState = media.mic,
            phoneCallState = media.phone,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CommandIntelligenceUiState(
            accessibilityEnabled = capabilityState.value.accessibilityEnabled,
            bluetoothPermissionGranted = capabilityState.value.bluetoothPermissionGranted,
            writeSettingsGranted = capabilityState.value.writeSettingsGranted,
            currentVolumePercent = capabilityState.value.volumePct,
            currentBrightnessPercent = capabilityState.value.brightnessPct,
            registeredActions = actionRegistry.allSpecs(),
            voiceState = voiceController.state.value,
            temporalState = TemporalUiState(
                notificationPermissionGranted = notificationPermState.value,
            ),
            captureState = deviceCaptureManager.state.value,
            micRecorderState = microphoneRecorderManager.state.value,
            phoneCallState = phoneCallController.state.value,
        ),
    )

    fun updateCommandInput(value: String) {
        commandInputState.value = value
    }

    fun executeNaturalLanguageCommand(
        rawText: String = commandInputState.value,
        languageHint: CommandLanguageHint = CommandLanguageHint.AUTO,
        fromVoice: Boolean = false,
    ) {
        val text = rawText.trim()
        if (text.isEmpty() || runningState.value) {
            if (fromVoice) {
                voiceController.onCommandDispatchSkipped()
            }
            return
        }
        viewModelScope.launch {
            runningState.value = true
            noticeState.value = null
            try {
                val result = actionDispatcher.processNaturalLanguage(
                    NaturalLanguageCommandEnvelope(
                        commandId = "local_${timeProvider.nowEpochMs()}_${UUID.randomUUID().toString().take(6)}",
                        rawText = text,
                        origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                        ownerConfirmed = false,
                        languageHint = languageHint,
                    ),
                )
                lastResultState.value = result
                capabilityState.value = readCapabilitiesSnapshot()
                if (fromVoice) {
                    voiceController.onCommandExecutionResult(result)
                }
            } finally {
                runningState.value = false
            }
        }
    }

    fun resolvePendingApproval(commandId: String, approve: Boolean) {
        viewModelScope.launch {
            runningState.value = true
            try {
                val res = actionDispatcher.resolvePendingApproval(commandId, approve)
                if (res != null) {
                    lastResultState.value = res
                }
                capabilityState.value = readCapabilitiesSnapshot()
            } finally {
                runningState.value = false
            }
        }
    }

    fun pollTelegramNow() {
        viewModelScope.launch {
            runningState.value = true
            try {
                val count = if (telegramCommandPoller.status.value.isListening) {
                    val result = telegramCommandPoller.pollOnce()
                    if (!result.succeeded && result.error != null) {
                        noticeState.value = "Telegram refresh failed: ${result.error}"
                        capabilityState.value = readCapabilitiesSnapshot()
                        return@launch
                    }
                    result.processedCount
                } else {
                    telegramCommandCoordinator.pollDirectTelegramOnce()
                }
                noticeState.value = if (count > 0) {
                    "Polled Telegram and processed $count command update(s)."
                } else {
                    "Polled Telegram (no new command updates)."
                }
                capabilityState.value = readCapabilitiesSnapshot()
            } finally {
                runningState.value = false
            }
        }
    }

    fun refreshCapabilities() {
        capabilityState.value = readCapabilitiesSnapshot()
        voiceController.updateMicPermission(hasMicPermission())
        microphoneRecorderManager.refreshPermissions()
        phoneCallController.refreshPermissions()
        notificationPermState.value = temporalController.hasNotificationPermission()
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        notificationPermState.value = granted && temporalController.hasNotificationPermission()
        noticeState.value = if (granted) {
            "Notification permission granted. Timers and reminders can now deliver alerts."
        } else {
            "Notification permission denied. Reminders and timers will be saved but alerts will not appear."
        }
    }

    fun cancelTimer(timerId: String) {
        viewModelScope.launch {
            val res = temporalController.cancelTimerById(timerId)
            lastResultState.value = res
            noticeState.value = res.summary
        }
    }

    fun cancelReminder(reminderId: String) {
        viewModelScope.launch {
            val res = temporalController.cancelReminderById(reminderId)
            lastResultState.value = res
            noticeState.value = res.summary
        }
    }

    fun clearTemporalFollowUp() {
        temporalContext.clearFollowUp()
        noticeState.value = "Cancelled pending temporal follow-up."
    }

    fun onMicPermissionResult(granted: Boolean) {
        voiceController.updateMicPermission(granted)
        microphoneRecorderManager.onMicPermissionResult(granted)
        noticeState.value = if (granted) {
            "Microphone permission granted. You can speak a command or test the microphone directly."
        } else {
            "Microphone permission denied. Voice input and mic testing are disabled; use the text command console below."
        }
    }

    fun startMicRecording() {
        microphoneRecorderManager.startRecording()
    }

    fun stopMicRecording() {
        microphoneRecorderManager.stopRecording()
    }

    fun togglePlayMicClip() {
        microphoneRecorderManager.togglePlayLastClip()
    }

    fun buildShareMicClipIntent(): Intent? = microphoneRecorderManager.buildShareClipIntent()

    fun startVoiceSession() {
        val granted = hasMicPermission()
        voiceController.updateMicPermission(granted)
        if (!granted) {
            noticeState.value = "Grant microphone permission to start a voice session."
            return
        }
        voiceController.startListeningSession()
    }

    fun stopVoiceSession() {
        voiceController.stopListeningSession()
    }

    fun cancelVoiceSession() {
        voiceController.cancelSession()
    }

    fun retryVoiceSession() {
        voiceController.retrySession()
    }

    fun stopVoiceSpeaking() {
        voiceController.stopSpeaking()
    }

    fun setVoiceLanguage(option: VoiceLanguageOption) {
        voiceController.setLanguage(option)
    }

    fun setVoiceSpeechRate(rate: Float) {
        voiceController.setSpeechRate(rate)
    }

    fun setVoicePitch(pitch: Float) {
        voiceController.setPitch(pitch)
    }

    fun setVoiceSpeakResponses(enabled: Boolean) {
        voiceController.setSpeakResponsesEnabled(enabled)
    }

    fun setVoiceContinuousMode(enabled: Boolean) {
        voiceController.setContinuousModeEnabled(enabled)
    }

    fun setVoicePreferOffline(preferOffline: Boolean) {
        voiceController.setPreferOfflineRecognition(preferOffline)
    }

    fun onVoiceLifecyclePause() {
        voiceController.onHostPause()
        microphoneRecorderManager.release()
    }

    override fun onCleared() {
        voiceController.detachHost(destroyEngines = true)
        microphoneRecorderManager.release()
        super.onCleared()
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun onBluetoothPermissionResult(granted: Boolean) {
        capabilityState.value = readCapabilitiesSnapshot()
        noticeState.value = if (granted) {
            "Bluetooth Connect permission granted."
        } else {
            "Bluetooth Connect permission denied; Bluetooth toggles require Nearby Devices permission."
        }
    }

    fun onSafDocumentSelected(uri: Uri?) {
        fileController.clearPendingUiAction()
        if (uri == null) return
        viewModelScope.launch {
            when (val res = fileController.registerUserSelectedUri(uri)) {
                is AppResult.Success -> {
                    noticeState.value = "Authorized SAF file: ${res.data.displayName}"
                }
                is AppResult.Failure -> {
                    noticeState.value = res.message
                }
            }
        }
    }

    fun onSafArchiveDestinationSelected(uri: Uri?) {
        fileController.clearPendingUiAction()
        if (uri == null) return
        viewModelScope.launch {
            runningState.value = true
            try {
                when (val res = fileController.createZipFromAuthorizedFiles(uri)) {
                    is AppResult.Success -> noticeState.value = res.data
                    is AppResult.Failure -> noticeState.value = res.message
                }
            } finally {
                runningState.value = false
            }
        }
    }

    fun removeAuthorizedFile(uriString: String) {
        viewModelScope.launch {
            fileController.removeAuthorizedUri(uriString)
            noticeState.value = "Removed SAF authorization entry."
        }
    }

    fun clearPendingSafAction() {
        fileController.clearPendingUiAction()
    }

    fun onScreenShareConsentResult(resultCode: Int, data: Intent?) {
        screenController.clearPendingPrompt()
        val sessionId = uiState.value.activeSessionId ?: "local-owner-share"
        if (resultCode == Activity.RESULT_OK && data != null) {
            val started = screenShareController.startSharing(resultCode, data, sessionId)
            noticeState.value = if (started) {
                if (screenShareController.state.value.isSharing) {
                    "Guided screen share active with persistent foreground notification."
                } else {
                    "Starting guided screen share foreground session…"
                }
            } else {
                screenShareController.state.value.lastError ?: "Unable to start screen share."
            }
        } else {
            noticeState.value = "Screen share consent cancelled by owner."
        }
    }

    fun stopScreenShare() {
        screenShareController.stopSharing("Stopped from AI Control Center")
        screenController.clearPendingPrompt()
        noticeState.value = "Guided screen share stopped."
    }

    fun onScreenshotConsentResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && data != null) {
            val started = screenShareController.requestOneShotScreenshot(resultCode, data)
            if (!started) {
                deviceCaptureManager.markScreenshotFailed("Android blocked starting screenshot capture service.")
            } else {
                deviceCaptureManager.markScreenshotStarted("Capturing screenshot via MediaProjection…")
            }
        } else {
            deviceCaptureManager.markScreenshotFailed("Screenshot consent cancelled by owner.")
        }
    }

    /**
     * Attempts instant API 30+ Accessibility screenshot first (if enabled).
     * Returns true if handled directly, or false if the screen should launch MediaProjection consent.
     */
    fun tryTakeAccessibilityScreenshot(): Boolean {
        val service = com.tarms.app.control.TarmsAccessibilityService.activeInstance ?: return false
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return false
        deviceCaptureManager.markScreenshotStarted("Capturing screenshot via Accessibility Service…")
        service.takeScreenshotBitmap { result ->
            result.onSuccess { bitmap ->
                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    deviceCaptureManager.saveBitmapAsScreenshot(bitmap, "Accessibility")
                    bitmap.recycle()
                }
            }.onFailure { err ->
                deviceCaptureManager.markScreenshotFailed(err.message ?: "Accessibility screenshot failed.")
            }
        }
        return true
    }

    fun hasCameraPermission(): Boolean = deviceCaptureManager.hasCameraPermission()

    fun selectCameraLens(lens: CameraLens) {
        deviceCaptureManager.selectCameraLens(lens)
    }

    fun hasCamera2Lens(lens: CameraLens): Boolean = deviceCaptureManager.resolveCameraId(lens) != null

    fun saveCameraBytes(jpegBytes: ByteArray, lens: CameraLens) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            deviceCaptureManager.saveCameraBytes(jpegBytes, lens)
        }
    }

    fun onCameraPermissionResult(granted: Boolean) {
        deviceCaptureManager.markCameraPermissionResult(granted)
    }

    fun prepareCameraOutputUri(): Uri? = deviceCaptureManager.createPendingCameraOutputUri()

    fun onCameraCaptureResult(success: Boolean) {
        deviceCaptureManager.commitPendingCameraPhoto(success)
    }

    fun buildOpenCameraIntent(): Intent? =
        deviceCaptureManager.buildOpenCameraIntent(deviceCaptureManager.state.value.selectedLens)

    fun buildShareCaptureIntent(): Intent? = deviceCaptureManager.buildShareCaptureIntent()

    fun buildViewCaptureIntent(): Intent? = deviceCaptureManager.buildViewCaptureIntent()

    fun reportCaptureError(message: String) {
        deviceCaptureManager.markCameraError(message)
    }

    fun onCallPhonePermissionResult(granted: Boolean) {
        phoneCallController.onCallPhonePermissionResult(granted)
    }

    fun onAnswerPhoneCallsPermissionResult(granted: Boolean) {
        phoneCallController.onAnswerPhoneCallsPermissionResult(granted)
    }

    fun placePhoneCall(rawNumber: String): com.tarms.app.control.controllers.CallOutcome =
        phoneCallController.placeCall(rawNumber)

    fun endActiveCall(): com.tarms.app.control.controllers.CallOutcome =
        phoneCallController.endActiveCall()

    fun openAccessibilitySettingsIntent(): Intent =
        accessibilityController.openAccessibilitySettingsIntent()

    fun openWriteSettingsIntent(packageName: String): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:$packageName".toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    // --- Phase 2 Unified Orchestration Controls ---

    fun previewGoal(goalText: String) {
        orchestrator.previewPlan(goalText)
    }

    fun runGoal(goalText: String) {
        viewModelScope.launch {
            val result = orchestrator.orchestrate(
                rawText = goalText,
                source = TaskSource.GOAL_PLAN,
                authorizedChatId = LOCAL_OWNER_CHAT_ID,
            )
            noticeState.value = result.summary
            memoryRefreshTick.value = timeProvider.nowEpochMs()
            capabilityState.value = readCapabilitiesSnapshot()
        }
    }

    fun cancelGoal() {
        orchestrator.requestCancel()
        noticeState.value = "Cancellation requested for active goal/workflow."
    }

    fun runWorkflow(workflowId: String) {
        viewModelScope.launch {
            val result = workflowEngine.runWorkflow(
                workflowId = workflowId,
                authorizedChatId = LOCAL_OWNER_CHAT_ID,
            )
            noticeState.value = result.lastError ?: "${result.workflowName.orEmpty()}: ${result.state.name}"
            memoryRefreshTick.value = timeProvider.nowEpochMs()
            capabilityState.value = readCapabilitiesSnapshot()
        }
    }

    fun setWorkflowEnabled(workflowId: String, enabled: Boolean) {
        workflowEngine.setWorkflowEnabled(workflowId, enabled)
    }

    fun pauseWorkflow() {
        workflowEngine.requestPause()
        noticeState.value = "Pause requested; checkpoint will be saved after current step."
    }

    fun resumeWorkflow() {
        viewModelScope.launch {
            val result = workflowEngine.resumeFromCheckpoint(authorizedChatId = LOCAL_OWNER_CHAT_ID)
            noticeState.value = result.lastError ?: "Resumed workflow: ${result.state.name}"
            memoryRefreshTick.value = timeProvider.nowEpochMs()
        }
    }

    fun cancelWorkflow() {
        workflowEngine.requestCancel()
        noticeState.value = "Workflow cancellation requested."
    }

    fun setMemoryEnabled(enabled: Boolean) {
        contextTracker.setMemoryEnabled(enabled)
        memoryRefreshTick.value = timeProvider.nowEpochMs()
        noticeState.value = if (enabled) {
            "Short-term command context memory enabled."
        } else {
            "Short-term command context memory disabled and cleared."
        }
    }

    fun clearSessionMemory() {
        contextTracker.clear()
        memoryRefreshTick.value = timeProvider.nowEpochMs()
        noticeState.value = "Cleared short-term command context memory."
    }

    fun clearRecoveryHistory() {
        failureRecoveryEngine.clearHistory()
    }

    fun clearCompletedTasks() {
        taskMonitoringHub.clearCompleted()
    }

    private companion object {
        const val LOCAL_OWNER_CHAT_ID = "local-owner"
    }

    private fun readCapabilitiesSnapshot(): ControlCapabilityRefresh {
        deviceCaptureManager.refreshPermissions()
        phoneCallController.refreshPermissions()
        return ControlCapabilityRefresh(
            accessibilityEnabled = accessibilityController.isServiceEnabled(),
            bluetoothPermissionGranted = systemController.hasBluetoothConnectPermission(),
            writeSettingsGranted = systemController.canWriteSystemSettings(),
            volumePct = systemController.currentVolumePercent(),
            brightnessPct = systemController.currentBrightnessPercent(),
        )
    }
}

private data class RuntimeStreamsSnapshot(
    val approvals: List<PendingOwnerCommandApproval>,
    val entries: List<ExecutedCommandLedgerEntry>,
    val files: List<AuthorizedFileEntry>,
    val listener: TelegramListenerState,
    val shareState: com.tarms.app.service.ScreenShareState,
)

private data class VoiceAndSessionSnapshot(
    val activeSessionId: String?,
    val pendingSafAction: PendingSafUiAction?,
    val pendingScreenSharePrompt: Boolean,
    val voiceState: VoiceUiState,
)

private data class MediaHardwareSnapshot(
    val capture: DeviceCaptureState,
    val mic: MicrophoneRecorderState,
    val phone: PhoneCallState,
)
