package com.tarms.app.presentation.screens.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAnimatedDialog
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSInputField
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun SecurityCenterScreen(
    onNavigateBack: () -> Unit,
    viewModel: SecurityCenterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current as? FragmentActivity
    SecurityCenterContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onRefresh = viewModel::refreshAll,
        onSetRequireBiometric = viewModel::setRequireBiometric,
        onTestBiometric = { viewModel.testBiometricPrompt(activity) },
        onEnrollTotp = viewModel::enrollTotp,
        onVerifyTotp = viewModel::verifyTotp,
        onDisableTotp = viewModel::disableTotp,
        onCreateGrant = viewModel::createTimeLimitedGrant,
        onRevokeGrant = viewModel::revokeGrant,
        onAckSecurityEvent = viewModel::acknowledgeSecurityEvent,
        onCreateMaintenanceWindow = viewModel::createMaintenanceWindow,
        onDeactivateMaintenanceWindow = viewModel::deactivateMaintenanceWindow,
    )
}

@Composable
fun SecurityCenterContent(
    state: SecurityCenterUiState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onSetRequireBiometric: (Boolean) -> Unit,
    onTestBiometric: () -> Unit,
    onEnrollTotp: () -> Unit,
    onVerifyTotp: (String) -> Unit,
    onDisableTotp: (String) -> Unit,
    onCreateGrant: (String, String, Int, String) -> Unit,
    onRevokeGrant: (String) -> Unit,
    onAckSecurityEvent: (String) -> Unit,
    onCreateMaintenanceWindow: (String, Int, Boolean, Boolean) -> Unit,
    onDeactivateMaintenanceWindow: (String) -> Unit,
) {
    var totpInput by rememberSaveable { mutableStateOf("") }
    var showGrantDialog by rememberSaveable { mutableStateOf(false) }
    var showMaintenanceDialog by rememberSaveable { mutableStateOf(false) }

    if (showGrantDialog) {
        var grantee by rememberSaveable { mutableStateOf("") }
        var reason by rememberSaveable { mutableStateOf("Owner-approved time-limited support window") }
        TARMSAnimatedDialog(
            onDismissRequest = { showGrantDialog = false },
            title = "Create Time-Limited Grant",
            icon = Icons.Outlined.Schedule,
            body = {
                TARMSInputField(value = grantee, onValueChange = { grantee = it }, label = "Operator / Grantee Label", placeholder = "Enan Support")
                TARMSInputField(value = reason, onValueChange = { reason = it }, label = "Audit Reason", placeholder = "Short troubleshooting grant")
            },
            confirmButton = {
                TARMSButton(
                    label = "Issue 30m Grant",
                    onClick = {
                        showGrantDialog = false
                        onCreateGrant(grantee, "DIAGNOSTICS_READ_ONLY", 30, reason)
                    },
                    enabled = grantee.isNotBlank(),
                    testTag = "security_confirm_grant_button",
                )
            },
            dismissButton = { TextButton(onClick = { showGrantDialog = false }) { Text("Cancel") } },
        )
    }

    if (showMaintenanceDialog) {
        var winName by rememberSaveable { mutableStateOf("Scheduled Maintenance") }
        var suppressOffline by rememberSaveable { mutableStateOf(true) }
        var suppressBatt by rememberSaveable { mutableStateOf(true) }
        TARMSAnimatedDialog(
            onDismissRequest = { showMaintenanceDialog = false },
            title = "Schedule Maintenance Window",
            body = {
                TARMSInputField(value = winName, onValueChange = { winName = it }, label = "Window Name", placeholder = "OS Update Window")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = suppressOffline, onCheckedChange = { suppressOffline = it })
                    Text("Suppress offline alerts (60m)", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = suppressBatt, onCheckedChange = { suppressBatt = it })
                    Text("Suppress low battery alerts (60m)", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = "Security rule alerts are NEVER suppressed during maintenance windows.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            },
            confirmButton = {
                TARMSButton(
                    label = "Schedule",
                    onClick = {
                        showMaintenanceDialog = false
                        onCreateMaintenanceWindow(winName, 60, suppressOffline, suppressBatt)
                    },
                    enabled = winName.isNotBlank(),
                    testTag = "security_confirm_maintenance_button",
                )
            },
            dismissButton = { TextButton(onClick = { showMaintenanceDialog = false }) { Text("Cancel") } },
        )
    }

    val sec = state.securityStatus

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Security & 2FA Center",
                subtitle = "TOTP · BIOMETRICS · GRANTS · RULES",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefresh,
                        modifier = Modifier.testTag("security_refresh_button"),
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
                title = "Defense-in-Depth Security",
                subtitle = "Manage RFC 6238 Owner 2FA (TOTP), Android BiometricPrompt hardware gates, expiring support grants, and anomaly rule detection.",
                badgeLabel = if (sec?.totpEnabled == true) "2FA ACTIVE" else "2FA READY",
                badgeTone = if (sec?.totpEnabled == true) StatusTone.SUCCESS else StatusTone.INFO,
                modifier = Modifier.testTag("security_hero_card"),
            )

            TARMSCard(modifier = Modifier.testTag("security_biometric_card")) {
                TARMSSectionHeader(
                    title = "Android Biometric Gate",
                    subtitle = state.biometricAvailabilityLabel,
                    icon = Icons.Outlined.Fingerprint,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Require Biometric for Sensitive Approvals",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = state.requireBiometricSetting,
                        onCheckedChange = onSetRequireBiometric,
                        modifier = Modifier.testTag("security_biometric_switch"),
                    )
                }
                TARMSButton(
                    label = "Test BiometricPrompt",
                    onClick = onTestBiometric,
                    style = TarmsButtonStyle.SECONDARY,
                    enabled = state.biometricAvailable,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "security_test_biometric_button",
                )
            }

            TARMSGlassPanel(modifier = Modifier.testTag("security_totp_card")) {
                TARMSSectionHeader(
                    title = "Owner 2FA (TOTP RFC 6238)",
                    icon = Icons.Outlined.Key,
                )
                KeyValueRow(
                    key = "2FA Status",
                    value = when {
                        sec?.totpEnabled == true -> "Enabled (${sec.remainingBackupCodes} backup codes)"
                        sec?.totpEnrolled == true -> "Enrolled · Verification Pending"
                        else -> "Not Enrolled"
                    },
                )
                state.enrollment?.let { enr ->
                    KeyValueRow(key = "Base32 Secret", value = enr.secretBase32, monospaceValue = true)
                    KeyValueRow(key = "Backup Codes", value = enr.backupCodes.joinToString(" · "), monospaceValue = true)
                }
                TARMSInputField(
                    value = totpInput,
                    onValueChange = { totpInput = it },
                    label = "6-Digit TOTP or Backup Code",
                    placeholder = "123456",
                    modifier = Modifier.testTag("security_totp_input"),
                )
                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = "Enroll 2FA",
                            onClick = onEnrollTotp,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = !state.isBusy,
                            modifier = mod,
                            testTag = "security_enroll_totp_button",
                        )
                    },
                    second = { mod ->
                        TARMSButton(
                            label = "Verify Code",
                            onClick = {
                                val c = totpInput
                                totpInput = ""
                                onVerifyTotp(c)
                            },
                            enabled = !state.isBusy && totpInput.isNotBlank(),
                            modifier = mod,
                            testTag = "security_verify_totp_button",
                        )
                    },
                )
                if (sec?.totpEnabled == true) {
                    TARMSButton(
                        label = "Disable 2FA With Code",
                        onClick = {
                            val c = totpInput
                            totpInput = ""
                            onDisableTotp(c)
                        },
                        style = TarmsButtonStyle.DANGER,
                        enabled = !state.isBusy && totpInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "security_disable_totp_button",
                    )
                }
            }

            TARMSCard(modifier = Modifier.testTag("security_grants_card")) {
                TARMSSectionHeader(
                    title = "Time-Limited Grants",
                    icon = Icons.Outlined.Schedule,
                    trailing = {
                        TARMSButton(
                            label = "New Grant",
                            onClick = { showGrantDialog = true },
                            style = TarmsButtonStyle.SUBTLE,
                            icon = Icons.Outlined.Add,
                            testTag = "security_new_grant_button",
                        )
                    },
                )
                val grants = sec?.activeGrants.orEmpty()
                if (grants.isEmpty()) {
                    Text(
                        text = "No time-limited operator grants active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    grants.forEach { g ->
                        KeyValueRow(
                            key = "${g.granteeLabel} (${g.scope})",
                            value = if (g.revoked) "REVOKED" else "Exp ${formatTimestamp(g.expiresAtEpochMs)}",
                        )
                        if (!g.revoked) {
                            TARMSButton(
                                label = "Revoke Grant",
                                onClick = { onRevokeGrant(g.grantId) },
                                style = TarmsButtonStyle.DANGER,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            TARMSCard(modifier = Modifier.testTag("security_events_card")) {
                TARMSSectionHeader(
                    title = "Suspicious Activity Rules",
                    icon = Icons.Outlined.WarningAmber,
                )
                val events = sec?.securityEvents.orEmpty()
                if (events.isEmpty()) {
                    Text(
                        text = "No anomalous signature, brute-force, or approval-abuse rule events detected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    events.forEach { ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = ev.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            TARMSStatusIndicator(
                                label = if (ev.acknowledged) "ACKED" else ev.severity,
                                tone = if (ev.acknowledged) StatusTone.NEUTRAL else StatusTone.ERROR,
                            )
                        }
                        Text(text = ev.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!ev.acknowledged) {
                            TARMSButton(
                                label = "Acknowledge Event",
                                onClick = { onAckSecurityEvent(ev.eventId) },
                                style = TarmsButtonStyle.SECONDARY,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            TARMSCard(modifier = Modifier.testTag("security_maintenance_card")) {
                TARMSSectionHeader(
                    title = "Maintenance Windows",
                    subtitle = "Security alerts are NEVER suppressed",
                    icon = Icons.Outlined.Security,
                    trailing = {
                        TARMSButton(
                            label = "Schedule",
                            onClick = { showMaintenanceDialog = true },
                            style = TarmsButtonStyle.SUBTLE,
                            testTag = "security_new_maintenance_button",
                        )
                    },
                )
                if (state.maintenanceWindows.isEmpty()) {
                    Text(
                        text = "No maintenance windows scheduled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.maintenanceWindows.forEach { w ->
                        KeyValueRow(
                            key = w.name,
                            value = if (w.active) "Active until ${formatTimestamp(w.endEpochMs)}" else "Inactive",
                        )
                        if (w.active) {
                            TARMSButton(
                                label = "Deactivate Window",
                                onClick = { onDeactivateMaintenanceWindow(w.windowId) },
                                style = TarmsButtonStyle.SECONDARY,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            state.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = if (state.isErrorFeedback) "Security Notice" else "Security Updated",
                    description = msg,
                    isError = state.isErrorFeedback,
                    modifier = Modifier.testTag("security_feedback_card"),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
