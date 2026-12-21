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
}
