package com.tarms.app.presentation.screens.intelligence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tarms.app.command.DeviceMode
import com.tarms.app.control.controllers.DeviceModeController
import com.tarms.app.presentation.components.StatusTone
import com.tarms.app.presentation.components.TARMSButton
import com.tarms.app.presentation.components.TARMSCard
import com.tarms.app.presentation.components.TARMSIconButton
import com.tarms.app.presentation.components.TARMSSectionHeader
import com.tarms.app.presentation.components.TARMSStatusIndicator
import com.tarms.app.presentation.components.TarmsButtonStyle

private data class ModeControlSpec(
    val mode: DeviceMode,
    val title: String,
    val onCommand: String,
    val offCommand: String,
    val category: String,
    val directNote: String,
)

private val ALL_MODE_CONTROLS = listOf(
    ModeControlSpec(DeviceMode.WIFI, "Wi-Fi", "wifi on", "wifi off", "Connectivity", "Opens Android Panel (API 29+)"),
    ModeControlSpec(DeviceMode.BLUETOOTH, "Bluetooth", "bluetooth on", "bluetooth off", "Connectivity", "Opens Settings (API 33+)"),
    ModeControlSpec(DeviceMode.MOBILE_DATA, "Mobile Data", "mobile data", "mobile data", "Connectivity", "Opens Internet Panel"),
    ModeControlSpec(DeviceMode.HOTSPOT, "Hotspot", "hotspot settings", "hotspot settings", "Connectivity", "Opens Tethering Settings"),
    ModeControlSpec(DeviceMode.AIRPLANE_MODE, "Airplane Mode", "airplane mode on", "airplane mode off", "Connectivity", "Opens Airplane Settings"),
    ModeControlSpec(DeviceMode.LOCATION, "Location / GPS", "location on", "location off", "Connectivity", "Opens Location Settings"),
    ModeControlSpec(DeviceMode.NFC, "NFC", "nfc on", "nfc off", "Connectivity", "Opens NFC Settings"),
    ModeControlSpec(DeviceMode.VPN, "VPN", "vpn on", "vpn off", "Connectivity", "Opens VPN Settings"),
    ModeControlSpec(DeviceMode.CAST, "Cast / Mirror", "cast on", "cast off", "Connectivity", "Opens Cast Settings"),
    ModeControlSpec(DeviceMode.BATTERY_SAVER, "Battery Saver", "battery saver on", "battery saver off", "Power & System", "Opens Battery Saver"),
    ModeControlSpec(DeviceMode.DATA_SAVER, "Data Saver", "data saver on", "data saver off", "Power & System", "Opens Data Saver"),
    ModeControlSpec(DeviceMode.AUTO_SYNC, "Auto Sync", "auto sync on", "auto sync off", "Power & System", "Opens Sync Settings"),
    ModeControlSpec(DeviceMode.FLASHLIGHT, "Flashlight", "flashlight on", "flashlight off", "Display & Hardware", "Direct camera torch"),
    ModeControlSpec(DeviceMode.DARK_MODE, "Dark Mode", "dark mode on", "dark mode off", "Display & Hardware", "Opens Display Settings"),
    ModeControlSpec(DeviceMode.AUTO_ROTATE, "Auto-Rotate", "auto rotate on", "auto rotate off", "Display & Hardware", "Direct (needs Write Settings)"),
    ModeControlSpec(DeviceMode.NIGHT_LIGHT, "Night Light / Eye Comfort", "night light on", "night light off", "Display & Hardware", "Opens Night Display"),
    ModeControlSpec(DeviceMode.DND, "Do Not Disturb (DND)", "dnd on", "dnd off", "Sound & Focus", "Direct (needs DND access)"),
)

/**
 * Unified Android Device Modes control panel routed through the single CommandPipeline.
 * Displays live OS state badges and honestly indicates where Android restricts silent switching.
 */
@Composable
fun DeviceModesSection(
    onExecuteCommand: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val controller = remember(context) { DeviceModeController(context) }
    var snapshots by remember(controller) { mutableStateOf(controller.readAllModeSnapshots().associateBy { it.mode }) }

    TARMSCard(modifier = modifier.testTag("device_modes_section")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TARMSSectionHeader(
                title = "All Android Modes (ON / OFF)",
                subtitle = "DIRECT OS CONTROL + OFFICIAL PANELS",
                icon = Icons.Outlined.Tune,
                modifier = Modifier.weight(1f),
            )
            TARMSIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = "Refresh Android mode status",
                onClick = { snapshots = controller.readAllModeSnapshots().associateBy { it.mode } },
                modifier = Modifier.testTag("device_modes_refresh_button"),
            )
        }

        Text(
            text = "Direct toggles run immediately where Android permits (Flashlight, DND, Ringer, Auto-Rotate). OS-restricted switches (Wi-Fi 10+, Bluetooth 13+, Battery Saver, Airplane, Hotspot, Data, Dark Mode, Location, NFC) show live status and open the official Android panel.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Ringer mode quick selector (direct AudioManager API)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Ringer Mode",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                val ringerStatus = snapshots[DeviceMode.NORMAL_RINGER]?.statusText ?: "CHECK"
                TARMSStatusIndicator(
                    label = ringerStatus,
                    tone = StatusTone.INFO,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TARMSButton(
                    label = "Silent",
                    onClick = {
                        onExecuteCommand("silent mode")
                        snapshots = controller.readAllModeSnapshots().associateBy { it.mode }
                    },
                    style = TarmsButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f),
                    testTag = "mode_ringer_silent",
                )
                TARMSButton(
                    label = "Vibrate",
                    onClick = {
                        onExecuteCommand("vibrate mode")
                        snapshots = controller.readAllModeSnapshots().associateBy { it.mode }
                    },
                    style = TarmsButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f),
                    testTag = "mode_ringer_vibrate",
                )
                TARMSButton(
                    label = "Normal",
                    onClick = {
                        onExecuteCommand("normal mode")
                        snapshots = controller.readAllModeSnapshots().associateBy { it.mode }
                    },
                    style = TarmsButtonStyle.SECONDARY,
                    modifier = Modifier.weight(1f),
                    testTag = "mode_ringer_normal",
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        ALL_MODE_CONTROLS.forEach { spec ->
            val snap = snapshots[spec.mode]
            val badgeLabel = snap?.statusText ?: if (spec.mode.directToggleSupported) "READY" else "PANEL"
            val badgeTone = when (snap?.isEnabled) {
                true -> StatusTone.SUCCESS
                false -> StatusTone.WARNING
                null -> StatusTone.INFO
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${spec.category} · ${spec.directNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TARMSStatusIndicator(label = badgeLabel, tone = badgeTone)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TARMSButton(
                        label = if (spec.onCommand == spec.offCommand) "Open Panel" else "Turn ON",
                        onClick = {
                            onExecuteCommand(spec.onCommand)
                            snapshots = controller.readAllModeSnapshots().associateBy { it.mode }
                        },
                        style = TarmsButtonStyle.PRIMARY,
                        modifier = Modifier.weight(1f),
                        testTag = "mode_on_${spec.mode.name.lowercase()}",
                    )
                    if (spec.onCommand != spec.offCommand) {
                        TARMSButton(
                            label = "Turn OFF",
                            onClick = {
                                onExecuteCommand(spec.offCommand)
                                snapshots = controller.readAllModeSnapshots().associateBy { it.mode }
                            },
                            style = TarmsButtonStyle.SECONDARY,
                            modifier = Modifier.weight(1f),
                            testTag = "mode_off_${spec.mode.name.lowercase()}",
                        )
                    }
                }
            }
        }
    }
}
