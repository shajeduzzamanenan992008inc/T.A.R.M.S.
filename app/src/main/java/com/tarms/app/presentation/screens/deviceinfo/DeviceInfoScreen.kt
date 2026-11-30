package com.tarms.app.presentation.screens.deviceinfo

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.domain.model.TelemetrySamplePoint
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.TarmsRadarSweep
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.EmptyOrErrorStateCard
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSActionRow
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSDeviceCard
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSLoadingIndicator
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TarmsButtonStyle
import com.tarms.app.presentation.components.TelemetryMeter
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.LocalTarmsColors
import com.tarms.app.presentation.theme.TarmsSpacing
import java.util.Locale

@Composable
fun DeviceInfoScreen(
    onNavigateBack: () -> Unit,
    onOpenAppInventory: () -> Unit = {},
    onOpenNetworkDiagnostics: () -> Unit = {},
    viewModel: DeviceInfoViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DeviceInfoContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onRefresh = viewModel::refresh,
        onUploadTelemetry = viewModel::uploadTelemetrySample,
        onOpenAppInventory = onOpenAppInventory,
        onOpenNetworkDiagnostics = onOpenNetworkDiagnostics,
    )
}

@Composable
fun DeviceInfoContent(
    state: DeviceInfoUiState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
    onUploadTelemetry: () -> Unit = {},
    onOpenAppInventory: () -> Unit = {},
    onOpenNetworkDiagnostics: () -> Unit = {},
) {
    val extended = LocalTarmsColors.current
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Device Intelligence",
                subtitle = "HEALTH · TRENDS · PROBES",
                onNavigateBack = onNavigateBack,
                actions = {
                    TARMSIconButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        onClick = onRefresh,
                        modifier = Modifier.testTag("device_info_refresh_button"),
                    )
                },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
    ) { padding ->
        when (val ui = state) {
            DeviceInfoUiState.Loading -> {
                TARMSLoadingIndicator(
                    message = "Collecting device diagnostics…",
                    modifier = Modifier.padding(padding),
                )
            }
            is DeviceInfoUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                ) {
                    TARMSErrorState(
                        title = "Diagnostics Unavailable",
                        description = ui.message,
                        actionLabel = "Retry Snapshot",
                        actionTestTag = "device_info_retry_button",
                        onAction = onRefresh,
                    )
                }
            }
            is DeviceInfoUiState.Success -> {
                val snap = ui.snapshot
                val isOnline = snap.networkTransport.name != "NONE"
                val isStale = snap.isStale(ui.nowEpochMs)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = TarmsSpacing.screenHorizontal, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(TarmsSpacing.sectionGap),
                ) {
                    HeroBannerCard(
                        title = "Telemetry Diagnostic Probe",
                        subtitle = if (isStale) {
                            "Snapshot is older than 5 minutes. Tap refresh or sync telemetry for live health."
                        } else {
                            "Live read-only snapshot from Android system services. Shared only with active owner consent."
                        },
                        badgeLabel = if (isStale) "STALE" else snap.networkTransport.label.uppercase(Locale.US),
                        badgeTone = when {
                            isStale -> StatusTone.WARNING
                            isOnline -> StatusTone.SUCCESS
                            else -> StatusTone.WARNING
                        },
                        modifier = Modifier
                            .tarmsStaggeredEntrance(0)
                            .testTag("device_info_hero_card"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TarmsRadarSweep(
                                modifier = Modifier.size(48.dp),
                                active = isOnline && !isStale,
                            )
                            Text(
                                text = "Snapshot refreshed at ${formatTimestamp(snap.capturedAtEpochMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    TARMSDeviceCard(
                        deviceName = "${snap.manufacturer} ${snap.model}",
                        androidSummary = "Android ${snap.androidRelease} · SDK ${snap.sdkInt}",
                        statusLabel = snap.networkTransport.label.uppercase(Locale.US),
                        statusTone = if (!isOnline) StatusTone.WARNING else StatusTone.SUCCESS,
                        modifier = Modifier.tarmsStaggeredEntrance(1),
                    ) {
                        KeyValueRow(key = "Security Patch", value = snap.securityPatch, monospaceValue = true)
                        KeyValueRow(key = "Primary ABI", value = snap.primaryAbi, monospaceValue = true)
                        KeyValueRow(key = "System Uptime", value = formatUptime(snap.uptimeMs), monospaceValue = true)
                    }

                    TarmsPulseDivider()

                    TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(2)) {
                        TARMSSectionHeader(
                            title = "Hardware & OS Identity",
                            icon = Icons.Outlined.PhoneAndroid,
                        )
                        KeyValueRow(key = "Manufacturer", value = snap.manufacturer)
                        KeyValueRow(key = "Model", value = snap.model)
                        KeyValueRow(key = "Android Version", value = snap.androidRelease)
                        KeyValueRow(key = "API Level", value = "SDK ${snap.sdkInt}", monospaceValue = true)
                    }

                    TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(3)) {
                        TARMSSectionHeader(
                            title = "Memory & Storage",
                            iconPainter = painterResource(id = R.drawable.ic_tarms_pulse_wave),
                        )
                        TelemetryMeter(
                            label = "System RAM",
                            valueText = "${snap.usedRamMb} / ${snap.totalRamMb} MB",
                            progress = snap.ramUsageFraction,
                        )
                        KeyValueRow(
                            key = "Available RAM",
                            value = "${snap.availableRamMb} MB",
                            monospaceValue = true,
                        )
                        TelemetryMeter(
                            label = "Internal Data Partition",
                            valueText = String.format(
                                Locale.US,
                                "%.2f / %.2f GB",
                                snap.usedStorageGb,
                                snap.totalStorageGb,
                            ),
                            progress = snap.storageUsageFraction,
                        )
                        KeyValueRow(
                            key = "Available Storage",
                            value = String.format(Locale.US, "%.2f GB", snap.availableStorageGb),
                            monospaceValue = true,
                        )
                    }

                    TARMSCard(modifier = Modifier.tarmsStaggeredEntrance(3)) {
                        TARMSSectionHeader(
                            title = "Power & Network",
                            icon = Icons.Outlined.BatteryChargingFull,
                        )
                        KeyValueRow(
                            key = "Battery Level",
                            value = if (snap.batteryPercent >= 0) "${snap.batteryPercent}%" else "Unavailable",
                            monospaceValue = true,
                        )
                        KeyValueRow(
                            key = "Battery Health",
                            value = snap.batteryHealth,
                        )
                        KeyValueRow(
                            key = "Battery Temp",
                            value = String.format(Locale.US, "%.1f °C", snap.batteryTemperatureCelsius),
                            monospaceValue = true,
                        )
                        KeyValueRow(
                            key = "Power State",
                            value = if (snap.isCharging) "Charging / AC" else "On Battery",
                        )
                        KeyValueRow(
                            key = "Network Transport",
                            value = snap.networkTransport.label,
                        )
                        KeyValueRow(
                            key = "Link Flags",
                            value = "${if (snap.isNetworkValidated) "Validated" else "Unvalidated"} · ${if (snap.isNetworkMetered) "Metered" else "Unmetered"}",
                        )
                        KeyValueRow(
                            key = "Captured At",
                            value = formatTimestamp(snap.capturedAtEpochMs),
                            monospaceValue = true,
                        )
                    }

                    TARMSCard(
                        modifier = Modifier
                            .tarmsStaggeredEntrance(4)
                            .testTag("device_info_trends_card"),
                    ) {
                        TARMSSectionHeader(
                            title = "Battery & Storage Trends",
                            subtitle = "${ui.telemetryHistory.size} HISTORICAL SAMPLES",
                            icon = Icons.Outlined.ShowChart,
                        )
                        if (ui.telemetryHistory.size >= 2) {
                            TelemetryTrendCanvas(
                                samples = ui.telemetryHistory,
                                batteryColor = extended.success,
                                storageColor = MaterialTheme.colorScheme.primary,
                            )
                            val latest = ui.telemetryHistory.last()
                            KeyValueRow(
                                key = "Latest Trend Sample",
                                value = "${latest.batteryPercent}% batt · ${String.format(Locale.US, "%.1f", latest.storageUsedGb)} GB used",
                                monospaceValue = true,
                            )
                        } else {
                            Text(
                                text = "Upload at least 2 telemetry snapshots to render historical battery and storage trend curves.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TARMSButton(
                            label = if (ui.isUploadingTelemetry) "Uploading…" else "Sync Telemetry Sample",
                            onClick = onUploadTelemetry,
                            style = TarmsButtonStyle.SECONDARY,
                            enabled = !ui.isUploadingTelemetry,
                            isLoading = ui.isUploadingTelemetry,
                            icon = Icons.Outlined.CloudUpload,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "device_info_upload_sample_button",
                        )
                    }

                    TARMSActionRow(
                        first = { mod ->
                            TARMSButton(
                                label = "App Inventory",
                                onClick = onOpenAppInventory,
                                style = TarmsButtonStyle.SECONDARY,
                                icon = Icons.Outlined.Apps,
                                modifier = mod,
                                testTag = "device_info_open_apps_button",
                            )
                        },
                        second = { mod ->
                            TARMSButton(
                                label = "Net Diagnostics",
                                onClick = onOpenNetworkDiagnostics,
                                style = TarmsButtonStyle.SECONDARY,
                                icon = Icons.Outlined.NetworkCheck,
                                modifier = mod,
                                testTag = "device_info_open_netdiag_button",
                            )
                        },
                    )

                    ui.feedbackMessage?.let { msg ->
                        EmptyOrErrorStateCard(
                            title = if (ui.isErrorFeedback) "Telemetry Notice" else "Telemetry Synced",
                            description = msg,
                            isError = ui.isErrorFeedback,
                            modifier = Modifier.testTag("device_info_feedback_card"),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun TelemetryTrendCanvas(
    samples: List<TelemetrySamplePoint>,
    batteryColor: Color,
    storageColor: Color,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .testTag("device_info_trend_canvas"),
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f || samples.size < 2) return@Canvas
            val padY = 8.dp.toPx()
            val usableH = (h - 2f * padY).coerceAtLeast(1f)

            listOf(0f, 0.5f, 1f).forEach { frac ->
                val y = padY + usableH * frac
                drawLine(color = gridColor, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1.dp.toPx())
            }

            val batteryPath = Path()
            val storagePath = Path()
            val stepX = w / (samples.size - 1).coerceAtLeast(1)

            samples.forEachIndexed { idx, s ->
                val x = idx * stepX
                val battFrac = (s.batteryPercent.coerceIn(0, 100) / 100f)
                val battY = padY + usableH * (1f - battFrac)
                val storFrac = if (s.storageTotalGb > 0.0) {
                    (s.storageUsedGb / s.storageTotalGb).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
                val storY = padY + usableH * (1f - storFrac)
                if (idx == 0) {
                    batteryPath.moveTo(x, battY)
                    storagePath.moveTo(x, storY)
                } else {
                    batteryPath.lineTo(x, battY)
                    storagePath.lineTo(x, storY)
                }
            }

            drawPath(path = storagePath, color = storageColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path = batteryPath, color = batteryColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "● Battery %",
                style = MaterialTheme.typography.labelSmall,
                color = batteryColor,
            )
            Text(
                text = "● Storage %",
                style = MaterialTheme.typography.labelSmall,
                color = storageColor,
            )
        }
    }
}

private fun formatUptime(uptimeMs: Long): String {
    if (uptimeMs <= 0L) return "Unavailable"
    val totalSec = uptimeMs / 1000L
    val days = totalSec / 86_400L
    val hours = (totalSec % 86_400L) / 3_600L
    val mins = (totalSec % 3_600L) / 60L
    return buildString {
        if (days > 0) append("${days}d ")
        append("${hours}h ${mins}m")
    }
}
