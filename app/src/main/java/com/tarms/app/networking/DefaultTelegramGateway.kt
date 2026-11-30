package com.tarms.app.networking

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.networking.dto.TelegramGatewayEventRequestDto
import com.tarms.app.security.identity.DeviceIdentityManager
import com.tarms.app.security.validation.AuthorizationDecision
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import com.tarms.app.security.vault.DeviceAuthVault
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultTelegramGateway @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val backendApi: TarmsBackendApi,
    private val backendCallHelper: BackendCallHelper,
    private val deviceIdentityManager: DeviceIdentityManager,
    private val deviceAuthVault: DeviceAuthVault,
    private val validator: SecurityValidator,
    private val auditLogRepository: AuditLogRepository,
    private val timeProvider: TimeProvider,
) : TelegramGatewayContract {

    override suspend fun publishConsentedDiagnosticSummary(
        sessionId: String,
        snapshot: DeviceSnapshot,
    ): AppResult<Unit> {
        val consent = prefs.consentFlow.first()
        if (!consent.isAccepted || !consent.allowDiagnosticsSharing || !consent.allowSessionNotifications) {
            return AppResult.Failure(
                code = "CONSENT_REQUIRED",
                message = "Owner consent for diagnostics and session notifications is required.",
            )
        }
        val summary = "Consented diagnostic snapshot verified (battery=${snapshot.batteryPercent}%, transport=${snapshot.networkTransport.label})."
        return dispatchAuthorizedGatewayEvent(
            sessionId = sessionId,
            eventType = "DIAGNOSTIC_APPROVED_SUMMARY",
            rawSummary = summary,
        )
    }

    override suspend fun notifySessionStateChanged(
        sessionId: String,
        stateSummary: String,
    ): AppResult<Unit> {
        val consent = prefs.consentFlow.first()
        if (!consent.isAccepted || !consent.allowSessionNotifications) {
            return AppResult.Failure(
                code = "NOTIFICATIONS_DISABLED",
                message = "Session notifications are disabled by device owner.",
            )
        }
        return dispatchAuthorizedGatewayEvent(
            sessionId = sessionId,
            eventType = "SESSION_STATE_CHANGED",
            rawSummary = stateSummary,
        )
    }

    override suspend fun authorizeGatewayCommand(
        command: TelegramGatewayCommand,
    ): AppResult<Unit> {
        if (validator.containsProhibitedBotTokenPattern(command.payloadSummary) ||
            validator.containsProhibitedBotTokenPattern(command.requestedBy)
        ) {
            auditLogRepository.append(
                category = AuditCategory.CONNECTION,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Gateway Command Blocked (Secret Pattern)",
                detail = "Rejected Telegram gateway command containing prohibited bot token pattern.",
            )
            return AppResult.Failure(
                code = "PROHIBITED_BOT_TOKEN",
                message = "Telegram gateway payloads must never carry bot tokens.",
            )
        }

        val consent = prefs.consentFlow.first()
        val pairing = prefs.pairingStateFlow.first()
        val session = prefs.remoteSessionFlow.first()
        val telegramMeta = prefs.telegramMetadataFlow.first()
        val now = timeProvider.nowEpochMs()

        when (val decision = validator.evaluateSessionAccess(consent, pairing, now, session)) {
            is AuthorizationDecision.Denied -> {
                auditLogRepository.append(
                    category = AuditCategory.CONNECTION,
                    severity = AuditSeverity.SECURITY_ALERT,
                    title = "Unauthorized Telegram Gateway Command Blocked",
                    detail = decision.reason,
                )
                return AppResult.Failure(decision.code, decision.reason)
            }
            AuthorizationDecision.Authorized -> Unit
        }

        if (!telegramMeta.isConnected) {
            return AppResult.Failure(
                code = "TELEGRAM_NOT_CONNECTED",
                message = "Telegram Bot connection is not active.",
            )
        }
        if (telegramMeta.mode != TelegramConnectionMode.BACKEND_PROXY) {
            return AppResult.Failure(
                code = "BACKEND_PROXY_REQUIRED",
                message = "Remote management gateway commands require Authenticated Backend Proxy mode.",
            )
        }
        if (!command.serverAuthorized) {
            auditLogRepository.append(
                category = AuditCategory.CONNECTION,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Unauthenticated Telegram Command Rejected",
                detail = "Command ${command.requestId.take(10)}… lacks backend server authorization.",
            )
            return AppResult.Failure(
                code = "SERVER_AUTH_REQUIRED",
                message = "Telegram command is not authorized by the T.A.R.M.S. backend.",
            )
        }

        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        if (command.deviceId.isBlank() || command.deviceId != identity.deviceId) {
            auditLogRepository.append(
                category = AuditCategory.CONNECTION,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Gateway Device Mismatch Blocked",
                detail = "Rejected Telegram command targeting a different device ID.",
            )
            return AppResult.Failure(
                code = "DEVICE_IDENTITY_MISMATCH",
                message = "Gateway command device ID does not match this device.",
            )
        }

        val paired = pairing as PairingState.Paired
        if (!session.isActive || command.sessionId.isBlank() || command.sessionId != paired.sessionId || command.sessionId != session.sessionId) {
            return AppResult.Failure(
                code = "SESSION_MISMATCH",
                message = "Gateway command session ID does not match the active support session.",
            )
        }
        if (session.effectiveNow(now) >= command.expiresAtEpochMs) {
            return AppResult.Failure(
                code = "COMMAND_EXPIRED",
                message = "Telegram gateway command has expired.",
            )
        }
        if (command.action !in ALLOWED_GATEWAY_ACTIONS) {
            auditLogRepository.append(
                category = AuditCategory.CONNECTION,
                severity = AuditSeverity.SECURITY_ALERT,
                title = "Prohibited Gateway Action Blocked",
                detail = "Rejected disallowed gateway action '${validator.redactSecrets(command.action)}'.",
            )
            return AppResult.Failure(
                code = "ACTION_NOT_PERMITTED",
                message = "Requested gateway action is not permitted in T.A.R.M.S.",
            )
        }
        if (command.action == "DIAGNOSTICS_SNAPSHOT" &&
            (!consent.allowDiagnosticsSharing || ManagedScope.DIAGNOSTICS_READ_ONLY !in session.activeScopes)
        ) {
            return AppResult.Failure(
                code = "DIAGNOSTICS_SCOPE_DENIED",
                message = "Read-only diagnostics consent or session scope is not active.",
            )
        }

        return AppResult.Success(Unit)
    }

    private suspend fun dispatchAuthorizedGatewayEvent(
        sessionId: String,
        eventType: String,
        rawSummary: String,
    ): AppResult<Unit> {
        val telegramMeta = prefs.telegramMetadataFlow.first()
        if (!telegramMeta.isConnected) {
            return AppResult.Failure("TELEGRAM_NOT_CONNECTED", "No Telegram bot connected.")
        }
        if (telegramMeta.mode != TelegramConnectionMode.BACKEND_PROXY) {
            return AppResult.Failure(
                code = "BACKEND_PROXY_REQUIRED",
                message = "Direct-mode Telegram connections do not transmit backend management events.",
            )
        }

        val consent = prefs.consentFlow.first()
        val pairing = prefs.pairingStateFlow.first()
        val session = prefs.remoteSessionFlow.first()
        val now = timeProvider.nowEpochMs()
        when (val decision = validator.evaluateSessionAccess(consent, pairing, now, session)) {
            is AuthorizationDecision.Denied -> return AppResult.Failure(decision.code, decision.reason)
            AuthorizationDecision.Authorized -> Unit
        }
        val paired = pairing as PairingState.Paired
        if (sessionId.isBlank() || sessionId != paired.sessionId) {
            return AppResult.Failure("SESSION_MISMATCH", "Session ID does not match active paired session.")
        }

        val endpoint = prefs.settingsFlow.first().backendEndpointUrl.trim().trimEnd('/')
        if (endpoint.isEmpty() || validator.validateHttpsEndpoint(endpoint) !is ValidationResult.Valid) {
            return AppResult.Failure("BACKEND_NOT_CONFIGURED", "Valid HTTPS backend URL is required.")
        }
        val creds = deviceAuthVault.load()
            ?: return AppResult.Failure("DEVICE_TOKEN_MISSING", "Authenticated device session token missing.")
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val bearer = creds.sessionToken.ifBlank { creds.deviceToken }
        val safeSummary = validator.redactSecrets(rawSummary)

        return try {
            val response = backendCallHelper.executeIdempotent {
                backendApi.publishTelegramGatewayEvent(
                    url = "$endpoint/v1/telegram/gateway/events",
                    request = TelegramGatewayEventRequestDto(
                        requestId = UUID.randomUUID().toString(),
                        idempotencyKey = "tg-$eventType-${paired.sessionId}-$now",
                        deviceId = identity.deviceId,
                        sessionId = paired.sessionId,
                        eventType = eventType,
                        summary = safeSummary,
                        clientTimestampEpochMs = now,
                    ),
                    authorization = "Bearer $bearer",
                )
            }
            if (response.isSuccessful && response.body()?.delivered == true) {
                auditLogRepository.append(
                    category = AuditCategory.CONNECTION,
                    severity = AuditSeverity.INFO,
                    title = "Telegram Gateway Event Delivered",
                    detail = "Forwarded $eventType for session ${paired.sessionId.take(8)}… via backend proxy.",
                )
                AppResult.Success(Unit)
            } else {
                val err = backendCallHelper.parseError(response, "GATEWAY_DELIVERY_FAILED")
                AppResult.Failure(err.code, err.message)
            }
        } catch (e: Exception) {
            AppResult.Failure("NETWORK_OR_TLS_ERROR", validator.redactSecrets(e.message ?: "Gateway delivery failed."), e)
        }
    }

    private companion object {
        val ALLOWED_GATEWAY_ACTIONS = setOf(
            "DIAGNOSTICS_SNAPSHOT",
            "SESSION_STATUS",
            "SESSION_HEARTBEAT",
            "REVOKE_SESSION",
            "UNINSTALL_APP",
        )
    }
}
