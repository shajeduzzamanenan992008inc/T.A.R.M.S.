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

    data class SetScreenTimeout(val seconds: Int) : CommandAction {
        override val actionName: String = "SET_SCREEN_TIMEOUT"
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

    data object FileOperationUnsupported : CommandAction {
        override val actionName: String = "FILE_OPERATION"
    }

    data object Help : CommandAction {
        override val actionName: String = "HELP"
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
    val translatorEngine: String = "local-deterministic-v2",
)

data class IncomingTelegramCommand(
    val commandId: String,
    val telegramUpdateId: Long? = null,
    val senderChatId: String,
    val text: String,
    val receivedAtEpochMs: Long,
)

data class ExecutionOutcome(
    val status: CommandStatus,
    val message: String,
    val requiresUserInteraction: Boolean = false,
    val missingPermission: String? = null,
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
)

sealed interface CommandValidationResult {
    data object Valid : CommandValidationResult
    data class Duplicate(val reason: String) : CommandValidationResult
    data class Unauthorized(val reason: String) : CommandValidationResult
    data class Prohibited(val category: String, val reason: String) : CommandValidationResult
    data class Invalid(val reason: String) : CommandValidationResult
}
