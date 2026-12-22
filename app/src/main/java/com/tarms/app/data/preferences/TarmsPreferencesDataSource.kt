package com.tarms.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tarms.app.core.config.AppConfig
import com.tarms.app.domain.model.AnimationIntensity
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingDiagnosticRequest
import com.tarms.app.domain.model.PendingUninstallRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.domain.model.TelegramResponseStyle
import com.tarms.app.domain.model.ThemePreference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tarmsDataStore: DataStore<Preferences> by preferencesDataStore(name = "tarms_secure_prefs")

@Singleton
class TarmsPreferencesDataSource internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
        json: Json,
    ) : this(
        dataStore = context.tarmsDataStore,
        json = json,
    )

    val settingsFlow: Flow<AppSettings> = dataStore.data.map { prefs ->
        val themeName = prefs[KEY_THEME] ?: ThemePreference.DARK.name
        val theme = ThemePreference.entries.firstOrNull { it.name == themeName } ?: ThemePreference.DARK
        val tgLangName = prefs[KEY_TG_LANGUAGE] ?: TelegramLanguagePreference.AUTO.name
        val tgLang = TelegramLanguagePreference.entries.firstOrNull { it.name == tgLangName }
            ?: TelegramLanguagePreference.AUTO
        val tgStyleName = prefs[KEY_TG_RESPONSE_STYLE] ?: TelegramResponseStyle.EXECUTIVE.name
        val tgStyle = TelegramResponseStyle.entries.firstOrNull { it.name == tgStyleName }
            ?: TelegramResponseStyle.EXECUTIVE
        val animName = prefs[KEY_ANIMATION_INTENSITY] ?: AnimationIntensity.FULL.name
        val animIntensity = AnimationIntensity.entries.firstOrNull { it.name == animName }
            ?: AnimationIntensity.FULL
        AppSettings(
            themePreference = theme,
            sessionTimeoutMinutes = prefs[KEY_SESSION_TIMEOUT_MIN] ?: AppConfig.DEFAULT_SESSION_TIMEOUT_MINUTES,
            telemetryOptIn = prefs[KEY_TELEMETRY_OPT_IN] ?: false,
            onboardingCompleted = prefs[KEY_ONBOARDING_DONE] ?: false,
            backendEndpointUrl = prefs[KEY_BACKEND_URL] ?: "",
            requireBiometricForSensitiveActions = prefs[KEY_BIOMETRIC_REQUIRED] ?: false,
            appInventoryConsentGranted = prefs[KEY_APP_INVENTORY_CONSENT] ?: false,
            periodicTelemetryReportEnabled = prefs[KEY_PERIODIC_REPORT_ENABLED] ?: false,
            lowBatteryThresholdPct = prefs[KEY_LOW_BATTERY_THRESHOLD] ?: 20,
            offlineGraceSeconds = prefs[KEY_OFFLINE_GRACE_SEC] ?: 180,
            telegramLanguage = tgLang,
            telegramResponseStyle = tgStyle,
            animationIntensity = animIntensity,
            reducedMotionEnabled = prefs[KEY_REDUCED_MOTION] ?: false,
            telegramNotificationsEnabled = prefs[KEY_TG_NOTIFICATIONS_ENABLED] ?: true,
        )
    }

    val consentFlow: Flow<ConsentRecord> = dataStore.data.map { prefs ->
        ConsentRecord(
            isAccepted = prefs[KEY_CONSENT_ACCEPTED] ?: false,
            policyVersion = prefs[KEY_CONSENT_VERSION] ?: ConsentRecord.CURRENT_POLICY_VERSION,
            acceptedAtEpochMs = prefs[KEY_CONSENT_TIMESTAMP],
            allowDiagnosticsSharing = prefs[KEY_CONSENT_DIAGNOSTICS] ?: false,
            allowSessionNotifications = prefs[KEY_CONSENT_NOTIFICATIONS] ?: true,
        )
    }

    val pairingStateFlow: Flow<PairingState> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_PAIRING_STATE_JSON] ?: return@map PairingState.Unpaired
        try {
            json.decodeFromString<PairingState>(raw)
        } catch (_: Exception) {
            PairingState.Unpaired
        }
    }

    val remoteSessionFlow: Flow<RemoteSessionState> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_SESSION_STATE_JSON] ?: return@map RemoteSessionState()
        try {
            json.decodeFromString<RemoteSessionState>(raw)
        } catch (_: Exception) {
            RemoteSessionState()
        }
    }

    val deviceRegistrationFlow: Flow<DeviceRegistrationSummary> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_DEVICE_REG_JSON] ?: return@map DeviceRegistrationSummary()
        try {
            json.decodeFromString<DeviceRegistrationSummary>(raw)
        } catch (_: Exception) {
            DeviceRegistrationSummary()
        }
    }

    val consumedPairingHashesFlow: Flow<List<String>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_CONSUMED_PAIRING_HASHES_JSON] ?: return@map emptyList()
        try {
            json.decodeFromString<List<String>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val pendingDiagnosticRequestFlow: Flow<PendingDiagnosticRequest?> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_PENDING_DIAGNOSTIC_JSON] ?: return@map null
        try {
            json.decodeFromString<PendingDiagnosticRequest>(raw)
        } catch (_: Exception) {
            null
        }
    }

    val pendingUninstallRequestFlow: Flow<PendingUninstallRequest?> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_PENDING_UNINSTALL_JSON] ?: return@map null
        try {
            json.decodeFromString<PendingUninstallRequest>(raw)
        } catch (_: Exception) {
            null
        }
    }

    val consumedUninstallRequestIdsFlow: Flow<List<String>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_CONSUMED_UNINSTALL_IDS_JSON] ?: return@map emptyList()
        try {
            json.decodeFromString<List<String>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val serverSigningPublicKeyFlow: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_SERVER_SIGNING_PUBLIC_KEY] ?: ""
    }

    val auditLogsFlow: Flow<List<AuditLogEntry>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_AUDIT_LOGS_JSON] ?: return@map emptyList()
        try {
            json.decodeFromString<List<AuditLogEntry>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val telegramMetadataFlow: Flow<TelegramConnectionMetadata> = dataStore.data.map { prefs ->
        val modeName = prefs[KEY_TG_MODE] ?: TelegramConnectionMode.DIRECT_HTTPS.name
        val mode = TelegramConnectionMode.entries.firstOrNull { it.name == modeName }
            ?: TelegramConnectionMode.DIRECT_HTTPS
        TelegramConnectionMetadata(
            isConnected = prefs[KEY_TG_CONNECTED] ?: false,
            botId = prefs[KEY_TG_BOT_ID] ?: 0L,
            botUsername = prefs[KEY_TG_BOT_USERNAME] ?: "",
            botDisplayName = prefs[KEY_TG_BOT_DISPLAY_NAME] ?: "",
            chatIdMasked = prefs[KEY_TG_CHAT_MASKED] ?: "",
            chatTitle = prefs[KEY_TG_CHAT_TITLE] ?: "",
            chatType = prefs[KEY_TG_CHAT_TYPE] ?: "",
            mode = mode,
            verifiedAtEpochMs = prefs[KEY_TG_VERIFIED_AT] ?: 0L,
        )
    }

    val telegramNextUpdateOffsetFlow: Flow<Long?> = dataStore.data.map { prefs ->
        prefs[KEY_TG_NEXT_UPDATE_OFFSET]
    }

    val telegramProcessedCommandIdsFlow: Flow<List<String>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_TG_PROCESSED_COMMAND_IDS_JSON] ?: return@map emptyList()
        try {
            json.decodeFromString<List<String>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val telegramProcessedUpdateIdsFlow: Flow<List<Long>> = dataStore.data.map { prefs ->
        val raw = prefs[KEY_TG_PROCESSED_UPDATE_IDS_JSON] ?: return@map emptyList()
        try {
            json.decodeFromString<List<Long>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    val telegramPendingRepliesJsonFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_TG_PENDING_REPLIES_JSON]
    }

    val workflowCheckpointJsonFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_WORKFLOW_CHECKPOINT_JSON]
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        dataStore.edit { it[KEY_THEME] = preference.name }
    }

    suspend fun setSessionTimeoutMinutes(minutes: Int) {
        dataStore.edit { it[KEY_SESSION_TIMEOUT_MIN] = minutes.coerceIn(5, 120) }
    }

    suspend fun setTelemetryOptIn(enabled: Boolean) {
        dataStore.edit { it[KEY_TELEMETRY_OPT_IN] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    suspend fun setBackendEndpointUrl(url: String) {
        dataStore.edit { it[KEY_BACKEND_URL] = url }
    }

    suspend fun setRequireBiometricForSensitiveActions(enabled: Boolean) {
        dataStore.edit { it[KEY_BIOMETRIC_REQUIRED] = enabled }
    }

    suspend fun setAppInventoryConsentGranted(granted: Boolean) {
        dataStore.edit { it[KEY_APP_INVENTORY_CONSENT] = granted }
    }

    suspend fun setPeriodicTelemetryReportEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_PERIODIC_REPORT_ENABLED] = enabled }
    }

    suspend fun setAlertThresholdPreferences(lowBatteryPct: Int, offlineGraceSeconds: Int) {
        dataStore.edit {
            it[KEY_LOW_BATTERY_THRESHOLD] = lowBatteryPct.coerceIn(5, 90)
            it[KEY_OFFLINE_GRACE_SEC] = offlineGraceSeconds.coerceIn(30, 86_400)
        }
    }

    suspend fun setTelegramLanguagePreference(language: TelegramLanguagePreference) {
        dataStore.edit { it[KEY_TG_LANGUAGE] = language.name }
    }

    suspend fun setTelegramResponseStyle(style: TelegramResponseStyle) {
        dataStore.edit { it[KEY_TG_RESPONSE_STYLE] = style.name }
    }

    suspend fun setAnimationIntensity(intensity: AnimationIntensity) {
        dataStore.edit { it[KEY_ANIMATION_INTENSITY] = intensity.name }
    }

    suspend fun setReducedMotionEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_REDUCED_MOTION] = enabled }
    }

    suspend fun setTelegramNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_TG_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun saveConsent(record: ConsentRecord) {
        dataStore.edit { prefs ->
            prefs[KEY_CONSENT_ACCEPTED] = record.isAccepted
            prefs[KEY_CONSENT_VERSION] = record.policyVersion
            if (record.acceptedAtEpochMs != null) {
                prefs[KEY_CONSENT_TIMESTAMP] = record.acceptedAtEpochMs
            } else {
                prefs.remove(KEY_CONSENT_TIMESTAMP)
            }
            prefs[KEY_CONSENT_DIAGNOSTICS] = record.allowDiagnosticsSharing
            prefs[KEY_CONSENT_NOTIFICATIONS] = record.allowSessionNotifications
        }
    }

    suspend fun savePairingState(state: PairingState) {
        dataStore.edit { prefs ->
            prefs[KEY_PAIRING_STATE_JSON] = json.encodeToString(state)
        }
    }

    suspend fun saveRemoteSessionState(state: RemoteSessionState) {
        dataStore.edit { prefs ->
            prefs[KEY_SESSION_STATE_JSON] = json.encodeToString(state)
        }
    }

    suspend fun saveDeviceRegistration(summary: DeviceRegistrationSummary) {
        dataStore.edit { prefs ->
            prefs[KEY_DEVICE_REG_JSON] = json.encodeToString(summary)
        }
    }

    suspend fun recordConsumedPairingHash(codeHash: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_CONSUMED_PAIRING_HASHES_JSON]?.let {
                try {
                    json.decodeFromString<List<String>>(it)
                } catch (_: Exception) {
                    emptyList()
                }
            } ?: emptyList()
            val updated = (listOf(codeHash) + current.filterNot { it == codeHash })
                .take(AppConfig.MAX_CONSUMED_PAIRING_CODES)
            prefs[KEY_CONSUMED_PAIRING_HASHES_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun savePendingDiagnosticRequest(request: PendingDiagnosticRequest?) {
        dataStore.edit { prefs ->
            if (request == null) {
                prefs.remove(KEY_PENDING_DIAGNOSTIC_JSON)
            } else {
                prefs[KEY_PENDING_DIAGNOSTIC_JSON] = json.encodeToString(request)
            }
        }
    }

    suspend fun savePendingUninstallRequest(request: PendingUninstallRequest?) {
        dataStore.edit { prefs ->
            if (request == null) {
                prefs.remove(KEY_PENDING_UNINSTALL_JSON)
            } else {
                prefs[KEY_PENDING_UNINSTALL_JSON] = json.encodeToString(request)
            }
        }
    }

    suspend fun recordConsumedUninstallRequestId(requestId: String) {
        if (requestId.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_CONSUMED_UNINSTALL_IDS_JSON]?.let {
                try {
                    json.decodeFromString<List<String>>(it)
                } catch (_: Exception) {
                    emptyList()
                }
            } ?: emptyList()
            val updated = (listOf(requestId) + current.filterNot { it == requestId }).take(50)
            prefs[KEY_CONSUMED_UNINSTALL_IDS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun saveServerSigningPublicKey(publicKeyBase64: String) {
        if (publicKeyBase64.isBlank()) return
        dataStore.edit { prefs ->
            prefs[KEY_SERVER_SIGNING_PUBLIC_KEY] = publicKeyBase64
        }
    }

    suspend fun saveAuditLogs(entries: List<AuditLogEntry>) {
        dataStore.edit { prefs ->
            prefs[KEY_AUDIT_LOGS_JSON] = json.encodeToString(entries.take(AppConfig.MAX_AUDIT_LOG_ENTRIES))
        }
    }

    suspend fun saveTelegramMetadata(metadata: TelegramConnectionMetadata) {
        dataStore.edit { prefs ->
            prefs[KEY_TG_CONNECTED] = metadata.isConnected
            prefs[KEY_TG_BOT_ID] = metadata.botId
            prefs[KEY_TG_BOT_USERNAME] = metadata.botUsername
            prefs[KEY_TG_BOT_DISPLAY_NAME] = metadata.botDisplayName
            prefs[KEY_TG_CHAT_MASKED] = metadata.chatIdMasked
            prefs[KEY_TG_CHAT_TITLE] = metadata.chatTitle
            prefs[KEY_TG_CHAT_TYPE] = metadata.chatType
            prefs[KEY_TG_MODE] = metadata.mode.name
            prefs[KEY_TG_VERIFIED_AT] = metadata.verifiedAtEpochMs
        }
    }

    suspend fun clearTelegramMetadata() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_TG_CONNECTED)
            prefs.remove(KEY_TG_BOT_ID)
            prefs.remove(KEY_TG_BOT_USERNAME)
            prefs.remove(KEY_TG_BOT_DISPLAY_NAME)
            prefs.remove(KEY_TG_CHAT_MASKED)
            prefs.remove(KEY_TG_CHAT_TITLE)
            prefs.remove(KEY_TG_CHAT_TYPE)
            prefs.remove(KEY_TG_MODE)
            prefs.remove(KEY_TG_VERIFIED_AT)
            prefs.remove(KEY_TG_NEXT_UPDATE_OFFSET)
            prefs.remove(KEY_TG_PENDING_REPLIES_JSON)
        }
    }

    suspend fun saveTelegramNextUpdateOffset(offset: Long) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_TG_NEXT_UPDATE_OFFSET]
            if (current == null || offset > current) {
                prefs[KEY_TG_NEXT_UPDATE_OFFSET] = offset
            }
        }
    }

    suspend fun recordTelegramProcessedCommand(
        commandId: String,
        updateId: Long?,
        maxEntries: Int = 512,
    ) {
        dataStore.edit { prefs ->
            val currentCmds = prefs[KEY_TG_PROCESSED_COMMAND_IDS_JSON]?.let {
                try {
                    json.decodeFromString<List<String>>(it)
                } catch (_: Exception) {
                    emptyList()
                }
            } ?: emptyList()
            val updatedCmds = (listOf(commandId) + currentCmds.filterNot { it == commandId }).take(maxEntries)
            prefs[KEY_TG_PROCESSED_COMMAND_IDS_JSON] = json.encodeToString(updatedCmds)

            if (updateId != null) {
                val currentUpdates = prefs[KEY_TG_PROCESSED_UPDATE_IDS_JSON]?.let {
                    try {
                        json.decodeFromString<List<Long>>(it)
                    } catch (_: Exception) {
                        emptyList()
                    }
                } ?: emptyList()
                val updatedUpdates = (listOf(updateId) + currentUpdates.filterNot { it == updateId }).take(maxEntries)
                prefs[KEY_TG_PROCESSED_UPDATE_IDS_JSON] = json.encodeToString(updatedUpdates)
            }
        }
    }

    suspend fun saveTelegramPendingRepliesJson(serialized: String?) {
        dataStore.edit { prefs ->
            if (serialized.isNullOrBlank()) {
                prefs.remove(KEY_TG_PENDING_REPLIES_JSON)
            } else {
                prefs[KEY_TG_PENDING_REPLIES_JSON] = serialized
            }
        }
    }

    suspend fun saveWorkflowCheckpointJson(serialized: String?) {
        dataStore.edit { prefs ->
            if (serialized.isNullOrBlank()) {
                prefs.remove(KEY_WORKFLOW_CHECKPOINT_JSON)
            } else {
                prefs[KEY_WORKFLOW_CHECKPOINT_JSON] = serialized
            }
        }
    }

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme_preference")
        val KEY_SESSION_TIMEOUT_MIN = intPreferencesKey("session_timeout_min")
        val KEY_TELEMETRY_OPT_IN = booleanPreferencesKey("telemetry_opt_in")
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val KEY_BACKEND_URL = stringPreferencesKey("backend_endpoint_url")
        val KEY_CONSENT_ACCEPTED = booleanPreferencesKey("consent_accepted")
        val KEY_CONSENT_VERSION = stringPreferencesKey("consent_version")
        val KEY_CONSENT_TIMESTAMP = longPreferencesKey("consent_accepted_at")
        val KEY_CONSENT_DIAGNOSTICS = booleanPreferencesKey("consent_diagnostics")
        val KEY_CONSENT_NOTIFICATIONS = booleanPreferencesKey("consent_notifications")
        val KEY_PAIRING_STATE_JSON = stringPreferencesKey("pairing_state_json")
        val KEY_SESSION_STATE_JSON = stringPreferencesKey("remote_session_state_json")
        val KEY_DEVICE_REG_JSON = stringPreferencesKey("device_registration_json")
        val KEY_CONSUMED_PAIRING_HASHES_JSON = stringPreferencesKey("consumed_pairing_hashes_json")
        val KEY_PENDING_DIAGNOSTIC_JSON = stringPreferencesKey("pending_diagnostic_request_json")
        val KEY_PENDING_UNINSTALL_JSON = stringPreferencesKey("pending_uninstall_request_json")
        val KEY_CONSUMED_UNINSTALL_IDS_JSON = stringPreferencesKey("consumed_uninstall_ids_json")
        val KEY_SERVER_SIGNING_PUBLIC_KEY = stringPreferencesKey("server_signing_public_key")
        val KEY_AUDIT_LOGS_JSON = stringPreferencesKey("audit_logs_json")
        val KEY_TG_CONNECTED = booleanPreferencesKey("tg_connected")
        val KEY_TG_BOT_ID = longPreferencesKey("tg_bot_id")
        val KEY_TG_BOT_USERNAME = stringPreferencesKey("tg_bot_username")
        val KEY_TG_BOT_DISPLAY_NAME = stringPreferencesKey("tg_bot_display_name")
        val KEY_TG_CHAT_MASKED = stringPreferencesKey("tg_chat_masked")
        val KEY_TG_CHAT_TITLE = stringPreferencesKey("tg_chat_title")
        val KEY_TG_CHAT_TYPE = stringPreferencesKey("tg_chat_type")
        val KEY_TG_MODE = stringPreferencesKey("tg_mode")
        val KEY_TG_VERIFIED_AT = longPreferencesKey("tg_verified_at")
        val KEY_TG_NEXT_UPDATE_OFFSET = longPreferencesKey("tg_next_update_offset")
        val KEY_TG_PROCESSED_COMMAND_IDS_JSON = stringPreferencesKey("tg_processed_command_ids_json")
        val KEY_TG_PROCESSED_UPDATE_IDS_JSON = stringPreferencesKey("tg_processed_update_ids_json")
        val KEY_TG_PENDING_REPLIES_JSON = stringPreferencesKey("tg_pending_replies_json")
        val KEY_BIOMETRIC_REQUIRED = booleanPreferencesKey("biometric_required_sensitive")
        val KEY_APP_INVENTORY_CONSENT = booleanPreferencesKey("app_inventory_consent")
        val KEY_PERIODIC_REPORT_ENABLED = booleanPreferencesKey("periodic_report_enabled")
        val KEY_LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold_pct")
        val KEY_OFFLINE_GRACE_SEC = intPreferencesKey("offline_grace_seconds")
        val KEY_TG_LANGUAGE = stringPreferencesKey("tg_language_pref")
        val KEY_TG_RESPONSE_STYLE = stringPreferencesKey("tg_response_style")
        val KEY_ANIMATION_INTENSITY = stringPreferencesKey("animation_intensity")
        val KEY_REDUCED_MOTION = booleanPreferencesKey("reduced_motion_enabled")
        val KEY_TG_NOTIFICATIONS_ENABLED = booleanPreferencesKey("tg_notifications_enabled")
        val KEY_WORKFLOW_CHECKPOINT_JSON = stringPreferencesKey("workflow_checkpoint_json")
    }
}
