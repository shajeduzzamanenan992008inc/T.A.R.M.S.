package com.tarms.app.presentation.screens.deviceinfo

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
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tarms.app.R
import com.tarms.app.presentation.animation.TarmsPulseDivider
import com.tarms.app.presentation.animation.TarmsRadarSweep
import com.tarms.app.presentation.animation.tarmsStaggeredEntrance
import com.tarms.app.presentation.components.HeroBannerCard
import com.tarms.app.presentation.components.KeyValueRow
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSAppTopBar
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSDeviceCard
import com.tarms.app.presentation.components.TARMSErrorState
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSLoadingIndicator
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TelemetryMeter
import com.tarms.app.presentation.components.formatTimestamp
import com.tarms.app.presentation.theme.TarmsSpacing
import java.util.Locale

@Composable
fun DeviceInfoScreen(
    onNavigateBack: () -> Unit,
    viewModel: DeviceInfoViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DeviceInfoContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onRefresh = viewModel::refresh,
    )
}

@Composable
fun DeviceInfoContent(
    state: DeviceInfoUiState,
    onNavigateBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    Scaffold(
        topBar = {
            TARMSAppTopBar(
                title = "Device Information",
                subtitle = "PUBLIC TELEMETRY SNAPSHOT",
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
                        subtitle = "Live read-only snapshot from Android system services. Shared only with active owner consent.",
                        badgeLabel = snap.networkTransport.label.uppercase(Locale.US),
                        badgeTone = if (isOnline) StatusTone.SUCCESS else StatusTone.WARNING,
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
                                active = isOnline,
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
                            key = "Power State",
                            value = if (snap.isCharging) "Charging / AC" else "On Battery",
                        )
                        KeyValueRow(
                            key = "Network Transport",
                            value = snap.networkTransport.label,
                        )
                        KeyValueRow(
                            key = "Captured At",
                            value = formatTimestamp(snap.capturedAtEpochMs),
                            monospaceValue = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
