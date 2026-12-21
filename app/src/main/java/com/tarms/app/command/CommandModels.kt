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
}

enum class SettingsSection(val label: String) {
    GENERAL("Settings"),
    WIFI("Wi-Fi Settings"),
    BLUETOOTH("Bluetooth Settings"),
    DISPLAY("Display Settings"),
    SOUND("Sound Settings"),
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

    data class SetBrightness(val percent: Int) : CommandAction {
        override val actionName: String = "SET_BRIGHTNESS"
    }

    data class OpenApp(val appQuery: String) : CommandAction {
        override val actionName: String = "OPEN_APP"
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
    val translatorEngine: String = "local-deterministic-v1",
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
