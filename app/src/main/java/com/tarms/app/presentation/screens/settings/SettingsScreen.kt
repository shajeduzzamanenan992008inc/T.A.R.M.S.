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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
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
                subtitle = "Customize interface appearance, Telegram bot connection, session auto-expiry limits, and privacy governance.",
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
                TARMSSectionHeader(
                    title = "Appearance Theme",
                    icon = Icons.Outlined.Palette,
                )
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
                TARMSSectionHeader(
                    title = "Support Session Auto-Expiry",
                    icon = Icons.Outlined.Timer,
                )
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Diagnostic Snapshots Opt-In",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Enable optional local health snapshot collection for paired diagnostics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = uiState.consent.allowDiagnosticsSharing,
                        onCheckedChange = onTelemetryOptInChanged,
                        modifier = Modifier.testTag("settings_telemetry_switch"),
                    )
                }
            }

            TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(5)) {
                TARMSSectionHeader(
                    title = "Governance & Identity",
                    icon = Icons.Outlined.Shield,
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
                TARMSSectionHeader(
                    title = "Consent Reset",
                    icon = Icons.Outlined.RestartAlt,
                )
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
