package com.tarms.app.presentation.screens.dashboard

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.ConnectionState
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.TarmsRadarSweep
import com.tarms.app.presentation.animation.tarmsPressableScale
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSConnectionBadge
import com.tarms.app.presentation.components.TARMSDeviceCard
import com.tarms.app.presentation.components.TARMSEmptyState
import com.tarms.app.presentation.components.TARMSGlassPanel
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.TelemetryMeter
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.LocalTarmsColors
import com.tarms.app.presentation.theme.TarmsSpacing
import java.util.Locale

@Composable
fun DashboardScreen(
    onOpenPairing: () -> Unit,
    onOpenSession: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenAuditLogs: () -> Unit,
    onOpenTelegramSetup: () -> Unit,
    onOpenFleetDashboard: () -> Unit = {},
    onOpenCommandCenter: () -> Unit = {},
    onOpenSecurityCenter: () -> Unit = {},
    onOpenNetworkDiagnostics: () -> Unit = {},
    onOpenAppInventory: () -> Unit = {},
    onRequestShutdown: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardContent(
        state = state,
        onRefreshDiagnostics = viewModel::refreshDiagnostics,
        onEmergencyRevoke = viewModel::emergencyRevoke,
        onOpenPairing = onOpenPairing,
        onOpenSession = onOpenSession,
        onOpenDeviceInfo = onOpenDeviceInfo,
        onOpenPermissions = onOpenPermissions,
        onOpenConnection = onOpenConnection,
        onOpenAuditLogs = onOpenAuditLogs,
        onOpenTelegramSetup = onOpenTelegramSetup,
        onOpenFleetDashboard = onOpenFleetDashboard,
        onOpenCommandCenter = onOpenCommandCenter,
        onOpenSecurityCenter = onOpenSecurityCenter,
        onOpenNetworkDiagnostics = onOpenNetworkDiagnostics,
        onOpenAppInventory = onOpenAppInventory,
        onRequestShutdown = onRequestShutdown,
    )
}

@Composable
fun DashboardContent(
    state: DashboardUiState,
    onRefreshDiagnostics: () -> Unit,
    onEmergencyRevoke: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenSession: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenAuditLogs: () -> Unit,
    onOpenTelegramSetup: () -> Unit,
    onOpenFleetDashboard: () -> Unit = {},
    onOpenCommandCenter: () -> Unit = {},
    onOpenSecurityCenter: () -> Unit = {},
    onOpenNetworkDiagnostics: () -> Unit = {},
    onOpenAppInventory: () -> Unit = {},
    onRequestShutdown: () -> Unit = {},
) {
    val (heroBadge, heroTone) = when {
        state.sessionState.isActive -> "SESSION LIVE" to StatusTone.SUCCESS
        state.pairingState is PairingState.Paired -> "PAIRED" to StatusTone.INFO
        !state.consent.isAccepted -> "CONSENT NEEDED" to StatusTone.WARNING
        else -> "STANDBY" to StatusTone.NEUTRAL
    }

    val extended = LocalTarmsColors.current
    val radarColor = when (heroTone) {
        StatusTone.SUCCESS -> extended.success
        StatusTone.WARNING -> extended.warning
        StatusTone.ERROR -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = stringResource(R.string.app_name),
                subtitle = "REMOTE MANAGEMENT CONSOLE",
                leadingContent = {
                    Image(
                        painter = painterResource(id = R.drawable.ic_tarms_emblem),
                        contentDescription = stringResource(R.string.cd_brand_shield),
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .size(28.dp),
                    )
                },
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefreshDiagnostics,
                        modifier = Modifier.testTag("dashboard_refresh_button"),
                    )
                    TARMSIconButton(
                        icon = Icons.Outlined.PowerSettingsNew,
                        contentDescription = stringResource(R.string.cd_shutdown),
                        onClick = onRequestShutdown,
                        modifier = Modifier.testTag("dashboard_shutdown_button"),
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
                title = if (state.sessionState.isActive) "Support Session Active" else "Zero-Trust Ready",
                subtitle = if (state.sessionState.isActive) {
                    state.sessionState.statusMessage
                } else {
                    "Device owner controls are active. Pair with an authenticated HTTPS backend to authorize remote support."
                },
                badgeLabel = heroBadge,
                badgeTone = heroTone,
                modifier = Modifier.tarmsStaggeredEntrance(0),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TarmsRadarSweep(
                        modifier = Modifier.size(56.dp),
                        active = state.sessionState.isActive || state.pairingState is PairingState.Paired || state.telegramStatus is TelegramConnectionStatus.Connected,
                        accentColor = radarColor,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (state.consent.isAccepted) "Owner Consent Enforced" else "Consent Required Before Pairing",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (state.pairingState) {
                                is PairingState.Paired -> "Trusted session channel synchronized"
                                is PairingState.CodeGenerated -> "Single-use pairing code active"
                                else -> "Fail-closed guard awaiting authorization"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                TARMSActionRow(
                    first = { mod ->
                        TARMSButton(
                            label = "Device Pairing",
                            onClick = onOpenPairing,
                            style = TarmsButtonStyle.PRIMARY,
                            modifier = mod,
                            testTag = "dashboard_pair_button",
                        )
                    },
                    second = { mod ->
                        if (state.sessionState.isActive || state.pairingState is PairingState.Paired) {
                            TARMSButton(
                                label = if (state.isRevoking) "Revoking…" else "Revoke Now",
                                onClick = onEmergencyRevoke,
                                style = TarmsButtonStyle.DANGER,
                                enabled = !state.isRevoking,
                                isLoading = state.isRevoking,
                                modifier = mod,
                                testTag = "dashboard_revoke_button",
                            )
                        } else {
                            TARMSButton(
                                label = "Session Gate",
                                onClick = onOpenSession,
                                style = TarmsButtonStyle.SECONDARY,
                                modifier = mod,
                                testTag = "dashboard_session_button",
                            )
                        }
                    },
                )
            }

            state.pendingUninstallRequest?.let { pending ->
                TARMSGlassPanel(
                    accentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("dashboard_pending_uninstall_card"),
                ) {
                    TARMSSectionHeader(
                        title = "Pending Uninstall Request",
                        subtitle = "SYSTEM CONFIRMATION REQUIRED",
                        icon = Icons.Outlined.DeleteForever,
                        iconTint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = "Authorized operator (${pending.requestedByOperator}) requested uninstalling ${pending.targetPackageName}. Review in Remote Support Session and confirm in Android's system dialog if approved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TARMSButton(
                        label = "Review Uninstall Request",
                        onClick = onOpenSession,
                        style = TarmsButtonStyle.DANGER_FILLED,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "dashboard_review_uninstall_button",
                    )
                }
            }

            TelegramConnectionDashboardCard(
                status = state.telegramStatus,
                onOpenTelegramSetup = onOpenTelegramSetup,
                modifier = Modifier.tarmsStaggeredEntrance(1),
            )

            BackendPairingDashboardCard(
                state = state,
                onOpenConnection = onOpenConnection,
                onOpenPairing = onOpenPairing,
                modifier = Modifier.tarmsStaggeredEntrance(2),
            )

            when {
                state.isLoadingDiagnostics -> {
                    TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                        TARMSSectionHeader(
                            title = "Genuine Device Health",
                            icon = Icons.Outlined.MonitorHeart,
                        )
                        Text(
                            text = "Reading system telemetry…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                state.diagnosticsError != null -> {
                    TARMSCard(
                        accentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.tarmsStaggeredEntrance(2),
                    ) {
                        TARMSSectionHeader(
                            title = "Genuine Device Health",
                            icon = Icons.Outlined.MonitorHeart,
                            iconTint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = state.diagnosticsError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                state.deviceSnapshot != null -> {
                    val snap = state.deviceSnapshot!!
                    val netLabel = state.connection.networkTransport.label.uppercase(Locale.US)
                    val netTone = if (state.connection.networkTransport.name == "NONE") {
                        StatusTone.WARNING
                    } else {
                        StatusTone.INFO
                    }
                    TARMSDeviceCard(
                        deviceName = "${snap.manufacturer} ${snap.model}",
                        androidSummary = "Android ${snap.androidRelease} (API ${snap.sdkInt})",
                        statusLabel = netLabel,
                        statusTone = netTone,
                        modifier = Modifier.tarmsStaggeredEntrance(3),
                    ) {
                        KeyValueRow(
                            key = "Battery",
                            value = if (snap.batteryPercent >= 0) {
                                "${snap.batteryPercent}%${if (snap.isCharging) " · Charging" else ""}"
                            } else {
                                "Unavailable"
                            },
                            monospaceValue = true,
                        )
                        TelemetryMeter(
                            label = "RAM Usage",
                            valueText = "${snap.usedRamMb} / ${snap.totalRamMb} MB",
                            progress = snap.ramUsageFraction,
                        )
                        TelemetryMeter(
                            label = "Internal Storage",
                            valueText = String.format(
                                Locale.US,
                                "%.1f / %.1f GB",
                                snap.usedStorageGb,
                                snap.totalStorageGb,
                            ),
                            progress = snap.storageUsageFraction,
                        )
                    }
                }
            }

            TarmsPulseDivider()

            TARMSSectionHeader(
                title = "Control Matrix",
                subtitle = "DIRECT NAVIGATION MODULES",
                icon = Icons.Outlined.Shield,
                modifier = Modifier.tarmsStaggeredEntrance(3),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tarmsStaggeredEntrance(4),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DashboardTile(
                    icon = Icons.Outlined.QrCode2,
                    title = "Pairing",
                    subtitle = when (state.pairingState) {
                        is PairingState.Paired -> "Paired"
                        is PairingState.CodeGenerated -> "Code active"
                        else -> "Unpaired"
                    },
                    highlighted = state.pairingState is PairingState.Paired,
                    testTag = "tile_pairing",
                    onClick = onOpenPairing,
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    icon = Icons.Outlined.SupportAgent,
                    title = "Support",
                    subtitle = if (state.sessionState.isActive) "Active" else "Standby",
                    highlighted = state.sessionState.isActive,
                    testTag = "tile_session",
                    onClick = onOpenSession,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tarmsStaggeredEntrance(5),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DashboardTile(
                    icon = Icons.Outlined.Lock,
                    title = "Permissions",
                    subtitle = if (state.consent.isAccepted) "Consent active" else "Review required",
                    highlighted = false,
                    testTag = "tile_permissions",
                    onClick = onOpenPermissions,
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    icon = Icons.Outlined.CloudSync,
                    title = "Connection",
                    subtitle = when (state.connection.connectionState) {
                        is ConnectionState.Connected -> "Connected"
                        ConnectionState.NotConfigured -> "Not configured"
                        ConnectionState.NetworkUnavailable -> "Offline"
                        else -> "Disconnected"
                    },
                    highlighted = state.connection.connectionState is ConnectionState.Connected,
                    testTag = "tile_connection",
                    onClick = onOpenConnection,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tarmsStaggeredEntrance(6),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DashboardTile(
                    icon = Icons.Outlined.Devices,
                    title = "Device Specs",
                    subtitle = "Hardware & Trends",
                    highlighted = false,
                    testTag = "tile_device_info",
                    onClick = onOpenDeviceInfo,
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    icon = Icons.Outlined.History,
                    title = "Audit Trail",
                    subtitle = "${state.recentLogs.size} recent",
                    highlighted = false,
                    testTag = "tile_audit_logs",
                    onClick = onOpenAuditLogs,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tarmsStaggeredEntrance(6),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DashboardTile(
                    icon = Icons.Outlined.DevicesOther,
                    title = "Fleet & Policy",
                    subtitle = "Groups & Tags",
                    highlighted = false,
                    testTag = "tile_fleet_dashboard",
                    onClick = onOpenFleetDashboard,
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    icon = Icons.Outlined.Terminal,
                    title = "Command Queue",
                    subtitle = "Allowlist & Alerts",
                    highlighted = false,
                    testTag = "tile_command_center",
                    onClick = onOpenCommandCenter,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tarmsStaggeredEntrance(7),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DashboardTile(
                    icon = Icons.Outlined.Security,
                    title = "Security & 2FA",
                    subtitle = "TOTP · Biometric · Grants",
                    highlighted = false,
                    testTag = "tile_security_center",
                    onClick = onOpenSecurityCenter,
                    modifier = Modifier.weight(1f),
                )
                DashboardTile(
                    icon = Icons.Outlined.NetworkCheck,
                    title = "Net & Apps",
                    subtitle = "DNS/HTTP Probe",
                    highlighted = false,
                    testTag = "tile_network_diagnostics",
                    onClick = onOpenNetworkDiagnostics,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .tarmsStaggeredEntrance(7),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DashboardTile(
                    icon = Icons.Outlined.Apps,
                    title = "App Inventory",
                    subtitle = "Consented Launcher Scan",
                    highlighted = false,
                    testTag = "tile_app_inventory",
                    onClick = onOpenAppInventory,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.weight(1f))
            }

            if (state.recentLogs.isEmpty()) {
                TARMSEmptyState(
                    icon = Icons.Outlined.History,
                    title = "No Recent Security Events",
                    description = "Pairing, consent, and connection health events will appear here automatically.",
                    actionLabel = "View Audit Logs",
                    actionTestTag = "dashboard_open_logs_button",
                    onAction = onOpenAuditLogs,
                    modifier = Modifier.tarmsStaggeredEntrance(7),
                )
            } else {
                TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(7)) {
                    TARMSSectionHeader(
                        title = "Recent Security & Activity",
                        icon = Icons.Outlined.History,
                    )
                    state.recentLogs.forEach { log ->
                        KeyValueRow(
                            key = log.title,
                            value = formatTimestamp(log.timestampEpochMs),
                            monospaceValue = true,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DashboardTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TARMSCard(
        highlighted = highlighted,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .tarmsPressableScale()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(8.dp).size(20.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TelegramConnectionDashboardCard(
    status: TelegramConnectionStatus,
    onOpenTelegramSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = when (status) {
        is TelegramConnectionStatus.Connected -> "BOT CONNECTED"
        TelegramConnectionStatus.Connecting -> "VERIFYING"
        is TelegramConnectionStatus.Failed -> "BOT FAILED"
        is TelegramConnectionStatus.Disconnected -> "BOT DISCONNECTED"
    }

    TARMSCard(
        highlighted = status is TelegramConnectionStatus.Connected,
        modifier = modifier.testTag("dashboard_telegram_status_card"),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_tarms_terminal),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Telegram Bot Connection",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            when (status) {
                is TelegramConnectionStatus.Failed ->
                    TARMSStatusIndicator(label = label, tone = StatusTone.ERROR)
                else ->
                    TARMSConnectionBadge(
                        label = label,
                        isConnected = status is TelegramConnectionStatus.Connected,
                        isConnecting = status is TelegramConnectionStatus.Connecting,
                    )
            }
        }
        when (status) {
            is TelegramConnectionStatus.Connected -> {
                KeyValueRow(key = "Bot Handle", value = "@${status.botUsername}", monospaceValue = true)
                KeyValueRow(key = "Verified Chat", value = "${status.chatTitle} (${status.chatIdMasked})")
                KeyValueRow(key = "Transport", value = status.mode.label)
            }
            TelegramConnectionStatus.Connecting -> {
                Text(
                    text = "Verifying Telegram bot credentials…",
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
                TARMSButton(
                    label = "Reconnect Telegram Bot",
                    onClick = onOpenTelegramSetup,
                    style = TarmsButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "dashboard_reconnect_telegram_button",
                )
            }
            is TelegramConnectionStatus.Disconnected -> {
                Text(
                    text = status.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TARMSButton(
                    label = "Connect Telegram Bot",
                    onClick = onOpenTelegramSetup,
                    style = TarmsButtonStyle.PRIMARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "dashboard_connect_telegram_button",
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackendPairingDashboardCard(
    state: DashboardUiState,
    onOpenConnection: () -> Unit,
    onOpenPairing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (backendLabel, backendTone) = when (val conn = state.connection.connectionState) {
        is ConnectionState.Connected -> "TLS ONLINE" to StatusTone.SUCCESS
        ConnectionState.Connecting -> "PROBING" to StatusTone.INFO
        is ConnectionState.AuthError -> "AUTH ERROR" to StatusTone.ERROR
        ConnectionState.NetworkUnavailable -> "OFFLINE" to StatusTone.WARNING
        ConnectionState.Disconnected -> "UNREACHABLE" to StatusTone.WARNING
        ConnectionState.NotConfigured -> "PROXY UNSET" to StatusTone.NEUTRAL
    }

    val pairingSummary = when (val pairing = state.pairingState) {
        is PairingState.Paired -> "Paired (${pairing.operatorLabel})"
        is PairingState.CodeGenerated -> "Code active (${pairing.attemptsUsed}/${pairing.maxAttempts} attempts)"
        is PairingState.PendingVerification -> "Awaiting server approval"
        is PairingState.Expired -> "Code expired"
        is PairingState.Revoked -> "Revoked"
        is PairingState.AuthFailed -> "Auth failed (${pairing.code})"
        PairingState.Unpaired -> "Not paired"
    }

    val sessionSummary = when {
        state.sessionState.isActive && state.sessionState.isAuthorizedByServer -> "Live · Server Verified"
        state.sessionState.isActive -> "Active · Heartbeat Pending"
        else -> "Standby (Fail-Closed)"
    }

    TARMSCard(
        highlighted = state.connection.connectionState is ConnectionState.Connected || state.sessionState.isActive,
        modifier = modifier.testTag("dashboard_backend_status_card"),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(end = 8.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_tarms_radar_node),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Backend & Trust Telemetry",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            TARMSStatusIndicator(
                label = backendLabel,
                tone = backendTone,
                pulse = state.connection.connectionState is ConnectionState.Connected,
            )
        }
        KeyValueRow(
            key = "HTTPS Proxy",
            value = state.connection.backendBaseUrl.ifBlank { "Direct Telegram HTTPS" },
            monospaceValue = true,
        )
        KeyValueRow(key = "Device Pairing", value = pairingSummary)
        KeyValueRow(key = "Support Session", value = sessionSummary)
        TARMSActionRow(
            first = { mod ->
                TARMSButton(
                    label = if (state.connection.backendBaseUrl.isBlank()) "Configure Backend" else "Connection",
                    onClick = onOpenConnection,
                    style = TarmsButtonStyle.SECONDARY,
                    modifier = mod,
                    testTag = "dashboard_backend_action_button",
                )
            },
            second = { mod ->
                TARMSButton(
                    label = "Pairing Gate",
                    onClick = onOpenPairing,
                    style = TarmsButtonStyle.SECONDARY,
                    modifier = mod,
                    testTag = "dashboard_pairing_action_button",
                )
            },
        )
    }
}
