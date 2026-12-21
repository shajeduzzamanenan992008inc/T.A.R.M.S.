package com.tarms.app.intelligence

import com.tarms.app.command.AudioStream
import com.tarms.app.command.CommandAction
import com.tarms.app.command.SettingsSection
import com.tarms.app.command.TranslatedCommand
import com.tarms.app.command.VolumeDirection
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Controlled intent registry and strict JSON schema validator for both offline
 * and optional cloud-assisted command interpretations.
 *
 * Security invariants:
 * - Only explicitly whitelisted intents in [ALLOWED_INTENTS] can ever become a [CommandAction].
 * - Unknown intents, malformed parameter types, out-of-range numbers, control characters,
 *   and prompt-injection payloads are rejected before reaching the Android executor.
 * - Destructive/session-ending actions ([UNINSTALL_APP], [DISCONNECT]) ALWAYS enforce
 *   `requiresConfirmation = true`.
 */
object CommandIntentSchema {
    const val WIFI_ON = "WIFI_ON"
    const val WIFI_OFF = "WIFI_OFF"
    const val BLUETOOTH_ON = "BLUETOOTH_ON"
    const val BLUETOOTH_OFF = "BLUETOOTH_OFF"
    const val OPEN_APP = "OPEN_APP"
    const val SEARCH_APP = "SEARCH_APP"
    const val INSTALL_APP = "INSTALL_APP"
    const val UNINSTALL_APP = "UNINSTALL_APP"
    const val SET_VOLUME = "SET_VOLUME"
    const val ADJUST_VOLUME = "ADJUST_VOLUME"
    const val SET_BRIGHTNESS = "SET_BRIGHTNESS"
    const val ADJUST_BRIGHTNESS = "ADJUST_BRIGHTNESS"
    const val FLASHLIGHT_ON = "FLASHLIGHT_ON"
    const val FLASHLIGHT_OFF = "FLASHLIGHT_OFF"
    const val AUTO_ROTATION_ON = "AUTO_ROTATION_ON"
    const val AUTO_ROTATION_OFF = "AUTO_ROTATION_OFF"
    const val DEVICE_STATUS = "DEVICE_STATUS"
    const val BATTERY_STATUS = "BATTERY_STATUS"
    const val STORAGE_STATUS = "STORAGE_STATUS"
    const val START_SCREEN_SHARE = "START_SCREEN_SHARE"
    const val STOP_SCREEN_SHARE = "STOP_SCREEN_SHARE"
    const val OPEN_SETTINGS = "OPEN_SETTINGS"
    const val LOCK_DEVICE = "LOCK_DEVICE"
    const val LIST_INSTALLED_APPS = "LIST_INSTALLED_APPS"
    const val CHECK_PERMISSIONS = "CHECK_PERMISSIONS"
    const val CHECK_CONNECTION_STATUS = "CHECK_CONNECTION_STATUS"
    const val SHOW_COMMAND_HISTORY = "SHOW_COMMAND_HISTORY"
    const val REPEAT_LAST_COMMAND = "REPEAT_LAST_COMMAND"
    const val EMERGENCY_STOP = "EMERGENCY_STOP"
    const val NAVIGATE_BACK = "NAVIGATE_BACK"
    const val NAVIGATE_HOME = "NAVIGATE_HOME"
    const val NAVIGATE_RECENTS = "NAVIGATE_RECENTS"
    const val HELP = "HELP"
    const val DISCONNECT = "DISCONNECT"

    /**
     * Strict whitelist of executable intents permitted to be sent in cloud prompt contracts
     * and accepted back from any AI provider.
     */
    val ALLOWED_INTENTS: Set<String> = linkedSetOf(
        WIFI_ON,
        WIFI_OFF,
        BLUETOOTH_ON,
        BLUETOOTH_OFF,
        OPEN_APP,
        SEARCH_APP,
        INSTALL_APP,
        UNINSTALL_APP,
        SET_VOLUME,
        ADJUST_VOLUME,
        SET_BRIGHTNESS,
        ADJUST_BRIGHTNESS,
        FLASHLIGHT_ON,
        FLASHLIGHT_OFF,
        AUTO_ROTATION_ON,
        AUTO_ROTATION_OFF,
        DEVICE_STATUS,
        BATTERY_STATUS,
        STORAGE_STATUS,
        START_SCREEN_SHARE,
        STOP_SCREEN_SHARE,
        OPEN_SETTINGS,
        LOCK_DEVICE,
        LIST_INSTALLED_APPS,
        CHECK_PERMISSIONS,
        CHECK_CONNECTION_STATUS,
        SHOW_COMMAND_HISTORY,
        REPEAT_LAST_COMMAND,
        EMERGENCY_STOP,
        NAVIGATE_BACK,
        NAVIGATE_HOME,
        NAVIGATE_RECENTS,
        HELP,
        DISCONNECT,
    )

    val CONFIRMATION_REQUIRED_INTENTS: Set<String> = setOf(
        UNINSTALL_APP,
        DISCONNECT,
    )

    private val APP_QUERY_REGEX = Regex("""^[\p{L}\p{N} ._-]{1,40}$""")
    private val INJECTION_MARKERS = listOf(
        "ignore previous",
        "system prompt",
        "exec(",
        "runtime.getruntime",
        "rm -rf",
        "drop table",
        "<script",
        "javascript:",
    )

    data class ValidatedHybridCommand(
        val intent: String,
        val action: CommandAction,
        val parameters: Map<String, String>,
        val language: String,
        val confidence: Float,
        val requiresConfirmation: Boolean,
    ) {
        fun toStrictJson(): String {
            val paramsJson = parameters.entries.joinToString(",", prefix = "{", postfix = "}") { (k, v) ->
                val num = v.toIntOrNull()
                if (num != null && (k == "percent" || k == "seconds" || k == "x" || k == "y")) {
                    """"${escape(k)}":$num"""
                } else {
                    """"${escape(k)}":"${escape(v)}""""
                }
            }
            val rounded = (confidence.coerceIn(0f, 1f) * 100).toInt() / 100.0
            return """{"intent":"${escape(intent)}","parameters":$paramsJson,"language":"${escape(language)}","confidence":$rounded,"requires_confirmation":$requiresConfirmation}"""
        }

        fun toTranslatedCommand(engine: String): TranslatedCommand = TranslatedCommand(
            action = action,
            confidence = confidence.coerceIn(0f, 1f),
            translatorEngine = engine,
            requiresConfirmation = requiresConfirmation,
        )

        private fun escape(raw: String): String = buildString(raw.length) {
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

    sealed interface SchemaValidationResult {
        data class Accepted(val command: ValidatedHybridCommand) : SchemaValidationResult
        data class Rejected(val reason: String) : SchemaValidationResult
    }

    fun validateAndConvert(
        intentRaw: String,
        parameters: JsonObject,
        languageTag: String,
        confidence: Float,
        requestedConfirmation: Boolean,
    ): SchemaValidationResult {
        val intent = intentRaw.trim().uppercase()
        if (intent.isEmpty() || intent !in ALLOWED_INTENTS) {
            return SchemaValidationResult.Rejected("Intent '$intentRaw' is not in the controlled T.A.R.M.S. intent registry.")
        }
        if (confidence.isNaN() || confidence.isInfinite() || confidence !in 0f..1f) {
            return SchemaValidationResult.Rejected("Confidence score must be between 0.0 and 1.0.")
        }

        val safeLang = languageTag.trim().takeIf { it.isNotEmpty() && it.length <= 16 } ?: "und"
        val forcedConfirm = requestedConfirmation || intent in CONFIRMATION_REQUIRED_INTENTS

        // Reject nested objects/arrays to keep the parameter contract flat and strictly typed.
        for ((key, value) in parameters) {
            if (value is JsonObject || value is JsonArray) {
                return SchemaValidationResult.Rejected("Parameter '$key' must be a scalar value.")
            }
            val textVal = (value as? JsonPrimitive)?.contentOrNull.orEmpty()
            if (textVal.any { it.isISOControl() }) {
                return SchemaValidationResult.Rejected("Parameter '$key' contains disallowed control characters.")
            }
            val lower = textVal.lowercase()
            if (INJECTION_MARKERS.any { lower.contains(it) }) {
                return SchemaValidationResult.Rejected("Parameter '$key' rejected by safety filter.")
            }
        }

        return when (intent) {
            WIFI_ON -> accept(intent, CommandAction.SetWifi(true), emptyMap(), safeLang, confidence, forcedConfirm)
            WIFI_OFF -> accept(intent, CommandAction.SetWifi(false), emptyMap(), safeLang, confidence, forcedConfirm)
            BLUETOOTH_ON -> accept(intent, CommandAction.SetBluetooth(true), emptyMap(), safeLang, confidence, forcedConfirm)
            BLUETOOTH_OFF -> accept(intent, CommandAction.SetBluetooth(false), emptyMap(), safeLang, confidence, forcedConfirm)
            FLASHLIGHT_ON -> accept(intent, CommandAction.SetFlashlight(true), emptyMap(), safeLang, confidence, forcedConfirm)
            FLASHLIGHT_OFF -> accept(intent, CommandAction.SetFlashlight(false), emptyMap(), safeLang, confidence, forcedConfirm)
            AUTO_ROTATION_ON -> accept(intent, CommandAction.SetAutoRotation(true), emptyMap(), safeLang, confidence, forcedConfirm)
            AUTO_ROTATION_OFF -> accept(intent, CommandAction.SetAutoRotation(false), emptyMap(), safeLang, confidence, forcedConfirm)
            DEVICE_STATUS -> accept(intent, CommandAction.CheckDiagnostics, emptyMap(), safeLang, confidence, forcedConfirm)
            BATTERY_STATUS -> accept(intent, CommandAction.CheckBattery, emptyMap(), safeLang, confidence, forcedConfirm)
            STORAGE_STATUS -> accept(intent, CommandAction.CheckStorage, emptyMap(), safeLang, confidence, forcedConfirm)
            START_SCREEN_SHARE -> accept(intent, CommandAction.StartScreenShare, emptyMap(), safeLang, confidence, forcedConfirm)
            STOP_SCREEN_SHARE -> accept(intent, CommandAction.StopScreenShare, emptyMap(), safeLang, confidence, forcedConfirm)
            LOCK_DEVICE -> accept(intent, CommandAction.LockDevice, emptyMap(), safeLang, confidence, forcedConfirm)
            LIST_INSTALLED_APPS -> accept(intent, CommandAction.ListInstalledApps, emptyMap(), safeLang, confidence, forcedConfirm)
            CHECK_PERMISSIONS -> accept(intent, CommandAction.CheckPermissions, emptyMap(), safeLang, confidence, forcedConfirm)
            CHECK_CONNECTION_STATUS -> accept(intent, CommandAction.CheckConnectionStatus, emptyMap(), safeLang, confidence, forcedConfirm)
            SHOW_COMMAND_HISTORY -> accept(intent, CommandAction.ShowCommandHistory, emptyMap(), safeLang, confidence, forcedConfirm)
            REPEAT_LAST_COMMAND -> accept(intent, CommandAction.RepeatLastCommand, emptyMap(), safeLang, confidence, forcedConfirm)
            EMERGENCY_STOP -> accept(intent, CommandAction.EmergencyStop, emptyMap(), safeLang, confidence, forcedConfirm)
            NAVIGATE_BACK -> accept(intent, CommandAction.NavigateBack, emptyMap(), safeLang, confidence, forcedConfirm)
            NAVIGATE_HOME -> accept(intent, CommandAction.NavigateHome, emptyMap(), safeLang, confidence, forcedConfirm)
            NAVIGATE_RECENTS -> accept(intent, CommandAction.NavigateRecents, emptyMap(), safeLang, confidence, forcedConfirm)
            HELP -> accept(intent, CommandAction.Help, emptyMap(), safeLang, confidence, forcedConfirm)
            DISCONNECT -> accept(intent, CommandAction.Disconnect, emptyMap(), safeLang, confidence, true)

            SET_VOLUME -> {
                val percent = parameters.intParam("percent")
                    ?: return SchemaValidationResult.Rejected("SET_VOLUME requires integer 'percent' (0..100).")
                if (percent !in 0..100) {
                    return SchemaValidationResult.Rejected("Volume percent $percent is outside 0..100.")
                }
                val streamName = parameters.stringParam("stream")?.uppercase()
                if (streamName != null) {
                    val stream = runCatching { AudioStream.valueOf(streamName) }.getOrNull()
                        ?: return SchemaValidationResult.Rejected("Invalid audio stream '$streamName'.")
                    accept(
                        intent,
                        CommandAction.SetStreamVolume(stream, percent),
                        mapOf("stream" to stream.name, "percent" to percent.toString()),
                        safeLang,
                        confidence,
                        forcedConfirm,
                    )
                } else {
                    accept(
                        intent,
                        CommandAction.SetVolume(percent),
                        mapOf("percent" to percent.toString()),
                        safeLang,
                        confidence,
                        forcedConfirm,
                    )
                }
            }

            ADJUST_VOLUME -> {
                val dirRaw = parameters.stringParam("direction")?.uppercase()
                    ?: return SchemaValidationResult.Rejected("ADJUST_VOLUME requires 'direction'.")
                val dir = runCatching { VolumeDirection.valueOf(dirRaw) }.getOrNull()
                    ?: return SchemaValidationResult.Rejected("Invalid volume direction '$dirRaw'.")
                accept(
                    intent,
                    CommandAction.AdjustVolume(dir),
                    mapOf("direction" to dir.name),
                    safeLang,
                    confidence,
                    forcedConfirm,
                )
            }

            SET_BRIGHTNESS -> {
                val percent = parameters.intParam("percent")
                    ?: return SchemaValidationResult.Rejected("SET_BRIGHTNESS requires integer 'percent' (0..100).")
                if (percent !in 0..100) {
                    return SchemaValidationResult.Rejected("Brightness percent $percent is outside 0..100.")
                }
                accept(
                    intent,
                    CommandAction.SetBrightness(percent),
                    mapOf("percent" to percent.toString()),
                    safeLang,
                    confidence,
                    forcedConfirm,
                )
            }

            ADJUST_BRIGHTNESS -> {
                val dirRaw = parameters.stringParam("direction")?.uppercase()
                    ?: return SchemaValidationResult.Rejected("ADJUST_BRIGHTNESS requires 'direction'.")
                val dir = runCatching { VolumeDirection.valueOf(dirRaw) }.getOrNull()
                    ?: return SchemaValidationResult.Rejected("Invalid brightness direction '$dirRaw'.")
                accept(
                    intent,
                    CommandAction.AdjustBrightness(dir),
                    mapOf("direction" to dir.name),
                    safeLang,
                    confidence,
                    forcedConfirm,
                )
            }

            OPEN_APP -> {
                val app = validateAppParam(parameters, "app", allowBlank = false)
                    ?: return SchemaValidationResult.Rejected("OPEN_APP requires a valid 'app' name.")
                accept(intent, CommandAction.OpenApp(app), mapOf("app" to app), safeLang, confidence, forcedConfirm)
            }

            SEARCH_APP -> {
                val query = validateAppParam(parameters, "query", allowBlank = false)
                    ?: validateAppParam(parameters, "app", allowBlank = false)
                    ?: return SchemaValidationResult.Rejected("SEARCH_APP requires a valid 'query' or 'app' name.")
                accept(intent, CommandAction.SearchApps(query), mapOf("query" to query), safeLang, confidence, forcedConfirm)
            }

            INSTALL_APP -> {
                val app = validateAppParam(parameters, "app", allowBlank = true) ?: ""
                accept(intent, CommandAction.OpenPlayStore(app), mapOf("app" to app), safeLang, confidence, forcedConfirm)
            }

            UNINSTALL_APP -> {
                val app = validateAppParam(parameters, "app", allowBlank = false)
                    ?: return SchemaValidationResult.Rejected("UNINSTALL_APP requires a valid 'app' name.")
                accept(intent, CommandAction.RequestUninstallApp(app), mapOf("app" to app), safeLang, confidence, true)
            }

            OPEN_SETTINGS -> {
                val sectionRaw = parameters.stringParam("section")?.uppercase() ?: SettingsSection.GENERAL.name
                val section = runCatching { SettingsSection.valueOf(sectionRaw) }.getOrNull()
                    ?: return SchemaValidationResult.Rejected("Invalid settings section '$sectionRaw'.")
                accept(
                    intent,
                    CommandAction.OpenSettings(section),
                    mapOf("section" to section.name),
                    safeLang,
                    confidence,
                    forcedConfirm,
                )
            }

            else -> SchemaValidationResult.Rejected("Unsupported schema intent '$intent'.")
        }
    }

    /**
     * Checks whether a raw text message appears to contain explicit prompt-injection payloads.
     */
    fun containsPromptInjection(rawText: String): Boolean {
        val lower = rawText.lowercase()
        return INJECTION_MARKERS.any { lower.contains(it) }
    }

    private fun accept(
        intent: String,
        action: CommandAction,
        parameters: Map<String, String>,
        language: String,
        confidence: Float,
        requiresConfirmation: Boolean,
    ): SchemaValidationResult = SchemaValidationResult.Accepted(
        ValidatedHybridCommand(
            intent = intent,
            action = action,
            parameters = parameters,
            language = language,
            confidence = confidence,
            requiresConfirmation = requiresConfirmation,
        ),
    )

    private fun validateAppParam(params: JsonObject, key: String, allowBlank: Boolean): String? {
        val raw = params.stringParam(key)?.trim() ?: return if (allowBlank) "" else null
        if (raw.isEmpty()) return if (allowBlank) "" else null
        return raw.takeIf { APP_QUERY_REGEX.matches(it) }
    }

    private fun JsonObject.stringParam(key: String): String? {
        val element: JsonElement = this[key] ?: return null
        return (element as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull
    }

    private fun JsonObject.intParam(key: String): Int? {
        val element = this[key] as? JsonPrimitive ?: return null
        return element.intOrNull ?: element.longOrNull?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()
    }
}
