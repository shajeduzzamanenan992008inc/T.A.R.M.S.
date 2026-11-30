package com.tarms.app.security.validation

import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingDiagnosticRequest
import com.tarms.app.domain.model.PendingUninstallRequest
import com.tarms.app.domain.model.RemoteSessionState
import java.net.URI
import java.security.MessageDigest
import javax.inject.Inject

sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val code: String, val reason: String) : ValidationResult
}

sealed interface AuthorizationDecision {
    data object Authorized : AuthorizationDecision
    data class Denied(val code: String, val reason: String) : AuthorizationDecision
}

class SecurityValidator @Inject constructor() {

    fun validateHttpsEndpoint(rawUrl: String): ValidationResult {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid(
                code = "ENDPOINT_EMPTY",
                reason = "Backend endpoint URL cannot be blank.",
            )
        }
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return ValidationResult.Invalid(
                code = "ENDPOINT_MALFORMED",
                reason = "Backend endpoint URL is malformed.",
            )
        }
        if (!"https".equals(uri.scheme, ignoreCase = true)) {
            return ValidationResult.Invalid(
                code = "HTTPS_REQUIRED",
                reason = "Cleartext HTTP is prohibited. Only HTTPS endpoints are allowed.",
            )
        }
        if (uri.host.isNullOrBlank()) {
            return ValidationResult.Invalid(
                code = "HOST_MISSING",
                reason = "HTTPS URL must include a valid host name.",
            )
        }
        if (!uri.userInfo.isNullOrBlank()) {
            return ValidationResult.Invalid(
                code = "EMBEDDED_CREDENTIALS",
                reason = "URLs must not embed credentials.",
            )
        }
        return ValidationResult.Valid
    }

    fun validatePairingCodeFormat(rawCode: String): ValidationResult {
        val normalized = rawCode.trim().uppercase()
        if (!PAIRING_CODE_REGEX.matches(normalized)) {
            return ValidationResult.Invalid(
                code = "PAIRING_CODE_FORMAT",
                reason = "Pairing code must match XXXX-XXXX using valid pairing characters.",
            )
        }
        return ValidationResult.Valid
    }

    fun validatePairingCodeActive(
        pairingCode: PairingCode,
        nowEpochMs: Long,
    ): ValidationResult {
        val formatResult = validatePairingCodeFormat(pairingCode.code)
        if (formatResult is ValidationResult.Invalid) {
            return formatResult
        }
        if (pairingCode.isExpired(nowEpochMs)) {
            return ValidationResult.Invalid(
                code = "PAIRING_CODE_EXPIRED",
                reason = "Pairing code has expired. Generate a fresh code.",
            )
        }
        return ValidationResult.Valid
    }

    fun validateTelegramBotToken(rawToken: String): ValidationResult {
        val trimmed = rawToken.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid(
                code = "TOKEN_EMPTY",
                reason = "Telegram Bot Token is required.",
            )
        }
        if (!TELEGRAM_BOT_TOKEN_STRICT_REGEX.matches(trimmed)) {
            return ValidationResult.Invalid(
                code = "TOKEN_FORMAT_INVALID",
                reason = "Invalid Telegram Bot Token format. Expected numeric bot ID and secret key separated by ':'.",
            )
        }
        return ValidationResult.Valid
    }

    fun validateTelegramChatId(rawChatId: String): ValidationResult {
        val trimmed = rawChatId.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid(
                code = "CHAT_ID_EMPTY",
                reason = "Telegram Chat ID is required.",
            )
        }
        if (!TELEGRAM_CHAT_ID_REGEX.matches(trimmed)) {
            return ValidationResult.Invalid(
                code = "CHAT_ID_FORMAT_INVALID",
                reason = "Invalid Chat ID format. Enter a numeric Chat ID (e.g. 123456789 or -100...) or @channel_username.",
            )
        }
        return ValidationResult.Valid
    }

    fun containsProhibitedBotTokenPattern(input: String): Boolean {
        return TELEGRAM_BOT_TOKEN_REGEX.containsMatchIn(input.trim())
    }

    fun redactSecrets(input: String): String {
        if (input.isBlank()) return input
        return input
            .replace(TELEGRAM_URL_BOT_PATH_REGEX, "/bot[REDACTED]")
            .replace(TELEGRAM_BOT_TOKEN_REGEX, "[REDACTED_TOKEN]")
            .replace(BEARER_TOKEN_REGEX, "Bearer [REDACTED]")
            .replace(RAW_CHAT_ID_JSON_REGEX, "\"chatId\":\"[REDACTED]\"")
    }

    fun maskChatId(rawChatId: String): String {
        val trimmed = rawChatId.trim()
        if (trimmed.length <= 4) return "••••"
        return "${trimmed.take(3)}••••${trimmed.takeLast(2)}"
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun evaluateSessionAccess(
        consent: ConsentRecord,
        pairingState: PairingState,
        nowEpochMs: Long,
        sessionState: RemoteSessionState? = null,
    ): AuthorizationDecision {
        if (!consent.isAccepted) {
            return AuthorizationDecision.Denied(
                code = "CONSENT_REQUIRED",
                reason = "Device owner consent is required before remote management is permitted.",
            )
        }
        return when (pairingState) {
            is PairingState.Paired -> {
                if (pairingState.sessionId.isBlank()) {
                    AuthorizationDecision.Denied(
                        code = "MISSING_SESSION_ID",
                        reason = "Authenticated session identifier is missing.",
                    )
                } else if (pairingState.isExpired(nowEpochMs)) {
                    AuthorizationDecision.Denied(
                        code = "SESSION_EXPIRED",
                        reason = "Paired session has expired. Re-pairing is required.",
                    )
                } else if (sessionState != null && sessionState.isActive && !sessionState.isAuthorizedByServer) {
                    AuthorizationDecision.Denied(
                        code = "HEARTBEAT_UNVERIFIED",
                        reason = "Session authorization could not be confirmed with the backend. Reconnect and send heartbeat to verify.",
                    )
                } else {
                    AuthorizationDecision.Authorized
                }
            }
            PairingState.Unpaired,
            is PairingState.CodeGenerated,
            is PairingState.PendingVerification,
            is PairingState.Expired,
            is PairingState.Revoked,
            is PairingState.AuthFailed -> AuthorizationDecision.Denied(
                code = "DEVICE_NOT_PAIRED",
                reason = "Fail-closed: device is not actively paired with an authorized backend session.",
            )
        }
    }

    fun evaluateDiagnosticRequest(
        request: PendingDiagnosticRequest,
        consent: ConsentRecord,
        pairingState: PairingState,
        sessionState: RemoteSessionState,
        expectedDeviceId: String,
        nowEpochMs: Long,
    ): AuthorizationDecision {
        if (!consent.isAccepted || !consent.allowDiagnosticsSharing) {
            return AuthorizationDecision.Denied(
                code = "DIAGNOSTICS_CONSENT_DISABLED",
                reason = "Owner diagnostics sharing consent is disabled or revoked.",
            )
        }
        val sessionGate = evaluateSessionAccess(consent, pairingState, nowEpochMs, sessionState)
        if (sessionGate is AuthorizationDecision.Denied) {
            return sessionGate
        }
        val paired = pairingState as PairingState.Paired
        if (!request.serverAuthorized) {
            return AuthorizationDecision.Denied(
                code = "SERVER_AUTH_REQUIRED",
                reason = "Diagnostic request lacks backend server authorization.",
            )
        }
        if (request.deviceId.isBlank() || request.deviceId != expectedDeviceId) {
            return AuthorizationDecision.Denied(
                code = "DEVICE_IDENTITY_MISMATCH",
                reason = "Diagnostic request device ID does not match this device's Keystore identity.",
            )
        }
        if (request.sessionId.isBlank() || request.sessionId != paired.sessionId || !sessionState.isActive) {
            return AuthorizationDecision.Denied(
                code = "SESSION_MISMATCH",
                reason = "Diagnostic request session ID does not match the active support session.",
            )
        }
        if (!sessionState.isAuthorizedByServer) {
            return AuthorizationDecision.Denied(
                code = "HEARTBEAT_UNVERIFIED",
                reason = "Backend authorization heartbeat is unverified or offline.",
            )
        }
        if (request.requestedScope !in sessionState.activeScopes || request.requestedScope != ManagedScope.DIAGNOSTICS_READ_ONLY) {
            return AuthorizationDecision.Denied(
                code = "SCOPE_NOT_AUTHORIZED",
                reason = "Requested diagnostic scope is not granted by the active session.",
            )
        }
        if (request.isExpired(paired.effectiveNow(nowEpochMs))) {
            return AuthorizationDecision.Denied(
                code = "DIAGNOSTIC_REQUEST_EXPIRED",
                reason = "Diagnostic request has expired.",
            )
        }
        return AuthorizationDecision.Authorized
    }

    fun evaluateUninstallRequest(
        request: PendingUninstallRequest,
        consent: ConsentRecord,
        pairingState: PairingState,
        sessionState: RemoteSessionState,
        expectedDeviceId: String,
        expectedPackageName: String,
        nowEpochMs: Long,
        consumedRequestIds: Set<String>,
        verifyServerSignature: (payloadUtf8: ByteArray, signatureBase64: String, serverPublicKeyBase64: String) -> Boolean,
    ): AuthorizationDecision {
        if (request.requestId.isBlank() || request.nonce.isBlank()) {
            return AuthorizationDecision.Denied(
                code = "INVALID_UNINSTALL_REQUEST",
                reason = "Uninstall request is missing required request identifier or nonce.",
            )
        }
        if (request.requestId in consumedRequestIds) {
            return AuthorizationDecision.Denied(
                code = "UNINSTALL_REQUEST_REPLAYED",
                reason = "Uninstall request ${request.requestId} was already processed or dismissed.",
            )
        }
        if (request.targetPackageName != expectedPackageName) {
            return AuthorizationDecision.Denied(
                code = "TARGET_PACKAGE_FORBIDDEN",
                reason = "Owner-controlled uninstall targets only $expectedPackageName.",
            )
        }
        val sessionGate = evaluateSessionAccess(consent, pairingState, nowEpochMs, sessionState)
        if (sessionGate is AuthorizationDecision.Denied) {
            return sessionGate
        }
        val paired = pairingState as PairingState.Paired
        if (!request.serverAuthorized) {
            return AuthorizationDecision.Denied(
                code = "SERVER_AUTH_REQUIRED",
                reason = "Uninstall request lacks backend server authorization.",
            )
        }
        if (request.deviceId.isBlank() || request.deviceId != expectedDeviceId) {
            return AuthorizationDecision.Denied(
                code = "DEVICE_IDENTITY_MISMATCH",
                reason = "Uninstall request device ID does not match this device's Keystore identity.",
            )
        }
        if (request.sessionId.isBlank() ||
            request.sessionId != paired.sessionId ||
            !sessionState.isActive ||
            sessionState.sessionId != paired.sessionId
        ) {
            return AuthorizationDecision.Denied(
                code = "SESSION_MISMATCH",
                reason = "Uninstall request session ID does not match the active support session.",
            )
        }
        if (!sessionState.isAuthorizedByServer) {
            return AuthorizationDecision.Denied(
                code = "HEARTBEAT_UNVERIFIED",
                reason = "Backend session authorization could not be verified.",
            )
        }
        if (request.isExpired(paired.effectiveNow(nowEpochMs))) {
            return AuthorizationDecision.Denied(
                code = "UNINSTALL_REQUEST_EXPIRED",
                reason = "Signed uninstall request has expired.",
            )
        }
        if (paired.serverSigningPublicKeyBase64.isBlank()) {
            return AuthorizationDecision.Denied(
                code = "SERVER_SIGNING_KEY_MISSING",
                reason = "Server ECDSA signing key has not been pinned during pairing.",
            )
        }
        if (request.serverSignatureBase64.isBlank() ||
            !verifyServerSignature(
                request.canonicalSigningPayload().toByteArray(Charsets.UTF_8),
                request.serverSignatureBase64,
                paired.serverSigningPublicKeyBase64,
            )
        ) {
            return AuthorizationDecision.Denied(
                code = "INVALID_SERVER_SIGNATURE",
                reason = "Server ECDSA signature verification failed for remote uninstall request.",
            )
        }
        return AuthorizationDecision.Authorized
    }

    private companion object {
        val PAIRING_CODE_REGEX = Regex("^[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{4}-[23456789ABCDEFGHJKLMNPQRSTUVWXYZ]{4}$")
        val TELEGRAM_BOT_TOKEN_REGEX = Regex("\\d{6,}:[A-Za-z0-9_-]{20,}")
        val TELEGRAM_BOT_TOKEN_STRICT_REGEX = Regex("^\\d{6,15}:[A-Za-z0-9_-]{25,64}$")
        val TELEGRAM_CHAT_ID_REGEX = Regex("^(-?\\d{5,20}|@[A-Za-z][A-Za-z0-9_]{4,31})$")
        val TELEGRAM_URL_BOT_PATH_REGEX = Regex("/bot\\d{6,}:[A-Za-z0-9_-]+")
        val BEARER_TOKEN_REGEX = Regex("Bearer\\s+[A-Za-z0-9._-]+", RegexOption.IGNORE_CASE)
        val RAW_CHAT_ID_JSON_REGEX = Regex("\"chatId\"\\s*:\\s*\"[^\"]+\"")
    }
}
