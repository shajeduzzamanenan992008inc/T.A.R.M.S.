package com.tarms.app.domain.repository

import com.tarms.app.core.common.AppResult
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingDiagnosticRequest
import com.tarms.app.domain.model.PendingUninstallRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.model.UninstallOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface PairingRepository {
    val pairingState: Flow<PairingState>
    val remoteSessionState: Flow<RemoteSessionState>
    val deviceRegistration: Flow<DeviceRegistrationSummary>
        get() = flowOf(DeviceRegistrationSummary())
    val pendingDiagnosticRequest: Flow<PendingDiagnosticRequest?>
        get() = flowOf(null)
    val pendingUninstallRequest: Flow<PendingUninstallRequest?>
        get() = flowOf(null)

    suspend fun savePairingState(state: PairingState)
    suspend fun ensureDeviceRegistered(): AppResult<DeviceRegistrationSummary> =
        AppResult.Failure("NOT_IMPLEMENTED", "Device registration unavailable.")
    suspend fun initiatePairingOnBackend(pairingCode: PairingCode): AppResult<Unit> =
        AppResult.Success(Unit)
    suspend fun verifyWithBackend(code: String, operatorHint: String): AppResult<PairingState.Paired>
    suspend fun refreshAuthorizationStatus(): AppResult<PairingState> =
        AppResult.Failure("NOT_IMPLEMENTED", "Authorization status unavailable.")
    suspend fun revokePairing(reason: String)
    suspend fun unpairDevice(reason: String = "Device unpaired by owner") {
        revokePairing(reason)
    }
    suspend fun startSupportSession(scopes: Set<ManagedScope>): AppResult<RemoteSessionState>
    suspend fun refreshSessionStatus(): AppResult<RemoteSessionState> =
        AppResult.Failure("NOT_IMPLEMENTED", "Session status unavailable.")
    suspend fun refreshSessionToken(): AppResult<RemoteSessionState> =
        AppResult.Failure("NOT_IMPLEMENTED", "Session token refresh unavailable.")
    suspend fun sendHeartbeat(): AppResult<RemoteSessionState> =
        AppResult.Failure("NOT_IMPLEMENTED", "Heartbeat unavailable.")
    suspend fun reportScreenShareState(active: Boolean): AppResult<Unit> =
        AppResult.Success(Unit)
    suspend fun stopSupportSession(reason: String)
    suspend fun approveDiagnosticRequest(requestId: String): AppResult<Unit> =
        AppResult.Failure("NOT_IMPLEMENTED", "Diagnostic approval unavailable.")
    suspend fun denyDiagnosticRequest(requestId: String) = Unit
    suspend fun reportUninstallOutcome(
        requestId: String,
        outcome: UninstallOutcome,
        detail: String = "",
    ): AppResult<Unit> = AppResult.Success(Unit)
}

interface TelegramConnectionRepository {
    val connectionState: Flow<TelegramConnectionStatus>
    suspend fun initializeFromStorage(): TelegramConnectionStatus
    suspend fun connect(
        rawBotToken: String,
        rawChatId: String,
    ): AppResult<TelegramConnectionStatus.Connected>
    suspend fun verifyActiveConnection(): AppResult<TelegramConnectionStatus.Connected>
    suspend fun disconnect(reason: String = "Disconnected by device owner")
}

interface ConsentRepository {
    val consentRecord: Flow<ConsentRecord>
    suspend fun acceptConsent(allowDiagnostics: Boolean, allowSessionNotifications: Boolean)
    suspend fun updateDiagnosticsOptIn(enabled: Boolean)
    suspend fun updateSessionNotificationsOptIn(enabled: Boolean)
    suspend fun revokeAllConsent()
}

interface AuditLogRepository {
    val logs: Flow<List<AuditLogEntry>>
    suspend fun append(
        category: AuditCategory,
        severity: AuditSeverity,
        title: String,
        detail: String,
    )
    suspend fun clearNonSecurityLogs()
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemePreference(preference: ThemePreference)
    suspend fun setSessionTimeoutMinutes(minutes: Int)
    suspend fun setTelemetryOptIn(enabled: Boolean)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setBackendEndpointUrl(url: String): AppResult<String>
    suspend fun setRequireBiometricForSensitiveActions(enabled: Boolean) {}
    suspend fun setAppInventoryConsentGranted(granted: Boolean) {}
    suspend fun setPeriodicTelemetryReportEnabled(enabled: Boolean) {}
    suspend fun setAlertThresholdPreferences(lowBatteryPct: Int, offlineGraceSeconds: Int) {}
}

interface DiagnosticsRepository {
    suspend fun getDeviceSnapshot(): AppResult<DeviceSnapshot>
}

interface ConnectionRepository {
    val connectionSnapshot: Flow<ConnectionStatusSnapshot>
    suspend fun checkHealth(): AppResult<ConnectionStatusSnapshot>
}
