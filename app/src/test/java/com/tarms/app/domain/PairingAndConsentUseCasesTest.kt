package com.tarms.app.domain

import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.domain.model.AppSettings
import com.tarms.app.domain.model.AuditCategory
import com.tarms.app.domain.model.AuditLogEntry
import com.tarms.app.domain.model.AuditSeverity
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.repository.AuditLogRepository
import com.tarms.app.domain.repository.ConsentRepository
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.SettingsRepository
import com.tarms.app.domain.usecase.GeneratePairingCodeUseCase
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.domain.usecase.UpdateConsentUseCase
import com.tarms.app.domain.usecase.VerifyPairingSessionUseCase
import com.tarms.app.security.consent.ConsentPolicy
import com.tarms.app.security.pairing.PairingCodeGenerator
import com.tarms.app.security.validation.SecurityValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingAndConsentUseCasesTest {

    private class FakeTimeProvider(var now: Long = 10_000_000L) : TimeProvider {
        override fun nowEpochMs(): Long = now
    }

    private class FakeAuditLogRepository : AuditLogRepository {
        private val flow = MutableStateFlow<List<AuditLogEntry>>(emptyList())
        override val logs: Flow<List<AuditLogEntry>> = flow
        override suspend fun append(category: AuditCategory, severity: AuditSeverity, title: String, detail: String) {
            val entry = AuditLogEntry("id-${flow.value.size}", 1L, category, severity, title, detail)
            flow.value = listOf(entry) + flow.value
        }
        override suspend fun clearNonSecurityLogs() {
            flow.value = flow.value.filter { it.severity == AuditSeverity.SECURITY_ALERT }
        }
    }

    private class FakeConsentRepository : ConsentRepository {
        private val flow = MutableStateFlow(ConsentRecord())
        override val consentRecord: Flow<ConsentRecord> = flow
        override suspend fun acceptConsent(allowDiagnostics: Boolean, allowSessionNotifications: Boolean) {
            flow.value = ConsentRecord(
                isAccepted = true,
                policyVersion = ConsentRecord.CURRENT_POLICY_VERSION,
                acceptedAtEpochMs = 1L,
                allowDiagnosticsSharing = allowDiagnostics,
                allowSessionNotifications = allowSessionNotifications,
            )
        }
        override suspend fun updateDiagnosticsOptIn(enabled: Boolean) {
            flow.value = flow.value.copy(allowDiagnosticsSharing = enabled)
        }
        override suspend fun updateSessionNotificationsOptIn(enabled: Boolean) {
            flow.value = flow.value.copy(allowSessionNotifications = enabled)
        }
        override suspend fun revokeAllConsent() {
            flow.value = ConsentRecord(isAccepted = false)
        }
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val flow = MutableStateFlow(AppSettings())
        override val settings: Flow<AppSettings> = flow
        override suspend fun setThemePreference(preference: ThemePreference) { flow.value = flow.value.copy(themePreference = preference) }
        override suspend fun setSessionTimeoutMinutes(minutes: Int) { flow.value = flow.value.copy(sessionTimeoutMinutes = minutes) }
        override suspend fun setTelemetryOptIn(enabled: Boolean) { flow.value = flow.value.copy(telemetryOptIn = enabled) }
        override suspend fun setOnboardingCompleted(completed: Boolean) { flow.value = flow.value.copy(onboardingCompleted = completed) }
        override suspend fun setBackendEndpointUrl(url: String): AppResult<String> = AppResult.Success(url)
    }

    private class FakePairingRepository : PairingRepository {
        val pairingFlow = MutableStateFlow<PairingState>(PairingState.Unpaired)
        val sessionFlow = MutableStateFlow(RemoteSessionState())
        var verifyCalled = 0
        var unpairCalled = 0
        override val pairingState: Flow<PairingState> = pairingFlow
        override val remoteSessionState: Flow<RemoteSessionState> = sessionFlow
        override suspend fun savePairingState(state: PairingState) { pairingFlow.value = state }
        override suspend fun verifyWithBackend(code: String, operatorHint: String): AppResult<PairingState.Paired> {
            verifyCalled++
            val paired = PairingState.Paired("sess-1", operatorHint.ifBlank { "Op" }, 1L, 9_999_999L, setOf(ManagedScope.DIAGNOSTICS_READ_ONLY))
            pairingFlow.value = paired
            return AppResult.Success(paired)
        }
        override suspend fun revokePairing(reason: String) {
            pairingFlow.value = PairingState.Revoked(1L, reason)
            sessionFlow.value = RemoteSessionState(isActive = false, statusMessage = reason)
        }
        override suspend fun unpairDevice(reason: String) {
            unpairCalled++
            pairingFlow.value = PairingState.Unpaired
            sessionFlow.value = RemoteSessionState(isActive = false, statusMessage = reason)
        }
        override suspend fun startSupportSession(scopes: Set<ManagedScope>): AppResult<RemoteSessionState> {
            val active = RemoteSessionState(isActive = true, sessionId = "sess-1", isAuthorizedByServer = true, activeScopes = scopes)
            sessionFlow.value = active
            return AppResult.Success(active)
        }
        override suspend fun stopSupportSession(reason: String) {
            sessionFlow.value = RemoteSessionState(isActive = false, statusMessage = reason)
        }
    }

    @Test
    fun `pairing code generation blocks when consent not accepted and succeeds once accepted`() = runTest {
        val clock = FakeTimeProvider(1_000_000L)
        val consentRepo = FakeConsentRepository()
        val pairingRepo = FakePairingRepository()
        val settingsRepo = FakeSettingsRepository()
        val auditRepo = FakeAuditLogRepository()
        val policy = ConsentPolicy()
        val codeGen = object : PairingCodeGenerator {
            override fun generate(ttlMs: Long) = PairingCode("ABCD-2345", clock.now, clock.now + ttlMs, codeId = "cid-1")
        }

        val generateUseCase = GeneratePairingCodeUseCase(consentRepo, pairingRepo, auditRepo, policy, codeGen, clock)
        val updateConsent = UpdateConsentUseCase(consentRepo, pairingRepo, settingsRepo)

        val blocked = generateUseCase()
        assertTrue(blocked is AppResult.Failure)
        assertEquals("CONSENT_REQUIRED", (blocked as AppResult.Failure).code)

        updateConsent.accept(allowDiagnostics = true, allowSessionNotifications = true)
        assertTrue(settingsRepo.settings.first().onboardingCompleted)

        val generated = generateUseCase()
        assertTrue(generated is AppResult.Success)
        assertTrue(pairingRepo.pairingState.first() is PairingState.CodeGenerated)
    }

    @Test
    fun `verify fails closed on expired code and revoke clears active session`() = runTest {
        val clock = FakeTimeProvider(1_000_000L)
        val consentRepo = FakeConsentRepository()
        val pairingRepo = FakePairingRepository()
        val auditRepo = FakeAuditLogRepository()
        val policy = ConsentPolicy()
        val validator = SecurityValidator()

        consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        pairingRepo.savePairingState(
            PairingState.CodeGenerated(
                PairingCode("ABCD-2345", issuedAtEpochMs = clock.now - 400_000L, expiresAtEpochMs = clock.now - 1_000L),
            ),
        )

        val verifyUseCase = VerifyPairingSessionUseCase(consentRepo, pairingRepo, auditRepo, policy, validator, clock)
        val expiredResult = verifyUseCase("ABCD-2345", "SupportOp")
        assertTrue(expiredResult is AppResult.Failure)
        assertEquals("PAIRING_CODE_EXPIRED", (expiredResult as AppResult.Failure).code)
        assertEquals(0, pairingRepo.verifyCalled)

        // Fresh code succeeds
        pairingRepo.savePairingState(
            PairingState.CodeGenerated(
                PairingCode("WXYZ-6789", issuedAtEpochMs = clock.now, expiresAtEpochMs = clock.now + 300_000L),
            ),
        )
        val okResult = verifyUseCase("WXYZ-6789", "SupportOp")
        assertTrue(okResult is AppResult.Success)
        pairingRepo.startSupportSession(setOf(ManagedScope.DIAGNOSTICS_READ_ONLY))
        assertTrue(pairingRepo.remoteSessionState.first().isActive)

        // Revoke clears both session and pairing
        val revokeUseCase = RevokeSessionUseCase(pairingRepo)
        revokeUseCase("Manual test revoke")
        assertFalse(pairingRepo.remoteSessionState.first().isActive)
        assertTrue(pairingRepo.pairingState.first() is PairingState.Revoked)
    }

    @Test
    fun `verify enforces attempt limit, replay guard, duplicate pairing lock, and consent revocation`() = runTest {
        val clock = FakeTimeProvider(1_000_000L)
        val consentRepo = FakeConsentRepository()
        val pairingRepo = FakePairingRepository()
        val settingsRepo = FakeSettingsRepository()
        val auditRepo = FakeAuditLogRepository()
        val policy = ConsentPolicy()
        val validator = SecurityValidator()
        val codeGen = object : PairingCodeGenerator {
            override fun generate(ttlMs: Long) = PairingCode("WXYZ-6789", clock.now, clock.now + ttlMs, codeId = "cid-2", maxAttempts = 2)
        }

        val generateUseCase = GeneratePairingCodeUseCase(consentRepo, pairingRepo, auditRepo, policy, codeGen, clock)
        val verifyUseCase = VerifyPairingSessionUseCase(consentRepo, pairingRepo, auditRepo, policy, validator, clock)
        val updateConsent = UpdateConsentUseCase(consentRepo, pairingRepo, settingsRepo)

        updateConsent.accept(allowDiagnostics = true, allowSessionNotifications = true)
        generateUseCase()

        // 1st wrong code decrements remaining attempts
        val firstMismatch = verifyUseCase("AAAA-2222", "Op")
        assertEquals("PAIRING_CODE_MISMATCH", (firstMismatch as AppResult.Failure).code)
        assertEquals(1, (pairingRepo.pairingState.first() as PairingState.CodeGenerated).attemptsUsed)

        // 2nd wrong code locks out pairing
        val lockedOut = verifyUseCase("BBBB-3333", "Op")
        assertEquals("PAIRING_ATTEMPTS_EXCEEDED", (lockedOut as AppResult.Failure).code)
        assertTrue(pairingRepo.pairingState.first() is PairingState.AuthFailed)
        assertEquals(0, pairingRepo.verifyCalled)

        // Consumed code cannot be replayed
        pairingRepo.savePairingState(
            PairingState.CodeGenerated(
                pairingCode = PairingCode("WXYZ-6789", clock.now, clock.now + 300_000L),
                isConsumed = true,
            ),
        )
        val replay = verifyUseCase("WXYZ-6789", "Op")
        assertEquals("PAIRING_CODE_REPLAY", (replay as AppResult.Failure).code)

        // Active paired session blocks duplicate pairing & code generation
        pairingRepo.savePairingState(
            PairingState.CodeGenerated(PairingCode("WXYZ-6789", clock.now, clock.now + 300_000L)),
        )
        assertTrue(verifyUseCase("WXYZ-6789", "Op") is AppResult.Success)

        val dupGen = generateUseCase()
        assertEquals("PAIRING_ALREADY_ACTIVE", (dupGen as AppResult.Failure).code)

        val dupVerify = verifyUseCase("WXYZ-6789", "Op")
        assertEquals("PAIRING_ALREADY_ACTIVE", (dupVerify as AppResult.Failure).code)

        // Revoking consent immediately revokes pairing & stops session
        pairingRepo.startSupportSession(setOf(ManagedScope.DIAGNOSTICS_READ_ONLY))
        updateConsent.revokeAll()
        assertFalse(consentRepo.consentRecord.first().isAccepted)
        assertFalse(pairingRepo.remoteSessionState.first().isActive)
        assertTrue(pairingRepo.pairingState.first() is PairingState.Revoked)

        // Unpair delegates cleanly
        RevokeSessionUseCase(pairingRepo).unpairDevice()
        assertEquals(1, pairingRepo.unpairCalled)
        assertTrue(pairingRepo.pairingState.first() is PairingState.Unpaired)
    }

    @Test
    fun `UpdateConsentUseCase synchronizes telemetryOptIn on accept and resets it on revokeAll`() = runTest {
        val consentRepo = FakeConsentRepository()
        val pairingRepo = FakePairingRepository()
        val settingsRepo = FakeSettingsRepository()
        val updateConsent = UpdateConsentUseCase(consentRepo, pairingRepo, settingsRepo)

        updateConsent.accept(allowDiagnostics = true, allowSessionNotifications = false)
        assertTrue(consentRepo.consentRecord.first().allowDiagnosticsSharing)
        assertTrue(settingsRepo.settings.first().telemetryOptIn)

        updateConsent.revokeAll()
        assertFalse(consentRepo.consentRecord.first().isAccepted)
        assertFalse(consentRepo.consentRecord.first().allowDiagnosticsSharing)
        assertFalse(settingsRepo.settings.first().telemetryOptIn)
    }
}
