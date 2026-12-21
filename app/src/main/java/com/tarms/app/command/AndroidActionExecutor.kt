package com.tarms.app.command

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.net.URLEncoder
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
    fun setDisconnectHandler(handler: (suspend () -> Unit)?) {}
}

@Singleton
class DefaultAndroidActionExecutor @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val permissionChecker: PermissionReadinessChecker,
    private val diagnosticsProvider: DeviceDiagnosticsProvider,
    private val appInventoryProvider: AppInventoryProvider,
    private val screenShareController: ScreenShareController,
    private val packageInstallOutcomeTracker: PackageInstallOutcomeTracker,
) : AndroidActionExecutor {

    constructor(
        context: Context,
        permissionChecker: PermissionReadinessChecker,
        diagnosticsProvider: DeviceDiagnosticsProvider,
        appInventoryProvider: AppInventoryProvider,
        screenShareController: ScreenShareController,
    ) : this(
        context = context,
        permissionChecker = permissionChecker,
        diagnosticsProvider = diagnosticsProvider,
        appInventoryProvider = appInventoryProvider,
        screenShareController = screenShareController,
        packageInstallOutcomeTracker = PackageInstallOutcomeTracker(context),
    )

    @Volatile
    private var disconnectHandler: (suspend () -> Unit)? = null

    override fun setDisconnectHandler(handler: (suspend () -> Unit)?) {
        disconnectHandler = handler
    }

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
        is CommandAction.AdjustBrightness -> adjustScreenBrightness(action.direction)
        is CommandAction.SetFlashlight -> setFlashlight(action.enabled)
        is CommandAction.SetAutoRotation -> setAutoRotation(action.enabled)
        is CommandAction.SetScreenTimeout -> setScreenTimeout(action.seconds)
        is CommandAction.OpenApp -> launchInstalledApp(action.appQuery)
        is CommandAction.OpenAppDetails -> openAppDetailsSettings(action.appQuery, permissionsHint = false)
        is CommandAction.OpenAppPermissions -> openAppDetailsSettings(action.appQuery, permissionsHint = true)
        is CommandAction.SearchApps -> searchInstalledApps(action.appQuery)
        is CommandAction.OpenPlayStore -> openPlayStore(action.appQuery)
        is CommandAction.RequestUninstallApp -> requestUninstallApp(action.appQuery)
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
            val state = screenShareController.state.value
            screenShareController.stopSharing("Stopped via authorized Telegram command")
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = when {
                    state.isSharing -> "Guided screen share stopped."
                    state.isPendingStart -> "Cancelled pending screen share start."
                    else -> "Guided screen share was already off."
                },
                outcomeCode = OutcomeCodes.SUCCESS,
            )
        }
        CommandAction.LockDevice -> lockDevice()
        CommandAction.ListInstalledApps -> listInstalledApps()
        CommandAction.CheckStorage -> checkStorage()
        CommandAction.CheckBattery -> checkBattery()
        CommandAction.CheckDiagnostics -> checkDiagnostics()
        CommandAction.CheckPermissions -> checkPermissions()
        CommandAction.CheckConnectionStatus -> checkConnectionStatus()
        CommandAction.ShowCommandHistory -> ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = "Command history is tracked inside the active command pipeline.",
        )
        CommandAction.EmergencyStop -> handleEmergencyStop()
        CommandAction.RepeatLastCommand -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = "No eligible previous command available to repeat.",
        )
        CommandAction.FileOperationUnsupported -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = "Direct remote file operations are disabled to protect private storage. Use Android's system file/photo picker inside the app.",
        )
        CommandAction.Help -> ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = HELP_TEXT,
            outcomeCode = OutcomeCodes.SUCCESS,
        )
        CommandAction.Disconnect -> handleDisconnectRequest()
        is CommandAction.Ambiguous -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = action.prompt,
            requiresUserInteraction = true,
            outcomeCode = OutcomeCodes.AMBIGUOUS,
        )
        is CommandAction.Prohibited -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = "Blocked: T.A.R.M.S. does not access ${action.category}.",
            outcomeCode = OutcomeCodes.UNSUPPORTED,
        )
        is CommandAction.Unknown -> ExecutionOutcome(
            status = CommandStatus.UNSUPPORTED,
            message = action.reason,
            outcomeCode = OutcomeCodes.UNSUPPORTED,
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
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Unable to open Bluetooth settings on this device.",
                outcomeCode = OutcomeCodes.FAILED,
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
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Unable to open Wi-Fi settings on this device.",
                outcomeCode = OutcomeCodes.FAILED,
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
                outcomeCode = OutcomeCodes.SUCCESS,
            )
        }
        if (shareState.isPendingStart) {
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Guided screen share is starting and awaiting MediaProjection foreground confirmation (session ${shareState.sessionId.orEmpty().take(10)}).",
                requiresUserInteraction = true,
                missingPermission = "MediaProjection",
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        }
        return ExecutionOutcome(
            status = CommandStatus.WAITING_FOR_PERMISSION,
            message = "Android requires your on-screen MediaProjection consent for every session. Open T.A.R.M.S. → Support Session → Start Guided Screen Share.",
            requiresUserInteraction = true,
            missingPermission = "MediaProjection",
            outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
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
            ExecutionOutcome(CommandStatus.SUCCESS, "${stream.label} volume set to $actualPct% ($actualIndex/$max).", outcomeCode = OutcomeCodes.SUCCESS)
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "${stream.label} volume change blocked by Do Not Disturb or system policy.",
                requiresUserInteraction = true,
                missingPermission = "Do Not Disturb policy",
                outcomeCode = OutcomeCodes.PERMISSION_REQUIRED,
            )
        }
    }

    private fun adjustStreamVolume(stream: AudioStream, direction: VolumeDirection): ExecutionOutcome {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return ExecutionOutcome(CommandStatus.FAILED, "AudioManager is unavailable.", outcomeCode = OutcomeCodes.UNSUPPORTED)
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
            ExecutionOutcome(CommandStatus.SUCCESS, "${stream.label} volume $label (now $actualPct%).", outcomeCode = OutcomeCodes.SUCCESS)
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "${stream.label} volume adjustment blocked by Do Not Disturb or system policy.",
                requiresUserInteraction = true,
                missingPermission = "Do Not Disturb policy",
                outcomeCode = OutcomeCodes.PERMISSION_REQUIRED,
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

    private fun adjustScreenBrightness(direction: VolumeDirection): ExecutionOutcome {
        if (!permissionChecker.canWriteSettings()) {
            startActivitySafely(permissionChecker.buildWriteSettingsIntent())
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Modify System Settings permission is required for brightness. Opened official Android permission screen.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
            )
        }
        val resolver = context.contentResolver
        val currentRaw = runCatching {
            Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        }.getOrDefault(128)
        val delta = 32
        val targetRaw = when (direction) {
            VolumeDirection.UP -> (currentRaw + delta).coerceAtMost(255)
            VolumeDirection.DOWN -> (currentRaw - delta).coerceAtLeast(8)
            VolumeDirection.MUTE -> 8
            VolumeDirection.UNMUTE -> 128
        }
        return try {
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, targetRaw)
            val confirmed = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, targetRaw)
            val confirmedPct = ((confirmed * 100.0) / 255.0).roundToInt()
            val verb = when (direction) {
                VolumeDirection.UP -> "increased"
                VolumeDirection.DOWN -> "decreased"
                VolumeDirection.MUTE -> "dimmed"
                VolumeDirection.UNMUTE -> "restored"
            }
            ExecutionOutcome(CommandStatus.SUCCESS, "Brightness $verb to $confirmedPct%.")
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Brightness write denied by system.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
            )
        }
    }

    private fun setFlashlight(enabled: Boolean): ExecutionOutcome {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return ExecutionOutcome(CommandStatus.UNSUPPORTED, "Flashlight service unavailable on this device.", outcomeCode = OutcomeCodes.UNSUPPORTED)
        return try {
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                return ExecutionOutcome(CommandStatus.UNSUPPORTED, "No hardware flashlight is available on this device.", outcomeCode = OutcomeCodes.UNSUPPORTED)
            }
            cm.setTorchMode(cameraId, enabled)
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = if (enabled) "Flashlight turned ON." else "Flashlight turned OFF.",
                outcomeCode = OutcomeCodes.SUCCESS,
            )
        } catch (_: CameraAccessException) {
            ExecutionOutcome(CommandStatus.FAILED, "Flashlight is currently in use or unavailable.", outcomeCode = OutcomeCodes.FAILED)
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "System denied flashlight access.",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.PERMISSION_REQUIRED,
            )
        } catch (e: Exception) {
            ExecutionOutcome(CommandStatus.FAILED, e.message ?: "Unable to toggle flashlight.", outcomeCode = OutcomeCodes.FAILED)
        }
    }

    private fun setAutoRotation(enabled: Boolean): ExecutionOutcome {
        if (!permissionChecker.canWriteSettings()) {
            startActivitySafely(permissionChecker.buildWriteSettingsIntent())
            return ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Modify System Settings permission is required for auto-rotation. Opened official Android permission screen.",
                requiresUserInteraction = true,
                missingPermission = "WRITE_SETTINGS",
            )
        }
        val target = if (enabled) 1 else 0
        return try {
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, target)
            val confirmed = Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, target)
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = if (confirmed == 1) "Auto-rotation enabled." else "Auto-rotation disabled.",
            )
        } catch (_: SecurityException) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Auto-rotation change denied by system.",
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

    private fun resolveAlias(raw: String): String {
        val lower = raw.trim().lowercase(Locale.ROOT)
        return EXECUTOR_APP_ALIASES[lower] ?: lower
    }

    private suspend fun findMatchingApps(appQuery: String): List<com.tarms.app.domain.model.InstalledAppInfo> {
        val apps = appInventoryProvider.loadLauncherApps()
        val rawNeedle = appQuery.trim().lowercase(Locale.ROOT)
        if (rawNeedle.isEmpty()) return emptyList()
        val needle = resolveAlias(rawNeedle)
        val compactNeedle = needle.replace(" ", "")
        val queryTokens = needle.split(' ').filter { it.length >= 2 }

        return apps.mapNotNull { app ->
            val lowerName = app.appName.lowercase(Locale.ROOT)
            val compactName = lowerName.replace(" ", "")
            val lowerPkg = app.packageName.lowercase(Locale.ROOT)
            val score = when {
                lowerName == needle || lowerName == rawNeedle -> 0
                compactName == compactNeedle -> 1
                lowerName.startsWith(needle) || lowerName.startsWith(rawNeedle) -> 2
                lowerName.contains(needle) || lowerName.contains(rawNeedle) -> 3
                compactNeedle.length >= 3 && compactName.contains(compactNeedle) -> 4
                lowerPkg.contains(compactNeedle) -> 5
                queryTokens.isNotEmpty() && queryTokens.all { lowerName.contains(it) || lowerPkg.contains(it) } -> 6
                else -> return@mapNotNull null
            }
            score to app
        }
            .sortedWith(compareBy({ it.first }, { it.second.appName.lowercase(Locale.ROOT) }))
            .map { it.second }
    }

    private suspend fun findInstalledApp(appQuery: String) =
        findMatchingApps(appQuery).firstOrNull()

    private suspend fun launchInstalledApp(appQuery: String): ExecutionOutcome {
        val matches = findMatchingApps(appQuery)
        if (matches.isEmpty()) {
            return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "App '$appQuery' was not found among installed launcher apps. Try 'play store $appQuery' to search Play Store.",
                outcomeCode = OutcomeCodes.NOT_FOUND,
            )
        }
        val needle = resolveAlias(appQuery)
        val exactMatch = matches.firstOrNull { it.appName.equals(needle, ignoreCase = true) }
        if (exactMatch == null && matches.size > 1) {
            val options = matches.take(6).joinToString(", ") { "${it.appName} (${it.packageName})" }
            return ExecutionOutcome(
                status = CommandStatus.UNSUPPORTED,
                message = "Multiple installed apps match '$appQuery': $options. Please specify the exact app name.",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.AMBIGUOUS,
            )
        }
        val match = exactMatch ?: matches.first()
        val launchIntent = context.packageManager.getLaunchIntentForPackage(match.packageName)
            ?: return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "${match.appName} does not have a launchable activity.",
                outcomeCode = OutcomeCodes.UNSUPPORTED,
            )
        return if (startActivitySafely(launchIntent)) {
            ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = "Opened ${match.appName}.",
                outcomeCode = OutcomeCodes.SUCCESS,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Android blocked launching ${match.appName} from the current state.",
                outcomeCode = OutcomeCodes.FAILED,
            )
        }
    }

    private suspend fun openAppDetailsSettings(appQuery: String, permissionsHint: Boolean): ExecutionOutcome {
        val match = findInstalledApp(appQuery)
            ?: return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "App '$appQuery' was not found among installed launcher apps.",
                outcomeCode = OutcomeCodes.NOT_FOUND,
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

    private suspend fun searchInstalledApps(appQuery: String): ExecutionOutcome {
        val needle = appQuery.trim()
        if (needle.isEmpty()) {
            return ExecutionOutcome(
                status = CommandStatus.UNSUPPORTED,
                message = "Specify an app name to search, e.g., 'youtube khuje dao'.",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.AMBIGUOUS,
            )
        }
        val matches = findMatchingApps(needle)
        if (matches.isEmpty()) {
            return ExecutionOutcome(
                status = CommandStatus.SUCCESS,
                message = "No installed launcher app found matching '$needle'. It is not currently installed — try 'play store $needle' to search Play Store.",
                outcomeCode = OutcomeCodes.NOT_FOUND,
            )
        }
        val lines = matches.take(15).joinToString("\n") {
            val tag = if (it.isSystemApp) " [system]" else ""
            "• ${it.appName}$tag (${it.packageName} v${it.versionName})"
        }
        val suffix = if (matches.size > 15) "\n… and ${matches.size - 15} more." else ""
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = "Found ${matches.size} installed app(s) matching '$needle':\n$lines$suffix",
            outcomeCode = OutcomeCodes.SUCCESS,
        )
    }

    private suspend fun openPlayStore(appQuery: String): ExecutionOutcome {
        val trimmed = appQuery.trim()
        val pm = context.packageManager
        val playStoreLaunch = pm.getLaunchIntentForPackage("com.android.vending")
        val hasPlayStore = playStoreLaunch != null

        if (trimmed.isEmpty()) {
            val targetIntent = playStoreLaunch
                ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store"))
            return if (startActivitySafely(targetIntent)) {
                val via = if (hasPlayStore) "Google Play Store" else "web browser (Play Store app not installed)"
                ExecutionOutcome(
                    status = CommandStatus.WAITING_FOR_PERMISSION,
                    message = "Opened $via. Install apps manually on device — silent installs are prohibited by Android.",
                    requiresUserInteraction = true,
                    outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
                )
            } else {
                ExecutionOutcome(
                    status = CommandStatus.FAILED,
                    message = "Google Play Store and browser fallback are unavailable on this device.",
                    outcomeCode = OutcomeCodes.UNSUPPORTED,
                )
            }
        }

        if (trimmed.length > 60 || trimmed.any { it.isISOControl() }) {
            return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Invalid app name for Play Store search.",
                outcomeCode = OutcomeCodes.FAILED,
            )
        }

        val resolvedQuery = resolveAlias(trimmed)
        val installedMatch = findInstalledApp(resolvedQuery)
        val encoded = URLEncoder.encode(resolvedQuery, Charsets.UTF_8.name())
        val marketIntent = if (installedMatch != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${installedMatch.packageName}")).apply {
                if (hasPlayStore) setPackage("com.android.vending")
            }
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$encoded&c=apps")).apply {
                if (hasPlayStore) setPackage("com.android.vending")
            }
        }
        val webFallback = if (installedMatch != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${installedMatch.packageName}"))
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$encoded&c=apps"))
        }

        val openedMarket = hasPlayStore && startActivitySafely(marketIntent)
        val openedWeb = !openedMarket && startActivitySafely(webFallback)
        return if (openedMarket || openedWeb) {
            val label = installedMatch?.appName ?: resolvedQuery
            packageInstallOutcomeTracker.trackPendingInstall(
                queryOrLabel = label,
                expectedPackageName = installedMatch?.packageName,
            )
            val channelNote = if (openedMarket) {
                "Opened Google Play Store"
            } else {
                "Play Store app was unavailable — opened Play Store web page in browser"
            }
            val installStateNote = if (installedMatch != null) {
                "$label is already installed (${installedMatch.packageName}). Opened its listing for update or review."
            } else {
                "Not yet installed. Confirm installation manually on the device; T.A.R.M.S. will report completion only after Android confirms installation."
            }
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "$channelNote for '$label'. $installStateNote",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Unable to open Play Store or browser fallback for '$resolvedQuery'. Check that Play Store or a web browser is installed.",
                outcomeCode = OutcomeCodes.NETWORK_ERROR,
            )
        }
    }

    private suspend fun requestUninstallApp(appQuery: String): ExecutionOutcome {
        val matches = findMatchingApps(appQuery)
        if (matches.isEmpty()) {
            return ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "App '$appQuery' was not found among installed launcher apps — nothing to uninstall.",
                outcomeCode = OutcomeCodes.NOT_FOUND,
            )
        }
        val needle = resolveAlias(appQuery)
        val exactMatch = matches.firstOrNull {
            it.appName.equals(needle, ignoreCase = true) ||
                it.packageName.equals(needle, ignoreCase = true)
        }
        if (exactMatch == null && matches.size > 1) {
            val options = matches.take(6).joinToString("\n") { "• ${it.appName} (${it.packageName})" }
            return ExecutionOutcome(
                status = CommandStatus.UNSUPPORTED,
                message = "Multiple installed apps match '$appQuery':\n$options\nPlease specify the exact app name or package name before opening the uninstall dialog.",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.AMBIGUOUS,
            )
        }
        val match = exactMatch ?: matches.first()
        if (match.isSystemApp) {
            startActivitySafely(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", match.packageName, null),
                ),
            )
            return ExecutionOutcome(
                status = CommandStatus.UNSUPPORTED,
                message = "${match.appName} is a system app and cannot be completely uninstalled by Android. Opened App Info so you can review or disable it manually.",
                requiresUserInteraction = true,
                outcomeCode = OutcomeCodes.UNSUPPORTED,
            )
        }
        val deleteIntent = Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts("package", match.packageName, null),
        )
        return if (startActivitySafely(deleteIntent)) {
            packageInstallOutcomeTracker.trackPendingUninstall(
                packageName = match.packageName,
                appLabel = match.appName,
            )
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Opened Android's official uninstall confirmation dialog for ${match.appName} (${match.packageName}). Not uninstalled yet — confirm or cancel physically on the device; T.A.R.M.S. will notify once Android confirms removal.",
                requiresUserInteraction = true,
                missingPermission = "OWNER_UNINSTALL_CONFIRMATION",
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "System uninstaller could not be opened for ${match.appName}.",
                outcomeCode = OutcomeCodes.FAILED,
            )
        }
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
            SettingsSection.MOBILE_DATA -> Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)
            SettingsSection.HOTSPOT -> Intent().setClassName(
                "com.android.settings",
                "com.android.settings.TetherSettings",
            )
            SettingsSection.DND -> Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)
            SettingsSection.DARK_MODE -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
        }
        val opened = startActivitySafely(intent) || when (section) {
            SettingsSection.MOBILE_DATA, SettingsSection.HOTSPOT -> startActivitySafely(Intent(Settings.ACTION_WIRELESS_SETTINGS))
            SettingsSection.DND -> startActivitySafely(Intent(Settings.ACTION_SOUND_SETTINGS))
            else -> false
        }
        return if (opened) {
            val extra = when (section) {
                SettingsSection.AIRPLANE_MODE -> " Toggle Airplane Mode manually on screen — Android restricts direct switching by apps."
                SettingsSection.DARK_MODE -> " Android does not allow apps to silently switch system-wide dark mode; please toggle it on screen."
                SettingsSection.HOTSPOT -> " Toggle Hotspot manually on screen."
                SettingsSection.MOBILE_DATA -> " Toggle Mobile Data manually on screen."
                SettingsSection.DND -> " Adjust Do Not Disturb settings manually on screen."
                else -> ""
            }
            val requiresManualToggle = section in setOf(
                SettingsSection.DARK_MODE,
                SettingsSection.HOTSPOT,
                SettingsSection.MOBILE_DATA,
                SettingsSection.DND,
            )
            ExecutionOutcome(
                status = if (requiresManualToggle) CommandStatus.WAITING_FOR_PERMISSION else CommandStatus.SUCCESS,
                message = "Opened ${section.label}.$extra",
                requiresUserInteraction = extra.isNotEmpty(),
                outcomeCode = if (requiresManualToggle) OutcomeCodes.OWNER_ACTION_REQUIRED else OutcomeCodes.SUCCESS,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.FAILED,
                message = "Unable to open requested settings screen.",
                outcomeCode = OutcomeCodes.FAILED,
            )
        }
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
            GestureDispatchResult.Completed -> ExecutionOutcome(CommandStatus.SUCCESS, "$label completed.", outcomeCode = OutcomeCodes.SUCCESS)
            GestureDispatchResult.Cancelled -> ExecutionOutcome(CommandStatus.CANCELLED, "$label was cancelled by Android.", outcomeCode = OutcomeCodes.USER_CANCELLED)
            GestureDispatchResult.TimedOut -> ExecutionOutcome(CommandStatus.FAILED, "$label timed out waiting for completion callback.", outcomeCode = OutcomeCodes.TIMEOUT)
            GestureDispatchResult.Rejected -> ExecutionOutcome(CommandStatus.FAILED, "$label was rejected by Android Accessibility Service.", outcomeCode = OutcomeCodes.FAILED)
            is GestureDispatchResult.InvalidParameters -> ExecutionOutcome(CommandStatus.FAILED, result.reason, outcomeCode = OutcomeCodes.FAILED)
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
        val temp = if (snap.batteryTemperatureCelsius > 0.0) {
            String.format(Locale.US, " · Temp: %.1f°C", snap.batteryTemperatureCelsius)
        } else {
            ""
        }
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = if (snap.batteryPercent >= 0) {
                "Battery: ${snap.batteryPercent}%$charge · Health: ${snap.batteryHealth}$temp"
            } else {
                "Battery level unavailable."
            },
        )
    }

    private suspend fun checkDiagnostics(): ExecutionOutcome {
        val snap = diagnosticsProvider.captureSnapshot()
        val perms = permissionChecker.snapshot()
        val shareState = screenShareStatusLabel()
        val tempText = if (snap.batteryTemperatureCelsius > 0.0) {
            String.format(Locale.US, " (%.1f°C)", snap.batteryTemperatureCelsius)
        } else {
            ""
        }
        val netFlags = buildList {
            if (snap.isNetworkValidated) add("validated")
            if (snap.isNetworkMetered) add("metered")
        }.joinToString(", ").let { if (it.isEmpty()) "" else " [$it]" }
        val uptimeMinutes = (snap.uptimeMs / 60_000L).coerceAtLeast(0L)
        val msg = String.format(
            Locale.US,
            "Device: %s %s (Android %s, SDK %d)\nBattery: %d%%%s%s · %s\nRAM: %d/%d MB used\nStorage: %.1f/%.1f GB free\nNetwork: %s%s\nUptime: %d min\nPermissions: %d/%d ready · Accessibility: %s · Screen Share: %s",
            snap.manufacturer,
            snap.model,
            snap.androidRelease,
            snap.sdkInt,
            snap.batteryPercent,
            if (snap.isCharging) " Charging" else "",
            tempText,
            snap.batteryHealth,
            snap.usedRamMb,
            snap.totalRamMb,
            snap.availableStorageGb,
            snap.totalStorageGb,
            snap.networkTransport.label,
            netFlags,
            uptimeMinutes,
            perms.readyCount,
            perms.totalControlChecks,
            if (perms.accessibilityEnabled) "ON" else "OFF",
            shareState,
        )
        return ExecutionOutcome(CommandStatus.SUCCESS, msg, outcomeCode = OutcomeCodes.SUCCESS)
    }

    private fun checkPermissions(): ExecutionOutcome {
        val perms = permissionChecker.snapshot()
        val lines = perms.featureReadiness().joinToString("\n") {
            val icon = if (it.isReady) "READY" else "MANUAL"
            "• [$icon] ${it.title}: ${it.statusDetail}"
        }
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = "Permission readiness (${perms.readyCount}/${perms.totalControlChecks} optional controls enabled):\n$lines",
            outcomeCode = OutcomeCodes.SUCCESS,
        )
    }

    private fun checkConnectionStatus(): ExecutionOutcome {
        val transport = diagnosticsProvider.currentNetworkTransport()
        val shareState = screenShareStatusLabel()
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = "T.A.R.M.S. bot is ONLINE via direct HTTPS.\nNetwork: ${transport.label} · Screen Share: $shareState",
            outcomeCode = OutcomeCodes.SUCCESS,
        )
    }

    private fun handleEmergencyStop(): ExecutionOutcome {
        val state = screenShareController.state.value
        val wasActiveOrPending = state.isSharing || state.isPendingStart
        if (wasActiveOrPending) {
            screenShareController.stopSharing("Emergency stop via authorized Telegram command")
        }
        return ExecutionOutcome(
            status = CommandStatus.SUCCESS,
            message = if (wasActiveOrPending) {
                "Emergency stop executed: active/pending screen share stopped and repeat command context cleared."
            } else {
                "Emergency stop executed: repeat command context cleared (no active screen share running)."
            },
            outcomeCode = OutcomeCodes.SUCCESS,
        )
    }

    private fun handleDisconnectRequest(): ExecutionOutcome {
        return if (disconnectHandler != null) {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "Disconnect requires explicit confirmation. Open T.A.R.M.S. → Telegram Setup and tap Disconnect (or confirm inside the app) to unlink this bot safely.",
                requiresUserInteraction = true,
                missingPermission = "OWNER_DISCONNECT_CONFIRMATION",
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        } else {
            ExecutionOutcome(
                status = CommandStatus.WAITING_FOR_PERMISSION,
                message = "To disconnect T.A.R.M.S. safely, open T.A.R.M.S. → Telegram Setup and tap Disconnect on the device.",
                requiresUserInteraction = true,
                missingPermission = "OWNER_DISCONNECT_CONFIRMATION",
                outcomeCode = OutcomeCodes.OWNER_ACTION_REQUIRED,
            )
        }
    }

    private fun screenShareStatusLabel(): String {
        val s = screenShareController.state.value
        return when {
            s.isSharing -> "Active"
            s.isPendingStart -> "Starting"
            else -> "Off"
        }
    }

    private fun startActivitySafely(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }

    private companion object {
        val EXECUTOR_APP_ALIASES = mapOf(
            "yt" to "youtube",
            "youtub" to "youtube",
            "yotube" to "youtube",
            "utube" to "youtube",
            "fb" to "facebook",
            "facbook" to "facebook",
            "wa" to "whatsapp",
            "whatsap" to "whatsapp",
            "watsapp" to "whatsapp",
            "ig" to "instagram",
            "insta" to "instagram",
            "instgram" to "instagram",
            "tg" to "telegram",
            "telegran" to "telegram",
            "gm" to "gmail",
            "gmal" to "gmail",
            "chrom" to "chrome",
            "calc" to "calculator",
            "calcultor" to "calculator",
            "calculater" to "calculator",
            "cal" to "calendar",
            "playstore" to "play store",
            "map" to "maps",
        )

        val HELP_TEXT = """
            Supported T.A.R.M.S. commands (English / Bangla / Banglish):
            • Bluetooth / Wi-Fi on/off or settings (opens official panel where Android restricts direct toggles)
            • Flashlight / Torch: 'torch jalao', 'alo bondho koro', 'flashlight on/off'
            • Volume 0-100%, full/half/min, up, down, mute, unmute (media, ringtone, notification, alarm)
            • Brightness 0-100%, up/down/dim, 'brightnes komao', Auto-rotate on/off, Screen timeout
            • Apps: 'yt open koro', 'youtube khuje dao', 'play store e whatsapp install', 'facebook uninstall korte chai', App details/permissions, List apps
            • Settings: General, Wi-Fi, Bluetooth, Network, Airplane Mode, Mobile Data, Hotspot, DND, Dark Mode, Display, Sound, Battery, Storage, Apps, Accessibility
            • Navigation & Gestures (requires Accessibility): Back, Home, Recents, Notifications, Quick Settings, tap x y, swipe, long press, scroll
            • Lock phone (requires Accessibility on Android 9+ or Device Admin)
            • Screen share start/stop (always prompts official MediaProjection consent)
            • Monitoring & Safety: 'phone er obostha bolo', battery, storage, permission status, connection status, history, 'ager command abar koro', emergency stop
            Privacy: SMS, Contacts, Call Logs, Photos, Files, Location, Camera, Mic, and Screen Contents are permanently blocked.
        """.trimIndent()
    }
}
