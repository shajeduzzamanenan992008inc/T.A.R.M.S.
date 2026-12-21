package com.tarms.app.control.registry

import android.Manifest
import android.os.Build
import com.tarms.app.intelligence.ActionParameterSpec
import com.tarms.app.intelligence.ActionSchema
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_BACK
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_HOME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_INPUT_TEXT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_OPEN_ELEMENT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SCROLL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SWIPE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_TAP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CHECK_APP_INSTALLED
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_BACKUP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_AUTHORIZED_ZIP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_BATTERY_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_DEVICE_IDENTITY
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_DIAGNOSTICS_SUMMARY
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_MEMORY_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_NETWORK_STATUS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_STORAGE_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_AUTHORIZED_FILES
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_INSTALLED_APPS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LOCK_DEVICE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_ACCESSIBILITY_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_AIRPLANE_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP_DETAILS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP_PERMISSIONS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_BLUETOOTH_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_DISPLAY_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_FILE_PICKER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_SOUND_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_WIFI_SETTINGS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BLUETOOTH
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BRIGHTNESS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_SCREEN_TIMEOUT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_VOLUME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_WIFI
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_START_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_STOP_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CANCEL_REMINDER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CANCEL_TIMER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_CALENDAR_EVENT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_REMINDER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_REMINDERS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_TIMERS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_ALARM
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_END_PHONE_CALL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_MAKE_PHONE_CALL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_TIMER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_UNINSTALL_APP
import com.tarms.app.intelligence.ParameterType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central allowlist of supported Android device actions.
 * Exposes ONLY public [ActionSchema] definitions to the AI Translator (zero device/user data).
 */
@Singleton
class AndroidActionRegistry @Inject constructor() {

    private val specs: List<RegisteredActionSpec> = listOf(
        // System Settings & Controls
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_SET_BLUETOOTH,
                category = "System",
                description = "Enable or disable Bluetooth (opens Bluetooth settings on Android 13+ where direct toggle is OS-restricted).",
                parameters = listOf(
                    ActionParameterSpec("state", ParameterType.BOOLEAN_TOGGLE, required = true, allowedValues = setOf("on", "off")),
                ),
            ),
            requiredRuntimePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                listOf(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                emptyList()
            },
            apiCompatibilityNote = "Direct toggle deprecated/blocked for apps on Android 13+ (API 33+); opens official Bluetooth settings panel cleanly.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_OPEN_BLUETOOTH_SETTINGS,
                category = "System",
                description = "Open official Android Bluetooth settings screen.",
            ),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_SET_WIFI,
                category = "System",
                description = "Toggle Wi-Fi where OS permits or open the official Android Wi-Fi Settings Panel (API 29+).",
                parameters = listOf(
                    ActionParameterSpec("state", ParameterType.BOOLEAN_TOGGLE, required = true, allowedValues = setOf("on", "off")),
                ),
            ),
            apiCompatibilityNote = "Android 10+ (API 29+) restricts programmatic Wi-Fi toggles; opens Settings.Panel.ACTION_WIFI or Wi-Fi settings.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_OPEN_WIFI_SETTINGS,
                category = "System",
                description = "Open official Android Wi-Fi settings / Internet panel.",
            ),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_SET_VOLUME,
                category = "System",
                description = "Adjust media audio volume percentage (0-100) or step up/down/mute.",
                parameters = listOf(
                    ActionParameterSpec("level_percent", ParameterType.INTEGER_PERCENT, minInt = 0, maxInt = 100),
                    ActionParameterSpec("direction", ParameterType.SCROLL_DIRECTION, allowedValues = setOf("up", "down")),
                ),
            ),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_SET_BRIGHTNESS,
                category = "System",
                description = "Set screen brightness (0-100%) using WRITE_SETTINGS or guide user to Display settings.",
                parameters = listOf(
                    ActionParameterSpec("level_percent", ParameterType.INTEGER_PERCENT, minInt = 0, maxInt = 100),
                    ActionParameterSpec("direction", ParameterType.SCROLL_DIRECTION, allowedValues = setOf("up", "down")),
                ),
            ),
            requiresWriteSettings = true,
            apiCompatibilityNote = "Requires owner-approved WRITE_SETTINGS special permission; opens Display/Write-Settings approval if absent.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_SET_SCREEN_TIMEOUT,
                category = "System",
                description = "Set screen inactivity timeout in seconds (15-1800).",
                parameters = listOf(
                    ActionParameterSpec("seconds", ParameterType.INTEGER_SECONDS, required = true, minInt = 15, maxInt = 1800),
                ),
            ),
            requiresWriteSettings = true,
            apiCompatibilityNote = "Requires WRITE_SETTINGS special permission; falls back cleanly to Display settings.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_LOCK_DEVICE,
                category = "System",
                description = "Lock device screen using Android Accessibility GLOBAL_ACTION_LOCK_SCREEN (API 28+).",
            ),
            minSdk = Build.VERSION_CODES.P,
            requiresAccessibilityService = true,
            requiresOwnerConfirmation = true,
            riskLevel = RiskLevel.SENSITIVE_CONFIRMATION,
            apiCompatibilityNote = "Uses official AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN on Android 9+ (API 28+), avoiding abusive Device Admin lock restrictions.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_OPEN_SETTINGS, category = "System", description = "Open Android System Settings."),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_OPEN_AIRPLANE_SETTINGS, category = "System", description = "Open Android Airplane Mode settings."),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_OPEN_DISPLAY_SETTINGS, category = "System", description = "Open Android Display settings."),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_OPEN_SOUND_SETTINGS, category = "System", description = "Open Android Sound & Volume settings."),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_OPEN_ACCESSIBILITY_SETTINGS, category = "System", description = "Open Android Accessibility Settings for explicit owner service activation."),
        ),

        // App Management (Targeted Launcher Queries only)
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_LIST_INSTALLED_APPS, category = "Apps", description = "List user-visible launcher apps using targeted <queries> intent."),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_OPEN_APP,
                category = "Apps",
                description = "Launch an installed launcher application by app name or package name.",
                parameters = listOf(ActionParameterSpec("app_query", ParameterType.STRING, required = true)),
            ),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_OPEN_APP_DETAILS,
                category = "Apps",
                description = "Open official Android App Info / Details screen for an app.",
                parameters = listOf(ActionParameterSpec("app_query", ParameterType.STRING, required = true)),
            ),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_OPEN_APP_PERMISSIONS,
                category = "Apps",
                description = "Open official Android App Permissions screen (or App Details fallback).",
                parameters = listOf(ActionParameterSpec("app_query", ParameterType.STRING, required = true)),
            ),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_CHECK_APP_INSTALLED,
                category = "Apps",
                description = "Check whether a launcher app or package is installed.",
                parameters = listOf(ActionParameterSpec("app_query", ParameterType.STRING, required = true)),
            ),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_UNINSTALL_APP,
                category = "Apps",
                description = "Open Android's official owner-confirmed system uninstall dialog (ACTION_DELETE).",
                parameters = listOf(ActionParameterSpec("app_query", ParameterType.STRING, required = true)),
            ),
            requiresOwnerConfirmation = true,
            riskLevel = RiskLevel.SENSITIVE_CONFIRMATION,
            apiCompatibilityNote = "Always launches official Android system uninstall confirmation; never silent.",
        ),

        // Accessibility Service Automation (Explicit Owner-Enabled)
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_ACCESSIBILITY_TAP,
                category = "Accessibility",
                description = "Perform an accessibility tap gesture at safe screen coordinates.",
                parameters = listOf(
                    ActionParameterSpec("x", ParameterType.INTEGER_COORDINATE, required = true, minInt = 0, maxInt = 10_000),
                    ActionParameterSpec("y", ParameterType.INTEGER_COORDINATE, required = true, minInt = 0, maxInt = 10_000),
                ),
            ),
            requiresAccessibilityService = true,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_ACCESSIBILITY_SWIPE,
                category = "Accessibility",
                description = "Perform an accessibility swipe gesture between two coordinate pairs.",
                parameters = listOf(
                    ActionParameterSpec("start_x", ParameterType.INTEGER_COORDINATE, required = true, minInt = 0, maxInt = 10_000),
                    ActionParameterSpec("start_y", ParameterType.INTEGER_COORDINATE, required = true, minInt = 0, maxInt = 10_000),
                    ActionParameterSpec("end_x", ParameterType.INTEGER_COORDINATE, required = true, minInt = 0, maxInt = 10_000),
                    ActionParameterSpec("end_y", ParameterType.INTEGER_COORDINATE, required = true, minInt = 0, maxInt = 10_000),
                ),
            ),
            requiresAccessibilityService = true,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_ACCESSIBILITY_SCROLL,
                category = "Accessibility",
                description = "Scroll UI content in the requested direction.",
                parameters = listOf(
                    ActionParameterSpec("direction", ParameterType.SCROLL_DIRECTION, required = true, allowedValues = setOf("up", "down", "left", "right")),
                ),
            ),
            requiresAccessibilityService = true,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_ACCESSIBILITY_BACK, category = "Accessibility", description = "Navigate Back via Accessibility global action."),
            requiresAccessibilityService = true,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_ACCESSIBILITY_HOME, category = "Accessibility", description = "Navigate Home via Accessibility global action."),
            requiresAccessibilityService = true,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_ACCESSIBILITY_OPEN_ELEMENT,
                category = "Accessibility",
                description = "Click a visible UI button/element matching a label (never exports screen text to AI).",
                parameters = listOf(ActionParameterSpec("label", ParameterType.STRING, required = true)),
            ),
            requiresAccessibilityService = true,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_ACCESSIBILITY_INPUT_TEXT,
                category = "Accessibility",
                description = "Set text in the currently focused editable field (never touches password fields).",
                parameters = listOf(ActionParameterSpec("text", ParameterType.STRING, required = true)),
            ),
            requiresAccessibilityService = true,
        ),

        // Screen Share Control
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_START_SCREEN_SHARE, category = "Screen", description = "Request owner-consented MediaProjection screen sharing."),
            requiresOwnerConfirmation = true,
            riskLevel = RiskLevel.SENSITIVE_CONFIRMATION,
            apiCompatibilityNote = "Requires Android system MediaProjection consent dialog and ongoing foreground notification.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_STOP_SCREEN_SHARE, category = "Screen", description = "Stop active MediaProjection guided screen share immediately."),
        ),

        // File Management (SAF Only)
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_OPEN_FILE_PICKER, category = "Files", description = "Open Android Storage Access Framework document picker for explicit file authorization."),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_LIST_AUTHORIZED_FILES, category = "Files", description = "List metadata of user-authorized SAF URIs only."),
            riskLevel = RiskLevel.READ_ONLY,
            requiresUserSafConsent = true,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_CREATE_AUTHORIZED_ZIP, category = "Files", description = "Create a ZIP archive from explicitly SAF-authorized files."),
            requiresUserSafConsent = true,
            requiresOwnerConfirmation = true,
            riskLevel = RiskLevel.SENSITIVE_CONFIRMATION,
            timeoutMs = 30_000L,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_CREATE_AUTHORIZED_BACKUP, category = "Files", description = "Create an owner-authorized backup ZIP export of SAF-selected files."),
            requiresUserSafConsent = true,
            requiresOwnerConfirmation = true,
            riskLevel = RiskLevel.SENSITIVE_CONFIRMATION,
            timeoutMs = 30_000L,
        ),

        // Read-Only Diagnostics (Never fed into AI Translator)
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_GET_BATTERY_STATUS, category = "Diagnostics", description = "Read current battery level, charging state, health, and temperature."),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_GET_STORAGE_USAGE, category = "Diagnostics", description = "Read internal storage usage and free space."),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_GET_MEMORY_USAGE, category = "Diagnostics", description = "Read RAM usage and availability."),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_GET_DEVICE_IDENTITY, category = "Diagnostics", description = "Read device model, Android version, SDK, and security patch."),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_GET_NETWORK_STATUS, category = "Diagnostics", description = "Read current network transport, validation, and metered flags."),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(actionId = ACTION_GET_DIAGNOSTICS_SUMMARY, category = "Diagnostics", description = "Read full read-only device health diagnostics summary."),
            riskLevel = RiskLevel.READ_ONLY,
        ),

        // Temporal Intelligence (Alarm, Timer, Calendar, Reminder)
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_SET_ALARM,
                category = "Temporal",
                description = "Prepare and open the Android Clock app with AlarmClock.ACTION_SET_ALARM after owner confirmation.",
                parameters = listOf(ActionParameterSpec("raw_text", ParameterType.STRING, required = true)),
            ),
            requiresOwnerConfirmation = true,
            riskLevel = RiskLevel.SENSITIVE_CONFIRMATION,
            apiCompatibilityNote = "Uses official AlarmClock.ACTION_SET_ALARM with EXTRA_SKIP_UI=false; never claims saved until confirmed in Clock.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_SET_TIMER,
                category = "Temporal",
                description = "Start a persisted countdown timer scheduled via WorkManager (inexact background delivery).",
                parameters = listOf(ActionParameterSpec("raw_text", ParameterType.STRING, required = true)),
            ),
            apiCompatibilityNote = "Persisted in DataStore and scheduled with WorkManager; timing is inexact under OS Doze/battery optimization.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_CANCEL_TIMER,
                category = "Temporal",
                description = "Cancel an active countdown timer by label, ID, or latest.",
                parameters = listOf(ActionParameterSpec("target", ParameterType.STRING, required = false)),
            ),
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_LIST_TIMERS,
                category = "Temporal",
                description = "List active countdown timers and remaining time.",
            ),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_CREATE_CALENDAR_EVENT,
                category = "Temporal",
                description = "Prepare and open the Android Calendar app insert screen after owner confirmation.",
                parameters = listOf(ActionParameterSpec("raw_text", ParameterType.STRING, required = true)),
            ),
            requiresOwnerConfirmation = true,
            riskLevel = RiskLevel.SENSITIVE_CONFIRMATION,
            apiCompatibilityNote = "Uses CalendarContract.Events ACTION_INSERT with duplicate guard; never silently inserts events.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_CREATE_REMINDER,
                category = "Temporal",
                description = "Persist and schedule a one-time or recurring reminder via WorkManager with notification delivery.",
                parameters = listOf(ActionParameterSpec("raw_text", ParameterType.STRING, required = true)),
            ),
            apiCompatibilityNote = "Persisted in DataStore with boot/timezone recovery; WorkManager delivery is inexact.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_LIST_REMINDERS,
                category = "Temporal",
                description = "List upcoming one-time and recurring reminders.",
            ),
            riskLevel = RiskLevel.READ_ONLY,
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_CANCEL_REMINDER,
                category = "Temporal",
                description = "Cancel a scheduled reminder by label, ID, or latest.",
                parameters = listOf(ActionParameterSpec("target", ParameterType.STRING, required = false)),
            ),
        ),

        // Phone Calling (Owner-authorized, USSD-blocked)
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_MAKE_PHONE_CALL,
                category = "Phone",
                description = "Place a phone call to a dialable phone number (ACTION_CALL with CALL_PHONE permission, or pre-filled ACTION_DIAL fallback).",
                parameters = listOf(ActionParameterSpec("phone_number", ParameterType.STRING, required = true)),
            ),
            apiCompatibilityNote = "Uses CALL_PHONE when granted by owner; falls back cleanly to zero-permission ACTION_DIAL otherwise. Blocks USSD/MMI codes.",
        ),
        RegisteredActionSpec(
            schema = ActionSchema(
                actionId = ACTION_END_PHONE_CALL,
                category = "Phone",
                description = "End the active or ringing phone call using TelecomManager.endCall() on Android 9+ (API 28+).",
            ),
            minSdk = Build.VERSION_CODES.P,
            apiCompatibilityNote = "Requires owner-granted ANSWER_PHONE_CALLS runtime permission on Android 9+ (API 28+).",
        ),
    )

    private val specsById: Map<String, RegisteredActionSpec> = specs.associateBy { it.schema.actionId }

    fun allSpecs(): List<RegisteredActionSpec> = specs

    fun allSchemas(): List<ActionSchema> = specs.map { it.schema }

    fun findSpec(actionId: String): RegisteredActionSpec? = specsById[actionId]
}
