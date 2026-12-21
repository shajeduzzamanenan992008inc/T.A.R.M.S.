package com.tarms.app.data.repository

import android.os.Build
import com.tarms.app.BuildConfig
import com.tarms.app.control.delivery.BackendDeliveredCommandBus
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.config.AppConfig
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingDiagnosticRequest
import com.tarms.app.domain.model.PendingUninstallRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.UninstallOutcome
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.networking.BackendCallHelper
import com.tarms.app.networking.TelegramGatewayContract
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.networking.dto.DeviceRegisterRequestDto
import com.tarms.app.networking.dto.DeviceUnpairRequestDto
import com.tarms.app.networking.dto.DiagnosticReportRequestDto
import com.tarms.app.networking.dto.DiagnosticSnapshotSummaryDto
import com.tarms.app.networking.dto.PairingInitiateRequestDto
import com.tarms.app.networking.dto.PairingVerifyRequestDto
import com.tarms.app.networking.dto.PendingUninstallRequestDto
import com.tarms.app.networking.dto.ScreenShareStateRequestDto
import com.tarms.app.networking.dto.SessionCreateRequestDto
import com.tarms.app.networking.dto.SessionHeartbeatRequestDto
import com.tarms.app.networking.dto.SessionRefreshRequestDto
import com.tarms.app.networking.dto.SessionRevokeRequestDto
import com.tarms.app.networking.dto.UninstallAckRequestDto
import com.tarms.app.security.identity.DeviceIdentity
import com.tarms.app.security.identity.DeviceIdentityManager
import com.tarms.app.security.session.AuthSessionEventBus
import com.tarms.app.security.validation.AuthorizationDecision
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import com.tarms.app.security.vault.DeviceAuthCredentials
import com.tarms.app.security.vault.DeviceAuthVault
import com.tarms.app.service.ScreenShareController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultPairingRepository @Inject constructor(
    private val prefs: TarmsPreferencesDataSource,
    private val backendApi: TarmsBackendApi,
    private val backendCallHelper: BackendCallHelper,
    private val deviceIdentityManager: DeviceIdentityManager,
    private val deviceAuthVault: DeviceAuthVault,
    private val diagnosticsProvider: DeviceDiagnosticsProvider,
    private val telegramGateway: TelegramGatewayContract,
    private val validator: SecurityValidator,
    private val auditLogRepository: AuditLogRepository,
    private val timeProvider: TimeProvider,
    private val screenShareController: ScreenShareController,
    private val authSessionEventBus: AuthSessionEventBus,
    private val deliveredCommandBus: BackendDeliveredCommandBus,
) : PairingRepository {

    constructor(
        prefs: TarmsPreferencesDataSource,
        backendApi: TarmsBackendApi,
        backendCallHelper: BackendCallHelper,
        deviceIdentityManager: DeviceIdentityManager,
        deviceAuthVault: DeviceAuthVault,
        diagnosticsProvider: DeviceDiagnosticsProvider,
        telegramGateway: TelegramGatewayContract,
        validator: SecurityValidator,
        auditLogRepository: AuditLogRepository,
        timeProvider: TimeProvider,
        screenShareController: ScreenShareController,
        authSessionEventBus: AuthSessionEventBus,
    ) : this(
        prefs = prefs,
        backendApi = backendApi,
        backendCallHelper = backendCallHelper,
        deviceIdentityManager = deviceIdentityManager,
        deviceAuthVault = deviceAuthVault,
        diagnosticsProvider = diagnosticsProvider,
        telegramGateway = telegramGateway,
        validator = validator,
        auditLogRepository = auditLogRepository,
        timeProvider = timeProvider,
        screenShareController = screenShareController,
        authSessionEventBus = authSessionEventBus,
        deliveredCommandBus = BackendDeliveredCommandBus(),
    )

    private val mutex = Mutex()

    override val pairingState: Flow<PairingState> = prefs.pairingStateFlow
    override val remoteSessionState: Flow<RemoteSessionState> = prefs.remoteSessionFlow
    override val deviceRegistration: Flow<DeviceRegistrationSummary> = prefs.deviceRegistrationFlow
    override val pendingDiagnosticRequest: Flow<PendingDiagnosticRequest?> = prefs.pendingDiagnosticRequestFlow
    override val pendingUninstallRequest: Flow<PendingUninstallRequest?> = prefs.pendingUninstallRequestFlow

    override suspend fun savePairingState(state: PairingState) {
        prefs.savePairingState(state)
    }

    override suspend fun ensureDeviceRegistered(): AppResult<DeviceRegistrationSummary> {
        val endpoint = validatedBackendUrl()
            ?: return AppResult.Failure("BACKEND_NOT_CONFIGURED", "Configure an HTTPS backend URL before registering this device.")
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val existingReg = prefs.deviceRegistrationFlow.first()
        val existingCreds = deviceAuthVault.load()
        if (existingReg.isRegistered &&
            existingReg.deviceId == identity.deviceId &&
            existingCreds?.deviceId == identity.deviceId &&
            existingCreds.deviceToken.isNotBlank()
        ) {
            return AppResult.Success(existingReg)
        }

        val requestId = UUID.randomUUID().toString()
        val request = DeviceRegisterRequestDto(
            requestId = requestId,
            idempotencyKey = "reg-${identity.deviceId}-${identity.publicKeyFingerprint}",
            deviceId = identity.deviceId,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidRelease = Build.VERSION.RELEASE ?: "unknown",
            sdkInt = Build.VERSION.SDK_INT,
            publicKeyAlgorithm = identity.algorithm,
            devicePublicKeyBase64 = identity.publicKeyBase64,
            publicKeyFingerprint = identity.publicKeyFingerprint,
            appVersion = BuildConfig.VERSION_NAME,
            clientProtocolVersion = AppConfig.CLIENT_PROTOCOL_VERSION,
        )
        return try {
            val response = backendCallHelper.executeIdempotent {
                backendApi.registerDevice(url = "$endpoint/v1/devices/register", request = request)
            }
            val body = response.body()
            if (!response.isSuccessful || body == null || !body.registered) {
                val err = backendCallHelper.parseError(response, "DEVICE_REGISTER_REJECTED")
                auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.WARNING, "Device Registration Rejected", err.message)
                return AppResult.Failure(err.code, err.message)
            }
            if (body.deviceId.isNotBlank() && body.deviceId != identity.deviceId) {
                auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.SECURITY_ALERT, "Device Identity Mismatch", "Backend returned mismatched deviceId during registration.")
                return AppResult.Failure("DEVICE_IDENTITY_MISMATCH", "Backend returned a device ID that does not match this device's Keystore key.")
            }
            if (body.deviceToken.isBlank()) {
                return AppResult.Failure("DEVICE_TOKEN_MISSING", "Backend registration did not issue a device credential.")
            }
            val now = timeProvider.nowEpochMs()
            val reg = DeviceRegistrationSummary(
                deviceId = identity.deviceId,
                publicKeyFingerprint = identity.publicKeyFingerprint,
                isRegistered = true,
                registeredAtEpochMs = body.registeredAtEpochMs.takeIf { it > 0L } ?: now,
            )
            deviceAuthVault.save(
                DeviceAuthCredentials(
                    deviceId = identity.deviceId,
                    deviceToken = body.deviceToken,
                    sessionId = existingCreds?.sessionId.orEmpty(),
                    sessionToken = existingCreds?.sessionToken.orEmpty(),
                ),
            )
            if (body.serverSigningPublicKeyBase64.isNotBlank()) {
                prefs.saveServerSigningPublicKey(body.serverSigningPublicKeyBase64)
            }
            prefs.saveDeviceRegistration(reg)
            auditLogRepository.append(
                category = AuditCategory.PAIRING,
                severity = AuditSeverity.INFO,
                title = "Device Identity Registered",
                detail = "Keystore device ${identity.deviceId.take(12)}… registered with backend.",
            )
            AppResult.Success(reg)
        } catch (e: Exception) {
            val msg = validator.redactSecrets(e.message ?: "Network failure during device registration.")
            AppResult.Failure("NETWORK_OR_TLS_ERROR", msg, e)
        }
    }

    override suspend fun initiatePairingOnBackend(pairingCode: PairingCode): AppResult<Unit> {
        val endpoint = validatedBackendUrl()
            ?: return AppResult.Failure("BACKEND_NOT_CONFIGURED", "HTTPS backend URL is not configured.")
        val regResult = ensureDeviceRegistered()
        if (regResult is AppResult.Failure) return regResult
        val creds = deviceAuthVault.load()
            ?: return AppResult.Failure("DEVICE_TOKEN_MISSING", "Device authentication credential unavailable.")
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val codeHash = validator.sha256Hex(pairingCode.code)
        val signature = deviceIdentityManager.signPayload(
            "INITIATE|${identity.deviceId}|$codeHash|${pairingCode.expiresAtEpochMs}".toByteArray(Charsets.UTF_8),
        )
        val request = PairingInitiateRequestDto(
            requestId = UUID.randomUUID().toString(),
            idempotencyKey = pairingCode.codeId.ifBlank { codeHash },
            deviceId = identity.deviceId,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidRelease = Build.VERSION.RELEASE ?: "unknown",
            pairingCode = pairingCode.code,
            pairingCodeHash = codeHash,
            devicePublicKeyFingerprint = identity.publicKeyFingerprint,
            deviceSignatureBase64 = signature,
            expiresAtEpochMs = pairingCode.expiresAtEpochMs,
            maxAttempts = pairingCode.maxAttempts,
            clientProtocolVersion = AppConfig.CLIENT_PROTOCOL_VERSION,
        )
        return try {
            val response = backendCallHelper.executeIdempotent {
                backendApi.initiatePairing(
                    url = "$endpoint/v1/pairing/initiate",
                    request = request,
                    authorization = "Bearer ${creds.deviceToken}",
                )
            }
            if (response.isSuccessful && response.body()?.accepted == true) {
                auditLogRepository.append(
                    category = AuditCategory.PAIRING,
                    severity = AuditSeverity.INFO,
                    title = "Pairing Code Registered with Backend",
                    detail = "Server tracking single-use pairing code ending in ${pairingCode.code.takeLast(4)}.",
                )
                AppResult.Success(Unit)
            } else {
                val err = backendCallHelper.parseError(response, "PAIRING_INITIATE_REJECTED")
                AppResult.Failure(err.code, err.message)
            }
        } catch (e: Exception) {
            AppResult.Failure("NETWORK_OR_TLS_ERROR", validator.redactSecrets(e.message ?: "Pairing initiation failed."), e)
        }
    }

    override suspend fun verifyWithBackend(
        code: String,
        operatorHint: String,
    ): AppResult<PairingState.Paired> = mutex.withLock {
        val consent = prefs.consentFlow.first()
        if (!consent.isAccepted) {
            return@withLock AppResult.Failure("CONSENT_REQUIRED", "Owner consent must be active before pairing verification.")
        }
        val settings = prefs.settingsFlow.first()
        val endpoint = settings.backendEndpointUrl.trim().trimEnd('/')
        if (endpoint.isEmpty()) {
            val failure = PairingState.AuthFailed("BACKEND_NOT_CONFIGURED", "No HTTPS backend configured. Verification failed closed.")
            prefs.savePairingState(failure)
            auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.WARNING, "Pairing Verification Failed Closed", "HTTPS backend URL is missing.")
            return@withLock AppResult.Failure(failure.code, failure.message)
        }
        val endpointCheck = validator.validateHttpsEndpoint(endpoint)
        if (endpointCheck is ValidationResult.Invalid) {
            val failure = PairingState.AuthFailed(endpointCheck.code, endpointCheck.reason)
            prefs.savePairingState(failure)
            return@withLock AppResult.Failure(failure.code, failure.message)
        }

        val normalizedCode = code.trim().uppercase()
        val codeHash = validator.sha256Hex(normalizedCode)
        val now = timeProvider.nowEpochMs()
        val currentPairing = prefs.pairingStateFlow.first()
        if (currentPairing is PairingState.Paired && !currentPairing.isExpired(now)) {
            return@withLock AppResult.Failure("PAIRING_ALREADY_ACTIVE", "Device already has an active pairing session.")
        }
        if (codeHash in prefs.consumedPairingHashesFlow.first()) {
            auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.SECURITY_ALERT, "Pairing Replay Blocked", "Rejected already-consumed pairing code.")
            return@withLock AppResult.Failure("PAIRING_CODE_REPLAY", "This single-use pairing code was already consumed. Generate a new code.")
        }

        val regResult = ensureDeviceRegistered()
        if (regResult is AppResult.Failure) {
            val failure = PairingState.AuthFailed(regResult.code, regResult.message)
            prefs.savePairingState(failure)
            return@withLock AppResult.Failure(regResult.code, regResult.message, regResult.cause)
        }
        val creds = deviceAuthVault.load()
            ?: return@withLock AppResult.Failure("DEVICE_TOKEN_MISSING", "Device token missing from Keystore vault.")
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val signature = deviceIdentityManager.signPayload("VERIFY|${identity.deviceId}|$codeHash|$now".toByteArray(Charsets.UTF_8))

        prefs.savePairingState(PairingState.PendingVerification(normalizedCode))
        return@withLock try {
            val response = backendCallHelper.executeIdempotent {
                backendApi.verifyPairing(
                    url = "$endpoint/v1/pairing/verify",
                    request = PairingVerifyRequestDto(
                        requestId = UUID.randomUUID().toString(),
                        idempotencyKey = "verify-${identity.deviceId}-$codeHash",
                        deviceId = identity.deviceId,
                        pairingCode = normalizedCode,
                        operatorHint = operatorHint,
                        devicePublicKeyFingerprint = identity.publicKeyFingerprint,
                        deviceSignatureBase64 = signature,
                        clientTimestampEpochMs = now,
                        clientProtocolVersion = AppConfig.CLIENT_PROTOCOL_VERSION,
                    ),
                    authorization = "Bearer ${creds.deviceToken}",
                )
            }
            val body = response.body()
            if (response.isSuccessful && body != null && body.authorized && body.sessionId.isNotBlank()) {
                if (body.deviceId.isNotBlank() && body.deviceId != identity.deviceId) {
                    val failure = PairingState.AuthFailed("DEVICE_IDENTITY_MISMATCH", "Server returned a mismatched device ID during pairing.")
                    prefs.savePairingState(failure)
                    auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.SECURITY_ALERT, "Device Identity Mismatch", failure.message)
                    return@withLock AppResult.Failure(failure.code, failure.message)
                }
                prefs.recordConsumedPairingHash(codeHash)
                val serverOffset = if (body.serverTimeEpochMs > 0L) body.serverTimeEpochMs - now else 0L
                val effectiveNow = now + serverOffset
                val timeoutMs = settings.sessionTimeoutMinutes * 60_000L
                val expiresAt = if (body.expiresAtEpochMs > effectiveNow) body.expiresAtEpochMs else effectiveNow + timeoutMs
                val scopes = body.scopes.mapNotNull { name -> ManagedScope.entries.firstOrNull { it.name == name } }
                    .toSet().ifEmpty { setOf(ManagedScope.DIAGNOSTICS_READ_ONLY) }

                deviceAuthVault.save(
                    creds.copy(
                        sessionId = body.sessionId,
                        sessionToken = body.sessionToken.ifBlank { creds.deviceToken },
                        refreshToken = body.refreshToken,
                    ),
                )
                val serverSigningKey = body.serverSigningPublicKeyBase64.ifBlank {
                    prefs.serverSigningPublicKeyFlow.first()
                }
                if (serverSigningKey.isNotBlank()) {
                    prefs.saveServerSigningPublicKey(serverSigningKey)
                }
                val paired = PairingState.Paired(
                    sessionId = body.sessionId,
                    operatorLabel = body.operatorLabel.ifBlank { operatorHint.ifBlank { "Authorized Operator" } },
                    pairedAtEpochMs = body.pairedAtEpochMs.takeIf { it > 0L } ?: effectiveNow,
                    expiresAtEpochMs = expiresAt,
                    grantedScopes = scopes,
                    deviceId = identity.deviceId,
                    keyFingerprint = identity.publicKeyFingerprint,
                    serverClockOffsetMs = serverOffset,
                    lastServerVerifiedAtEpochMs = body.serverTimeEpochMs.takeIf { it > 0L } ?: now,
                    serverSigningPublicKeyBase64 = serverSigningKey,
                )
                prefs.savePairingState(paired)
                auditLogRepository.append(
                    category = AuditCategory.PAIRING,
                    severity = AuditSeverity.INFO,
                    title = "Device Paired via HTTPS Backend",
                    detail = "Session ${paired.sessionId.take(8)}… authorized for ${paired.operatorLabel}.",
                )
                authSessionEventBus.markAuthenticated(source = "pairing_verify")
                AppResult.Success(paired)
            } else {
                val parsed = backendCallHelper.parseError(response, body?.errorCode?.ifBlank { null } ?: "BACKEND_AUTH_REJECTED")
                val reason = body?.message?.ifBlank { null } ?: parsed.message
                val errCode = if (body?.attemptsRemaining == 0) "PAIRING_ATTEMPTS_EXCEEDED" else parsed.code
                if (errCode == "PAIRING_CODE_REPLAY" || errCode == "PAIRING_ATTEMPTS_EXCEEDED") {
                    prefs.recordConsumedPairingHash(codeHash)
                }
                val failure = PairingState.AuthFailed(errCode, validator.redactSecrets(reason))
                prefs.savePairingState(failure)
                auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.SECURITY_ALERT, "Backend Rejected Pairing", failure.message)
                AppResult.Failure(failure.code, failure.message)
            }
        } catch (e: Exception) {
            val reason = "Fail-closed: HTTPS pairing verification failed (${validator.redactSecrets(e.message ?: "network error")})."
            val failure = PairingState.AuthFailed("NETWORK_OR_TLS_ERROR", reason)
            prefs.savePairingState(failure)
            auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.WARNING, "Pairing Verification Error", reason)
            AppResult.Failure(failure.code, reason, e)
        }
    }

    override suspend fun refreshAuthorizationStatus(): AppResult<PairingState> = mutex.withLock {
        val endpoint = validatedBackendUrl()
            ?: return@withLock AppResult.Failure("BACKEND_NOT_CONFIGURED", "HTTPS backend URL is not configured.")
        val creds = deviceAuthVault.load()
            ?: return@withLock AppResult.Failure("DEVICE_TOKEN_MISSING", "Device authentication token unavailable.")
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val bearer = creds.deviceToken.ifBlank { creds.sessionToken }
        return@withLock try {
            val response = backendApi.getDeviceAuthorizationStatus(
                url = "$endpoint/v1/devices/${identity.deviceId}/authorization",
                authorization = "Bearer $bearer",
                requestId = UUID.randomUUID().toString(),
            )
            val body = response.body()
            val now = timeProvider.nowEpochMs()
            if (!response.isSuccessful || body == null) {
                val err = backendCallHelper.parseError(response, "AUTHORIZATION_CHECK_FAILED")
                if (response.code() == 401 || response.code() == 403) {
                    applyRevocationLocked("Backend revoked device authorization (HTTP ${response.code()}).")
                }
                return@withLock AppResult.Failure(err.code, err.message)
            }
            if (body.deviceId.isNotBlank() && body.deviceId != identity.deviceId) {
                val failure = PairingState.AuthFailed("DEVICE_IDENTITY_MISMATCH", "Authorization status device ID mismatch.")
                prefs.savePairingState(failure)
                return@withLock AppResult.Failure(failure.code, failure.message)
            }
            if (body.revoked || !body.authorized || !body.paired) {
                val reason = body.revocationReason.ifBlank { body.message.ifBlank { "Authorization revoked by backend." } }
                val revoked = applyRevocationLocked(reason)
                return@withLock AppResult.Success(revoked)
            }
            val offset = if (body.serverTimeEpochMs > 0L) body.serverTimeEpochMs - now else 0L
            val current = prefs.pairingStateFlow.first() as? PairingState.Paired
            val scopes = body.grantedScopes.mapNotNull { s -> ManagedScope.entries.firstOrNull { it.name == s } }
                .toSet().ifEmpty { current?.grantedScopes ?: setOf(ManagedScope.DIAGNOSTICS_READ_ONLY) }
            val pinnedKey = body.serverSigningPublicKeyBase64
                .ifBlank { current?.serverSigningPublicKeyBase64.orEmpty() }
                .ifBlank { prefs.serverSigningPublicKeyFlow.first() }
            if (pinnedKey.isNotBlank()) {
                prefs.saveServerSigningPublicKey(pinnedKey)
            }
            val updated = (current ?: PairingState.Paired(
                sessionId = body.activeSessionId,
                operatorLabel = "Authorized Operator",
                pairedAtEpochMs = now + offset,
                expiresAtEpochMs = body.expiresAtEpochMs,
                grantedScopes = scopes,
                serverSigningPublicKeyBase64 = pinnedKey,
            )).copy(
                sessionId = body.activeSessionId.ifBlank { current?.sessionId.orEmpty() },
                expiresAtEpochMs = body.expiresAtEpochMs.takeIf { it > 0L } ?: current?.expiresAtEpochMs ?: now,
                grantedScopes = scopes,
                deviceId = identity.deviceId,
                keyFingerprint = identity.publicKeyFingerprint,
                serverClockOffsetMs = offset,
                lastServerVerifiedAtEpochMs = body.serverTimeEpochMs.takeIf { it > 0L } ?: now,
                serverSigningPublicKeyBase64 = pinnedKey,
            )
            if (updated.isExpired(now)) {
                val expired = applyExpirationLocked("Paired authorization expired on server clock.")
                return@withLock AppResult.Success(expired)
            }
            prefs.savePairingState(updated)
            AppResult.Success(updated)
        } catch (e: Exception) {
            markHeartbeatUnverifiedLocked("Authorization check failed offline — remote access paused.")
            AppResult.Failure("NETWORK_OR_TLS_ERROR", validator.redactSecrets(e.message ?: "Unable to verify authorization."), e)
        }
    }

    override suspend fun startSupportSession(scopes: Set<ManagedScope>): AppResult<RemoteSessionState> = mutex.withLock {
        val consent = prefs.consentFlow.first()
        val pairing = prefs.pairingStateFlow.first()
        val currentSession = prefs.remoteSessionFlow.first()
        val now = timeProvider.nowEpochMs()

        if (currentSession.isActive && !currentSession.isExpired(now)) {
            auditLogRepository.append(AuditCategory.SESSION, AuditSeverity.SECURITY_ALERT, "Duplicate Session Blocked", "Blocked starting a second concurrent support session.")
            return@withLock AppResult.Failure("SESSION_ALREADY_ACTIVE", "A remote support session is already active.")
        }
        when (val decision = validator.evaluateSessionAccess(consent, pairing, now)) {
            is AuthorizationDecision.Denied -> {
                auditLogRepository.append(AuditCategory.SESSION, AuditSeverity.SECURITY_ALERT, "Session Start Blocked (Fail-Closed)", decision.reason)
                return@withLock AppResult.Failure(decision.code, decision.reason)
            }
            AuthorizationDecision.Authorized -> Unit
        }
        val paired = pairing as PairingState.Paired
        val effectiveScopes = scopes.intersect(paired.grantedScopes)
        if (effectiveScopes.isEmpty()) {
            return@withLock AppResult.Failure("NO_AUTHORIZED_SCOPES", "Select at least one authorized support scope.")
        }
        val endpoint = validatedBackendUrl()
            ?: return@withLock AppResult.Failure("BACKEND_NOT_CONFIGURED", "HTTPS backend required before creating an authorized session.")
        val creds = deviceAuthVault.load()
            ?: return@withLock AppResult.Failure("DEVICE_TOKEN_MISSING", "Device credentials unavailable.")
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val timeoutMinutes = prefs.settingsFlow.first().sessionTimeoutMinutes
        val signature = deviceIdentityManager.signPayload(
            "SESSION_CREATE|${identity.deviceId}|${paired.sessionId}|${effectiveScopes.joinToString(",") { it.name }}|$now".toByteArray(Charsets.UTF_8),
        )
        return@withLock try {
            val response = backendCallHelper.executeIdempotent {
                backendApi.createSession(
                    url = "$endpoint/v1/sessions",
                    request = SessionCreateRequestDto(
                        requestId = UUID.randomUUID().toString(),
                        idempotencyKey = "session-${identity.deviceId}-${paired.sessionId}",
                        deviceId = identity.deviceId,
                        pairingSessionId = paired.sessionId,
                        requestedScopes = effectiveScopes.map { it.name },
                        requestedTimeoutMinutes = timeoutMinutes,
                        clientTimestampEpochMs = now,
                        deviceSignatureBase64 = signature,
                        clientProtocolVersion = AppConfig.CLIENT_PROTOCOL_VERSION,
                    ),
                    authorization = "Bearer ${creds.sessionToken.ifBlank { creds.deviceToken }}",
                )
            }
            val body = response.body()
            if (!response.isSuccessful || body == null || !body.authorized || body.revoked || body.sessionId.isBlank()) {
                val err = backendCallHelper.parseError(response, "SESSION_CREATE_REJECTED")
                if (body?.revoked == true || response.code() == 401 || response.code() == 403) {
                    applyRevocationLocked(body?.revocationReason?.ifBlank { null } ?: err.message)
                }
                return@withLock AppResult.Failure(err.code, err.message)
            }
            if (body.deviceId.isNotBlank() && body.deviceId != identity.deviceId) {
                return@withLock AppResult.Failure("DEVICE_IDENTITY_MISMATCH", "Session creation returned mismatched device identity.")
            }
            if (body.sessionToken.isNotBlank()) {
                deviceAuthVault.save(creds.copy(sessionId = body.sessionId, sessionToken = body.sessionToken))
            }
            val offset = if (body.serverTimeEpochMs > 0L) body.serverTimeEpochMs - now else paired.serverClockOffsetMs
            val serverScopes = body.activeScopes.mapNotNull { s -> ManagedScope.entries.firstOrNull { it.name == s } }
                .toSet().intersect(effectiveScopes).ifEmpty { effectiveScopes }
            val session = RemoteSessionState(
                isActive = true,
                sessionId = body.sessionId,
                deviceId = identity.deviceId,
                startedAtEpochMs = body.startedAtEpochMs.takeIf { it > 0L } ?: (now + offset),
                expiresAtEpochMs = body.expiresAtEpochMs.takeIf { it > 0L } ?: paired.expiresAtEpochMs,
                serverClockOffsetMs = offset,
                lastHeartbeatEpochMs = now,
                isAuthorizedByServer = true,
                heartbeatFailureCount = 0,
                activeScopes = serverScopes,
                statusMessage = "Active server-authorized support session for ${paired.operatorLabel}.",
            )
            prefs.saveRemoteSessionState(session)
            auditLogRepository.append(
                category = AuditCategory.SESSION,
                severity = AuditSeverity.INFO,
                title = "Remote Support Session Started",
                detail = "Session ${session.sessionId.orEmpty().take(8)}… started with scopes: ${serverScopes.joinToString { it.label }}",
            )
            telegramGateway.notifySessionStateChanged(body.sessionId, "Support session started")
            authSessionEventBus.markAuthenticated(source = "session_start")
            AppResult.Success(session)
        } catch (e: Exception) {
            val msg = validator.redactSecrets(e.message ?: "Failed to create server-authorized session.")
            auditLogRepository.append(AuditCategory.SESSION, AuditSeverity.WARNING, "Session Creation Failed", msg)
            AppResult.Failure("NETWORK_OR_TLS_ERROR", msg, e)
        }
    }

    override suspend fun refreshSessionStatus(): AppResult<RemoteSessionState> = mutex.withLock {
        val consent = prefs.consentFlow.first()
        if (!consent.isAccepted) {
            applyRevocationLocked("Consent revoked; session terminated.")
            return@withLock AppResult.Failure("CONSENT_REQUIRED", "Owner consent is not active.")
        }
        val pairing = prefs.pairingStateFlow.first() as? PairingState.Paired
        val session = prefs.remoteSessionFlow.first()
        val now = timeProvider.nowEpochMs()
        if (pairing == null || !session.isActive || session.sessionId.isNullOrBlank()) {
            return@withLock AppResult.Failure("NO_ACTIVE_SESSION", "No active support session to refresh.")
        }
        if (session.isExpired(now) || pairing.isExpired(now)) {
            applyExpirationLocked("Support session expired before status refresh.")
            return@withLock AppResult.Failure("SESSION_EXPIRED", "Support session has expired.")
        }
        val endpoint = validatedBackendUrl()
        val creds = deviceAuthVault.load()
        if (endpoint == null || creds == null) {
            markHeartbeatUnverifiedLocked("Backend endpoint or device token missing; session paused.")
            return@withLock AppResult.Failure("HEARTBEAT_UNVERIFIED", "Unable to verify session status with backend.")
        }
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val bearer = creds.sessionToken.ifBlank { creds.deviceToken }
        return@withLock try {
            val response = backendApi.getSessionStatus(
                url = "$endpoint/v1/sessions/${session.sessionId}",
                authorization = "Bearer $bearer",
                requestId = UUID.randomUUID().toString(),
            )
            val body = response.body()
            if (response.code() == 401 || response.code() == 403 || (body != null && (body.revoked || !body.authorized))) {
                val reason = body?.revocationReason?.ifBlank { null } ?: body?.message?.ifBlank { null } ?: "Session revoked by backend."
                applyRevocationLocked(reason)
                return@withLock AppResult.Failure("SESSION_REVOKED", reason)
            }
            if (!response.isSuccessful || body == null) {
                markHeartbeatUnverifiedLocked("Session status check failed (HTTP ${response.code()}); remote actions paused.")
                val err = backendCallHelper.parseError(response, "SESSION_STATUS_FAILED")
                return@withLock AppResult.Failure(err.code, err.message)
            }
            if ((body.deviceId.isNotBlank() && body.deviceId != identity.deviceId) ||
                (body.sessionId.isNotBlank() && body.sessionId != session.sessionId)
            ) {
                applyRevocationLocked("Session status identity mismatch detected; session terminated.")
                return@withLock AppResult.Failure("DEVICE_IDENTITY_MISMATCH", "Session status identity mismatch.")
            }
            val offset = if (body.serverTimeEpochMs > 0L) body.serverTimeEpochMs - now else session.serverClockOffsetMs
            val effectiveNow = now + offset
            val newExpiry = body.expiresAtEpochMs.takeIf { it > 0L } ?: session.expiresAtEpochMs ?: pairing.expiresAtEpochMs
            if (effectiveNow >= newExpiry) {
                applyExpirationLocked("Support session expired on authoritative server clock.")
                return@withLock AppResult.Failure("SESSION_EXPIRED", "Support session expired.")
            }
            val effectivePairing = if (body.serverSigningPublicKeyBase64.isNotBlank() && pairing.serverSigningPublicKeyBase64.isBlank()) {
                prefs.saveServerSigningPublicKey(body.serverSigningPublicKeyBase64)
                val updatedPairing = pairing.copy(serverSigningPublicKeyBase64 = body.serverSigningPublicKeyBase64)
                prefs.savePairingState(updatedPairing)
                updatedPairing
            } else {
                pairing
            }
            val serverScopes = body.activeScopes.mapNotNull { s -> ManagedScope.entries.firstOrNull { it.name == s } }
                .toSet().intersect(effectivePairing.grantedScopes).ifEmpty { session.activeScopes }
            val refreshed = session.copy(
                expiresAtEpochMs = newExpiry,
                serverClockOffsetMs = offset,
                isAuthorizedByServer = true,
                activeScopes = serverScopes,
                statusMessage = "Server session status verified (${body.status.ifBlank { "ACTIVE" }}).",
            )
            prefs.saveRemoteSessionState(refreshed)
            body.pendingUninstallRequest?.let { dto ->
                processIncomingUninstallRequestLocked(
                    dto = dto,
                    consent = consent,
                    paired = effectivePairing,
                    session = refreshed,
                    identity = identity,
                    now = now,
                    endpoint = endpoint,
                    bearerToken = bearer,
                )
            }
            AppResult.Success(refreshed)
        } catch (e: Exception) {
            markHeartbeatUnverifiedLocked("Session status check offline — remote actions paused until reconnected.")
            AppResult.Failure("NETWORK_OR_TLS_ERROR", validator.redactSecrets(e.message ?: "Unable to refresh session status."), e)
        }
    }

    override suspend fun refreshSessionToken(): AppResult<RemoteSessionState> = mutex.withLock {
        val consent = prefs.consentFlow.first()
        if (!consent.isAccepted) {
            applyRevocationLocked("Consent revoked; session terminated.")
            return@withLock AppResult.Failure("CONSENT_REQUIRED", "Owner consent is not active.")
        }
        val pairing = prefs.pairingStateFlow.first() as? PairingState.Paired
        val session = prefs.remoteSessionFlow.first()
        val now = timeProvider.nowEpochMs()
        if (pairing == null || !session.isActive || session.sessionId.isNullOrBlank()) {
            return@withLock AppResult.Failure("NO_ACTIVE_SESSION", "No active support session to refresh.")
        }
        if (session.isExpired(now) || pairing.isExpired(now)) {
            applyExpirationLocked("Support session expired before token rotation.")
            return@withLock AppResult.Failure("SESSION_EXPIRED", "Support session has expired.")
        }
        val endpoint = validatedBackendUrl()
            ?: return@withLock AppResult.Failure("BACKEND_NOT_CONFIGURED", "HTTPS backend URL is missing.")
        val creds = deviceAuthVault.load()
            ?: return@withLock AppResult.Failure("DEVICE_TOKEN_MISSING", "Session credentials unavailable.")
        if (creds.refreshToken.isBlank()) {
            return@withLock AppResult.Failure("REFRESH_TOKEN_MISSING", "No refresh token available for this session.")
        }
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        return@withLock try {
            val response = backendApi.refreshSession(
                url = "$endpoint/v1/sessions/refresh",
                request = SessionRefreshRequestDto(
                    requestId = UUID.randomUUID().toString(),
                    sessionId = session.sessionId,
                    refreshToken = creds.refreshToken,
                ),
            )
            val body = response.body()
            if (response.code() == 401 || response.code() == 403 || body?.revoked == true || body?.authorized == false) {
                val err = backendCallHelper.parseError(response, body?.code?.ifBlank { null } ?: "SESSION_REVOKED")
                applyRevocationLocked(err.message)
                return@withLock AppResult.Failure(err.code, err.message)
            }
            if (!response.isSuccessful || body == null || body.sessionToken.isBlank()) {
                val err = backendCallHelper.parseError(response, "TOKEN_REFRESH_FAILED")
                return@withLock AppResult.Failure(err.code, err.message)
            }
            if ((body.deviceId.isNotBlank() && body.deviceId != identity.deviceId) ||
                (body.sessionId.isNotBlank() && body.sessionId != session.sessionId)
            ) {
                applyRevocationLocked("Session token refresh identity mismatch detected.")
                return@withLock AppResult.Failure("DEVICE_IDENTITY_MISMATCH", "Session refresh identity mismatch.")
            }
            deviceAuthVault.save(
                creds.copy(
                    sessionToken = body.sessionToken,
                    refreshToken = body.refreshToken.ifBlank { creds.refreshToken },
                ),
            )
            val offset = if (body.serverTimeEpochMs > 0L) body.serverTimeEpochMs - now else session.serverClockOffsetMs
            val newExpiry = body.expiresAtEpochMs.takeIf { it > 0L } ?: session.expiresAtEpochMs ?: pairing.expiresAtEpochMs
            val updated = session.copy(
                expiresAtEpochMs = newExpiry,
                serverClockOffsetMs = offset,
                isAuthorizedByServer = true,
                heartbeatFailureCount = 0,
                statusMessage = "Short-lived session token rotated securely.",
            )
            prefs.saveRemoteSessionState(updated)
            auditLogRepository.append(
                category = AuditCategory.SESSION,
                severity = AuditSeverity.INFO,
                title = "Session Token Rotated",
                detail = "Rotated short-lived bearer token for session ${session.sessionId.take(8)}….",
            )
            AppResult.Success(updated)
        } catch (e: Exception) {
            markHeartbeatUnverifiedLocked("Token refresh failed offline — remote actions paused.")
            AppResult.Failure("NETWORK_OR_TLS_ERROR", validator.redactSecrets(e.message ?: "Unable to refresh session token."), e)
        }
    }

    override suspend fun reportScreenShareState(active: Boolean): AppResult<Unit> = mutex.withLock {
        val consent = prefs.consentFlow.first()
        val pairing = prefs.pairingStateFlow.first() as? PairingState.Paired
        val session = prefs.remoteSessionFlow.first()
        val now = timeProvider.nowEpochMs()
        if (!consent.isAccepted || pairing == null || !session.isActive || session.sessionId.isNullOrBlank()) {
            screenShareController.stopSharing("Guided screen share stopped: no active authorized session.")
            return@withLock AppResult.Failure("SESSION_INVALID", "Active authorized support session required for guided screen share.")
        }
        if (ManagedScope.GUIDED_SCREEN_SHARE !in session.activeScopes) {
            screenShareController.stopSharing("GUIDED_SCREEN_SHARE scope is not enabled for this session.")
            return@withLock AppResult.Failure("SCOPE_NOT_AUTHORIZED", "GUIDED_SCREEN_SHARE scope is not active.")
        }
        val endpoint = validatedBackendUrl()
        val creds = deviceAuthVault.load()
        if (endpoint == null || creds == null) {
            return@withLock if (active) {
                screenShareController.stopSharing("Guided screen share requires an authenticated HTTPS backend.")
                AppResult.Failure("BACKEND_NOT_CONFIGURED", "Authenticated HTTPS backend and credentials are required for guided screen share.")
            } else {
                AppResult.Success(Unit)
            }
        }
        return@withLock try {
            val response = backendApi.updateScreenShareState(
                url = "$endpoint/v1/sessions/${session.sessionId}/screenshare",
                request = ScreenShareStateRequestDto(
                    requestId = UUID.randomUUID().toString(),
                    active = active,
                    clientTimestampEpochMs = now,
                ),
                authorization = "Bearer ${creds.sessionToken.ifBlank { creds.deviceToken }}",
            )
            if (!response.isSuccessful) {
                val err = backendCallHelper.parseError(response, "SCREENSHARE_SYNC_REJECTED")
                if (response.code() == 401 || response.code() == 403) {
                    screenShareController.stopSharing(err.message)
                }
                return@withLock AppResult.Failure(err.code, err.message)
            }
            auditLogRepository.append(
                category = AuditCategory.SESSION,
                severity = AuditSeverity.INFO,
                title = if (active) "Guided Screen Share Active" else "Guided Screen Share Stopped",
                detail = if (active) {
                    "MediaProjection foreground service active with zero disk capture for session ${session.sessionId.take(8)}…."
                } else {
                    "Guided screen share stopped for session ${session.sessionId.take(8)}…."
                },
            )
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Failure("NETWORK_OR_TLS_ERROR", validator.redactSecrets(e.message ?: "Unable to sync screen share status."), e)
        }
    }

    override suspend fun sendHeartbeat(): AppResult<RemoteSessionState> = mutex.withLock {
        val consent = prefs.consentFlow.first()
        val pairing = prefs.pairingStateFlow.first()
        val session = prefs.remoteSessionFlow.first()
        val now = timeProvider.nowEpochMs()

        if (!consent.isAccepted) {
            applyRevocationLocked("Consent revoked; session terminated.")
            return@withLock AppResult.Failure("CONSENT_REQUIRED", "Owner consent is not active.")
        }
        val paired = pairing as? PairingState.Paired
        if (paired == null || !session.isActive || session.sessionId.isNullOrBlank()) {
            return@withLock AppResult.Failure("NO_ACTIVE_SESSION", "No active support session for heartbeat.")
        }
        if (session.isExpired(now) || paired.isExpired(now)) {
            applyExpirationLocked("Support session expired before heartbeat.")
            return@withLock AppResult.Failure("SESSION_EXPIRED", "Support session has expired.")
        }
        val endpoint = validatedBackendUrl()
        val creds = deviceAuthVault.load()
        if (endpoint == null || creds == null) {
            markHeartbeatUnverifiedLocked("Backend endpoint or device token missing; session paused.")
            return@withLock AppResult.Failure("HEARTBEAT_UNVERIFIED", "Unable to verify session authorization.")
        }
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val bearer = creds.sessionToken.ifBlank { creds.deviceToken }
        val signature = deviceIdentityManager.signPayload(
            "HEARTBEAT|${identity.deviceId}|${session.sessionId}|$now".toByteArray(Charsets.UTF_8),
        )
        return@withLock try {
            val response = backendApi.sendHeartbeat(
                url = "$endpoint/v1/sessions/${session.sessionId}/heartbeat",
                request = SessionHeartbeatRequestDto(
                    requestId = UUID.randomUUID().toString(),
                    deviceId = identity.deviceId,
                    sessionId = session.sessionId,
                    clientTimestampEpochMs = now,
                    activeScopes = session.activeScopes.map { it.name },
                    deviceSignatureBase64 = signature,
                ),
                authorization = "Bearer $bearer",
            )
            val body = response.body()
            if (response.code() == 401 || response.code() == 403 || (body != null && (body.revoked || !body.authorized))) {
                val reason = body?.revocationReason?.ifBlank { null } ?: body?.message?.ifBlank { null } ?: "Session revoked by backend."
                applyRevocationLocked(reason)
                return@withLock AppResult.Failure("SESSION_REVOKED", reason)
            }
            if (!response.isSuccessful || body == null) {
                markHeartbeatUnverifiedLocked("Heartbeat check failed (HTTP ${response.code()}); remote actions paused.")
                val err = backendCallHelper.parseError(response, "HEARTBEAT_REJECTED")
                return@withLock AppResult.Failure(err.code, err.message)
            }
            if ((body.deviceId.isNotBlank() && body.deviceId != identity.deviceId) ||
                (body.sessionId.isNotBlank() && body.sessionId != session.sessionId)
            ) {
                applyRevocationLocked("Heartbeat identity mismatch detected; session terminated.")
                return@withLock AppResult.Failure("DEVICE_IDENTITY_MISMATCH", "Heartbeat identity mismatch.")
            }

            val offset = if (body.serverTimeEpochMs > 0L) body.serverTimeEpochMs - now else session.serverClockOffsetMs
            val effectiveNow = now + offset
            val newExpiry = body.expiresAtEpochMs.takeIf { it > 0L } ?: session.expiresAtEpochMs ?: paired.expiresAtEpochMs
            if (effectiveNow >= newExpiry) {
                applyExpirationLocked("Support session expired according to authoritative server clock.")
                return@withLock AppResult.Failure("SESSION_EXPIRED", "Support session expired.")
            }

            val updatedSession = session.copy(
                expiresAtEpochMs = newExpiry,
                serverClockOffsetMs = offset,
                lastHeartbeatEpochMs = now,
                isAuthorizedByServer = true,
                heartbeatFailureCount = 0,
                statusMessage = "Heartbeat verified (${formatServerDelta(offset)}).",
            )
            val effectivePairing = if (paired.serverSigningPublicKeyBase64.isBlank()) {
                val fallbackKey = prefs.serverSigningPublicKeyFlow.first()
                paired.copy(
                    expiresAtEpochMs = newExpiry,
                    serverClockOffsetMs = offset,
                    lastServerVerifiedAtEpochMs = body.serverTimeEpochMs.takeIf { it > 0L } ?: now,
                    serverSigningPublicKeyBase64 = fallbackKey,
                )
            } else {
                paired.copy(
                    expiresAtEpochMs = newExpiry,
                    serverClockOffsetMs = offset,
                    lastServerVerifiedAtEpochMs = body.serverTimeEpochMs.takeIf { it > 0L } ?: now,
                )
            }
            prefs.saveRemoteSessionState(updatedSession)
            prefs.savePairingState(effectivePairing)

            body.pendingDiagnosticRequest?.let { dto ->
                val scope = ManagedScope.entries.firstOrNull { it.name == dto.requestedScope }
                if (scope == ManagedScope.DIAGNOSTICS_READ_ONLY &&
                    dto.serverAuthorized &&
                    dto.deviceId == identity.deviceId &&
                    dto.sessionId == session.sessionId &&
                    effectiveNow < dto.expiresAtEpochMs
                ) {
                    val pending = PendingDiagnosticRequest(
                        requestId = dto.requestId,
                        deviceId = dto.deviceId,
                        sessionId = dto.sessionId,
                        requestedScope = scope,
                        reason = validator.redactSecrets(dto.reason.ifBlank { "Read-only diagnostic health check" }),
                        requestedByOperator = dto.requestedByOperator.ifBlank { effectivePairing.operatorLabel },
                        issuedAtEpochMs = dto.issuedAtEpochMs,
                        expiresAtEpochMs = dto.expiresAtEpochMs,
                        serverAuthorized = true,
                    )
                    prefs.savePendingDiagnosticRequest(pending)
                    auditLogRepository.append(
                        category = AuditCategory.SESSION,
                        severity = AuditSeverity.INFO,
                        title = "Pending Diagnostic Request Received",
                        detail = "Request ${dto.requestId.take(10)}… awaits owner approval.",
                    )
                } else {
                    auditLogRepository.append(
                        category = AuditCategory.SESSION,
                        severity = AuditSeverity.SECURITY_ALERT,
                        title = "Rejected Invalid Diagnostic Request",
                        detail = "Dropped unverified or mismatched diagnostic request from heartbeat.",
                    )
                }
            }

            body.pendingUninstallRequest?.let { dto ->
                processIncomingUninstallRequestLocked(
                    dto = dto,
                    consent = consent,
                    paired = effectivePairing,
                    session = updatedSession,
                    identity = identity,
                    now = now,
                    endpoint = endpoint,
                    bearerToken = bearer,
                )
            }
            if (body.pendingCommands.isNotEmpty()) {
                deliveredCommandBus.publish(body.pendingCommands)
            }
            AppResult.Success(updatedSession)
        } catch (e: Exception) {
            markHeartbeatUnverifiedLocked("Backend heartbeat offline — remote actions paused until reconnected.")
            auditLogRepository.append(AuditCategory.SESSION, AuditSeverity.WARNING, "Heartbeat Offline (Fail-Closed)", "Remote session authorization paused while backend is unreachable.")
            AppResult.Failure("HEARTBEAT_OFFLINE", validator.redactSecrets(e.message ?: "Heartbeat failed offline."), e)
        }
    }

    override suspend fun approveDiagnosticRequest(requestId: String): AppResult<Unit> = mutex.withLock {
        val pending = prefs.pendingDiagnosticRequestFlow.first()
        if (pending == null || pending.requestId != requestId) {
            return@withLock AppResult.Failure("REQUEST_NOT_FOUND", "Pending diagnostic request no longer exists.")
        }
        val consent = prefs.consentFlow.first()
        val pairing = prefs.pairingStateFlow.first()
        val session = prefs.remoteSessionFlow.first()
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val now = timeProvider.nowEpochMs()

        when (val decision = validator.evaluateDiagnosticRequest(pending, consent, pairing, session, identity.deviceId, now)) {
            is AuthorizationDecision.Denied -> {
                prefs.savePendingDiagnosticRequest(null)
                auditLogRepository.append(AuditCategory.SESSION, AuditSeverity.SECURITY_ALERT, "Diagnostic Approval Blocked", decision.reason)
                return@withLock AppResult.Failure(decision.code, decision.reason)
            }
            AuthorizationDecision.Authorized -> Unit
        }

        val endpoint = validatedBackendUrl()
            ?: return@withLock AppResult.Failure("BACKEND_NOT_CONFIGURED", "HTTPS backend URL is missing.")
        val creds = deviceAuthVault.load()
            ?: return@withLock AppResult.Failure("DEVICE_TOKEN_MISSING", "Session authentication credential missing.")

        return@withLock try {
            val snapshot = diagnosticsProvider.captureSnapshot()
            val signature = deviceIdentityManager.signPayload(
                "DIAG|${pending.requestId}|${identity.deviceId}|${pending.sessionId}|${snapshot.capturedAtEpochMs}".toByteArray(Charsets.UTF_8),
            )
            val response = backendCallHelper.executeIdempotent {
                backendApi.submitDiagnosticReport(
                    url = "$endpoint/v1/diagnostics/report",
                    request = DiagnosticReportRequestDto(
                        requestId = pending.requestId,
                        idempotencyKey = "diag-${pending.requestId}",
                        deviceId = identity.deviceId,
                        sessionId = pending.sessionId,
                        approvedByOwner = true,
                        scope = ManagedScope.DIAGNOSTICS_READ_ONLY.name,
                        deviceSignatureBase64 = signature,
                        snapshot = DiagnosticSnapshotSummaryDto(
                            manufacturer = snapshot.manufacturer,
                            model = snapshot.model,
                            androidRelease = snapshot.androidRelease,
                            sdkInt = snapshot.sdkInt,
                            batteryPercent = snapshot.batteryPercent,
                            isCharging = snapshot.isCharging,
                            usedRamMb = snapshot.usedRamMb,
                            totalRamMb = snapshot.totalRamMb,
                            usedStorageGb = snapshot.usedStorageGb,
                            totalStorageGb = snapshot.totalStorageGb,
                            networkTransport = snapshot.networkTransport.name,
                            capturedAtEpochMs = snapshot.capturedAtEpochMs,
                        ),
                    ),
                    authorization = "Bearer ${creds.sessionToken.ifBlank { creds.deviceToken }}",
                )
            }
            if (!response.isSuccessful || response.body()?.accepted != true) {
                val err = backendCallHelper.parseError(response, "DIAGNOSTIC_UPLOAD_REJECTED")
                return@withLock AppResult.Failure(err.code, err.message)
            }
            prefs.savePendingDiagnosticRequest(null)
            auditLogRepository.append(
                category = AuditCategory.SESSION,
                severity = AuditSeverity.INFO,
                title = "Diagnostic Request Approved & Sent",
                detail = "Owner approved read-only snapshot for request ${pending.requestId.take(10)}….",
            )
            telegramGateway.publishConsentedDiagnosticSummary(pending.sessionId, snapshot)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            AppResult.Failure("DIAGNOSTIC_EXPORT_FAILED", validator.redactSecrets(e.message ?: "Unable to export diagnostics."), e)
        }
    }

    override suspend fun denyDiagnosticRequest(requestId: String): Unit = mutex.withLock {
        val pending = prefs.pendingDiagnosticRequestFlow.first()
        if (pending == null || pending.requestId == requestId) {
            prefs.savePendingDiagnosticRequest(null)
            auditLogRepository.append(
                category = AuditCategory.CONSENT,
                severity = AuditSeverity.INFO,
                title = "Diagnostic Request Denied",
                detail = "Device owner denied diagnostic request ${requestId.take(10)}…. No device data was transmitted.",
            )
        }
    }

    override suspend fun reportUninstallOutcome(
        requestId: String,
        outcome: UninstallOutcome,
        detail: String,
    ): AppResult<Unit> = mutex.withLock {
        val now = timeProvider.nowEpochMs()
        val safeDetail = validator.redactSecrets(detail)
        val pending = prefs.pendingUninstallRequestFlow.first()
        val session = prefs.remoteSessionFlow.first()
        val pairing = prefs.pairingStateFlow.first() as? PairingState.Paired
        val sessionId = pending?.takeIf { it.requestId == requestId }?.sessionId
            ?: session.sessionId
            ?: pairing?.sessionId.orEmpty()

        if (outcome != UninstallOutcome.USER_PRESENTED) {
            prefs.savePendingUninstallRequest(null)
        }
        if (outcome == UninstallOutcome.CANCELLED_BY_USER ||
            outcome == UninstallOutcome.REJECTED_EXPIRED ||
            outcome == UninstallOutcome.REJECTED_INVALID
        ) {
            prefs.recordConsumedUninstallRequestId(requestId)
        }

        auditLogRepository.append(
            category = AuditCategory.PAIRING,
            severity = if (outcome == UninstallOutcome.CANCELLED_BY_USER) AuditSeverity.INFO else AuditSeverity.SECURITY_ALERT,
            title = when (outcome) {
                UninstallOutcome.UNINSTALL_REQUESTED_UNCONFIRMED -> "Uninstall Requested — Final Status Unconfirmed"
                UninstallOutcome.CANCELLED_BY_USER -> "Remote Uninstall Cancelled by User"
                UninstallOutcome.REJECTED_EXPIRED -> "Expired Remote Uninstall Rejected"
                UninstallOutcome.REJECTED_INVALID -> "Invalid Remote Uninstall Rejected"
                UninstallOutcome.USER_PRESENTED -> "Remote Uninstall Presented to User"
            },
            detail = safeDetail.ifBlank { "Request ${requestId.take(12)}… outcome=${outcome.name}" },
        )

        val endpoint = validatedBackendUrl()
            ?: return@withLock AppResult.Failure("BACKEND_NOT_CONFIGURED", "HTTPS backend URL is missing.")
        val creds = deviceAuthVault.load()
            ?: return@withLock AppResult.Failure("DEVICE_TOKEN_MISSING", "Session authentication credential missing.")
        if (sessionId.isBlank()) {
            return@withLock AppResult.Failure("SESSION_MISSING", "No active session ID for uninstall acknowledgement.")
        }
        val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
        val sigPayload = "UNINSTALL_ACK|$requestId|${identity.deviceId}|$sessionId|${outcome.name}|$now"
        val sig = deviceIdentityManager.signPayload(sigPayload.toByteArray(Charsets.UTF_8))

        return@withLock try {
            val response = backendCallHelper.executeIdempotent {
                backendApi.acknowledgeUninstallRequest(
                    url = "$endpoint/v1/uninstall/ack",
                    request = UninstallAckRequestDto(
                        requestId = requestId,
                        idempotencyKey = "uninst-ack-$requestId-${outcome.name}",
                        deviceId = identity.deviceId,
                        sessionId = sessionId,
                        outcome = outcome.name,
                        detail = safeDetail,
                        clientTimestampEpochMs = now,
                        deviceSignatureBase64 = sig,
                    ),
                    authorization = "Bearer ${creds.sessionToken.ifBlank { creds.deviceToken }}",
                )
            }
            if (response.isSuccessful && response.body()?.accepted == true) {
                AppResult.Success(Unit)
            } else {
                val err = backendCallHelper.parseError(response, "UNINSTALL_ACK_REJECTED")
                AppResult.Failure(err.code, err.message)
            }
        } catch (e: Exception) {
            AppResult.Failure("NETWORK_OR_TLS_ERROR", validator.redactSecrets(e.message ?: "Unable to report uninstall outcome."), e)
        }
    }

    private suspend fun processIncomingUninstallRequestLocked(
        dto: PendingUninstallRequestDto,
        consent: com.tarms.app.domain.model.ConsentRecord,
        paired: PairingState.Paired,
        session: RemoteSessionState,
        identity: DeviceIdentity,
        now: Long,
        endpoint: String,
        bearerToken: String,
    ) {
        val req = PendingUninstallRequest(
            requestId = dto.requestId,
            deviceId = dto.deviceId,
            sessionId = dto.sessionId,
            targetPackageName = dto.targetPackageName,
            requestedByOperator = dto.requestedByOperator.ifBlank { paired.operatorLabel },
            reason = validator.redactSecrets(dto.reason.ifBlank { "Owner-initiated remote uninstall request" }),
            nonce = dto.nonce,
            issuedAtEpochMs = dto.issuedAtEpochMs,
            expiresAtEpochMs = dto.expiresAtEpochMs,
            serverAuthorized = dto.serverAuthorized,
            serverSignatureBase64 = dto.serverSignatureBase64,
        )
        val consumed = prefs.consumedUninstallRequestIdsFlow.first().toSet()
        when (
            val decision = validator.evaluateUninstallRequest(
                request = req,
                consent = consent,
                pairingState = paired,
                sessionState = session,
                expectedDeviceId = identity.deviceId,
                expectedPackageName = BuildConfig.APPLICATION_ID,
                nowEpochMs = now,
                consumedRequestIds = consumed,
                verifyServerSignature = deviceIdentityManager::verifySignature,
            )
        ) {
            AuthorizationDecision.Authorized -> {
                val currentPending = prefs.pendingUninstallRequestFlow.first()
                if (currentPending?.requestId != req.requestId) {
                    prefs.savePendingUninstallRequest(req)
                    auditLogRepository.append(
                        category = AuditCategory.PAIRING,
                        severity = AuditSeverity.SECURITY_ALERT,
                        title = "Signed Uninstall Request Verified",
                        detail = "Verified request ${req.requestId.take(12)}… for ${req.targetPackageName}; awaiting physical user approval.",
                    )
                }
            }
            is AuthorizationDecision.Denied -> {
                if (decision.code != "UNINSTALL_REQUEST_REPLAYED") {
                    auditLogRepository.append(
                        category = AuditCategory.PAIRING,
                        severity = AuditSeverity.SECURITY_ALERT,
                        title = "Rejected Invalid Remote Uninstall Request",
                        detail = "${decision.code}: ${decision.reason}",
                    )
                }
                if (decision.code == "UNINSTALL_REQUEST_EXPIRED" ||
                    decision.code == "INVALID_SERVER_SIGNATURE" ||
                    decision.code == "TARGET_PACKAGE_FORBIDDEN"
                ) {
                    prefs.recordConsumedUninstallRequestId(req.requestId)
                    prefs.savePendingUninstallRequest(null)
                    val ackOutcome = if (decision.code == "UNINSTALL_REQUEST_EXPIRED") {
                        UninstallOutcome.REJECTED_EXPIRED
                    } else {
                        UninstallOutcome.REJECTED_INVALID
                    }
                    try {
                        val sig = deviceIdentityManager.signPayload(
                            "UNINSTALL_ACK|${req.requestId}|${identity.deviceId}|${session.sessionId}|${ackOutcome.name}|$now".toByteArray(Charsets.UTF_8),
                        )
                        backendApi.acknowledgeUninstallRequest(
                            url = "$endpoint/v1/uninstall/ack",
                            request = UninstallAckRequestDto(
                                requestId = req.requestId,
                                idempotencyKey = "uninst-reject-${req.requestId}",
                                deviceId = identity.deviceId,
                                sessionId = session.sessionId.orEmpty(),
                                outcome = ackOutcome.name,
                                detail = decision.reason,
                                clientTimestampEpochMs = now,
                                deviceSignatureBase64 = sig,
                            ),
                            authorization = "Bearer $bearerToken",
                        )
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    override suspend fun stopSupportSession(reason: String) {
        mutex.withLock {
            val now = timeProvider.nowEpochMs()
            val safeReason = validator.redactSecrets(reason)
            val current = prefs.remoteSessionFlow.first()
            val currentPairing = prefs.pairingStateFlow.first()
            val endpoint = validatedBackendUrl()
            val creds = deviceAuthVault.load()
            val identity = deviceIdentityManager.getOrCreateDeviceIdentity()
            if (current.isActive && !current.sessionId.isNullOrBlank() && endpoint != null) {
                try {
                    backendApi.revokeSession(
                        url = "$endpoint/v1/sessions/revoke",
                        request = SessionRevokeRequestDto(
                            requestId = UUID.randomUUID().toString(),
                            idempotencyKey = "stop-${current.sessionId}",
                            deviceId = identity.deviceId,
                            sessionId = current.sessionId,
                            reason = safeReason,
                            revokedByDeviceOwner = true,
                        ),
                        authorization = creds?.let { "Bearer ${it.sessionToken.ifBlank { it.deviceToken }}" },
                    )
                } catch (_: Exception) {
                }
            }
            screenShareController.stopSharing(safeReason)
            prefs.savePendingDiagnosticRequest(null)
            prefs.savePendingUninstallRequest(null)
            if (creds != null && (creds.sessionId.isNotBlank() || creds.sessionToken.isNotBlank() || creds.refreshToken.isNotBlank())) {
                deviceAuthVault.save(creds.copy(sessionId = "", sessionToken = "", refreshToken = ""))
            }
            if (current.isActive || currentPairing is PairingState.Paired) {
                prefs.saveRemoteSessionState(RemoteSessionState(isActive = false, statusMessage = safeReason))
                if (currentPairing is PairingState.Paired) {
                    prefs.savePairingState(PairingState.Revoked(revokedAtEpochMs = now, reason = safeReason))
                }
                auditLogRepository.append(AuditCategory.SESSION, AuditSeverity.INFO, "Remote Support Session Ended", safeReason)
                current.sessionId?.let { telegramGateway.notifySessionStateChanged(it, safeReason) }
            }
        }
    }

    override suspend fun revokePairing(reason: String) {
        mutex.withLock {
            applyRevocationLocked(reason)
        }
    }

    override suspend fun unpairDevice(reason: String) {
        mutex.withLock {
            val reg = prefs.deviceRegistrationFlow.first()
            val creds = deviceAuthVault.load()
            val pairing = prefs.pairingStateFlow.first()
            val session = prefs.remoteSessionFlow.first()
            val deviceId = reg.deviceId.ifBlank { creds?.deviceId.orEmpty() }
            val sessionId = session.sessionId ?: (pairing as? PairingState.Paired)?.sessionId.orEmpty()
            val endpoint = validatedBackendUrl()
            if (endpoint != null && deviceId.isNotBlank()) {
                try {
                    backendCallHelper.executeIdempotent(maxAttempts = 1) {
                        backendApi.unpairDevice(
                            url = "$endpoint/v1/devices/unpair",
                            request = DeviceUnpairRequestDto(
                                requestId = UUID.randomUUID().toString(),
                                idempotencyKey = "unpair-$deviceId-$sessionId",
                                deviceId = deviceId,
                                sessionId = sessionId,
                                reason = reason,
                                wipeServerSession = true,
                            ),
                            authorization = creds?.deviceToken?.takeIf { it.isNotBlank() }?.let { "Bearer $it" },
                        )
                    }
                } catch (_: Exception) {
                }
            }
            screenShareController.stopSharing(reason)
            val hadPairedOrRegistered = reg.isRegistered || creds != null || pairing != PairingState.Unpaired || session.isActive
            prefs.savePendingDiagnosticRequest(null)
            prefs.savePendingUninstallRequest(null)
            prefs.saveRemoteSessionState(RemoteSessionState(isActive = false, statusMessage = reason))
            prefs.savePairingState(PairingState.Unpaired)
            prefs.saveDeviceRegistration(DeviceRegistrationSummary())
            deviceAuthVault.clear()
            deviceIdentityManager.resetIdentity()
            if (hadPairedOrRegistered) {
                auditLogRepository.append(
                    category = AuditCategory.PAIRING,
                    severity = AuditSeverity.SECURITY_ALERT,
                    title = "Device Unpaired & Keys Wiped",
                    detail = "${validator.redactSecrets(reason)}. Keystore identity and encrypted device tokens cleared.",
                )
            }
        }
    }

    private suspend fun applyRevocationLocked(reason: String): PairingState.Revoked {
        val now = timeProvider.nowEpochMs()
        val safeReason = validator.redactSecrets(reason)
        authSessionEventBus.invalidate(safeReason, source = "pairing_revocation")
        screenShareController.stopSharing(safeReason)
        val currentSession = prefs.remoteSessionFlow.first()
        val currentPairing = prefs.pairingStateFlow.first()
        val creds = deviceAuthVault.load()
        val endpoint = validatedBackendUrl()
        val sessionId = currentSession.sessionId ?: (currentPairing as? PairingState.Paired)?.sessionId
        if (!sessionId.isNullOrBlank() && endpoint != null && currentPairing !is PairingState.Revoked) {
            try {
                backendApi.revokeSession(
                    url = "$endpoint/v1/sessions/revoke",
                    request = SessionRevokeRequestDto(
                        requestId = UUID.randomUUID().toString(),
                        idempotencyKey = "revoke-$sessionId",
                        deviceId = creds?.deviceId.orEmpty(),
                        sessionId = sessionId,
                        reason = safeReason,
                        revokedByDeviceOwner = true,
                    ),
                    authorization = creds?.deviceToken?.takeIf { it.isNotBlank() }?.let { "Bearer $it" },
                )
            } catch (_: Exception) {
            }
        }
        val revoked = PairingState.Revoked(revokedAtEpochMs = now, reason = safeReason)
        prefs.savePendingDiagnosticRequest(null)
        prefs.savePendingUninstallRequest(null)
        prefs.savePairingState(revoked)
        prefs.saveRemoteSessionState(RemoteSessionState(isActive = false, statusMessage = safeReason))
        if (creds != null) {
            deviceAuthVault.save(creds.copy(sessionId = "", sessionToken = "", refreshToken = ""))
        }
        if (currentPairing !is PairingState.Revoked || currentSession.isActive) {
            auditLogRepository.append(AuditCategory.PAIRING, AuditSeverity.SECURITY_ALERT, "Device Pairing Revoked", safeReason)
        }
        return revoked
    }

    private suspend fun applyExpirationLocked(reason: String): PairingState.Expired {
        val now = timeProvider.nowEpochMs()
        screenShareController.stopSharing(reason)
        authSessionEventBus.invalidate(validator.redactSecrets(reason), source = "session_expiry")
        val expired = PairingState.Expired(expiredAtEpochMs = now, reason = reason)
        prefs.savePendingDiagnosticRequest(null)
        prefs.savePendingUninstallRequest(null)
        prefs.savePairingState(expired)
        prefs.saveRemoteSessionState(RemoteSessionState(isActive = false, statusMessage = reason))
        auditLogRepository.append(AuditCategory.SESSION, AuditSeverity.WARNING, "Session Expired", reason)
        return expired
    }

    private suspend fun markHeartbeatUnverifiedLocked(reason: String) {
        val session = prefs.remoteSessionFlow.first()
        if (session.isActive) {
            prefs.saveRemoteSessionState(
                session.copy(
                    isAuthorizedByServer = false,
                    heartbeatFailureCount = session.heartbeatFailureCount + 1,
                    statusMessage = reason,
                ),
            )
        }
    }

    private suspend fun validatedBackendUrl(): String? {
        val url = prefs.settingsFlow.first().backendEndpointUrl.trim().trimEnd('/')
        if (url.isEmpty()) return null
        return if (validator.validateHttpsEndpoint(url) is ValidationResult.Valid) url else null
    }

    private fun formatServerDelta(offsetMs: Long): String =
        if (offsetMs == 0L) "clock synced" else "skew ${offsetMs / 1000L}s adjusted"
}
