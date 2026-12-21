package com.tarms.app.command

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.tarms.app.control.GestureDispatchResult
import com.tarms.app.control.TarmsAccessibilityService
import com.tarms.app.control.TarmsDeviceAdminReceiver
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.core.permissions.PermissionReadinessChecker
import com.tarms.app.service.ScreenShareController
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

interface AndroidActionExecutor {
    suspend fun execute(action: CommandAction): ExecutionOutcome
}

@Singleton
class DefaultAndroidActionExecutor @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val permissionChecker: PermissionReadinessChecker,
    private val diagnosticsProvider: DeviceDiagnosticsProvider,
    private val appInventoryProvider: AppInventoryProvider,
    private val screenShareController: ScreenShareController,
) : AndroidActionExecutor {

    override suspend fun execute(action: CommandAction): ExecutionOutcome = when (action) {
        is CommandAction.SetBluetooth -> handleBluetooth(requestedEnabled = action.enabled)
        CommandAction.OpenBluetoothSettings -> openSettingsIntent(
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            "Opened Bluetooth settings.",
        )
        is CommandAction.SetWifi -> handleWifi(requestedEnabled = action.enabled)
        CommandAction.OpenWifiSettings -> openWifiSettings()
        is CommandAction.SetVolume -> setStreamVolume(AudioStream.MEDIA, action.percent)
        is CommandAction.AdjustVolume -> adjustStreamVolume(AudioStream.MEDIA, action.direction)
        is CommandAction.SetStreamVolume -> setStreamVolume(action.stream, action.percent)
        is CommandAction.AdjustStreamVolume -> adjustStreamVolume(action.stream, action.direction)
        is CommandAction.SetBrightness -> setScreenBrightness(action.percent)
        is CommandAction.SetScreenTimeout -> setScreenTimeout(action.seconds)
        is CommandAction.OpenApp -> launchInstalledApp(action.appQuery)
        is CommandAction.OpenAppDetails -> openAppDetailsSettings(action.appQuery, permissionsHint = false)
        is CommandAction.OpenAppPermissions -> openAppDetailsSettings(action.appQuery, permissionsHint = true)
        is CommandAction.OpenSettings -> openSettingsSection(action.section)
        CommandAction.NavigateBack -> performGlobalAction("Back") { it.performBack() }
        CommandAction.NavigateHome -> performGlobalAction("Home") { it.performHome() }
        CommandAction.NavigateRecents -> performGlobalAction("Recents") { it.performRecents() }
        CommandAction.OpenNotifications -> performGlobalAction("Notifications shade") { it.performNotifications() }
        CommandAction.OpenQuickSettings -> performGlobalAction("Quick Settings") { it.performQuickSettings() }
        is CommandAction.GestureTap -> performGesture("Tap (${action.x}, ${action.y})") {
            it.performTap(action.x.toFloat(), action.y.toFloat())
        }
        is CommandAction.GestureLongPress -> performGesture("Long press (${action.x}, ${action.y}, ${action.durationMs}ms)") {
            it.performLongPress(action.x.toFloat(), action.y.toFloat(), action.durationMs)
        }
        is CommandAction.GestureSwipe -> performGesture(
            "Swipe (${action.x1}, ${action.y1}) → (${action.x2}, ${action.y2})",
        ) {
            it.performSwipe(
                action.x1.toFloat(),
                action.y1.toFloat(),
                action.x2.toFloat(),
                action.y2.toFloat(),
                action.durationMs,
            )
        }
        is CommandAction.GestureScroll -> performGesture("Scroll ${action.direction.label}") {
            it.performScroll(action.direction)
        }
        is CommandAction.UiElementInteractionUnsupported -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = action.reason,
        )
        CommandAction.StartScreenShare -> handleStartScreenShare()
        CommandAction.StopScreenShare -> {
            val wasSharing = screenShareController.state.value.isSharing
            screenShareController.stopSharing("Stopped via authorized Telegram command")
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = if (wasSharing) {
                    "Guided screen share stopped."
                } else {
                    "Guided screen share was already off."
                },
            )
        }
        CommandAction.LockDevice -> lockDevice()
        CommandAction.ListInstalledApps -> listInstalledApps()
        CommandAction.CheckStorage -> checkStorage()
        CommandAction.CheckBattery -> checkBattery()
        CommandAction.CheckDiagnostics -> checkDiagnostics()
        CommandAction.FileOperationUnsupported -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = "Direct remote file operations are disabled to protect private storage. Use Android's system file/photo picker inside the app.",
        )
        CommandAction.Help -> ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = HELP_TEXT,
        )
        is CommandAction.Ambiguous -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = action.prompt,
            requiresUserInteraction = true,
        )
        is CommandAction.Prohibited -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = "Blocked: T.A.R.M.S. does not access ${action.category}.",
        )
        is CommandAction.Unknown -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = action.reason,
        )
    }

    private fun handleBluetooth(requestedEnabled: Boolean): ExecutionOutcome {
        val targetState = if (requestedEnabled) "enable" else "disable"
        // Android 13+ (API 33+) prohibits third-party apps from toggling Bluetooth directly.
        val opened = startActivitySafely(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        return if (opened) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Opened official Bluetooth settings. Android restricts direct Bluetooth toggling — please $targetState Bluetooth on the device.",
                requiresUserInteraction = true,
                missingPermission = "Bluetooth system toggle restriction",
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Unable to open Bluetooth settings on this device.",
            )
        }
    }

    private fun handleWifi(requestedEnabled: Boolean): ExecutionOutcome {
        val targetState = if (requestedEnabled) "enable" else "disable"
        // Android 10+ (API 29+) prohibits third-party apps from toggling Wi-Fi directly.
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        val opened = startActivitySafely(intent) || startActivitySafely(Intent(Settings.ACTION_WIFI_SETTINGS))
        return if (opened) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Opened official Wi-Fi settings panel. Android restricts direct Wi-Fi toggling — please $targetState Wi-Fi on the device.",
                requiresUserInteraction = true,
                missingPermission = "Wi-Fi system toggle restriction",
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Unable to open Wi-Fi settings on this device.",
            )
        }
    }

    private fun openWifiSettings(): ExecutionOutcome {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_WIFI)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        return if (startActivitySafely(intent) || startActivitySafely(Intent(Settings.ACTION_WIFI_SETTINGS))) {
            ExecutionOutcome(CommandStatus.SUCCESS, "Opened Wi-Fi settings.")
        } else {
            ExecutionOutcome(CommandStatus.FAILED, "Unable to open Wi-Fi settings.")
        }
    }

    private fun handleStartScreenShare(): ExecutionOutcome {
        val shareState = screenShareController.state.value
        if (shareState.isSharing) {
            return ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = "Guided screen share is already active (session ${shareState.sessionId.orEmpty().take(10)}).",
            )
        }
        return ExecutionOutcome(
            status = CommandStatus.WAITING_FOR_PERMISSION,
            message = "Android requires your on-screen MediaProjection consent for every session. Open T.A.R.M.S. → Support Session → Start Guided Screen Share.",
            requiresUserInteraction = true,
            missingPermission = "MediaProjection",
        )
    }

    private fun AudioStream.toAndroidStreamType(): Int = when (this) {
        AudioStream.MEDIA -> AudioManager.STREAM_MUSIC
        AudioStream.RINGTONE -> AudioManager.STREAM_RING
        AudioStream.NOTIFICATION -> AudioManager.STREAM_NOTIFICATION
        AudioStream.ALARM -> AudioManager.STREAM_ALARM
    }

    private fun setStreamVolume(stream: AudioStream, percent: Int): ExecutionOutcome {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome(CommandStatus.FAILED, "AudioManager is unavailable.")
        val streamType = stream.toAndroidStreamType()
        val clamped = percent.coerceIn(0, 100)
        val max = am.getStreamMaxVolume(streamType)
        if (max <= 0) {
            return ExecutionOutcome(CommandStatus.FAILED, "${stream.label} volume range unavailable.")
        }
        val targetIndex = ((clamped / 100.0) * max).roundToInt().coerceIn(0, max)
        return try {
            am.setStreamVolume(streamType, targetIndex, 0)
            val actualIndex = am.getStreamVolume(streamType)
            val actualPct = ((actualIndex * 100.0) / max).roundToInt()
            ExecutionOutcome(CommandStatus.SUCCESS, "${stream.label} volume set to $actualPct% ($actualIndex/$max).")
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "${stream.label} volume change blocked by Do Not Disturb or system policy.",
                requiresUserInteraction = true,
                missingPermission = "Do Not Disturb policy",
            )
        }
    }

    private fun adjustStreamVolume(stream: AudioStream, direction: VolumeDirection): ExecutionOutcome {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome(CommandStatus.FAILED, "AudioManager is unavailable.")
        val streamType = stream.toAndroidStreamType()
        val max = am.getStreamMaxVolume(streamType)
        return try {
            val flag = when (direction) {
                VolumeDirection.UP -> AudioManager.ADJUST_RAISE
                VolumeDirection.DOWN -> AudioManager.ADJUST_LOWER
                VolumeDirection.MUTE -> AudioManager.ADJUST_MUTE
                VolumeDirection.UNMUTE -> AudioManager.ADJUST_UNMUTE
            }
            am.adjustStreamVolume(streamType, flag, 0)
            val actualIndex = am.getStreamVolume(streamType)
            val actualPct = if (max > 0) ((actualIndex * 100.0) / max).roundToInt() else 0
            val label = when (direction) {
                VolumeDirection.UP -> "increased"
                VolumeDirection.DOWN -> "decreased"
                VolumeDirection.MUTE -> "muted"
                VolumeDirection.UNMUTE -> "unmuted"
            }
            ExecutionOutcome(CommandStatus.SUCCESS, "${stream.label} volume $label (now $actualPct%).")
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "${stream.label} volume adjustment blocked by Do Not Disturb or system policy.",
                requiresUserInteraction = true,
                missingPermission = "Do Not Disturb policy",
            )
        }
    }

    private fun setScreenBrightness(percent: Int): ExecutionOutcome {
        if (!permissionChecker.canWriteSettings()) {
            startActivitySafely(permissionChecker.buildWriteSettingsIntent())
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Modify System Settings permission is required for brightness. Opened official Android permission screen.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
            )
        }
        val clamped = percent.coerceIn(0, 100)
        val rawValue = ((clamped / 100.0) * 255.0).roundToInt().coerceIn(0, 255)
        return try {
            val resolver = context.contentResolver
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, rawValue)
            val confirmed = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, rawValue)
            val confirmedPct = ((confirmed * 100.0) / 255.0).roundToInt()
            ExecutionOutcome(CommandStatus.SUCCESS, "Brightness set to $confirmedPct%.")
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Brightness write denied by system.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
            )
        }
    }

    private fun setScreenTimeout(seconds: Int): ExecutionOutcome {
        if (!permissionChecker.canWriteSettings()) {
            startActivitySafely(permissionChecker.buildWriteSettingsIntent())
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Modify System Settings permission is required to change screen timeout. Opened official Android permission screen.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
            )
        }
        val clampedSeconds = seconds.coerceIn(15, 1800)
        val timeoutMs = clampedSeconds * 1000
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_OFF_TIMEOUT,
                timeoutMs,
            )
            val confirmedMs = Settings.System.getInt(
                context.contentResolver,
                Settings.System.SCREEN_OFF_TIMEOUT,
                timeoutMs,
            )
            ExecutionOutcome(CommandStatus.SUCCESS, "Screen timeout set to ${confirmedMs / 1000}s.")
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Screen timeout write denied by system.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
            )
        }
    }

    private suspend fun findInstalledApp(appQuery: String) =
        appInventoryProvider.loadLauncherApps().let { apps ->
            val needle = appQuery.trim().lowercase(Locale.ROOT)
            apps.firstOrNull { it.appName.lowercase(Locale.ROOT) == needle }
                ?: apps.firstOrNull { it.appName.lowercase(Locale.ROOT).contains(needle) }
                ?: apps.firstOrNull { it.packageName.lowercase(Locale.ROOT).contains(needle) }
        }

    private suspend fun launchInstalledApp(appQuery: String): ExecutionOutcome {
        val match = findInstalledApp(appQuery)
            ?: return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "App '$appQuery' was not found among installed launcher apps.",
            )

        val launchIntent = context.packageManager.getLaunchIntentForPackage(match.packageName)
            ?: return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "${match.appName} does not have a launchable activity.",
            )
        return if (startActivitySafely(launchIntent)) {
            ExecutionOutcome(CommandStatus.SUCCESS, "Opened ${match.appName}.")
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Android blocked launching ${match.appName} from the current state.",
            )
        }
    }

    private suspend fun openAppDetailsSettings(appQuery: String, permissionsHint: Boolean): ExecutionOutcome {
        val match = findInstalledApp(appQuery)
            ?: return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "App '$appQuery' was not found among installed launcher apps.",
            )
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", match.packageName, null),
        )
        val msg = if (permissionsHint) {
            "Opened App Info for ${match.appName}. Tap Permissions to review or update app permissions."
        } else {
            "Opened App Info for ${match.appName}."
        }
        return openSettingsIntent(intent, msg)
    }

    private fun openSettingsSection(section: SettingsSection): ExecutionOutcome {
        val intent = when (section) {
            SettingsSection.GENERAL -> Intent(Settings.ACTION_SETTINGS)
            SettingsSection.WIFI -> Intent(Settings.ACTION_WIFI_SETTINGS)
            SettingsSection.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SettingsSection.NETWORK -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
            SettingsSection.AIRPLANE_MODE -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            SettingsSection.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            SettingsSection.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            SettingsSection.BATTERY -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            SettingsSection.STORAGE -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
            SettingsSection.APPS -> permissionChecker.buildAppSettingsIntent()
            SettingsSection.ACCESSIBILITY -> permissionChecker.buildAccessibilitySettingsIntent()
        }
        return openSettingsIntent(intent, "Opened ${section.label}.")
    }

    private fun openSettingsIntent(intent: Intent, successMessage: String): ExecutionOutcome =
        if (startActivitySafely(intent)) {
            ExecutionOutcome(CommandStatus.SUCCESS, successMessage)
        } else {
            ExecutionOutcome(CommandStatus.FAILED, "Unable to open requested settings screen.")
        }

    private fun performGlobalAction(
        label: String,
        action: (TarmsAccessibilityService) -> Boolean,
    ): ExecutionOutcome {
        val service = TarmsAccessibilityService.activeInstance
        if (service == null) {
            startActivitySafely(permissionChecker.buildAccessibilitySettingsIntent())
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Accessibility Service is disabled. Opened official Accessibility settings so you can enable T.A.R.M.S. Remote Navigation.",
                requiresUserInteraction = true,
                missingPermission = "ACCESSIBILITY_SERVICE",
            )
        }
        return if (action(service)) {
            ExecutionOutcome(CommandStatus.SUCCESS, "Executed $label.")
        } else {
            ExecutionOutcome(CommandStatus.FAILED, "System rejected $label action.")
        }
    }

    private suspend fun performGesture(
        label: String,
        dispatch: suspend (TarmsAccessibilityService) -> GestureDispatchResult,
    ): ExecutionOutcome {
        val service = TarmsAccessibilityService.activeInstance
        if (service == null) {
            startActivitySafely(permissionChecker.buildAccessibilitySettingsIntent())
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Accessibility Service is disabled. Opened official Accessibility settings so you can enable T.A.R.M.S. gestures.",
                requiresUserInteraction = true,
                missingPermission = "ACCESSIBILITY_SERVICE",
            )
        }
        return when (val result = dispatch(service)) {
            GestureDispatchResult.Completed -> ExecutionOutcome(CommandStatus.SUCCESS, "$label completed.")
            GestureDispatchResult.Cancelled -> ExecutionOutcome(CommandStatus.CANCELLED, "$label was cancelled by Android.")
            GestureDispatchResult.TimedOut -> ExecutionOutcome(CommandStatus.FAILED, "$label timed out waiting for completion callback.")
            GestureDispatchResult.Rejected -> ExecutionOutcome(CommandStatus.FAILED, "$label was rejected by Android Accessibility Service.")
            is GestureDispatchResult.InvalidParameters -> ExecutionOutcome(CommandStatus.FAILED, result.reason)
        }
    }

    private fun lockDevice(): ExecutionOutcome {
        val service = TarmsAccessibilityService.activeInstance
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && service != null) {
            if (service.performLockScreen()) {
                return ExecutionOutcome(CommandStatus.SUCCESS, "Device screen locked.")
            }
        }
        if (permissionChecker.isDeviceAdminEnabled()) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            if (dpm != null) {
                return try {
                    dpm.lockNow()
                    ExecutionOutcome(CommandStatus.SUCCESS, "Device screen locked via Device Admin.")
                } catch (_: SecurityException) {
                    ExecutionOutcome(CommandStatus.FAILED, "Device Admin lock rejected by system.")
                }
            }
        }
        startActivitySafely(permissionChecker.buildDeviceAdminIntent())
        return ExecutionOutcome(
            status = CommandStatus.WAITING_FOR_PERMISSION,
            message = "Device Lock requires Accessibility Service (Android 9+) or Device Admin (force-lock only). Opened official Android authorization screen.",
            requiresUserInteraction = true,
            missingPermission = "DEVICE_ADMIN_OR_ACCESSIBILITY",
        )
    }

    private suspend fun listInstalledApps(): ExecutionOutcome {
        val apps = appInventoryProvider.loadLauncherApps()
        if (apps.isEmpty()) {
            return ExecutionOutcome(CommandStatus.SUCCESS, "No launcher apps found.")
        }
        val names = apps.take(20).joinToString(", ") { it.appName }
        val suffix = if (apps.size > 20) " (+${apps.size - 20} more)" else ""
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = "Installed launcher apps (${apps.size}): $names$suffix",
        )
    }

    private suspend fun checkStorage(): ExecutionOutcome {
        val snap = diagnosticsProvider.captureSnapshot()
        val msg = String.format(
            Locale.US,
            "Storage: %.1f GB free / %.1f GB total.",
            snap.availableStorageGb,
            snap.totalStorageGb,
        )
        return ExecutionOutcome(CommandStatus.SUCCESS, msg)
    }

    private suspend fun checkBattery(): ExecutionOutcome {
        val snap = diagnosticsProvider.captureSnapshot()
        val charge = if (snap.isCharging) " (Charging)" else ""
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = if (snap.batteryPercent >= 0) {
                "Battery: ${snap.batteryPercent}%$charge · Health: ${snap.batteryHealth}"
            } else {
                "Battery level unavailable."
            },
        )
    }

    private suspend fun checkDiagnostics(): ExecutionOutcome {
        val snap = diagnosticsProvider.captureSnapshot()
        val msg = String.format(
            Locale.US,
            "Device: %s %s (Android %s)\nBattery: %d%%%s\nRAM: %d/%d MB used\nStorage: %.1f/%.1f GB free\nNetwork: %s",
            snap.manufacturer,
            snap.model,
            snap.androidRelease,
            snap.batteryPercent,
            if (snap.isCharging) " Charging" else "",
            snap.usedRamMb,
            snap.totalRamMb,
            snap.availableStorageGb,
            snap.totalStorageGb,
            snap.networkTransport.label,
        )
        return ExecutionOutcome(CommandStatus.SUCCESS, msg)
    }

    private fun startActivitySafely(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

    private companion object {
        val HELP_TEXT = """
            Supported T.A.R.M.S. commands (English / Bangla / Banglish):
            • Bluetooth / Wi-Fi on/off or settings (opens official panel where Android restricts direct toggles)
            • Volume 0-100%, up, down, mute, unmute (media, ringtone, notification, alarm)
            • Brightness 0-100% & Screen timeout (requires Modify System Settings)
            • Open app, App details, App permissions, List installed apps
            • Open Settings (General, Wi-Fi, Bluetooth, Network, Airplane Mode, Display, Sound, Battery, Storage, Apps, Accessibility)
            • Back, Home, Recents, Notifications, Quick Settings (requires Accessibility Service)
            • Gestures: tap x y, swipe x1 y1 x2 y2 [ms], long press x y [ms], scroll up/down/left/right
            • Lock phone (requires Accessibility Service on Android 9+ or Device Admin)
            • Screen share start/stop (always prompts official MediaProjection consent)
            • Storage, Battery, Device status diagnostics
            Privacy: SMS, Contacts, Call Logs, Photos, Files, Location, Camera, Mic, and Screen Contents are permanently blocked.
        """.trimIndent()
    }
}
