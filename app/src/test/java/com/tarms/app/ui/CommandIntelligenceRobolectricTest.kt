package com.tarms.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.tarms.app.control.controllers.AuthorizedFileEntry
import com.tarms.app.control.delivery.TelegramListenerState
import com.tarms.app.control.dispatch.PendingOwnerCommandApproval
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandExecutionRequest
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.registry.ExecutedCommandLedgerEntry
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.StructuredCommand
import com.tarms.app.presentation.screens.intelligence.CommandIntelligenceContent
import com.tarms.app.presentation.screens.intelligence.CommandIntelligenceUiState
import com.tarms.app.presentation.theme.TarmsTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class CommandIntelligenceRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `CommandIntelligenceContent displays NL console, pending owner approvals, SAF files, and ledger entries`() {
        var executedText = ""
        var resolvedPair: Pair<String, Boolean>? = null
        var uiState by mutableStateOf(
            CommandIntelligenceUiState(
                listenerState = TelegramListenerState(
                    isRunning = true,
                    transportMode = TelegramConnectionMode.DIRECT_HTTPS,
                    commandsProcessed = 3,
                    statusNote = "Direct Telegram HTTPS command listener active.",
                ),
                pendingApprovals = listOf(
                    PendingOwnerCommandApproval(
                        request = CommandExecutionRequest(
                            commandId = "cmd_lock_9",
                            rawCommandText = "Phone lock koro.",
                            structuredCommand = StructuredCommand(
                                actionId = "LOCK_DEVICE",
                                parameters = emptyMap(),
                                confidence = 0.96f,
                                detectedLanguage = CommandLanguageHint.BANGLISH,
                                normalizedCommand = "device lock set",
                                parserSource = "ON_DEVICE_RULE_ENGINE",
                            ),
                            origin = CommandOrigin.TELEGRAM_DIRECT,
                            requestedAtEpochMs = 1_760_000_000_000L,
                        ),
                        promptMessage = "LOCK_DEVICE requires explicit owner confirmation on-device.",
                    ),
                ),
                authorizedFiles = listOf(
                    AuthorizedFileEntry(
                        uriString = "content://com.example.docs/1",
                        displayName = "field_log.txt",
                        mimeType = "text/plain",
                        sizeBytes = 2048L,
                        addedAtEpochMs = 1_760_000_000_000L,
                    ),
                ),
                ledgerEntries = listOf(
                    ExecutedCommandLedgerEntry(
                        commandId = "cmd_vol_1",
                        actionId = "SET_VOLUME",
                        origin = CommandOrigin.TELEGRAM_DIRECT,
                        status = ActionExecutionStatus.SUCCESS,
                        summary = "Media volume set to 50%.",
                        executedAtEpochMs = 1_760_000_000_000L,
                    ),
                ),
                lastResult = ActionExecutionResult(
                    commandId = "cmd_vol_1",
                    actionId = "SET_VOLUME",
                    status = ActionExecutionStatus.SUCCESS,
                    summary = "Media volume set to 50%.",
                    executedAtEpochMs = 1_760_000_000_000L,
                ),
                registeredActions = AndroidActionRegistry().allSpecs(),
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandIntelligenceContent(
                    state = uiState,
                    onNavigateBack = {},
                    onCommandInputChange = { uiState = uiState.copy(commandInput = it) },
                    onExecuteCommand = { executedText = it },
                    onResolveApproval = { id, approve -> resolvedPair = id to approve },
                    onPollTelegramNow = {},
                    onRefreshCapabilities = {},
                    onRequestBluetoothPermission = {},
                    onOpenWriteSettings = {},
                    onOpenAccessibilitySettings = {},
                    onPickSafFile = {},
                    onCreateSafZip = {},
                    onRemoveSafFile = {},
                    onRequestScreenShare = {},
                    onStopScreenShare = {},
                )
            }
        }

        composeRule.onNodeWithTag("ai_control_hero_card").assertIsDisplayed()
        composeRule.onNodeWithTag("approve_pending_cmd_lock_9").performScrollTo().performClick()
        assertEquals("cmd_lock_9" to true, resolvedPair)

        composeRule.onNodeWithTag("ai_control_command_input").performScrollTo().performTextInput("Brightness 80% koro.")
        composeRule.onNodeWithTag("ai_control_execute_button").performScrollTo().performClick()
        assertEquals("Brightness 80% koro.", executedText)

        composeRule.onNodeWithText("field_log.txt").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ledger_entry_cmd_vol_1").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `VoiceControlSection renders permission notice, live partial transcript, error fallback, and callbacks`() {
        var micRequested = false
        var selectedLang: com.tarms.app.voice.VoiceLanguageOption? = null
        var retried = false
        var uiState by mutableStateOf(
            CommandIntelligenceUiState(
                voiceState = com.tarms.app.voice.VoiceUiState(
                    sessionState = com.tarms.app.voice.VoiceSessionState.ERROR,
                    recognizerAvailable = true,
                    micPermissionGranted = false,
                    partialTranscript = "Volume 50%",
                    finalTranscript = "Brightness 80% koro",
                    confidence = 0.88f,
                    errorMessage = "Network error during speech recognition.",
                    ttsCapabilities = com.tarms.app.voice.TtsCapabilities(
                        initialized = true,
                        banglaAvailable = false,
                        englishAvailable = true,
                        statusNote = "English TTS available. Bangla voice pack not installed.",
                    ),
                ),
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandIntelligenceContent(
                    state = uiState,
                    onNavigateBack = {},
                    onCommandInputChange = {},
                    onExecuteCommand = {},
                    onResolveApproval = { _, _ -> },
                    onPollTelegramNow = {},
                    onRefreshCapabilities = {},
                    onRequestBluetoothPermission = {},
                    onOpenWriteSettings = {},
                    onOpenAccessibilitySettings = {},
                    onPickSafFile = {},
                    onCreateSafZip = {},
                    onRemoveSafFile = {},
                    onRequestScreenShare = {},
                    onStopScreenShare = {},
                    onRequestMicPermission = { micRequested = true },
                    onRetryVoiceSession = { retried = true },
                    onSelectVoiceLanguage = { selectedLang = it },
                )
            }
        }

        composeRule.onNodeWithTag("ai_voice_control_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_permission_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_grant_mic_button").performScrollTo().performClick()
        assertEquals(true, micRequested)

        composeRule.onNodeWithTag("voice_retry_button").performScrollTo().performClick()
        assertEquals(true, retried)

        composeRule.onNodeWithTag("voice_partial_transcript_box").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_error_banner").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("voice_lang_bangla").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(com.tarms.app.voice.VoiceLanguageOption.BANGLA, selectedLang)
    }

    @Test
    fun `VoiceControlSection handles LISTENING, SPEAKING, UNAVAILABLE states and mode toggles`() {
        var stoppedListening = false
        var cancelled = false
        var stoppedSpeaking = false
        var speakToggle: Boolean? = null
        var continuousToggle: Boolean? = null
        var offlineToggle: Boolean? = null

        var uiState by mutableStateOf(
            CommandIntelligenceUiState(
                voiceState = com.tarms.app.voice.VoiceUiState(
                    sessionState = com.tarms.app.voice.VoiceSessionState.LISTENING,
                    recognizerAvailable = true,
                    micPermissionGranted = true,
                    rmsLevel = 5.5f,
                    partialTranscript = "Brightness 70",
                ),
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandIntelligenceContent(
                    state = uiState,
                    onNavigateBack = {},
                    onCommandInputChange = {},
                    onExecuteCommand = {},
                    onResolveApproval = { _, _ -> },
                    onPollTelegramNow = {},
                    onRefreshCapabilities = {},
                    onRequestBluetoothPermission = {},
                    onOpenWriteSettings = {},
                    onOpenAccessibilitySettings = {},
                    onPickSafFile = {},
                    onCreateSafZip = {},
                    onRemoveSafFile = {},
                    onRequestScreenShare = {},
                    onStopScreenShare = {},
                    onStopVoiceListening = { stoppedListening = true },
                    onCancelVoiceSession = { cancelled = true },
                    onStopVoiceSpeaking = { stoppedSpeaking = true },
                    onVoiceSpeakResponsesChange = { speakToggle = it },
                    onVoiceContinuousModeChange = { continuousToggle = it },
                    onVoicePreferOfflineChange = { offlineToggle = it },
                )
            }
        }

        // LISTENING state CUJ
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_rms_indicator").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("voice_stop_listening_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("voice_cancel_button").performScrollTo().performClick()
        assertEquals(true, stoppedListening)
        assertEquals(true, cancelled)

        // SPEAKING state CUJ
        uiState = uiState.copy(
            voiceState = uiState.voiceState.copy(
                sessionState = com.tarms.app.voice.VoiceSessionState.SPEAKING,
                lastSpokenText = "Media volume set to 50%.",
            ),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_stop_speaking_button").performScrollTo().performClick()
        assertEquals(true, stoppedSpeaking)

        // Switches CUJ
        composeRule.onNodeWithTag("voice_continuous_mode_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("voice_prefer_offline_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("voice_speak_responses_switch").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(true, continuousToggle)
        assertEquals(true, offlineToggle)
        assertEquals(false, speakToggle)

        // UNAVAILABLE state keeps text console visible as fallback
        uiState = uiState.copy(
            voiceState = uiState.voiceState.copy(
                sessionState = com.tarms.app.voice.VoiceSessionState.UNAVAILABLE,
                recognizerAvailable = false,
            ),
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_start_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ai_control_command_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `TemporalControlSection renders notification banner, pending confirmation, timers, reminders, and cancel callbacks`() {
        var notifRequested = false
        var cancelledTimerId = ""
        var cancelledReminderId = ""
        var confirmationPair: Pair<String, Boolean>? = null

        val uiState = CommandIntelligenceUiState(
            temporalState = com.tarms.app.presentation.screens.intelligence.TemporalUiState(
                notificationPermissionGranted = false,
                activeTimers = listOf(
                    com.tarms.app.temporal.TemporalTimerRecord(
                        id = "tmr_1",
                        label = "Tea timer",
                        durationSeconds = 300L,
                        startedAtEpochMs = 1_760_000_000_000L,
                        endsAtEpochMs = 1_760_000_300_000L,
                    ),
                ),
                upcomingReminders = listOf(
                    com.tarms.app.temporal.TemporalReminderRecord(
                        id = "rem_1",
                        label = "Submit report",
                        triggerAtEpochMs = 1_760_086_400_000L,
                        zoneId = "Asia/Dhaka",
                        hour = 9,
                        minute = 0,
                        recurrence = com.tarms.app.temporal.TemporalRecurrence.DAILY,
                        status = com.tarms.app.temporal.ReminderStatus.NEEDS_NOTIFICATION_PERMISSION,
                        createdAtEpochMs = 1_760_000_000_000L,
                        dedupKey = "submit|1|DAILY",
                    ),
                ),
                pendingConfirmation = com.tarms.app.temporal.PendingTemporalConfirmation(
                    commandId = "cmd_alarm_1",
                    actionId = "SET_ALARM",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                    senderChatId = null,
                    summary = "SET_ALARM requires owner confirmation.",
                    createdAtEpochMs = 1_760_000_000_000L,
                ),
            ),
        )

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                CommandIntelligenceContent(
                    state = uiState,
                    onNavigateBack = {},
                    onCommandInputChange = {},
                    onExecuteCommand = {},
                    onResolveApproval = { id, approve -> confirmationPair = id to approve },
                    onPollTelegramNow = {},
                    onRefreshCapabilities = {},
                    onRequestBluetoothPermission = {},
                    onOpenWriteSettings = {},
                    onOpenAccessibilitySettings = {},
                    onPickSafFile = {},
                    onCreateSafZip = {},
                    onRemoveSafFile = {},
                    onRequestScreenShare = {},
                    onStopScreenShare = {},
                    onRequestNotificationPermission = { notifRequested = true },
                    onCancelTimer = { cancelledTimerId = it },
                    onCancelReminder = { cancelledReminderId = it },
                )
            }
        }

        composeRule.onNodeWithTag("ai_temporal_control_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("temporal_workmanager_notice").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("temporal_grant_notifications_button").performScrollTo().performClick()
        assertEquals(true, notifRequested)

        composeRule.onNodeWithTag("temporal_confirm_yes_button").performScrollTo().performClick()
        assertEquals("cmd_alarm_1" to true, confirmationPair)

        composeRule.onNodeWithTag("temporal_cancel_timer_tmr_1").performScrollTo().performClick()
        assertEquals("tmr_1", cancelledTimerId)

        composeRule.onNodeWithTag("temporal_cancel_reminder_rem_1").performScrollTo().performClick()
        assertEquals("rem_1", cancelledReminderId)
    }
}
