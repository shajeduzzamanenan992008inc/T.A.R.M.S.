package com.tarms.app.presentation.screens.settings

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAnimatedDialog
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSConnectionBadge
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenTelegramSetup: () -> Unit,
    onTelegramDisconnected: () -> Unit,
    onConsentReset: () -> Unit,
    onOpenSecurityCenter: () -> Unit = {},
    onOpenCommandHistory: () -> Unit = {},
    onOpenAlertPreferences: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onThemeSelected = viewModel::setTheme,
        onSessionTimeoutSelected = viewModel::setSessionTimeout,
        onTelemetryOptInChanged = viewModel::setTelemetryOptIn,
        onVerifyTelegram = viewModel::verifyTelegramConnection,
        onOpenTelegramSetup = onOpenTelegramSetup,
        onConfirmDisconnectTelegram = { viewModel.disconnectTelegramBot(onTelegramDisconnected) },
        onOpenPermissions = onOpenPermissions,
        onOpenConnection = onOpenConnection,
        onOpenAbout = onOpenAbout,
        onResetConsent = { viewModel.resetConsentAndOnboarding(onConsentReset) },
        onRequireBiometricChanged = viewModel::setRequireBiometric,
        onAppInventoryConsentChanged = viewModel::setAppInventoryConsent,
        onPeriodicTelemetryChanged = viewModel::setPeriodicTelemetryReportEnabled,
        onLowBatteryThresholdSelected = viewModel::setLowBatteryThreshold,
        onOfflineGraceSelected = viewModel::setOfflineGraceSeconds,
        onSyncAlertThresholds = viewModel::syncAlertPreferencesToBackend,
        onOpenSecurityCenter = onOpenSecurityCenter,
        onOpenCommandHistory = onOpenCommandHistory,
        onOpenAlertPreferences = onOpenAlertPreferences,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    onSessionTimeoutSelected: (Int) -> Unit,
    onTelemetryOptInChanged: (Boolean) -> Unit,
    onVerifyTelegram: () -> Unit,
    onOpenTelegramSetup: () -> Unit,
    onConfirmDisconnectTelegram: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenAbout: () -> Unit,
    onResetConsent: () -> Unit,
    onRequireBiometricChanged: (Boolean) -> Unit = {},
    onAppInventoryConsentChanged: (Boolean) -> Unit = {},
    onPeriodicTelemetryChanged: (Boolean) -> Unit = {},
    onLowBatteryThresholdSelected: (Int) -> Unit = {},
    onOfflineGraceSelected: (Int) -> Unit = {},
    onSyncAlertThresholds: () -> Unit = {},
    onOpenSecurityCenter: () -> Unit = {},
    onOpenCommandHistory: () -> Unit = {},
    onOpenAlertPreferences: () -> Unit = {},
) {
    val settings = uiState.settings
    var showDisconnectDialog by rememberSaveable { mutableStateOf(false) }

    if (showDisconnectDialog) {
        TARMSAnimatedDialog(
            onDismissRequest = { showDisconnectDialog = false },
            title = stringResource(R.string.disconnect_bot_dialog_title),
            icon = Icons.Outlined.LinkOff,
            iconTint = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("disconnect_bot_dialog"),
            body = {
                Text(
                    text = stringResource(R.string.disconnect_bot_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.disconnect_bot_botfather_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TARMSButton(
                    label = "Disconnect",
                    onClick = {
                        showDisconnectDialog = false
                        onConfirmDisconnectTelegram()
                    },
                    style = TarmsButtonStyle.DANGER_FILLED,
                    testTag = "disconnect_bot_confirm_button",
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisconnectDialog = false },
                    modifier = Modifier.testTag("disconnect_bot_cancel_button"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Settings",
                subtitle = "PREFERENCES & POLICY",
                onNavigateBack = onNavigateBack,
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
                title = "T.A.R.M.S. Configuration",
                subtitle = "Customize interface appearance, Telegram bot connection, automation schedules, biometric controls, and privacy governance.",
                badgeLabel = "ENTERPRISE",
                badgeTone = StatusTone.INFO,
                modifier = Modifier.tarmsStaggeredEntrance(0),
            )

            TelegramConnectionSettingsCard(
                status = uiState.telegramStatus,
                isVerifying = uiState.isVerifyingTelegram,
                isDisconnecting = uiState.isDisconnecting,
                onVerify = onVerifyTelegram,
                onConnect = onOpenTelegramSetup,
                onRequestDisconnect = { showDisconnectDialog = true },
                modifier = Modifier.tarmsStaggeredEntrance(1),
            )

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                TARMSSectionHeader(title = "Appearance Theme", icon = Icons.Outlined.Palette)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThemePreference.entries.forEach { option ->
                        FilterChip(
                            selected = settings.themePreference == option,
                            onClick = { onThemeSelected(option) },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("settings_theme_${option.name.lowercase()}"),
                        )
                    }
                }
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(3)) {
                TARMSSectionHeader(title = "Support Session Auto-Expiry", icon = Icons.Outlined.Timer)
                Text(
                    text = "Paired support sessions automatically terminate once this window elapses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(15, 30, 60).forEach { minutes ->
                        FilterChip(
                            selected = settings.sessionTimeoutMinutes == minutes,
                            onClick = { onSessionTimeoutSelected(minutes) },
                            label = { Text("$minutes min") },
                            modifier = Modifier.testTag("settings_timeout_$minutes"),
                        )
                    }
                }
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(4)) {
                SettingsToggleRow(
                    title = "Diagnostic Snapshots Opt-In",
                    subtitle = "Enable optional local health snapshot collection for paired diagnostics.",
                    checked = uiState.consent.allowDiagnosticsSharing,
                    onCheckedChange = onTelemetryOptInChanged,
                    testTag = "settings_telemetry_switch",
                )
                SettingsToggleRow(
                    title = "Require Biometric for Sensitive Actions",
                    subtitle = "Enforce BiometricPrompt before approving queued commands or critical actions.",
                    checked = settings.requireBiometricForSensitiveActions,
                    onCheckedChange = onRequireBiometricChanged,
                    testTag = "settings_biometric_switch",
                )
                SettingsToggleRow(
                    title = "Consented App Inventory",
                    subtitle = "Allow owner-initiated launcher inventory scans (ACTION_MAIN + CATEGORY_LAUNCHER).",
                    checked = settings.appInventoryConsentGranted,
                    onCheckedChange = onAppInventoryConsentChanged,
                    testTag = "settings_app_inventory_switch",
                )
                SettingsToggleRow(
                    title = "WorkManager Telemetry Reports",
                    subtitle = "Non-exact OS-scheduled telemetry uploads every 15 minutes when battery & network permit.",
                    checked = settings.periodicTelemetryReportEnabled,
                    onCheckedChange = onPeriodicTelemetryChanged,
                    testTag = "settings_workmanager_switch",
                )
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(4)) {
                TARMSSectionHeader(
                    title = "Automation Alert Thresholds",
                    icon = Icons.Outlined.NotificationsActive,
                )
                Text(text = "Low Battery Alert (%)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 20, 30).forEach { pct ->
                        FilterChip(
                            selected = settings.lowBatteryThresholdPct == pct,
                            onClick = { onLowBatteryThresholdSelected(pct) },
                            label = { Text("$pct%") },
                            modifier = Modifier.testTag("settings_battery_threshold_$pct"),
                        )
                    }
                }
                Text(text = "Offline Grace Period", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 180, 300).forEach { sec ->
                        FilterChip(
                            selected = settings.offlineGraceSeconds == sec,
                            onClick = { onOfflineGraceSelected(sec) },
                            label = { Text("${sec}s") },
                            modifier = Modifier.testTag("settings_offline_grace_$sec"),
                        )
                    }
                }
                TARMSButton(
                    label = if (uiState.isSyncingAlerts) "Syncing…" else "Sync Alert Preferences",
                    onClick = onSyncAlertThresholds,
                    style = TarmsButtonStyle.SECONDARY,
                    enabled = !uiState.isSyncingAlerts,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_sync_alerts_button",
                )
            }

            uiState.feedbackMessage?.let { msg ->
                EmptyOrErrorStateCard(
                    title = "Configuration Status",
                    description = msg,
                    isError = false,
                )
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(5)) {
                TARMSSectionHeader(title = "Governance & Identity", icon = Icons.Outlined.Shield)
                SettingsNavRow(
                    icon = Icons.Outlined.History,
                    title = "Command History",
                    subtitle = "Server-filtered allowlisted command trail with redacted summaries",
                    testTag = "settings_command_history_row",
                    onClick = onOpenCommandHistory,
                )
                SettingsNavRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Alert Preferences",
                    subtitle = "Enable or disable each backend-implemented Telegram alert type",
                    testTag = "settings_alert_preferences_row",
                    onClick = onOpenAlertPreferences,
                )
                SettingsNavRow(
                    icon = Icons.Outlined.Security,
                    title = "Security & 2FA Center",
                    subtitle = "Owner TOTP 2FA, BiometricPrompt test, time-limited grants, maintenance",
                    testTag = "settings_security_center_row",
                    onClick = onOpenSecurityCenter,
                )
                SettingsNavRow(
                    icon = Icons.Outlined.Lock,
                    title = "Permissions & Privacy",
                    subtitle = "Review consent charter, Android permissions, and excluded features",
                    testTag = "settings_permissions_row",
                    onClick = onOpenPermissions,
                )
                SettingsNavRow(
                    icon = Icons.Outlined.CloudSync,
                    title = "HTTPS Backend & Connection",
                    subtitle = settings.backendEndpointUrl.ifBlank { "No custom proxy configured (Direct HTTPS)" },
                    testTag = "settings_connection_row",
                    onClick = onOpenConnection,
                )
                SettingsNavRow(
                    icon = Icons.Outlined.Info,
                    title = "About T.A.R.M.S.",
                    subtitle = "Product identity, credits, and build specifications",
                    testTag = "settings_about_row",
                    onClick = onOpenAbout,
                )
            }

            TARMSGlassPanel(
                accentColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.tarmsStaggeredEntrance(6),
            ) {
                TARMSSectionHeader(title = "Consent Reset", icon = Icons.Outlined.RestartAlt)
                Text(
                    text = "Revoke all owner consents, terminate any active pairing, and re-run the transparent onboarding flow.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TARMSButton(
                    label = "Reset Consent & Re-run Onboarding",
                    onClick = onResetConsent,
                    style = TarmsButtonStyle.DANGER,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_reset_consent_button",
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelegramConnectionSettingsCard(
    status: TelegramConnectionStatus,
    isVerifying: Boolean,
    isDisconnecting: Boolean,
    onVerify: () -> Unit,
    onConnect: () -> Unit,
    onRequestDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillLabel = when (status) {
        is TelegramConnectionStatus.Connected -> "CONNECTED"
        TelegramConnectionStatus.Connecting -> "VERIFYING"
        is TelegramConnectionStatus.Failed -> "FAILED"
        is TelegramConnectionStatus.Disconnected -> "DISCONNECTED"
    }

    TARMSCard(
        highlighted = status is TelegramConnectionStatus.Connected,
        modifier = modifier,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Telegram Bot Connection",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(end = 8.dp),
            )
            when (status) {
                is TelegramConnectionStatus.Failed ->
                    TARMSStatusIndicator(label = pillLabel, tone = StatusTone.ERROR)
                else ->
                    TARMSConnectionBadge(
                        label = pillLabel,
                        isConnected = status is TelegramConnectionStatus.Connected,
                        isConnecting = status is TelegramConnectionStatus.Connecting,
                    )
            }
        }

        when (status) {
            is TelegramConnectionStatus.Connected -> {
                KeyValueRow(key = "Bot Username", value = "@${status.botUsername}", monospaceValue = true)
                KeyValueRow(key = "Chat Target", value = "${status.chatTitle} (${status.chatIdMasked})")
                KeyValueRow(key = "Mode", value = status.mode.label)
                KeyValueRow(key = "Verified", value = formatTimestamp(status.verifiedAtEpochMs))

                TARMSActionRow(
                    first = { btnModifier ->
                        TARMSButton(
                            label = if (isVerifying) "Verifying…" else "Re-verify",
                            onClick = onVerify,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = !isDisconnecting,
                            isLoading = isVerifying,
                            loadingTestTag = "settings_verifying_indicator",
                            modifier = btnModifier,
                            testTag = "settings_verify_telegram_button",
                        )
                    },
                    second = { btnModifier ->
                        TARMSButton(
                            label = stringResource(R.string.action_disconnect_bot),
                            onClick = onRequestDisconnect,
                            style = TarmsButtonStyle.DANGER,
                            enabled = !isDisconnecting,
                            icon = Icons.Outlined.LinkOff,
                            modifier = btnModifier,
                            testTag = "settings_disconnect_bot_button",
                        )
                    },
                )
            }
            TelegramConnectionStatus.Connecting -> {
                Text(
                    text = "Checking Telegram connection…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is TelegramConnectionStatus.Failed -> {
                Text(
                    text = status.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                TARMSActionRow(
                    first = { btnModifier ->
                        TARMSButton(
                            label = "Reconnect Bot",
                            onClick = onConnect,
                            modifier = btnModifier,
                            testTag = "settings_reconnect_telegram_button",
                        )
                    },
                    second = { btnModifier ->
                        TARMSButton(
                            label = stringResource(R.string.action_disconnect_bot),
                            onClick = onRequestDisconnect,
                            style = TarmsButtonStyle.DANGER,
                            modifier = btnModifier,
                            testTag = "settings_disconnect_bot_button",
                        )
                    },
                )
            }
            is TelegramConnectionStatus.Disconnected -> {
                Text(
                    text = status.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TARMSButton(
                    label = stringResource(R.string.action_connect_bot),
                    onClick = onConnect,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_connect_telegram_button",
                )
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(8.dp).size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
