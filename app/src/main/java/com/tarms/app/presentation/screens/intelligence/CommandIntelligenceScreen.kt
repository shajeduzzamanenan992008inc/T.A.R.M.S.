package com.tarms.app.presentation.screens.intelligence

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import androidx.core.net.toUri
import android.os.Build
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.control.capture.CameraLens
import com.tarms.app.control.controllers.PendingSafUiAction
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing
import com.tarms.app.voice.VoiceLanguageOption

private val SAMPLE_NL_PRESETS = listOf(
    "Volume 50% koro.",
    "Brightness 80% koro.",
    "Bluetooth on koro.",
    "Wi-Fi settings open koro.",
    "Installed apps show koro.",
    "Phone storage check koro.",
    "Battery saver on",
    "DND on",
    "Silent mode",
    "All modes",
    "ভলিউম ৫০% করো",
    "ব্যাটারি স্ট্যাটাস দেখাও",
)

@Composable
fun CommandIntelligenceScreen(
    onNavigateBack: () -> Unit,
    viewModel: CommandIntelligenceViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshCapabilities()
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                -> viewModel.onVoiceLifecyclePause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onBluetoothPermissionResult(granted)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        viewModel.onSafDocumentSelected(uri)
    }

    val createZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        viewModel.onSafArchiveDestinationSelected(uri)
    }

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.onScreenShareConsentResult(result.resultCode, result.data)
    }

    val screenshotProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.onScreenshotConsentResult(result.resultCode, result.data)
    }

    var showCameraDialog by remember { mutableStateOf(false) }
    var phoneInput by remember { mutableStateOf("") }
    var smsBodyInput by remember { mutableStateOf("") }
    var selectedContactLabel by remember { mutableStateOf<String?>(null) }
    var commStatus by remember { mutableStateOf<String?>(null) }
    var commIsError by remember { mutableStateOf(false) }

    val callPhonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onCallPhonePermissionResult(granted)
        commStatus = if (granted) {
            "Direct calling enabled. Numbers typed in Telegram will place calls directly."
        } else {
            "CALL_PHONE denied. Numbers will open the Phone dialer pre-filled instead."
        }
        commIsError = !granted
    }

    val answerPhoneCallsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onAnswerPhoneCallsPermissionResult(granted)
        commStatus = if (granted) {
            "End Call permission enabled. Send 'call end' in Telegram or tap End Call."
        } else {
            "ANSWER_PHONE_CALLS denied. Ending calls remotely requires this permission on Android 9+."
        }
        commIsError = !granted
    }

    val pickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri = result.data?.data
            if (pickedUri != null) {
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                )
                runCatching {
                    context.contentResolver.query(pickedUri, projection, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val name = cursor.getString(0)?.trim().orEmpty()
                            val number = cursor.getString(1)?.trim().orEmpty()
                            if (number.isNotBlank()) phoneInput = number
                            selectedContactLabel = when {
                                name.isNotBlank() && number.isNotBlank() -> "$name ($number)"
                                name.isNotBlank() -> name
                                number.isNotBlank() -> number
                                else -> "Contact selected"
                            }
                            commStatus = "Contact picked via Android Contact Picker."
                            commIsError = false
                        } else {
                            commStatus = "No phone number found for the selected contact."
                            commIsError = true
                        }
                    } ?: run {
                        commStatus = "Unable to read the selected contact entry."
                        commIsError = true
                    }
                }.onFailure { err ->
                    commStatus = err.message ?: "Unable to read selected contact."
                    commIsError = true
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        viewModel.onCameraCaptureResult(success)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onCameraPermissionResult(granted)
        if (granted) {
            val selectedLens = state.captureState.selectedLens
            if (viewModel.hasCamera2Lens(selectedLens) ||
                viewModel.hasCamera2Lens(CameraLens.BACK) ||
                viewModel.hasCamera2Lens(CameraLens.FRONT)
            ) {
                showCameraDialog = true
            } else {
                val outUri = viewModel.prepareCameraOutputUri()
                if (outUri != null) {
                    runCatching { takePictureLauncher.launch(outUri) }
                        .onFailure { viewModel.reportCaptureError(it.message ?: "Unable to launch camera.") }
                }
            }
        }
    }

    if (showCameraDialog) {
        InAppCameraDialog(
            initialLens = state.captureState.selectedLens,
            hasBackCamera = state.captureState.hasBackCamera,
            hasFrontCamera = state.captureState.hasFrontCamera,
            onLensChanged = viewModel::selectCameraLens,
            onPhotoCaptured = viewModel::saveCameraBytes,
            onError = viewModel::reportCaptureError,
            onDismiss = { showCameraDialog = false },
        )
    }

    CommandIntelligenceContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onCommandInputChange = viewModel::updateCommandInput,
        onExecuteCommand = { viewModel.executeNaturalLanguageCommand(it) },
        onResolveApproval = viewModel::resolvePendingApproval,
        onPollTelegramNow = viewModel::pollTelegramNow,
        onRefreshCapabilities = viewModel::refreshCapabilities,
        onRequestBluetoothPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                viewModel.refreshCapabilities()
            }
        },
        onOpenWriteSettings = {
            runCatching {
                context.startActivity(viewModel.openWriteSettingsIntent(context.packageName))
            }
        },
        onOpenAccessibilitySettings = {
            runCatching {
                context.startActivity(viewModel.openAccessibilitySettingsIntent())
            }
        },
        onPickSafFile = {
            openDocumentLauncher.launch(arrayOf("*/*"))
        },
        onCreateSafZip = {
            createZipLauncher.launch("tarms-authorized-backup.zip")
        },
        onRemoveSafFile = viewModel::removeAuthorizedFile,
        onRequestScreenShare = {
            val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            val intent: Intent? = manager?.createScreenCaptureIntent()
            if (intent != null) {
                mediaProjectionLauncher.launch(intent)
            } else {
                viewModel.onScreenShareConsentResult(android.app.Activity.RESULT_CANCELED, null)
            }
        },
        onStopScreenShare = viewModel::stopScreenShare,
        onRequestMicPermission = {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onStartVoiceListening = viewModel::startVoiceSession,
        onStopVoiceListening = viewModel::stopVoiceSession,
        onCancelVoiceSession = viewModel::cancelVoiceSession,
        onRetryVoiceSession = viewModel::retryVoiceSession,
        onStopVoiceSpeaking = viewModel::stopVoiceSpeaking,
        onSelectVoiceLanguage = viewModel::setVoiceLanguage,
        onVoiceSpeechRateChange = viewModel::setVoiceSpeechRate,
        onVoicePitchChange = viewModel::setVoicePitch,
        onVoiceSpeakResponsesChange = viewModel::setVoiceSpeakResponses,
        onVoiceContinuousModeChange = viewModel::setVoiceContinuousMode,
        onVoicePreferOfflineChange = viewModel::setVoicePreferOffline,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.refreshCapabilities()
            }
        },
        onCancelTimer = viewModel::cancelTimer,
        onCancelReminder = viewModel::cancelReminder,
        onCancelTemporalFollowUp = viewModel::clearTemporalFollowUp,
        onTakeScreenshot = {
            if (!viewModel.tryTakeAccessibilityScreenshot()) {
                val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                val intent: Intent? = manager?.createScreenCaptureIntent()
                if (intent != null) {
                    screenshotProjectionLauncher.launch(intent)
                } else {
                    viewModel.onScreenshotConsentResult(android.app.Activity.RESULT_CANCELED, null)
                }
            }
        },
        onTakePhoto = {
            if (viewModel.hasCameraPermission()) {
                val selectedLens = state.captureState.selectedLens
                if (viewModel.hasCamera2Lens(selectedLens) ||
                    viewModel.hasCamera2Lens(CameraLens.BACK) ||
                    viewModel.hasCamera2Lens(CameraLens.FRONT)
                ) {
                    showCameraDialog = true
                } else {
                    val outUri = viewModel.prepareCameraOutputUri()
                    if (outUri != null) {
                        runCatching { takePictureLauncher.launch(outUri) }
                            .onFailure { viewModel.reportCaptureError(it.message ?: "Unable to launch camera.") }
                    }
                }
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        onSelectCameraLens = viewModel::selectCameraLens,
        onOpenCameraApp = {
            val camIntent = viewModel.buildOpenCameraIntent()
            if (camIntent != null) {
                runCatching { context.startActivity(camIntent) }
                    .onFailure { viewModel.reportCaptureError(it.message ?: "Unable to open camera app.") }
            } else {
                viewModel.reportCaptureError("No camera app found on this device.")
            }
        },
        onShareCapture = {
            viewModel.buildShareCaptureIntent()?.let { shareIntent ->
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Share Capture"))
                }
            }
        },
        onViewCapture = {
            viewModel.buildViewCaptureIntent()?.let { viewIntent ->
                runCatching { context.startActivity(viewIntent) }
            }
        },
        onStartMicRecording = {
            if (state.voiceState.micPermissionGranted || state.micRecorderState.micPermissionGranted) {
                viewModel.startMicRecording()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onStopMicRecording = viewModel::stopMicRecording,
        onTogglePlayMicClip = viewModel::togglePlayMicClip,
        onShareMicClip = {
            viewModel.buildShareMicClipIntent()?.let { shareIntent ->
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Share Microphone Clip"))
                }
            }
        },
        phoneInput = phoneInput,
        smsBodyInput = smsBodyInput,
        selectedContactLabel = selectedContactLabel,
        commStatus = commStatus,
        commIsError = commIsError,
        onPhoneInputChange = { phoneInput = it },
        onSmsBodyInputChange = { smsBodyInput = it },
        onClearSelectedContact = {
            selectedContactLabel = null
            commStatus = "Cleared selected contact."
            commIsError = false
        },
        onDialPhone = {
            val sanitized = phoneInput.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
            val intent = Intent(Intent.ACTION_DIAL, "tel:$sanitized".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
                .onSuccess {
                    commStatus = if (sanitized.isBlank()) "Opened Phone dialer." else "Opened Phone dialer for $sanitized."
                    commIsError = false
                }
                .onFailure {
                    commStatus = "No Phone dialer app is installed on this device."
                    commIsError = true
                }
        },
        onComposeSms = {
            val sanitized = phoneInput.filter { it.isDigit() || it == '+' }
            val intent = Intent(Intent.ACTION_SENDTO, "smsto:$sanitized".toUri()).apply {
                if (smsBodyInput.isNotBlank()) putExtra("sms_body", smsBodyInput)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
                .onSuccess {
                    commStatus = if (sanitized.isBlank()) "Opened SMS composer." else "Opened SMS composer for $sanitized."
                    commIsError = false
                }
                .onFailure {
                    commStatus = "No SMS messaging app is installed on this device."
                    commIsError = true
                }
        },
        onPickContact = {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            runCatching { pickContactLauncher.launch(intent) }
                .onFailure {
                    commStatus = "No Contacts picker app is available on this device."
                    commIsError = true
                }
        },
        onOpenContacts = {
            val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
                .onSuccess {
                    commStatus = "Opened Contacts app."
                    commIsError = false
                }
                .onFailure {
                    commStatus = "No Contacts app is installed on this device."
                    commIsError = true
                }
        },
        onCallNow = {
            val outcome = viewModel.placePhoneCall(phoneInput)
            commStatus = outcome.message
            commIsError = outcome.type == com.tarms.app.control.controllers.CallOutcomeType.FAILED ||
                outcome.type == com.tarms.app.control.controllers.CallOutcomeType.INVALID_NUMBER
        },
        onEndCall = {
            val outcome = viewModel.endActiveCall()
            commStatus = outcome.message
            commIsError = outcome.type == com.tarms.app.control.controllers.CallOutcomeType.FAILED ||
                outcome.type == com.tarms.app.control.controllers.CallOutcomeType.PERMISSION_REQUIRED ||
                outcome.type == com.tarms.app.control.controllers.CallOutcomeType.UNSUPPORTED
        },
        onRequestCallPermission = {
            callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        },
        onRequestEndCallPermission = {
            answerPhoneCallsPermissionLauncher.launch(Manifest.permission.ANSWER_PHONE_CALLS)
        },
        orchestrationState = viewModel.orchestrationState.collectAsStateWithLifecycle().value,
        onPreviewGoal = viewModel::previewGoal,
        onRunGoal = viewModel::runGoal,
        onCancelGoal = viewModel::cancelGoal,
        onRunWorkflow = viewModel::runWorkflow,
        onToggleWorkflow = viewModel::setWorkflowEnabled,
        onPauseWorkflow = viewModel::pauseWorkflow,
        onResumeWorkflow = viewModel::resumeWorkflow,
        onCancelWorkflow = viewModel::cancelWorkflow,
        onToggleMemory = viewModel::setMemoryEnabled,
        onClearMemory = viewModel::clearSessionMemory,
        onClearRecoveryHistory = viewModel::clearRecoveryHistory,
        onClearCompletedTasks = viewModel::clearCompletedTasks,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandIntelligenceContent(
    state: CommandIntelligenceUiState,
    onNavigateBack: () -> Unit,
    onCommandInputChange: (String) -> Unit,
    onExecuteCommand: (String) -> Unit,
    onResolveApproval: (String, Boolean) -> Unit,
    onPollTelegramNow: () -> Unit,
    onRefreshCapabilities: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onPickSafFile: () -> Unit,
    onCreateSafZip: () -> Unit,
    onRemoveSafFile: (String) -> Unit,
    onRequestScreenShare: () -> Unit,
    onStopScreenShare: () -> Unit,
    onRequestMicPermission: () -> Unit = {},
    onStartVoiceListening: () -> Unit = {},
    onStopVoiceListening: () -> Unit = {},
    onCancelVoiceSession: () -> Unit = {},
    onRetryVoiceSession: () -> Unit = {},
    onStopVoiceSpeaking: () -> Unit = {},
    onSelectVoiceLanguage: (VoiceLanguageOption) -> Unit = {},
    onVoiceSpeechRateChange: (Float) -> Unit = {},
    onVoicePitchChange: (Float) -> Unit = {},
    onVoiceSpeakResponsesChange: (Boolean) -> Unit = {},
    onVoiceContinuousModeChange: (Boolean) -> Unit = {},
    onVoicePreferOfflineChange: (Boolean) -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onCancelTimer: (String) -> Unit = {},
    onCancelReminder: (String) -> Unit = {},
    onCancelTemporalFollowUp: () -> Unit = {},
    onTakeScreenshot: () -> Unit = {},
    onTakePhoto: () -> Unit = {},
    onSelectCameraLens: (CameraLens) -> Unit = {},
    onOpenCameraApp: () -> Unit = {},
    onShareCapture: () -> Unit = {},
    onViewCapture: () -> Unit = {},
    onStartMicRecording: () -> Unit = {},
    onStopMicRecording: () -> Unit = {},
    onTogglePlayMicClip: () -> Unit = {},
    onShareMicClip: () -> Unit = {},
    phoneInput: String = "",
    smsBodyInput: String = "",
    selectedContactLabel: String? = null,
    commStatus: String? = null,
    commIsError: Boolean = false,
    onPhoneInputChange: (String) -> Unit = {},
    onSmsBodyInputChange: (String) -> Unit = {},
    onClearSelectedContact: () -> Unit = {},
    onDialPhone: () -> Unit = {},
    onComposeSms: () -> Unit = {},
    onPickContact: () -> Unit = {},
    onOpenContacts: () -> Unit = {},
    onCallNow: () -> Unit = onDialPhone,
    onEndCall: () -> Unit = {},
    onRequestCallPermission: () -> Unit = {},
    onRequestEndCallPermission: () -> Unit = {},
    orchestrationState: OrchestrationUiState = OrchestrationUiState(),
    onPreviewGoal: (String) -> Unit = {},
    onRunGoal: (String) -> Unit = {},
    onCancelGoal: () -> Unit = {},
    onRunWorkflow: (String) -> Unit = {},
    onToggleWorkflow: (String, Boolean) -> Unit = { _, _ -> },
    onPauseWorkflow: () -> Unit = {},
    onResumeWorkflow: () -> Unit = {},
    onCancelWorkflow: () -> Unit = {},
    onToggleMemory: (Boolean) -> Unit = {},
    onClearMemory: () -> Unit = {},
    onClearRecoveryHistory: () -> Unit = {},
    onClearCompletedTasks: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "AI Command Control",
                subtitle = "EN · বাংলা · BANGLISH · PRIVACY ISOLATED",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefreshCapabilities,
                        modifier = Modifier.testTag("ai_control_refresh_button"),
                    )
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
        ) {
            HeroBannerCard(
                title = "AI Understands. Android Executes.",
                subtitle = "On-device translator parses English, Bangla, and Banglish commands using ${state.registeredActions.size} allowlisted schemas. Private vaults, files, and diagnostics never enter AI.",
                badgeLabel = if (state.listenerState.isRunning) "TELEGRAM LIVE" else "ON-DEVICE READY",
                badgeTone = if (state.listenerState.isRunning) StatusTone.SUCCESS else StatusTone.INFO,
                modifier = Modifier.testTag("ai_control_hero_card"),
            ) {
                KeyValueRow(
                    key = "Listener Status",
                    value = state.listenerState.statusNote,
                )
                KeyValueRow(
                    key = "Processed Commands",
                    value = "${state.listenerState.commandsProcessed}",
                    monospaceValue = true,
                )
                TARMSButton(
                    label = if (state.isRunning) "Polling…" else "Poll Telegram Commands Now",
                    onClick = onPollTelegramNow,
                    style = TarmsButtonStyle.SECONDARY,
                    enabled = !state.isRunning,
                    isLoading = state.isRunning,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_control_poll_now_button",
                )
            }

            if (state.pendingApprovals.isNotEmpty()) {
                state.pendingApprovals.forEach { pending ->
                    TARMSGlassPanel(
                        accentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("pending_approval_${pending.request.commandId}"),
                    ) {
                        TARMSSectionHeader(
                            title = "Owner Confirmation Required",
                            subtitle = pending.request.structuredCommand.actionId,
                            icon = Icons.Outlined.Security,
                            iconTint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = pending.promptMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TARMSActionRow(
                            first = { mod ->
                                TARMSButton(
                                    label = "Approve",
                                    onClick = { onResolveApproval(pending.request.commandId, true) },
                                    style = TarmsButtonStyle.PRIMARY,
                                    enabled = !state.isRunning,
                                    modifier = mod,
                                    testTag = "approve_pending_${pending.request.commandId}",
                                )
                            },
                            second = { mod ->
                                TARMSButton(
                                    label = "Deny",
                                    onClick = { onResolveApproval(pending.request.commandId, false) },
                                    style = TarmsButtonStyle.DANGER,
                                    enabled = !state.isRunning,
                                    modifier = mod,
                                    testTag = "deny_pending_${pending.request.commandId}",
                                )
                            },
                        )
                    }
                }
            }

            if (state.pendingSafAction != null || state.pendingScreenSharePrompt) {
                TARMSGlassPanel(
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("ai_control_interactive_prompt_card"),
                ) {
                    TARMSSectionHeader(
                        title = "Interactive System Consent Pending",
                        subtitle = "ANDROID OS SAFETY DIALOG",
                        icon = Icons.Outlined.SettingsSuggest,
                    )
                    when {
                        state.pendingScreenSharePrompt -> {
                            Text(
                                text = "A remote command requested guided screen sharing. Approve Android's MediaProjection prompt below to begin.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TARMSButton(
                                label = "Approve & Start Screen Share",
                                onClick = onRequestScreenShare,
                                style = TarmsButtonStyle.PRIMARY,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "prompt_start_screen_share_button",
                            )
                        }
                        state.pendingSafAction == PendingSafUiAction.OPEN_DOCUMENT_PICKER -> {
                            Text(
                                text = "Select one or more files using Android's Storage Access Framework picker to grant explicit read access.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TARMSButton(
                                label = "Open Android File Picker",
                                onClick = onPickSafFile,
                                style = TarmsButtonStyle.PRIMARY,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "prompt_open_saf_picker_button",
                            )
                        }
                        state.pendingSafAction == PendingSafUiAction.CREATE_ZIP_DESTINATION ||
                            state.pendingSafAction == PendingSafUiAction.CREATE_BACKUP_DESTINATION -> {
                            Text(
                                text = "Choose the destination archive file to export ${state.authorizedFiles.size} owner-authorized SAF file(s).",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TARMSButton(
                                label = "Save Authorized ZIP Archive",
                                onClick = onCreateSafZip,
                                style = TarmsButtonStyle.PRIMARY,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "prompt_save_saf_zip_button",
                            )
                        }
                    }
                }
            }

            VoiceControlSection(
                voiceState = state.voiceState,
                isCommandRunning = state.isRunning,
                onRequestMicPermission = onRequestMicPermission,
                onStartListening = onStartVoiceListening,
                onStopListening = onStopVoiceListening,
                onCancelSession = onCancelVoiceSession,
                onRetrySession = onRetryVoiceSession,
                onStopSpeaking = onStopVoiceSpeaking,
                onSelectLanguage = onSelectVoiceLanguage,
                onSpeechRateChange = onVoiceSpeechRateChange,
                onPitchChange = onVoicePitchChange,
                onSpeakResponsesChange = onVoiceSpeakResponsesChange,
                onContinuousModeChange = onVoiceContinuousModeChange,
                onPreferOfflineChange = onVoicePreferOfflineChange,
                micRecorderState = state.micRecorderState,
                onStartMicRecording = onStartMicRecording,
                onStopMicRecording = onStopMicRecording,
                onTogglePlayMicClip = onTogglePlayMicClip,
                onShareMicClip = onShareMicClip,
            )

            TemporalControlSection(
                temporalState = state.temporalState,
                isCommandRunning = state.isRunning,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onCancelTimer = onCancelTimer,
                onCancelReminder = onCancelReminder,
                onResolveConfirmation = onResolveApproval,
                onCancelFollowUp = onCancelTemporalFollowUp,
            )

            TARMSCard(modifier = Modifier.testTag("ai_control_console_card")) {
                TARMSSectionHeader(
                    title = "Natural-Language Command Console",
                    subtitle = "TEST OR EXECUTE ON-DEVICE",
                    icon = Icons.Outlined.AutoAwesome,
                )
                TARMSInputField(
                    value = state.commandInput,
                    onValueChange = onCommandInputChange,
                    label = "Command (English, বাংলা, or Banglish)",
                    placeholder = "e.g., Volume 50% koro.",
                    modifier = Modifier.testTag("ai_control_command_input"),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SAMPLE_NL_PRESETS.forEachIndexed { idx, preset ->
                        AssistChip(
                            onClick = {
                                onCommandInputChange(preset)
                                onExecuteCommand(preset)
                            },
                            label = { Text(preset) },
                            enabled = !state.isRunning,
                            modifier = Modifier.testTag("nl_preset_$idx"),
                        )
                    }
                }
                TARMSButton(
                    label = if (state.isRunning) "Executing…" else "Translate & Execute",
                    onClick = { onExecuteCommand(state.commandInput) },
                    enabled = state.commandInput.isNotBlank() && !state.isRunning,
                    isLoading = state.isRunning,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_control_execute_button",
                )
            }

            state.statusNotice?.let { notice ->
                EmptyOrErrorStateCard(
                    title = "Control Status",
                    description = notice,
                    isError = false,
                    modifier = Modifier.testTag("ai_control_notice_card"),
                )
            }

            state.lastResult?.let { res ->
                val tone = when (res.status) {
                    ActionExecutionStatus.SUCCESS -> StatusTone.SUCCESS
                    ActionExecutionStatus.NEEDS_USER_ACTION -> StatusTone.WARNING
                    ActionExecutionStatus.REJECTED,
                    ActionExecutionStatus.FAILED,
                    ActionExecutionStatus.UNSUPPORTED,
                    -> StatusTone.ERROR
                }
                TARMSCard(
                    highlighted = res.status == ActionExecutionStatus.SUCCESS,
                    modifier = Modifier.testTag("ai_control_last_result_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = res.actionId, style = MaterialTheme.typography.titleSmall)
                        TARMSStatusIndicator(label = res.status.name, tone = tone)
                    }
                    Text(
                        text = res.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (res.userActionHint.isNotBlank()) {
                        KeyValueRow(key = "Next Step", value = res.userActionHint)
                    }
                }
            }

            DeviceCaptureSection(
                isScreenSharing = state.isScreenSharing,
                isScreenSharePending = state.isScreenSharePending,
                isLocalScreenCapture = state.isLocalScreenCapture,
                screenShareStatus = state.screenShareStatus,
                screenShareError = state.screenShareError,
                screenShareFrames = state.screenShareFrames,
                screenShareResolution = state.screenShareResolution,
                captureState = state.captureState,
                onRequestScreenShare = onRequestScreenShare,
                onStopScreenShare = onStopScreenShare,
                onTakeScreenshot = onTakeScreenshot,
                onTakePhoto = onTakePhoto,
                onOpenCameraApp = onOpenCameraApp,
                onShareCapture = onShareCapture,
                onViewCapture = onViewCapture,
                onSelectCameraLens = onSelectCameraLens,
            )

            CommunicationSection(
                phoneInput = phoneInput,
                smsBodyInput = smsBodyInput,
                selectedContactLabel = selectedContactLabel,
                statusMessage = commStatus,
                isErrorStatus = commIsError,
                onPhoneInputChange = onPhoneInputChange,
                onSmsBodyInputChange = onSmsBodyInputChange,
                onClearSelectedContact = onClearSelectedContact,
                onDialPhone = onDialPhone,
                onComposeSms = onComposeSms,
                onPickContact = onPickContact,
                onOpenContacts = onOpenContacts,
                phoneCallState = state.phoneCallState,
                onCallNow = onCallNow,
                onEndCall = onEndCall,
                onRequestCallPermission = onRequestCallPermission,
                onRequestEndCallPermission = onRequestEndCallPermission,
            )

            DeviceModesSection(
                onExecuteCommand = onExecuteCommand,
            )

            TARMSCard(modifier = Modifier.testTag("ai_control_capabilities_card")) {
                TARMSSectionHeader(
                    title = "Android Capabilities & Permissions",
                    subtitle = "OPT-IN HARDWARE & SYSTEM ACCESS",
                    icon = Icons.Outlined.AccessibilityNew,
                )
                CapabilityStatusRow(
                    label = "Accessibility Service",
                    active = state.accessibilityEnabled,
                    activeLabel = "ENABLED",
                    inactiveLabel = "DISABLED",
                )
                CapabilityStatusRow(
                    label = "Bluetooth Connect",
                    active = state.bluetoothPermissionGranted,
                    activeLabel = "GRANTED",
                    inactiveLabel = "NEEDED",
                )
                CapabilityStatusRow(
                    label = "Modify System Settings",
                    active = state.writeSettingsGranted,
                    activeLabel = "ALLOWED",
                    inactiveLabel = "RESTRICTED",
                )
                CapabilityStatusRow(
                    label = "Guided Screen Share",
                    active = state.isScreenSharing,
                    activeLabel = "ACTIVE",
                    inactiveLabel = "OFF",
                )
                if (state.currentVolumePercent >= 0) {
                    KeyValueRow(key = "Media Volume", value = "${state.currentVolumePercent}%", monospaceValue = true)
                }
                if (state.currentBrightnessPercent >= 0) {
                    KeyValueRow(key = "Brightness", value = "${state.currentBrightnessPercent}%", monospaceValue = true)
                }

                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = if (state.accessibilityEnabled) "Accessibility OK" else "Enable Accessibility",
                            onClick = onOpenAccessibilitySettings,
                            style = TarmsButtonStyle.SECONDARY,
                            modifier = mod,
                            testTag = "ai_control_accessibility_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = if (state.writeSettingsGranted) "Write Settings OK" else "Allow Brightness",
                            onClick = onOpenWriteSettings,
                            style = TarmsButtonStyle.SECONDARY,
                            modifier = mod,
                            testTag = "ai_control_write_settings_button",
                        )
                    },
                )
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = if (state.bluetoothPermissionGranted) "Bluetooth Perm OK" else "Grant Bluetooth",
                            onClick = onRequestBluetoothPermission,
                            style = TarmsButtonStyle.SECONDARY,
                            modifier = mod,
                            testTag = "ai_control_bluetooth_perm_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = if (state.isScreenSharing) "Stop Screen Share" else "Start Screen Share",
                            onClick = if (state.isScreenSharing) onStopScreenShare else onRequestScreenShare,
                            style = if (state.isScreenSharing) TarmsButtonStyle.DANGER else TarmsButtonStyle.SECONDARY,
                            modifier = mod,
                            testTag = "ai_control_screen_share_button",
                        )
                    },
                )
            }

            TARMSCard(modifier = Modifier.testTag("ai_control_saf_card")) {
                TARMSSectionHeader(
                    title = "Authorized Files (SAF Only)",
                    subtitle = "${state.authorizedFiles.size} OWNER-PICKED URIS",
                    icon = Icons.Outlined.FolderOpen,
                )
                Text(
                    text = "Only files explicitly chosen through Android's document picker can be inspected or archived. Broad storage permissions are never used.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = "Pick Authorized File",
                            onClick = onPickSafFile,
                            style = TarmsButtonStyle.SECONDARY,
                            modifier = mod,
                            testTag = "ai_control_pick_saf_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = "Export ZIP",
                            onClick = onCreateSafZip,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = state.authorizedFiles.isNotEmpty() && !state.isRunning,
                            modifier = mod,
                            testTag = "ai_control_export_zip_button",
                        )
                    },
                )
                if (state.authorizedFiles.isNotEmpty()) {
                    state.authorizedFiles.forEach { file ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = file.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${file.mimeType} · ${file.sizeBytes.coerceAtLeast(0L)} B",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { onRemoveSafFile(file.uriString) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("remove_saf_${file.displayName}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Revoke access for ${file.displayName}",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            TARMSSectionHeader(
                title = "Command Execution Ledger",
                subtitle = "${state.ledgerEntries.size} RECORDED",
                icon = Icons.Outlined.History,
            )
            if (state.ledgerEntries.isEmpty()) {
                TARMSEmptyState(
                    icon = Icons.Outlined.History,
                    title = "No Executed Commands Yet",
                    description = "Translated natural-language commands from Telegram or this console are audited and deduplicated here.",
                )
            } else {
                state.ledgerEntries.take(20).forEach { entry ->
                    val tone = when (entry.status) {
                        ActionExecutionStatus.SUCCESS -> StatusTone.SUCCESS
                        ActionExecutionStatus.NEEDS_USER_ACTION -> StatusTone.WARNING
                        else -> StatusTone.ERROR
                    }
                    TARMSCard(modifier = Modifier.testTag("ledger_entry_${entry.commandId}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = entry.actionId, style = MaterialTheme.typography.titleSmall)
                            TARMSStatusIndicator(label = entry.status.name, tone = tone)
                        }
                        KeyValueRow(key = "Origin", value = entry.origin.name)
                        KeyValueRow(key = "Executed", value = formatTimestamp(entry.executedAtEpochMs))
                        Text(
                            text = entry.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            UnifiedOrchestrationSection(
                state = orchestrationState,
                onPreviewGoal = onPreviewGoal,
                onRunGoal = onRunGoal,
                onCancelGoal = onCancelGoal,
                onRunWorkflow = onRunWorkflow,
                onToggleWorkflow = onToggleWorkflow,
                onPauseWorkflow = onPauseWorkflow,
                onResumeWorkflow = onResumeWorkflow,
                onCancelWorkflow = onCancelWorkflow,
                onToggleMemory = onToggleMemory,
                onClearMemory = onClearMemory,
                onClearRecoveryHistory = onClearRecoveryHistory,
                onClearCompletedTasks = onClearCompletedTasks,
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CapabilityStatusRow(
    label: String,
    active: Boolean,
    activeLabel: String,
    inactiveLabel: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        TARMSStatusIndicator(
            label = if (active) activeLabel else inactiveLabel,
            tone = if (active) StatusTone.SUCCESS else StatusTone.WARNING,
        )
    }
}
