package com.tarms.app.presentation.screens.commands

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
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.RemoteCommandItem
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAnimatedDialog
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

private val ALLOWLISTED_COMMANDS = listOf(
    "REFRESH_TELEMETRY",
    "RUN_NETWORK_DIAGNOSTICS",
    "SYNC_APP_INVENTORY",
    "GENERATE_SIGNED_REPORT",
)

@Composable
fun CommandCenterScreen(
    onNavigateBack: () -> Unit,
    onOpenCommandIntelligence: () -> Unit = {},
    viewModel: CommandCenterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? FragmentActivity
    CommandCenterContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onRefresh = viewModel::refreshAll,
        onEnqueueCommand = viewModel::enqueueAllowlistedCommand,
        onAuthorizeCommand = { cmd, approve, totp ->
            viewModel.authorizeCommandWithOptionalBiometric(cmd, approve, totp, activity)
        },
        onAckCommand = { cmdId -> viewModel.markCommandExecuted(cmdId) },
        onAckAlert = viewModel::acknowledgeAlert,
        onOpenCommandIntelligence = onOpenCommandIntelligence,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandCenterContent(
    state: CommandCenterUiState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onEnqueueCommand: (String) -> Unit,
    onAuthorizeCommand: (RemoteCommandItem, Boolean, String) -> Unit,
    onAckCommand: (String) -> Unit,
    onAckAlert: (String) -> Unit,
    onOpenCommandIntelligence: () -> Unit = {},
) {
    var pendingTotpCommand by rememberSaveable { mutableStateOf<String?>(null) }
    var totpCodeInput by rememberSaveable { mutableStateOf("") }

    pendingTotpCommand?.let { cmdId ->
        val cmdObj = state.commands.firstOrNull { it.commandId == cmdId }
        if (cmdObj != null) {
            TARMSAnimatedDialog(
                onDismissRequest = { pendingTotpCommand = null },
                title = "2FA Verification Required",
                body = {
                    Text(
                        text = "Enter your 6-digit TOTP authenticator code (or backup code) to approve ${cmdObj.commandType}.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TARMSInputField(
                        value = totpCodeInput,
                        onValueChange = { totpCodeInput = it },
                        label = "TOTP / Backup Code",
                        placeholder = "123456",
                        modifier = Modifier.testTag("commands_totp_input"),
                    )
                },
                confirmButton = {
                    TARMSButton(
                        label = "Approve",
                        onClick = {
                            val code = totpCodeInput
                            pendingTotpCommand = null
                            totpCodeInput = ""
                            onAuthorizeCommand(cmdObj, true, code)
                        },
                        enabled = totpCodeInput.isNotBlank(),
                        testTag = "commands_totp_confirm_button",
                    )
                },
                dismissButton = {
                    TextButton(onClick = { pendingTotpCommand = null }) { Text("Cancel") }
                },
            )
        }
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Command & Alert Center",
                subtitle = "ALLOWLIST · APPROVAL QUEUE · ALERTS",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefresh,
                        modifier = Modifier.testTag("commands_refresh_button"),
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
            val pendingCount = state.commands.count { it.status == "PENDING_APPROVAL" }
            val openAlerts = state.alerts.count { it.state == "OPEN" }

            HeroBannerCard(
                title = "Allowlisted Command Queue",
                subtitle = "$pendingCount awaiting approval · $openAlerts open alerts. Every sensitive command requires explicit owner authorization.",
                badgeLabel = if (pendingCount > 0) "$pendingCount PENDING" else "GUARD ACTIVE",
                badgeTone = if (pendingCount > 0) StatusTone.WARNING else StatusTone.SUCCESS,
                modifier = Modifier.testTag("commands_hero_card"),
            ) {
                TARMSButton(
                    label = "Open AI Command Control",
                    onClick = onOpenCommandIntelligence,
                    style = TarmsButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "commands_open_ai_control_button",
                )
            }

            TARMSCard {
                TARMSSectionHeader(
                    title = "Enqueue Allowlisted Command",
                    icon = Icons.Outlined.Terminal,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ALLOWLISTED_COMMANDS.forEach { cmdType ->
                        FilterChip(
                            selected = false,
                            onClick = { onEnqueueCommand(cmdType) },
                            label = { Text(cmdType) },
                            enabled = !state.isBusy,
                            modifier = Modifier.testTag("commands_enqueue_${cmdType.lowercase()}"),
                        )
                    }
                }
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = if (state.isErrorFeedback) "Command Guard Notice" else "Queue Updated",
                    description = msg,
                    isError = state.isErrorFeedback,
                    modifier = Modifier.testTag("commands_feedback_card"),
                )
            }

            TARMSSectionHeader(
                title = "Command History & Approvals",
                subtitle = "${state.commands.size} COMMANDS",
                icon = Icons.Outlined.Terminal,
            )

            if (state.commands.isEmpty()) {
                TARMSEmptyState(
                    icon = Icons.Outlined.Terminal,
                    title = "No Commands Queued",
                    description = "Allowlisted commands issued from Android or Telegram (/menu) appear here with state tracking.",
                )
            } else {
                state.commands.forEach { cmd ->
                    val tone = when (cmd.status) {
                        "COMPLETED" -> StatusTone.SUCCESS
                        "PENDING_APPROVAL" -> StatusTone.WARNING
                        "REJECTED", "EXPIRED", "FAILED" -> StatusTone.ERROR
                        else -> StatusTone.INFO
                    }
                    TARMSCard(
                        highlighted = cmd.status == "PENDING_APPROVAL",
                        modifier = Modifier.testTag("command_card_${cmd.commandId}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = cmd.commandType, style = MaterialTheme.typography.titleSmall)
                            TARMSStatusIndicator(label = cmd.status, tone = tone)
                        }
                        KeyValueRow(key = "Source", value = cmd.source)
                        KeyValueRow(key = "Expires", value = formatTimestamp(cmd.expiresAtEpochMs))
                        if (cmd.resultSummary.isNotBlank()) {
                            KeyValueRow(key = "Summary", value = cmd.resultSummary)
                        }
                        if (cmd.status == "PENDING_APPROVAL") {
                            TARMSActionRow(
                                first = { mod ->
                                    TARMSButton(
                                        label = if (cmd.requiresTotp) "2FA Approve" else "Approve",
                                        onClick = {
                                            if (cmd.requiresTotp) {
                                                pendingTotpCommand = cmd.commandId
                                            } else {
                                                onAuthorizeCommand(cmd, true, "")
                                            }
                                        },
                                        enabled = !state.isBusy,
                                        modifier = mod,
                                        testTag = "command_approve_${cmd.commandId}",
                                    )
                                },
                                second = { mod ->
                                    TARMSButton(
                                        label = "Reject",
                                        onClick = { onAuthorizeCommand(cmd, false, "") },
                                        style = TarmsButtonStyle.DANGER,
                                        enabled = !state.isBusy,
                                        modifier = mod,
                                        testTag = "command_reject_${cmd.commandId}",
                                    )
                                },
                            )
                        } else if (cmd.status == "QUEUED" || cmd.status == "DELIVERED") {
                            TARMSButton(
                                label = "Mark Completed",
                                onClick = { onAckCommand(cmd.commandId) },
                                style = TarmsButtonStyle.SECONDARY,
                                enabled = !state.isBusy,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            TARMSSectionHeader(
                title = "Alert & Notification Feed",
                subtitle = "${state.alerts.size} EVENTS",
                icon = Icons.Outlined.NotificationsActive,
            )

            if (state.alerts.isEmpty()) {
                TARMSEmptyState(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "No Active Alerts",
                    description = "Battery hysteresis, offline grace, and rule alerts appear here when triggered.",
                )
            } else {
                state.alerts.forEach { alert ->
                    TARMSCard(
                        highlighted = alert.state == "OPEN",
                        modifier = Modifier.testTag("alert_card_${alert.alertId}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = alert.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TARMSStatusIndicator(
                                label = alert.state,
                                tone = if (alert.state == "OPEN") StatusTone.ERROR else StatusTone.NEUTRAL,
                            )
                        }
                        Text(
                            text = alert.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        KeyValueRow(key = "Created", value = formatTimestamp(alert.createdAtEpochMs))
                        if (alert.state == "OPEN") {
                            TARMSButton(
                                label = "Acknowledge Alert",
                                onClick = { onAckAlert(alert.alertId) },
                                style = TarmsButtonStyle.SECONDARY,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "alert_ack_${alert.alertId}",
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
