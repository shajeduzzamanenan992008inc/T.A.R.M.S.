package com.tarms.app.data.repository

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConnectionState
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConnectionRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.DiagnosticsRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URI
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultAuditLogRepository @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val timeProvider: TimeProvider,
) : AuditLogRepository {

    private val mutex = Mutex()
    private val validator = SecurityValidator()

    override val logs: Flow<List<AuditLogEntry>> = prefs.auditLogsFlow

    override suspend fun append(
        category: AuditCategory,
        severity: AuditSeverity,
        title: String,
        detail: String,
    ) {
        mutex.withLock {
            val current = prefs.auditLogsFlow.first()
            val entry = AuditLogEntry(
                id = UUID.randomUUID().toString(),
                timestampEpochMs = timeProvider.nowEpochMs(),
                category = category,
                severity = severity,
                title = validator.redactSecrets(title),
                detail = validator.redactSecrets(detail),
            )
            prefs.saveAuditLogs(listOf(entry) + current)
        }
    }

    override suspend fun clearNonSecurityLogs() {
        mutex.withLock {
            val current = prefs.auditLogsFlow.first()
            val retained = current.filter { it.severity == AuditSeverity.SECURITY_ALERT }
            prefs.saveAuditLogs(retained)
        }
    }
}

@Singleton
class DefaultConsentRepository @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val auditLogRepository: AuditLogRepository,
    private val timeProvider: TimeProvider,
) : ConsentRepository {

    override val consentRecord: Flow<ConsentRecord> = prefs.consentFlow

    override suspend fun acceptConsent(
        allowDiagnostics: Boolean,
        allowSessionNotifications: Boolean,
    ) {
        val record = ConsentRecord(
            isAccepted = true,
            policyVersion = ConsentRecord.CURRENT_POLICY_VERSION,
            acceptedAtEpochMs = timeProvider.nowEpochMs(),
            allowDiagnosticsSharing = allowDiagnostics,
            allowSessionNotifications = allowSessionNotifications,
        )
        prefs.saveConsent(record)
        auditLogRepository.append(
            category = AuditCategory.CONSENT,
            severity = AuditSeverity.INFO,
            title = "Owner Consent Granted",
            detail = "Policy ${record.policyVersion} accepted (diagnostics=$allowDiagnostics, notifications=$allowSessionNotifications).",
        )
    }

    override suspend fun updateDiagnosticsOptIn(enabled: Boolean) {
        val current = prefs.consentFlow.first()
        prefs.saveConsent(current.copy(allowDiagnosticsSharing = enabled))
        auditLogRepository.append(
            category = AuditCategory.CONSENT,
            severity = AuditSeverity.INFO,
            title = if (enabled) "Diagnostics Sharing Enabled" else "Diagnostics Sharing Disabled",
            detail = "Device owner updated read-only diagnostics consent to $enabled.",
        )
    }

    override suspend fun updateSessionNotificationsOptIn(enabled: Boolean) {
        val current = prefs.consentFlow.first()
        prefs.saveConsent(current.copy(allowSessionNotifications = enabled))
    }

    override suspend fun revokeAllConsent() {
        prefs.saveConsent(ConsentRecord(isAccepted = false))
        auditLogRepository.append(
            category = AuditCategory.CONSENT,
            severity = AuditSeverity.SECURITY_ALERT,
            title = "All Owner Consents Revoked",
            detail = "Owner revoked remote management consent. All pairing and session access is locked.",
        )
    }
}

@Singleton
class DefaultSettingsRepository @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val validator: SecurityValidator,
    private val auditLogRepository: AuditLogRepository,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = prefs.settingsFlow

    override suspend fun setThemePreference(preference: ThemePreference) {
        prefs.setThemePreference(preference)
    }

    override suspend fun setSessionTimeoutMinutes(minutes: Int) {
        prefs.setSessionTimeoutMinutes(minutes)
        auditLogRepository.append(
            category = AuditCategory.SYSTEM,
            severity = AuditSeverity.INFO,
            title = "Session Timeout Updated",
            detail = "Auto-expiry window set to ${minutes.coerceIn(5, 120)} minutes.",
        )
    }

    override suspend fun setTelemetryOptIn(enabled: Boolean) {
        prefs.setTelemetryOptIn(enabled)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        prefs.setOnboardingCompleted(completed)
    }

    override suspend fun setBackendEndpointUrl(url: String): AppResult<String> {
        val trimmed = url.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            prefs.setBackendEndpointUrl("")
            auditLogRepository.append(
                category = AuditCategory.CONNECTION,
                severity = AuditSeverity.INFO,
                title = "Backend Endpoint Cleared",
                detail = "Cleared configured HTTPS backend URL.",
            )
            return AppResult.Success("")
        }
        if (validator.containsProhibitedBotTokenPattern(trimmed)) {
            auditLogRepository.append(
                category = AuditCategory.CONNECTION,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Prohibited Credential Input Blocked",
                detail = "Rejected endpoint containing a Telegram bot token pattern.",
            )
            return AppResult.Failure(
                code = "PROHIBITED_BOT_TOKEN",
                message = "Telegram bot tokens must never be entered on the Android client.",
            )
        }
        return when (val result = validator.validateHttpsEndpoint(trimmed)) {
            is ValidationResult.Valid -> {
                prefs.setBackendEndpointUrl(trimmed)
                auditLogRepository.append(
                    category = AuditCategory.CONNECTION,
                    severity = AuditSeverity.INFO,
                    title = "HTTPS Backend Endpoint Saved",
                    detail = "Configured secure backend endpoint host.",
                )
                AppResult.Success(trimmed)
            }
            is ValidationResult.Invalid -> {
                auditLogRepository.append(
                    category = AuditCategory.CONNECTION,
                    severity = AuditSeverity.WARNING,
                    title = "Rejected Non-Compliant Endpoint",
                    detail = result.reason,
                )
                AppResult.Failure(result.code, result.reason)
            }
        }
    }

    override suspend fun setRequireBiometricForSensitiveActions(enabled: Boolean) {
        prefs.setRequireBiometricForSensitiveActions(enabled)
        auditLogRepository.append(
            category = AuditCategory.SYSTEM,
            severity = AuditSeverity.INFO,
            title = if (enabled) "Biometric Gate Enabled" else "Biometric Gate Disabled",
            detail = "Owner biometric confirmation requirement for sensitive actions set to $enabled.",
        )
    }

    override suspend fun setAppInventoryConsentGranted(granted: Boolean) {
        prefs.setAppInventoryConsentGranted(granted)
        auditLogRepository.append(
            category = AuditCategory.CONSENT,
            severity = AuditSeverity.INFO,
            title = if (granted) "App Inventory Consent Granted" else "App Inventory Consent Revoked",
            detail = "Consented launcher application inventory sharing set to $granted.",
        )
    }

    override suspend fun setPeriodicTelemetryReportEnabled(enabled: Boolean) {
        prefs.setPeriodicTelemetryReportEnabled(enabled)
        auditLogRepository.append(
            category = AuditCategory.SYSTEM,
            severity = AuditSeverity.INFO,
            title = if (enabled) "Periodic Telemetry Work Enabled" else "Periodic Telemetry Work Disabled",
            detail = "Background WorkManager periodic reporting set to $enabled.",
        )
    }

    override suspend fun setAlertThresholdPreferences(lowBatteryPct: Int, offlineGraceSeconds: Int) {
        prefs.setAlertThresholdPreferences(lowBatteryPct, offlineGraceSeconds)
    }
}

@Singleton
class DefaultDiagnosticsRepository @Inject constructor(
    private val diagnosticsProvider: DeviceDiagnosticsProvider,
) : DiagnosticsRepository {
    override suspend fun getDeviceSnapshot(): AppResult<DeviceSnapshot> {
        return try {
            AppResult.Success(diagnosticsProvider.captureSnapshot())
        } catch (e: Exception) {
            AppResult.Failure(
                code = "DIAGNOSTICS_ERROR",
                message = e.message ?: "Unable to capture device diagnostics.",
                cause = e,
            )
        }
    }
}

@Singleton
class DefaultConnectionRepository @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val diagnosticsProvider: DeviceDiagnosticsProvider,
    private val backendApi: TarmsBackendApi,
    private val validator: SecurityValidator,
    private val auditLogRepository: AuditLogRepository,
    private val timeProvider: TimeProvider,
) : ConnectionRepository {

    private val connectionStateFlow = MutableStateFlow<ConnectionState>(ConnectionState.NotConfigured)
    private val lastCheckedFlow = MutableStateFlow<Long?>(null)

    override val connectionSnapshot: Flow<ConnectionStatusSnapshot> = combine(
        prefs.settingsFlow,
        connectionStateFlow,
        lastCheckedFlow,
    ) { settings, state, checkedAt ->
        val transport = diagnosticsProvider.currentNetworkTransport()
        val effectiveState = when {
            transport == NetworkTransport.NONE -> ConnectionState.NetworkUnavailable
            settings.backendEndpointUrl.isBlank() -> ConnectionState.NotConfigured
            else -> state
        }
        ConnectionStatusSnapshot(
            backendBaseUrl = settings.backendEndpointUrl,
            networkTransport = transport,
            connectionState = effectiveState,
            lastCheckedEpochMs = checkedAt,
        )
    }

    override suspend fun checkHealth(): AppResult<ConnectionStatusSnapshot> {
        val settings = prefs.settingsFlow.first()
        val transport = diagnosticsProvider.currentNetworkTransport()
        val endpoint = settings.backendEndpointUrl.trim().trimEnd('/')
        val now = timeProvider.nowEpochMs()
        lastCheckedFlow.value = now

        if (transport == NetworkTransport.NONE) {
            connectionStateFlow.value = ConnectionState.NetworkUnavailable
            return AppResult.Failure("NETWORK_UNAVAILABLE", "Device is currently offline.")
        }

        if (endpoint.isEmpty()) {
            connectionStateFlow.value = ConnectionState.NotConfigured
            return AppResult.Failure(
                code = "BACKEND_NOT_CONFIGURED",
                message = "No HTTPS backend endpoint configured yet.",
            )
        }

        if (validator.validateHttpsEndpoint(endpoint) is ValidationResult.Invalid) {
            connectionStateFlow.value = ConnectionState.AuthError("Invalid non-HTTPS endpoint.")
            return AppResult.Failure("HTTPS_REQUIRED", "Only valid HTTPS endpoints are permitted.")
        }

        connectionStateFlow.value = ConnectionState.Connecting
        val start = System.currentTimeMillis()
        return try {
            val response = backendApi.checkHealth("$endpoint/v1/health")
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            val checkedAt = timeProvider.nowEpochMs()
            lastCheckedFlow.value = checkedAt
            if (response.isSuccessful) {
                val host = URI(endpoint).host ?: endpoint
                val connected = ConnectionState.Connected(
                    endpointHost = host,
                    latencyMs = latency,
                    checkedAtEpochMs = checkedAt,
                )
                connectionStateFlow.value = connected
                auditLogRepository.append(
                    category = AuditCategory.CONNECTION,
                    severity = AuditSeverity.INFO,
                    title = "Backend Health Verified",
                    detail = "HTTPS check to $host succeeded in ${latency}ms.",
                )
                AppResult.Success(
                    ConnectionStatusSnapshot(
                        backendBaseUrl = endpoint,
                        networkTransport = transport,
                        connectionState = connected,
                        lastCheckedEpochMs = checkedAt,
                    ),
                )
            } else {
                val msg = "Backend health check returned HTTP ${response.code()}."
                connectionStateFlow.value = ConnectionState.AuthError(msg)
                auditLogRepository.append(
                    category = AuditCategory.CONNECTION,
                    severity = AuditSeverity.WARNING,
                    title = "Backend Health Check Failed",
                    detail = msg,
                )
                AppResult.Failure("HTTP_${response.code()}", msg)
            }
        } catch (e: Exception) {
            val msg = e.message ?: "TLS or connection failure"
            connectionStateFlow.value = ConnectionState.Disconnected
            auditLogRepository.append(
                category = AuditCategory.CONNECTION,
                severity = AuditSeverity.WARNING,
                title = "Backend Unreachable",
                detail = msg,
            )
            AppResult.Failure("CONNECTION_FAILED", msg, e)
        }
    }
}
