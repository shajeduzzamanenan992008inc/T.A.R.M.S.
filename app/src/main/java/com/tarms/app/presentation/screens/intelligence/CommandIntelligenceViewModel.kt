package com.tarms.app.presentation.screens.intelligence

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarms.app.control.controllers.AccessibilityController
import com.tarms.app.control.controllers.AuthorizedFileEntry
import com.tarms.app.control.controllers.FileManagementController
import com.tarms.app.control.controllers.PendingSafUiAction
import com.tarms.app.control.controllers.ScreenSessionController
import com.tarms.app.control.controllers.SystemSettingsController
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
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.service.ScreenShareController
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val screenShareStatus: String = "",
    val activeSessionId: String? = null,
    val pendingSafAction: PendingSafUiAction? = null,
    val pendingScreenSharePrompt: Boolean = false,
    val currentVolumePercent: Int = -1,
    val currentBrightnessPercent: Int = -1,
    val registeredActions: List<RegisteredActionSpec> = emptyList(),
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
    private val actionDispatcher: AndroidActionDispatcher,
    private val actionRegistry: AndroidActionRegistry,
    private val ledger: CommandExecutionLedger,
    private val systemController: SystemSettingsController,
    private val accessibilityController: AccessibilityController,
    private val fileController: FileManagementController,
    private val screenController: ScreenSessionController,
    private val screenShareController: ScreenShareController,
    private val pairingRepository: PairingRepository,
    private val telegramCommandCoordinator: TelegramCommandCoordinator,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val commandInputState = MutableStateFlow("")
    private val runningState = MutableStateFlow(false)
    private val lastResultState = MutableStateFlow<ActionExecutionResult?>(null)
    private val noticeState = MutableStateFlow<String?>(null)
    private val capabilityState = MutableStateFlow(readCapabilitiesSnapshot())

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

    val uiState: StateFlow<CommandIntelligenceUiState> = combine(
        baseFlow,
        runtimeStreamsFlow,
        pairingRepository.remoteSessionState,
        fileController.pendingUiAction,
        screenController.pendingScreenSharePrompt,
    ) { base, runtime, sessionState, safAction, sharePrompt ->
        base.copy(
            pendingApprovals = runtime.approvals,
            ledgerEntries = runtime.entries,
            authorizedFiles = runtime.files,
            listenerState = runtime.listener,
            isScreenSharing = runtime.shareState.isSharing,
            screenShareStatus = runtime.shareState.statusText,
            activeSessionId = sessionState.takeIf { it.isActive }?.sessionId,
            pendingSafAction = safAction,
            pendingScreenSharePrompt = sharePrompt,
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
        ),
    )

    fun updateCommandInput(value: String) {
        commandInputState.value = value
    }

    fun executeNaturalLanguageCommand(rawText: String = commandInputState.value) {
        val text = rawText.trim()
        if (text.isEmpty() || runningState.value) return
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
                        languageHint = CommandLanguageHint.AUTO,
                    ),
                )
                lastResultState.value = result
                capabilityState.value = readCapabilitiesSnapshot()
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
                val count = telegramCommandCoordinator.pollDirectTelegramOnce()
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
    }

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

    fun openAccessibilitySettingsIntent(): Intent =
        accessibilityController.openAccessibilitySettingsIntent()

    fun openWriteSettingsIntent(packageName: String): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun readCapabilitiesSnapshot(): ControlCapabilityRefresh = ControlCapabilityRefresh(
        accessibilityEnabled = accessibilityController.isServiceEnabled(),
        bluetoothPermissionGranted = systemController.hasBluetoothConnectPermission(),
        writeSettingsGranted = systemController.canWriteSystemSettings(),
        volumePct = systemController.currentVolumePercent(),
        brightnessPct = systemController.currentBrightnessPercent(),
    )
}

private data class RuntimeStreamsSnapshot(
    val approvals: List<PendingOwnerCommandApproval>,
    val entries: List<ExecutedCommandLedgerEntry>,
    val files: List<AuthorizedFileEntry>,
    val listener: TelegramListenerState,
    val shareState: com.tarms.app.service.ScreenShareState,
)
