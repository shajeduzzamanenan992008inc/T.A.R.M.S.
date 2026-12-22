package com.tarms.app.control.controllers

import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import androidx.core.net.toUri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.tarms.app.command.CommandStatus
import com.tarms.app.command.DeviceMode
import com.tarms.app.command.ExecutionOutcome
import com.tarms.app.command.OutcomeCodes

data class DeviceModeSnapshot(
    val mode: DeviceMode,
    val isEnabled: Boolean?,
    val statusText: String,
    val note: String = "",
)

/**
 * Unified, honest Android device mode controller.
 *
 * Uses direct OS APIs wherever Android permits non-system apps (DND with policy access,
 * Ringer modes, Auto-Rotate with WRITE_SETTINGS) and opens official Android panels/settings
 * with live state reporting everywhere Android restricts silent switching (Wi-Fi API 29+,
 * Bluetooth API 33+, Battery Saver, Airplane Mode, Mobile Data, Hotspot, Dark Mode,
 * Location/GPS, NFC, Data Saver, Night Light, VPN, Cast, Auto-Sync).
 */
class DeviceModeController(
    private val context: Context,
) {
    fun readAllModeSnapshots(): List<DeviceModeSnapshot> = listOf(
        readWifiSnapshot(),
        readBluetoothSnapshot(),
        readBatterySaverSnapshot(),
        readAirplaneSnapshot(),
        readDndSnapshot(),
        readRingerSnapshot(),
        readDarkModeSnapshot(),
        readAutoRotateSnapshot(),
        readLocationSnapshot(),
        readNfcSnapshot(),
        readDataSaverSnapshot(),
        readAutoSyncSnapshot(),
    )

    fun formatAllModesSummary(): String {
        val lines = readAllModeSnapshots().map { snap ->
            "• ${snap.mode.label}: ${snap.statusText}"
        }
        return buildString {
            appendLine("Android Mode Status (Live OS Read):")
            lines.forEach { appendLine(it) }
            append("Tip: Send '<mode> on' or '<mode> off' (e.g., 'battery saver on', 'dnd on', 'silent mode', 'auto rotate off', 'location on').")
        }
    }

    fun applyMode(mode: DeviceMode, enable: Boolean): ExecutionOutcome = when (mode) {
        DeviceMode.DND -> handleDnd(enable)
        DeviceMode.SILENT -> handleRingerMode(AudioManager.RINGER_MODE_SILENT, "Silent Mode", requiresDndPolicy = true)
        DeviceMode.VIBRATE -> handleRingerMode(AudioManager.RINGER_MODE_VIBRATE, "Vibrate Mode", requiresDndPolicy = false)
        DeviceMode.NORMAL_RINGER -> handleRingerMode(AudioManager.RINGER_MODE_NORMAL, "Normal Ring Mode", requiresDndPolicy = false)
        DeviceMode.AUTO_ROTATE -> handleAutoRotate(enable)
        DeviceMode.BATTERY_SAVER -> openPanelWithStatus(
            label = "Battery Saver",
            enabled = enable,
            current = readBatterySaverSnapshot().statusText,
            primaryIntent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
            fallbackIntent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
            restrictionNote = "Android reserves Battery Saver switching for the user or system.",
        )
        DeviceMode.AIRPLANE_MODE -> openPanelWithStatus(
            label = "Airplane Mode",
            enabled = enable,
            current = readAirplaneSnapshot().statusText,
            primaryIntent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS),
            restrictionNote = "Android blocks silent Airplane Mode toggling by apps.",
        )
        DeviceMode.DARK_MODE -> openPanelWithStatus(
            label = "Dark Mode",
            enabled = enable,
            current = readDarkModeSnapshot().statusText,
            primaryIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            restrictionNote = "Android does not allow non-system apps to silently switch system Dark Mode.",
        )
        DeviceMode.LOCATION -> openPanelWithStatus(
            label = "Location / GPS",
            enabled = enable,
            current = readLocationSnapshot().statusText,
            primaryIntent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            restrictionNote = "Android blocks apps from silently toggling Location / GPS.",
        )
        DeviceMode.NFC -> openPanelWithStatus(
            label = "NFC",
            enabled = enable,
            current = readNfcSnapshot().statusText,
            primaryIntent = Intent(Settings.ACTION_NFC_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS),
            restrictionNote = "Android blocks apps from silently toggling NFC.",
        )
        DeviceMode.DATA_SAVER -> openPanelWithStatus(
            label = "Data Saver",
            enabled = enable,
            current = readDataSaverSnapshot().statusText,
            primaryIntent = Intent(
                Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS,
                "package:${context.packageName}".toUri(),
            ),
            fallbackIntent = Intent(
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    Settings.ACTION_DATA_USAGE_SETTINGS
                } else {
                    Settings.ACTION_WIRELESS_SETTINGS
                },
            ),
            restrictionNote = "Toggle Data Saver manually in the opened Android screen.",
        )
        DeviceMode.NIGHT_LIGHT -> openPanelWithStatus(
            label = "Night Light / Eye Comfort",
            enabled = enable,
            current = "Check Display",
            primaryIntent = Intent(Settings.ACTION_NIGHT_DISPLAY_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS),
            restrictionNote = "Toggle Night Light / Eye Comfort manually in the opened Display screen.",
        )
        DeviceMode.HOTSPOT -> openPanelWithStatus(
            label = "Hotspot & Tethering",
            enabled = enable,
            current = "Check Tethering",
            primaryIntent = Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings"),
            fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS),
            restrictionNote = "Android restricts apps from silently toggling Portable Hotspot.",
        )
        DeviceMode.MOBILE_DATA -> openPanelWithStatus(
            label = "Mobile Data",
            enabled = enable,
            current = "Check Internet Panel",
            primaryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            } else {
                Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
            },
            fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS),
            restrictionNote = "Android restricts apps from silently toggling Mobile Data.",
        )
        DeviceMode.VPN -> openPanelWithStatus(
            label = "VPN",
            enabled = enable,
            current = "Check VPN Settings",
            primaryIntent = Intent(Settings.ACTION_VPN_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS),
            restrictionNote = "Manage VPN connection state inside the opened Android VPN screen.",
        )
        DeviceMode.CAST -> openPanelWithStatus(
            label = "Cast / Screen Mirror",
            enabled = enable,
            current = "Check Cast Settings",
            primaryIntent = Intent(Settings.ACTION_CAST_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS),
            restrictionNote = "Select your target screen inside the opened Cast Settings.",
        )
        DeviceMode.AUTO_SYNC -> openPanelWithStatus(
            label = "Auto Sync",
            enabled = enable,
            current = readAutoSyncSnapshot().statusText,
            primaryIntent = Intent(Settings.ACTION_SYNC_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            restrictionNote = "Toggle master Auto Sync in the opened Accounts & Sync screen.",
        )
        DeviceMode.WIFI -> openPanelWithStatus(
            label = "Wi-Fi",
            enabled = enable,
            current = readWifiSnapshot().statusText,
            primaryIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            },
            fallbackIntent = Intent(Settings.ACTION_WIFI_SETTINGS),
            restrictionNote = "Android 10+ restricts direct Wi-Fi toggling by apps.",
        )
        DeviceMode.BLUETOOTH -> openPanelWithStatus(
            label = "Bluetooth",
            enabled = enable,
            current = readBluetoothSnapshot().statusText,
            primaryIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            fallbackIntent = Intent(Settings.ACTION_SETTINGS),
            restrictionNote = "Android 13+ restricts direct Bluetooth toggling by apps.",
        )
        DeviceMode.FLASHLIGHT -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = "Use 'flashlight on' or 'flashlight off' to toggle the camera torch directly.",
            outcomeCode = OutcomeCodes.UNSUPPORTED,
        )
    }

    private fun handleDnd(enable: Boolean): ExecutionOutcome {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return ExecutionOutcome(
                status = CommandStatus.UNSUPPORTED,
                message = "NotificationManager is unavailable on this device.",
                outcomeCode = OutcomeCodes.UNSUPPORTED,
            )
        if (!nm.isNotificationPolicyAccessGranted) {
            val opened = startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) ||
                startActivitySafely(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS))
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = if (opened) {
                    "Do Not Disturb access permission is required. Opened official Android DND access screen — enable T.A.R.M.S. and retry."
                } else {
                    "Grant Do Not Disturb access in Android Settings before toggling DND remotely."
                },
                requiresUserInteraction = true,
                missingPermission = "NOTIFICATION_POLICY_ACCESS",
                outcomeCode = OutcomeCodes.PERMISSION_REQUIRED,
            )
        }
        return runCatching {
            val filter = if (enable) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
            nm.setInterruptionFilter(filter)
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = "Do Not Disturb turned ${if (enable) "ON (priority only)" else "OFF"}.",
                outcomeCode = OutcomeCodes.SUCCESS,
            )
        }.getOrElse { err ->
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Failed to change Do Not Disturb: ${err.message ?: "unknown error"}.",
                outcomeCode = OutcomeCodes.FAILED,
            )
        }
    }

    private fun handleRingerMode(targetMode: Int, label: String, requiresDndPolicy: Boolean): ExecutionOutcome {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome(
                status = CommandStatus.UNSUPPORTED,
                message = "AudioManager is unavailable on this device.",
                outcomeCode = OutcomeCodes.UNSUPPORTED,
            )
        if (requiresDndPolicy) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (nm != null && !nm.isNotificationPolicyAccessGranted) {
                startActivitySafely(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                return ExecutionOutcome(
                    status = CommandStatus.WAITING_FOR_PERMISSION,
                    message = "Android requires Do Not Disturb access before switching to Silent Mode. Opened DND access settings.",
                    requiresUserInteraction = true,
                    missingPermission = "NOTIFICATION_POLICY_ACCESS",
                    outcomeCode = OutcomeCodes.PERMISSION_REQUIRED,
                )
            }
        }
        return runCatching {
            audio.ringerMode = targetMode
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = "$label enabled.",
                outcomeCode = OutcomeCodes.SUCCESS,
            )
        }.getOrElse { err ->
            startActivitySafely(Intent(Settings.ACTION_SOUND_SETTINGS))
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Android blocked direct $label switch (${err.message ?: "policy restriction"}). Opened Sound Settings.",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        }
    }

    private fun handleAutoRotate(enable: Boolean): ExecutionOutcome {
        if (!Settings.System.canWrite(context)) {
            startActivitySafely(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${context.packageName}".toUri()),
            )
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Modify System Settings (WRITE_SETTINGS) permission is required to toggle Auto-Rotate. Opened permission screen.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
                outcomeCode = OutcomeCodes.PERMISSION_REQUIRED,
            )
        }
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enable) 1 else 0,
            )
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = "Auto-Rotate turned ${if (enable) "ON" else "OFF"}.",
                outcomeCode = OutcomeCodes.SUCCESS,
            )
        }.getOrElse { err ->
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Unable to update Auto-Rotate: ${err.message ?: "unknown error"}.",
                outcomeCode = OutcomeCodes.FAILED,
            )
        }
    }

    private fun openPanelWithStatus(
        label: String,
        enabled: Boolean,
        current: String,
        primaryIntent: Intent,
        fallbackIntent: Intent,
        restrictionNote: String,
    ): ExecutionOutcome {
        val opened = startActivitySafely(primaryIntent) || startActivitySafely(fallbackIntent)
        val desired = if (enabled) "ON" else "OFF"
        return if (opened) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "$label (current: $current) — opened Android settings to switch $desired. $restrictionNote",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.UNSUPPORTED,
                message = "$label settings screen is unavailable on this device (current: $current).",
                outcomeCode = OutcomeCodes.UNSUPPORTED,
            )
        }
    }

    private fun readWifiSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            wm?.isWifiEnabled
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.WIFI, enabled, boolLabel(enabled))
    }

    private fun readBluetoothSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.BLUETOOTH, enabled, boolLabel(enabled))
    }

    private fun readBatterySaverSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.BATTERY_SAVER, enabled, boolLabel(enabled))
    }

    private fun readAirplaneSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.AIRPLANE_MODE, enabled, boolLabel(enabled))
    }

    private fun readDndSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val filter = nm?.currentInterruptionFilter ?: return@runCatching null
            filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.DND, enabled, boolLabel(enabled))
    }

    private fun readRingerSnapshot(): DeviceModeSnapshot {
        val text = runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            when (am?.ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> "SILENT"
                AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
                AudioManager.RINGER_MODE_NORMAL -> "NORMAL"
                else -> "UNKNOWN"
            }
        }.getOrDefault("UNKNOWN")
        return DeviceModeSnapshot(DeviceMode.NORMAL_RINGER, text == "NORMAL", text)
    }

    private fun readDarkModeSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.DARK_MODE, enabled, boolLabel(enabled))
    }

    private fun readAutoRotateSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.AUTO_ROTATE, enabled, boolLabel(enabled))
    }

    private fun readLocationSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm?.isLocationEnabled
            } else {
                @Suppress("DEPRECATION")
                Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE, 0) !=
                    Settings.Secure.LOCATION_MODE_OFF
            }
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.LOCATION, enabled, boolLabel(enabled))
    }

    private fun readNfcSnapshot(): DeviceModeSnapshot {
        val adapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
        return if (adapter == null) {
            DeviceModeSnapshot(DeviceMode.NFC, null, "UNAVAILABLE")
        } else {
            val enabled = runCatching { adapter.isEnabled }.getOrNull()
            DeviceModeSnapshot(DeviceMode.NFC, enabled, boolLabel(enabled))
        }
    }

    private fun readDataSaverSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            cm?.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
        }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.DATA_SAVER, enabled, boolLabel(enabled))
    }

    private fun readAutoSyncSnapshot(): DeviceModeSnapshot {
        val enabled = runCatching { ContentResolver.getMasterSyncAutomatically() }.getOrNull()
        return DeviceModeSnapshot(DeviceMode.AUTO_SYNC, enabled, boolLabel(enabled))
    }

    private fun boolLabel(value: Boolean?): String = when (value) {
        true -> "ON"
        false -> "OFF"
        null -> "UNKNOWN"
    }

    private fun startActivitySafely(intent: Intent): Boolean {
        val flagged = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (flagged.resolveActivity(context.packageManager) == null) return false
        return runCatching {
            context.startActivity(flagged)
            true
        }.getOrDefault(false)
    }
}
