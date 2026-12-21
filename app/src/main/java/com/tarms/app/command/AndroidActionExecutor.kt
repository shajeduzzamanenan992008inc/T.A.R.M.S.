package com.tarms.app.command

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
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
        is CommandAction.SetVolume -> setMusicVolume(action.percent)
        is CommandAction.AdjustVolume -> adjustMusicVolume(action.direction)
        is CommandAction.SetBrightness -> setScreenBrightness(action.percent)
        is CommandAction.OpenApp -> launchInstalledApp(action.appQuery)
        is CommandAction.OpenSettings -> openSettingsSection(action.section)
        CommandAction.NavigateBack -> performGlobalBack()
        CommandAction.NavigateHome -> performGlobalHome()
        CommandAction.StartScreenShare -> ExecutionOutcome(
            status = CommandStatus.WAITING_FOR_PERMISSION,
            message = "Android requires your on-screen MediaProjection consent. Open T.A.R.M.S. → Support Session → Start Guided Screen Share.",
            requiresUserInteraction = true,
            missingPermission = "MediaProjection",
        )
        CommandAction.StopScreenShare -> {
            screenShareController.stopSharing("Stopped via authorized Telegram command")
            ExecutionOutcome(CommandStatus.SUCCESS, "Guided screen share stopped.")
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

    private fun setMusicVolume(percent: Int): ExecutionOutcome {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome(CommandStatus.FAILED, "AudioManager is unavailable.")
        val clamped = percent.coerceIn(0, 100)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) {
            return ExecutionOutcome(CommandStatus.FAILED, "Media volume range unavailable.")
        }
        val targetIndex = ((clamped / 100.0) * max).roundToInt().coerceIn(0, max)
        return try {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
            val actualIndex = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val actualPct = ((actualIndex * 100.0) / max).roundToInt()
            ExecutionOutcome(CommandStatus.SUCCESS, "Media volume set to $actualPct% ($actualIndex/$max).")
        } catch (e: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Volume change blocked by Do Not Disturb or system policy.",
                requiresUserInteraction = true,
                missingPermission = "Do Not Disturb policy",
            )
        }
    }

    private fun adjustMusicVolume(direction: VolumeDirection): ExecutionOutcome {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome(CommandStatus.FAILED, "AudioManager is unavailable.")
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return try {
            val flag = when (direction) {
                VolumeDirection.UP -> AudioManager.ADJUST_RAISE
                VolumeDirection.DOWN -> AudioManager.ADJUST_LOWER
                VolumeDirection.MUTE -> AudioManager.ADJUST_MUTE
            }
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, flag, 0)
            val actualIndex = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val actualPct = if (max > 0) ((actualIndex * 100.0) / max).roundToInt() else 0
            val label = when (direction) {
                VolumeDirection.UP -> "increased"
                VolumeDirection.DOWN -> "decreased"
                VolumeDirection.MUTE -> "muted"
            }
            ExecutionOutcome(CommandStatus.SUCCESS, "Media volume $label (now $actualPct%).")
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Volume adjustment blocked by Do Not Disturb or system policy.",
                requiresUserInteraction = true,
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

    private suspend fun launchInstalledApp(appQuery: String): ExecutionOutcome {
        val needle = appQuery.trim().lowercase(Locale.ROOT)
        val apps = appInventoryProvider.loadLauncherApps()
        val match = apps.firstOrNull { it.appName.lowercase(Locale.ROOT) == needle }
            ?: apps.firstOrNull { it.appName.lowercase(Locale.ROOT).contains(needle) }
            ?: apps.firstOrNull { it.packageName.lowercase(Locale.ROOT).contains(needle) }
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

    private fun openSettingsSection(section: SettingsSection): ExecutionOutcome {
        val intent = when (section) {
            SettingsSection.GENERAL -> Intent(Settings.ACTION_SETTINGS)
            SettingsSection.WIFI -> Intent(Settings.ACTION_WIFI_SETTINGS)
            SettingsSection.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SettingsSection.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            SettingsSection.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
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

    private fun performGlobalBack(): ExecutionOutcome {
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
        return if (service.performBack()) {
            ExecutionOutcome(CommandStatus.SUCCESS, "Executed Back navigation.")
        } else {
            ExecutionOutcome(CommandStatus.FAILED, "System rejected Back action.")
        }
    }

    private fun performGlobalHome(): ExecutionOutcome {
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
        return if (service.performHome()) {
            ExecutionOutcome(CommandStatus.SUCCESS, "Returned to Home screen.")
        } else {
            ExecutionOutcome(CommandStatus.FAILED, "System rejected Home action.")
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
            • Bluetooth on/off or settings (e.g., "Bluetooth on koro")
            • Wi-Fi on/off or settings (e.g., "Wi-Fi settings open koro")
            • Volume 0-100%, up, down, mute (e.g., "Volume 50% koro")
            • Brightness 0-100% (requires Modify System Settings)
            • Open app (e.g., "YouTube open koro")
            • Open Settings (General, Wi-Fi, Bluetooth, Display, Sound, Apps)
            • Back / Home (requires Accessibility Service)
            • Lock phone (requires Accessibility or Device Admin)
            • Screen share start/stop (requires on-screen MediaProjection consent)
            • Installed apps, Storage, Battery, Device status
            Privacy: SMS, Contacts, Call Logs, Photos, Files, Location, Camera, Mic, and Screen Contents are permanently blocked.
        """.trimIndent()
    }
}
