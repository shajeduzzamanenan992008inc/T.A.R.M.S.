package com.tarms.app.control.controllers

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.core.net.toUri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_ACCESSIBILITY_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_AIRPLANE_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_BLUETOOTH_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_DISPLAY_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_SOUND_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_WIFI_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BLUETOOTH
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BRIGHTNESS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_SCREEN_TIMEOUT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_VOLUME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_WIFI
import com.tarms.app.intelligence.StructuredCommand
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

interface SystemSettingsController {
    fun canWriteSystemSettings(): Boolean
    fun hasBluetoothConnectPermission(): Boolean
    fun currentVolumePercent(): Int
    fun currentBrightnessPercent(): Int
    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult
}

@Singleton
class AndroidSystemSettingsController internal constructor(
    private val context: Context,
    private val timeProvider: TimeProvider,
    private val canWriteSettingsProvider: () -> Boolean,
) : SystemSettingsController {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        timeProvider: TimeProvider,
    ) : this(
        context = context,
        timeProvider = timeProvider,
        canWriteSettingsProvider = { runCatching { Settings.System.canWrite(context) }.getOrDefault(false) },
    )

    override fun canWriteSystemSettings(): Boolean = canWriteSettingsProvider()

    override fun hasBluetoothConnectPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    override fun currentVolumePercent(): Int {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return -1
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return ((cur * 100f) / max).roundToInt().coerceIn(0, 100)
    }

    override fun currentBrightnessPercent(): Int {
        val raw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128)
        return ((raw * 100f) / 255f).roundToInt().coerceIn(0, 100)
    }

    override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        return when (command.actionId) {
            ACTION_SET_BLUETOOTH -> handleBluetoothToggle(commandId, command.parameters["state"] == "on")
            ACTION_SET_WIFI -> handleWifiToggle(commandId, command.parameters["state"] == "on")
            ACTION_SET_VOLUME -> handleVolume(commandId, command)
            ACTION_SET_BRIGHTNESS -> handleBrightness(commandId, command)
            ACTION_SET_SCREEN_TIMEOUT -> handleScreenTimeout(commandId, command)
            ACTION_OPEN_SETTINGS -> launchSettingsIntent(commandId, command.actionId, Intent(Settings.ACTION_SETTINGS), "Android System Settings")
            ACTION_OPEN_BLUETOOTH_SETTINGS -> launchSettingsIntent(commandId, command.actionId, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth Settings")
            ACTION_OPEN_WIFI_SETTINGS -> launchWifiPanelOrSettings(commandId, command.actionId)
            ACTION_OPEN_AIRPLANE_SETTINGS -> launchSettingsIntent(commandId, command.actionId, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS), "Airplane Mode Settings")
            ACTION_OPEN_DISPLAY_SETTINGS -> launchSettingsIntent(commandId, command.actionId, Intent(Settings.ACTION_DISPLAY_SETTINGS), "Display Settings")
            ACTION_OPEN_SOUND_SETTINGS -> launchSettingsIntent(commandId, command.actionId, Intent(Settings.ACTION_SOUND_SETTINGS), "Sound & Volume Settings")
            ACTION_OPEN_ACCESSIBILITY_SETTINGS -> launchSettingsIntent(commandId, command.actionId, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), "Accessibility Settings")
            else -> ActionExecutionResult(
                commandId = commandId,
                actionId = command.actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "Unsupported system action '${command.actionId}'.",
                errorCode = "UNSUPPORTED_ACTION",
                executedAtEpochMs = timeProvider.nowEpochMs(),
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleBluetoothToggle(commandId: String, enable: Boolean): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        if (!hasBluetoothConnectPermission()) {
            return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BLUETOOTH,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = "Bluetooth Connect runtime permission is required on Android 12+ before checking or managing Bluetooth.",
                errorCode = "PERMISSION_BLUETOOTH_CONNECT",
                userActionHint = "Grant Nearby Devices / Bluetooth permission in T.A.R.M.S. or Android Settings.",
                executedAtEpochMs = now,
            )
        }

        // Android 13 (API 33+) blocks direct BluetoothAdapter.enable()/disable() for non-system apps.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val opened = startActivitySafe(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BLUETOOTH,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = if (opened) {
                    "Android ${Build.VERSION.RELEASE} restricts silent Bluetooth switching for user apps. Opened official Bluetooth Settings so you can switch Bluetooth ${if (enable) "ON" else "OFF"}."
                } else {
                    "Android ${Build.VERSION.RELEASE} restricts programmatic Bluetooth switching; open Bluetooth Settings manually."
                },
                errorCode = "ANDROID_13_BLUETOOTH_RESTRICTED",
                userActionHint = "Tap Bluetooth toggle in the opened Bluetooth Settings screen.",
                executedAtEpochMs = now,
            )
        }

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter
            ?: return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BLUETOOTH,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "No Bluetooth hardware adapter is available on this device.",
                errorCode = "BLUETOOTH_HARDWARE_UNAVAILABLE",
                executedAtEpochMs = now,
            )

        @Suppress("DEPRECATION")
        val toggled = runCatching {
            if (enable) adapter.enable() else adapter.disable()
        }.getOrDefault(false)

        return if (toggled) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BLUETOOTH,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Bluetooth ${if (enable) "enabled" else "disabled"} successfully.",
                executedAtEpochMs = now,
            )
        } else {
            val opened = startActivitySafe(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BLUETOOTH,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = if (opened) {
                    "OS blocked direct Bluetooth change; opened Bluetooth Settings for owner confirmation."
                } else {
                    "Unable to toggle Bluetooth directly on this OS configuration."
                },
                errorCode = "BLUETOOTH_TOGGLE_RESTRICTED",
                executedAtEpochMs = now,
            )
        }
    }

    private fun handleWifiToggle(commandId: String, enable: Boolean): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val panelIntent = Intent(Settings.Panel.ACTION_WIFI)
            val fallbackIntent = Intent(Settings.ACTION_WIFI_SETTINGS)
            val opened = startActivitySafe(panelIntent) || startActivitySafe(fallbackIntent)
            return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_WIFI,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = if (opened) {
                    "Android 10+ prohibits apps from toggling Wi-Fi silently. Opened the official Wi-Fi Settings Panel to switch Wi-Fi ${if (enable) "ON" else "OFF"}."
                } else {
                    "Android 10+ restricts direct Wi-Fi toggling for apps; open Wi-Fi Settings manually."
                },
                errorCode = "ANDROID_Q_WIFI_RESTRICTED",
                userActionHint = "Confirm Wi-Fi switch in the Android Wi-Fi Settings Panel.",
                executedAtEpochMs = now,
            )
        }

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_WIFI,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "Wi-Fi service unavailable on this device.",
                errorCode = "WIFI_UNAVAILABLE",
                executedAtEpochMs = now,
            )

        @Suppress("DEPRECATION")
        val ok = runCatching { wifiManager.setWifiEnabled(enable) }.getOrDefault(false)
        return if (ok) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_WIFI,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Wi-Fi ${if (enable) "enabled" else "disabled"}.",
                executedAtEpochMs = now,
            )
        } else {
            startActivitySafe(Intent(Settings.ACTION_WIFI_SETTINGS))
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_WIFI,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = "Opened Android Wi-Fi Settings because OS denied direct toggle.",
                errorCode = "WIFI_TOGGLE_DENIED",
                executedAtEpochMs = now,
            )
        }
    }

    private fun handleVolume(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_VOLUME,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "AudioManager unavailable on this device.",
                errorCode = "AUDIO_SERVICE_UNAVAILABLE",
                executedAtEpochMs = now,
            )

        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val currentVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
        val targetPercent = command.parameters["level_percent"]?.toIntOrNull()
        val direction = command.parameters["direction"]?.lowercase()

        val targetIndex = when {
            targetPercent != null -> ((targetPercent.coerceIn(0, 100) / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
            direction == "up" -> (currentVol + (maxVol / 10).coerceAtLeast(1)).coerceAtMost(maxVol)
            direction == "down" -> (currentVol - (maxVol / 10).coerceAtLeast(1)).coerceAtLeast(0)
            else -> currentVol
        }

        return try {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, AudioManager.FLAG_SHOW_UI)
            val resultingVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
            val resultingPct = ((resultingVol * 100f) / maxVol).roundToInt().coerceIn(0, 100)
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_VOLUME,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Media volume set to $resultingPct% (level $resultingVol/$maxVol).",
                executedAtEpochMs = now,
            )
        } catch (sec: SecurityException) {
            startActivitySafe(Intent(Settings.ACTION_SOUND_SETTINGS))
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_VOLUME,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = "Do Not Disturb policy blocked volume modification. Opened Sound Settings.",
                errorCode = "DND_POLICY_BLOCKED",
                userActionHint = sec.message ?: "Adjust Do Not Disturb / Sound access in Settings.",
                executedAtEpochMs = now,
            )
        } catch (e: Exception) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_VOLUME,
                status = ActionExecutionStatus.FAILED,
                summary = e.message ?: "Failed to update media volume.",
                errorCode = "VOLUME_UPDATE_FAILED",
                executedAtEpochMs = now,
            )
        }
    }

    private fun handleBrightness(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        if (!canWriteSystemSettings()) {
            val manageIntent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                "package:${context.packageName}".toUri(),
            )
            val opened = startActivitySafe(manageIntent) || startActivitySafe(Intent(Settings.ACTION_DISPLAY_SETTINGS))
            return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BRIGHTNESS,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = if (opened) {
                    "Modify System Settings (WRITE_SETTINGS) permission is required to change brightness. Opened official Android permission screen."
                } else {
                    "Grant 'Modify system settings' permission to allow brightness adjustments."
                },
                errorCode = "WRITE_SETTINGS_REQUIRED",
                userActionHint = "Allow 'Modify system settings' for T.A.R.M.S. and re-run brightness command.",
                executedAtEpochMs = now,
            )
        }

        val currentVal = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128)
        val pct = command.parameters["level_percent"]?.toIntOrNull()
        val dir = command.parameters["direction"]?.lowercase()
        val targetVal = when {
            pct != null -> ((pct.coerceIn(0, 100) / 100f) * 255f).roundToInt().coerceIn(1, 255)
            dir == "up" -> (currentVal + 32).coerceAtMost(255)
            dir == "down" -> (currentVal - 32).coerceAtLeast(8)
            else -> currentVal
        }

        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                targetVal,
            )
            val effectivePct = ((targetVal * 100f) / 255f).roundToInt().coerceIn(0, 100)
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BRIGHTNESS,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Screen brightness set to $effectivePct% (manual mode, value $targetVal/255).",
                executedAtEpochMs = now,
            )
        } catch (e: Exception) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_BRIGHTNESS,
                status = ActionExecutionStatus.FAILED,
                summary = e.message ?: "Unable to write screen brightness.",
                errorCode = "BRIGHTNESS_WRITE_FAILED",
                executedAtEpochMs = now,
            )
        }
    }

    private fun handleScreenTimeout(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        if (!canWriteSystemSettings()) {
            val manageIntent = Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                "package:${context.packageName}".toUri(),
            )
            startActivitySafe(manageIntent)
            return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_SCREEN_TIMEOUT,
                status = ActionExecutionStatus.NEEDS_USER_ACTION,
                summary = "Modify System Settings (WRITE_SETTINGS) permission is required to adjust screen timeout. Opened permission screen.",
                errorCode = "WRITE_SETTINGS_REQUIRED",
                executedAtEpochMs = now,
            )
        }

        val seconds = command.parameters["seconds"]?.toIntOrNull()?.coerceIn(15, 1800) ?: 30
        val millis = seconds * 1000
        return try {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, millis)
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_SCREEN_TIMEOUT,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Screen inactivity timeout set to $seconds seconds.",
                executedAtEpochMs = now,
            )
        } catch (e: Exception) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_SET_SCREEN_TIMEOUT,
                status = ActionExecutionStatus.FAILED,
                summary = e.message ?: "Unable to write screen timeout.",
                errorCode = "SCREEN_TIMEOUT_WRITE_FAILED",
                executedAtEpochMs = now,
            )
        }
    }

    private fun launchWifiPanelOrSettings(commandId: String, actionId: String): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        val openedPanel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startActivitySafe(Intent(Settings.Panel.ACTION_WIFI))
        } else {
            false
        }
        val openedSettings = if (!openedPanel) startActivitySafe(Intent(Settings.ACTION_WIFI_SETTINGS)) else false
        return if (openedPanel || openedSettings) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.SUCCESS,
                summary = if (openedPanel) "Opened Android Wi-Fi Settings Panel." else "Opened Android Wi-Fi Settings.",
                executedAtEpochMs = now,
            )
        } else {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "No Wi-Fi settings activity resolved on this device.",
                errorCode = "ACTIVITY_NOT_FOUND",
                executedAtEpochMs = now,
            )
        }
    }

    private fun launchSettingsIntent(
        commandId: String,
        actionId: String,
        intent: Intent,
        label: String,
    ): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        return if (startActivitySafe(intent)) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Opened $label.",
                executedAtEpochMs = now,
            )
        } else {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "$label activity is unavailable on this device.",
                errorCode = "ACTIVITY_NOT_FOUND",
                executedAtEpochMs = now,
            )
        }
    }

    private fun startActivitySafe(intent: Intent): Boolean {
        val flagged = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (flagged.resolveActivity(context.packageManager) == null) {
            return false
        }
        return runCatching {
            context.startActivity(flagged)
            true
        }.getOrDefault(false)
    }
}
