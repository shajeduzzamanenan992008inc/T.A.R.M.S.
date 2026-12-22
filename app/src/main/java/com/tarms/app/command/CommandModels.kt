package com.tarms.app.command

enum class CommandStatus {
    RECEIVED,
    TRANSLATING,
    VALIDATING,
    WAITING_FOR_PERMISSION,
    EXECUTING,
    SUCCESS,
    FAILED,
    UNSUPPORTED,
    CANCELLED,
}

enum class VolumeDirection {
    UP,
    DOWN,
    MUTE,
    UNMUTE,
}

enum class AudioStream(val label: String) {
    MEDIA("Media"),
    RINGTONE("Ringtone"),
    NOTIFICATION("Notification"),
    ALARM("Alarm"),
}

enum class ScrollDirection(val label: String) {
    UP("up"),
    DOWN("down"),
    LEFT("left"),
    RIGHT("right"),
}

enum class SettingsSection(val label: String) {
    GENERAL("Settings"),
    WIFI("Wi-Fi Settings"),
    BLUETOOTH("Bluetooth Settings"),
    NETWORK("Network Settings"),
    AIRPLANE_MODE("Airplane Mode Settings"),
    DISPLAY("Display Settings"),
    SOUND("Sound Settings"),
    BATTERY("Battery Settings"),
    STORAGE("Storage Settings"),
    APPS("App Settings"),
    ACCESSIBILITY("Accessibility Settings"),
    MOBILE_DATA("Mobile Data Settings"),
    HOTSPOT("Hotspot & Tethering Settings"),
    DND("Do Not Disturb Settings"),
    DARK_MODE("Dark Mode / Display Settings"),
    LOCATION("Location / GPS Settings"),
    NFC("NFC Settings"),
    DATA_SAVER("Data Saver Settings"),
    NIGHT_LIGHT("Night Light / Eye Comfort Settings"),
    VPN("VPN Settings"),
    CAST("Cast / Screen Mirroring Settings"),
    AUTO_SYNC("Auto Sync / Accounts Settings"),
}

enum class DeviceMode(val label: String, val directToggleSupported: Boolean) {
    WIFI("Wi-Fi", false),
    BLUETOOTH("Bluetooth", false),
    FLASHLIGHT("Flashlight", true),
    BATTERY_SAVER("Battery Saver", false),
    AIRPLANE_MODE("Airplane Mode", false),
    MOBILE_DATA("Mobile Data", false),
    HOTSPOT("Hotspot & Tethering", false),
    DND("Do Not Disturb", true),
    SILENT("Silent Mode", true),
    VIBRATE("Vibrate Mode", true),
    NORMAL_RINGER("Normal Ring Mode", true),
    DARK_MODE("Dark Mode", false),
    AUTO_ROTATE("Auto-Rotate", true),
    LOCATION("Location / GPS", false),
    NFC("NFC", false),
    DATA_SAVER("Data Saver", false),
    NIGHT_LIGHT("Night Light / Eye Comfort", false),
    VPN("VPN", false),
    CAST("Cast / Screen Mirror", false),
    AUTO_SYNC("Auto Sync", false),
}

enum class MediaControlCommand(val label: String) {
    PLAY("Play"),
    PAUSE("Pause"),
    PLAY_PAUSE("Play / Pause"),
    NEXT("Next Video / Track"),
    PREVIOUS("Previous Video / Track"),
    FAST_FORWARD("Fast Forward"),
    REWIND("Rewind"),
    STOP("Stop"),
    NEXT_REEL("Next Reel / Short"),
    PREVIOUS_REEL("Previous Reel / Short"),
}

enum class SocialActionType(val label: String) {
    SUBSCRIBE("Subscribe"),
    UNSUBSCRIBE("Unsubscribe"),
    LIKE("Like"),
    DISLIKE("Dislike"),
    COMMENT("Comment"),
}

sealed interface CommandAction {
    val actionName: String

    data class SetBluetooth(val enabled: Boolean) : CommandAction {
        override val actionName: String = "SET_BLUETOOTH"
    }

    data object OpenBluetoothSettings : CommandAction {
        override val actionName: String = "OPEN_BLUETOOTH_SETTINGS"
    }

    data class SetWifi(val enabled: Boolean) : CommandAction {
        override val actionName: String = "SET_WIFI"
    }

    data object OpenWifiSettings : CommandAction {
        override val actionName: String = "OPEN_WIFI_SETTINGS"
    }

    data class SetVolume(val percent: Int) : CommandAction {
        override val actionName: String = "SET_VOLUME"
    }

    data class AdjustVolume(val direction: VolumeDirection) : CommandAction {
        override val actionName: String = "ADJUST_VOLUME"
    }

    data class SetStreamVolume(val stream: AudioStream, val percent: Int) : CommandAction {
        override val actionName: String = "SET_STREAM_VOLUME"
    }

    data class AdjustStreamVolume(val stream: AudioStream, val direction: VolumeDirection) : CommandAction {
        override val actionName: String = "ADJUST_STREAM_VOLUME"
    }

    data class SetBrightness(val percent: Int) : CommandAction {
        override val actionName: String = "SET_BRIGHTNESS"
    }

    data class AdjustBrightness(val direction: VolumeDirection) : CommandAction {
        override val actionName: String = "ADJUST_BRIGHTNESS"
    }

    data class SetFlashlight(val enabled: Boolean) : CommandAction {
        override val actionName: String = "SET_FLASHLIGHT"
    }

    data class SetAutoRotation(val enabled: Boolean) : CommandAction {
        override val actionName: String = "SET_AUTO_ROTATION"
    }

    data class SetScreenTimeout(val seconds: Int) : CommandAction {
        override val actionName: String = "SET_SCREEN_TIMEOUT"
    }

    data class SetDeviceMode(val mode: DeviceMode, val enabled: Boolean) : CommandAction {
        override val actionName: String = "SET_DEVICE_MODE"
    }

    data object CheckAllModes : CommandAction {
        override val actionName: String = "CHECK_ALL_MODES"
    }

    data class OpenApp(val appQuery: String) : CommandAction {
        override val actionName: String = "OPEN_APP"
    }

    data class OpenAppDetails(val appQuery: String) : CommandAction {
        override val actionName: String = "OPEN_APP_DETAILS"
    }

    data class OpenAppPermissions(val appQuery: String) : CommandAction {
        override val actionName: String = "OPEN_APP_PERMISSIONS"
    }

    data class SearchApps(val appQuery: String) : CommandAction {
        override val actionName: String = "SEARCH_APPS"
    }

    data class OpenAppAndSearch(val appQuery: String, val searchQuery: String) : CommandAction {
        override val actionName: String = "OPEN_APP_AND_SEARCH"
    }

    data class OpenUrl(val url: String) : CommandAction {
        override val actionName: String = "OPEN_URL"
    }

    data class MediaControl(val command: MediaControlCommand) : CommandAction {
        override val actionName: String = "MEDIA_CONTROL"
    }

    data class SocialPlatformAction(
        val action: SocialActionType,
        val targetUrl: String? = null,
        val targetQuery: String? = null,
        val commentText: String? = null,
    ) : CommandAction {
        override val actionName: String = "SOCIAL_PLATFORM_ACTION"
    }

    data class OpenPlayStore(val appQuery: String) : CommandAction {
        override val actionName: String = "OPEN_PLAY_STORE"
    }

    data class RequestUninstallApp(val appQuery: String) : CommandAction {
        override val actionName: String = "REQUEST_UNINSTALL_APP"
    }

    data class OpenSettings(val section: SettingsSection) : CommandAction {
        override val actionName: String = "OPEN_SETTINGS"
    }

    data object NavigateBack : CommandAction {
        override val actionName: String = "NAVIGATE_BACK"
    }

    data object NavigateHome : CommandAction {
        override val actionName: String = "NAVIGATE_HOME"
    }

    data object NavigateRecents : CommandAction {
        override val actionName: String = "NAVIGATE_RECENTS"
    }

    data object OpenNotifications : CommandAction {
        override val actionName: String = "OPEN_NOTIFICATIONS"
    }

    data object OpenQuickSettings : CommandAction {
        override val actionName: String = "OPEN_QUICK_SETTINGS"
    }

    data class GestureTap(val x: Int, val y: Int) : CommandAction {
        override val actionName: String = "GESTURE_TAP"
    }

    data class GestureSwipe(
        val x1: Int,
        val y1: Int,
        val x2: Int,
        val y2: Int,
        val durationMs: Long = 350L,
    ) : CommandAction {
        override val actionName: String = "GESTURE_SWIPE"
    }

    data class GestureLongPress(
        val x: Int,
        val y: Int,
        val durationMs: Long = 700L,
    ) : CommandAction {
        override val actionName: String = "GESTURE_LONG_PRESS"
    }

    data class GestureScroll(val direction: ScrollDirection) : CommandAction {
        override val actionName: String = "GESTURE_SCROLL"
    }

    data class UiElementInteractionUnsupported(val reason: String) : CommandAction {
        override val actionName: String = "UI_ELEMENT_INTERACTION"
    }

    data object StartScreenShare : CommandAction {
        override val actionName: String = "START_SCREEN_SHARE"
    }

    data object StopScreenShare : CommandAction {
        override val actionName: String = "STOP_SCREEN_SHARE"
    }

    data object LockDevice : CommandAction {
        override val actionName: String = "LOCK_DEVICE"
    }

    data class MakePhoneCall(val phoneNumber: String) : CommandAction {
        override val actionName: String = "MAKE_PHONE_CALL"
    }

    data object EndPhoneCall : CommandAction {
        override val actionName: String = "END_PHONE_CALL"
    }

    data object ListInstalledApps : CommandAction {
        override val actionName: String = "LIST_INSTALLED_APPS"
    }

    data object CheckStorage : CommandAction {
        override val actionName: String = "CHECK_STORAGE"
    }

    data object CheckBattery : CommandAction {
        override val actionName: String = "CHECK_BATTERY"
    }

    data object CheckDiagnostics : CommandAction {
        override val actionName: String = "CHECK_DIAGNOSTICS"
    }

    data object CheckPermissions : CommandAction {
        override val actionName: String = "CHECK_PERMISSIONS"
    }

    data object CheckConnectionStatus : CommandAction {
        override val actionName: String = "CHECK_CONNECTION_STATUS"
    }

    data object ShowCommandHistory : CommandAction {
        override val actionName: String = "SHOW_COMMAND_HISTORY"
    }

    data object EmergencyStop : CommandAction {
        override val actionName: String = "EMERGENCY_STOP"
    }

    data object RepeatLastCommand : CommandAction {
        override val actionName: String = "REPEAT_LAST_COMMAND"
    }

    data object FileOperationUnsupported : CommandAction {
        override val actionName: String = "FILE_OPERATION"
    }

    data object Help : CommandAction {
        override val actionName: String = "HELP"
    }

    data object Disconnect : CommandAction {
        override val actionName: String = "DISCONNECT"
    }

    data class Ambiguous(val prompt: String) : CommandAction {
        override val actionName: String = "AMBIGUOUS"
    }

    data class Prohibited(val category: String) : CommandAction {
        override val actionName: String = "PROHIBITED"
    }

    data class Unknown(val reason: String) : CommandAction {
        override val actionName: String = "UNKNOWN"
    }
}

data class TranslatedCommand(
    val action: CommandAction,
    val confidence: Float,
    val translatorEngine: String = "local-deterministic-v3",
    val requiresConfirmation: Boolean = false,
) {
    /**
     * Strict structured JSON projection containing only the validated intent,
     * typed parameters, confidence score, and confirmation flag.
     */
    fun toStructuredJson(): String {
        val paramsJson = action.toParametersJson()
        val intentName = when (val a = action) {
            is CommandAction.SetBluetooth -> if (a.enabled) "BLUETOOTH_ON" else "BLUETOOTH_OFF"
            is CommandAction.SetWifi -> if (a.enabled) "WIFI_ON" else "WIFI_OFF"
            is CommandAction.SetFlashlight -> if (a.enabled) "FLASHLIGHT_ON" else "FLASHLIGHT_OFF"
            is CommandAction.SetAutoRotation -> if (a.enabled) "AUTO_ROTATION_ON" else "AUTO_ROTATION_OFF"
            else -> a.actionName
        }
        val roundedConfidence = ((confidence.coerceIn(0f, 1f) * 100).toInt() / 100.0)
        return """{"intent":"${jsonEscape(intentName)}","parameters":$paramsJson,"confidence":$roundedConfidence,"requires_confirmation":$requiresConfirmation}"""
    }

    private fun CommandAction.toParametersJson(): String = when (this) {
        is CommandAction.SetVolume -> """{"percent":$percent}"""
        is CommandAction.AdjustVolume -> """{"direction":"${direction.name}"}"""
        is CommandAction.SetStreamVolume -> """{"stream":"${stream.name}","percent":$percent}"""
        is CommandAction.AdjustStreamVolume -> """{"stream":"${stream.name}","direction":"${direction.name}"}"""
        is CommandAction.SetBrightness -> """{"percent":$percent}"""
        is CommandAction.AdjustBrightness -> """{"direction":"${direction.name}"}"""
        is CommandAction.SetScreenTimeout -> """{"seconds":$seconds}"""
        is CommandAction.SetDeviceMode -> """{"mode":"${mode.name}","enabled":$enabled}"""
        is CommandAction.OpenApp -> """{"app":"${jsonEscape(appQuery)}"}"""
        is CommandAction.OpenAppDetails -> """{"app":"${jsonEscape(appQuery)}"}"""
        is CommandAction.OpenAppPermissions -> """{"app":"${jsonEscape(appQuery)}"}"""
        is CommandAction.SearchApps -> """{"query":"${jsonEscape(appQuery)}"}"""
        is CommandAction.OpenAppAndSearch -> """{"app":"${jsonEscape(appQuery)}","query":"${jsonEscape(searchQuery)}"}"""
        is CommandAction.OpenUrl -> """{"url":"${jsonEscape(url)}"}"""
        is CommandAction.MediaControl -> """{"command":"${command.name}"}"""
        is CommandAction.SocialPlatformAction -> buildString {
            append("""{"action":"${action.name}"""")
            if (!targetUrl.isNullOrBlank()) append(""","url":"${jsonEscape(targetUrl)}"""")
            if (!targetQuery.isNullOrBlank()) append(""","query":"${jsonEscape(targetQuery)}"""")
            if (!commentText.isNullOrBlank()) append(""","comment":"${jsonEscape(commentText)}"""")
            append("}")
        }
        is CommandAction.OpenPlayStore -> """{"app":"${jsonEscape(appQuery)}"}"""
        is CommandAction.RequestUninstallApp -> """{"app":"${jsonEscape(appQuery)}"}"""
        is CommandAction.OpenSettings -> """{"section":"${section.name}"}"""
        is CommandAction.GestureTap -> """{"x":$x,"y":$y}"""
        is CommandAction.GestureLongPress -> """{"x":$x,"y":$y,"duration_ms":$durationMs}"""
        is CommandAction.GestureSwipe -> """{"x1":$x1,"y1":$y1,"x2":$x2,"y2":$y2,"duration_ms":$durationMs}"""
        is CommandAction.GestureScroll -> """{"direction":"${direction.name}"}"""
        is CommandAction.MakePhoneCall -> """{"phone_number":"${jsonEscape(phoneNumber)}"}"""
        is CommandAction.Prohibited -> """{"category":"${jsonEscape(category)}"}"""
        is CommandAction.Ambiguous -> """{"prompt":"${jsonEscape(prompt)}"}"""
        is CommandAction.Unknown -> """{"reason":"${jsonEscape(reason)}"}"""
        is CommandAction.UiElementInteractionUnsupported -> """{"reason":"${jsonEscape(reason)}"}"""
        else -> "{}"
    }

    private fun jsonEscape(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }
}

data class IncomingTelegramCommand(
    val commandId: String,
    val telegramUpdateId: Long? = null,
    val senderChatId: String,
    val text: String,
    val receivedAtEpochMs: Long,
)

object OutcomeCodes {
    const val SUCCESS = "SUCCESS"
    const val FAILED = "FAILED"
    const val UNSUPPORTED = "UNSUPPORTED"
    const val PERMISSION_REQUIRED = "PERMISSION_REQUIRED"
    const val OWNER_ACTION_REQUIRED = "OWNER_ACTION_REQUIRED"
    const val USER_CANCELLED = "USER_CANCELLED"
    const val NOT_FOUND = "NOT_FOUND"
    const val AMBIGUOUS = "AMBIGUOUS"
    const val NETWORK_ERROR = "NETWORK_ERROR"
    const val TIMEOUT = "TIMEOUT"
}

data class ExecutionOutcome(
    val status: CommandStatus,
    val message: String,
    val requiresUserInteraction: Boolean = false,
    val missingPermission: String? = null,
    val outcomeCode: String? = null,
)

data class CommandExecutionRecord(
    val commandId: String,
    val telegramUpdateId: Long?,
    val chatIdMasked: String,
    val sanitizedCommandText: String,
    val actionName: String,
    val status: CommandStatus,
    val resultMessage: String,
    val statusHistory: List<CommandStatus>,
    val timestampEpochMs: Long,
    val outcomeCode: String? = null,
    val languageTag: String? = null,
    val translationSource: String? = null,
    val requiresConfirmation: Boolean = false,
    val executionDurationMs: Long? = null,
)

sealed interface CommandValidationResult {
    data object Valid : CommandValidationResult
    data class Duplicate(val reason: String) : CommandValidationResult
    data class Unauthorized(val reason: String) : CommandValidationResult
    data class Prohibited(val category: String, val reason: String) : CommandValidationResult
    data class Invalid(val reason: String) : CommandValidationResult
}
