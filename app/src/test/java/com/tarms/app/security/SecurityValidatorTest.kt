package com.tarms.app.security

import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingDiagnosticRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.security.validation.AuthorizationDecision
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.validation.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityValidatorTest {

    private val validator = SecurityValidator()

    @Test
    fun `validateHttpsEndpoint accepts valid https url`() {
        val result = validator.validateHttpsEndpoint("https://api.tarms.example/v1")
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun `validateHttpsEndpoint rejects cleartext http url`() {
        val result = validator.validateHttpsEndpoint("http://api.tarms.example")
        assertTrue(result is ValidationResult.Invalid)
        assertEquals("HTTPS_REQUIRED", (result as ValidationResult.Invalid).code)
    }

    @Test
    fun `validateHttpsEndpoint rejects blank and embedded credentials`() {
        val blankResult = validator.validateHttpsEndpoint("   ")
        assertEquals("ENDPOINT_EMPTY", (blankResult as ValidationResult.Invalid).code)

        val credsResult = validator.validateHttpsEndpoint("https://user:pass@api.tarms.example")
        assertEquals("EMBEDDED_CREDENTIALS", (credsResult as ValidationResult.Invalid).code)
    }

    @Test
    fun `containsProhibitedBotTokenPattern detects telegram bot token pattern`() {
        val sampleToken = "123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghi"
        assertTrue(validator.containsProhibitedBotTokenPattern(sampleToken))
        assertFalse(validator.containsProhibitedBotTokenPattern("https://api.tarms.example"))
    }

    @Test
    fun `redactSecrets masks telegram bot tokens, bearer tokens, and raw chatId JSON`() {
        val raw = """Authorization: Bearer secret_jwt_token_12345 url=https://api.telegram.org/bot123456789:AAFakeTokenExample_9876543210abcd {"chatId":"987654321"}"""
        val redacted = validator.redactSecrets(raw)
        assertFalse(redacted.contains("secret_jwt_token_12345"))
        assertFalse(redacted.contains("AAFakeTokenExample"))
        assertFalse(redacted.contains("987654321"))
        assertTrue(redacted.contains("Bearer [REDACTED]"))
        assertTrue(redacted.contains("/bot[REDACTED]"))
        assertTrue(redacted.contains("\"chatId\":\"[REDACTED]\""))
    }

    @Test
    fun `validatePairingCodeActive checks format and expiration`() {
        val now = 1_000_000L
        val validCode = PairingCode("ABCD-2345", issuedAtEpochMs = now - 5_000L, expiresAtEpochMs = now + 60_000L)
        assertTrue(validator.validatePairingCodeActive(validCode, now) is ValidationResult.Valid)

        val expiredCode = PairingCode("ABCD-2345", issuedAtEpochMs = now - 120_000L, expiresAtEpochMs = now)
        val expiredResult = validator.validatePairingCodeActive(expiredCode, now)
        assertEquals("PAIRING_CODE_EXPIRED", (expiredResult as ValidationResult.Invalid).code)

        val badFormat = PairingCode("0000-1111", issuedAtEpochMs = now, expiresAtEpochMs = now + 60_000L)
        val badFormatResult = validator.validatePairingCodeActive(badFormat, now)
        assertEquals("PAIRING_CODE_FORMAT", (badFormatResult as ValidationResult.Invalid).code)
    }

    @Test
    fun `evaluateSessionAccess fails closed without consent, active pairing, verified heartbeat, or non-expired session`() {
        val now = 2_000_000L
        val paired = PairingState.Paired(
            sessionId = "sess_123456789",
            operatorLabel = "Admin",
            pairedAtEpochMs = now - 10_000L,
            expiresAtEpochMs = now + 60_000L,
            grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
            serverClockOffsetMs = 0L,
        )
        val acceptedConsent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = now - 20_000L)

        // Missing consent -> denied
        val noConsent = validator.evaluateSessionAccess(ConsentRecord(isAccepted = false), paired, now)
        assertEquals("CONSENT_REQUIRED", (noConsent as AuthorizationDecision.Denied).code)

        // Unpaired -> denied
        val unpaired = validator.evaluateSessionAccess(acceptedConsent, PairingState.Unpaired, now)
        assertEquals("DEVICE_NOT_PAIRED", (unpaired as AuthorizationDecision.Denied).code)

        // Expired session -> denied (including clock-skewed server clock)
        val skewedExpired = paired.copy(expiresAtEpochMs = now + 10_000L, serverClockOffsetMs = 15_000L)
        val expired = validator.evaluateSessionAccess(acceptedConsent, skewedExpired, now)
        assertEquals("SESSION_EXPIRED", (expired as AuthorizationDecision.Denied).code)

        // Active session with failed/unverified heartbeat -> denied fail-closed
        val unverifiedSession = RemoteSessionState(
            isActive = true,
            sessionId = paired.sessionId,
            isAuthorizedByServer = false,
        )
        val unverified = validator.evaluateSessionAccess(acceptedConsent, paired, now, unverifiedSession)
        assertEquals("HEARTBEAT_UNVERIFIED", (unverified as AuthorizationDecision.Denied).code)

        // Valid consent + paired + verified session -> authorized
        val verifiedSession = unverifiedSession.copy(isAuthorizedByServer = true)
        assertTrue(validator.evaluateSessionAccess(acceptedConsent, paired, now, verifiedSession) is AuthorizationDecision.Authorized)
    }

    @Test
    fun `evaluateDiagnosticRequest enforces diagnostics consent, device match, session match, heartbeat, scope, and expiry`() {
        val now = 5_000_000L
        val deviceId = "dev_abcdef123456"
        val consent = ConsentRecord(isAccepted = true, allowDiagnosticsSharing = true, acceptedAtEpochMs = now - 10_000L)
        val paired = PairingState.Paired(
            sessionId = "sess_diag_1",
            operatorLabel = "Ops",
            pairedAtEpochMs = now - 5_000L,
            expiresAtEpochMs = now + 120_000L,
            grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
            deviceId = deviceId,
        )
        val session = RemoteSessionState(
            isActive = true,
            sessionId = "sess_diag_1",
            deviceId = deviceId,
            expiresAtEpochMs = now + 120_000L,
            isAuthorizedByServer = true,
            activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
        )
        val validRequest = PendingDiagnosticRequest(
            requestId = "diag-req-1",
            deviceId = deviceId,
            sessionId = "sess_diag_1",
            requestedScope = ManagedScope.DIAGNOSTICS_READ_ONLY,
            reason = "Check battery and RAM",
            requestedByOperator = "Ops",
            issuedAtEpochMs = now - 1_000L,
            expiresAtEpochMs = now + 60_000L,
            serverAuthorized = true,
        )

        assertTrue(validator.evaluateDiagnosticRequest(validRequest, consent, paired, session, deviceId, now) is AuthorizationDecision.Authorized)
        assertEquals(
            "DIAGNOSTICS_CONSENT_DISABLED",
            (validator.evaluateDiagnosticRequest(validRequest, consent.copy(allowDiagnosticsSharing = false), paired, session, deviceId, now) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "DEVICE_IDENTITY_MISMATCH",
            (validator.evaluateDiagnosticRequest(validRequest.copy(deviceId = "other_dev"), consent, paired, session, deviceId, now) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "SESSION_MISMATCH",
            (validator.evaluateDiagnosticRequest(validRequest.copy(sessionId = "other_sess"), consent, paired, session, deviceId, now) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "HEARTBEAT_UNVERIFIED",
            (validator.evaluateDiagnosticRequest(validRequest, consent, paired, session.copy(isAuthorizedByServer = false), deviceId, now) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "SCOPE_NOT_AUTHORIZED",
            (validator.evaluateDiagnosticRequest(validRequest.copy(requestedScope = ManagedScope.SESSION_STATUS_SYNC), consent, paired, session, deviceId, now) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "DIAGNOSTIC_REQUEST_EXPIRED",
            (validator.evaluateDiagnosticRequest(validRequest.copy(expiresAtEpochMs = now), consent, paired, session, deviceId, now) as AuthorizationDecision.Denied).code,
        )
    }
}
