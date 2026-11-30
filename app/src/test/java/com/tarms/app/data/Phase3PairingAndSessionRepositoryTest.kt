package com.tarms.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.data.repository.DefaultConsentRepository
import com.tarms.app.data.repository.DefaultPairingRepository
import com.tarms.app.security.session.AuthSessionEventBus
import com.tarms.app.data.repository.DefaultSettingsRepository
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PairingCode
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.usecase.GeneratePairingCodeUseCase
import com.tarms.app.domain.usecase.VerifyPairingSessionUseCase
import com.tarms.app.networking.BackendCallHelper
import com.tarms.app.networking.TelegramGatewayCommand
import com.tarms.app.networking.TelegramGatewayContract
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.security.consent.ConsentPolicy
import com.tarms.app.security.identity.DeviceIdentity
import com.tarms.app.security.identity.DeviceIdentityManager
import com.tarms.app.security.pairing.PairingCodeGenerator
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.DeviceAuthCredentials
import com.tarms.app.security.vault.DeviceAuthVault
import com.tarms.app.service.NoOpScreenShareController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.concurrent.TimeUnit

class Phase3PairingAndSessionRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val validator = SecurityValidator()

    private class MutableClock(var now: Long = 1_750_000_000_000L) : TimeProvider {
        override fun nowEpochMs(): Long = now
    }

    private class JvmEcdsaDeviceIdentityManager : DeviceIdentityManager {
        private var keyPair: KeyPair = generateKeyPair()
        var resetCount = 0

        override fun getOrCreateDeviceIdentity(): DeviceIdentity {
            val encoded = keyPair.public.encoded
            val digest = MessageDigest.getInstance("SHA-256").digest(encoded)
            val hex = digest.joinToString("") { "%02x".format(it) }
            val fingerprint = digest.take(16).joinToString(":") { "%02X".format(it) }
            return DeviceIdentity(
                deviceId = "dev_${hex.take(24)}",
                publicKeyBase64 = Base64.getEncoder().encodeToString(encoded),
                publicKeyFingerprint = fingerprint,
            )
        }

        override fun hasDeviceIdentity(): Boolean = true

        override fun signPayload(payload: ByteArray): String {
            val sig = Signature.getInstance("SHA256withECDSA")
            sig.initSign(keyPair.private)
            sig.update(payload)
            return Base64.getEncoder().encodeToString(sig.sign())
        }

        override fun verifySignature(payload: ByteArray, signatureBase64: String, publicKeyBase64: String): Boolean {
            return try {
                val pub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64)))
                val sig = Signature.getInstance("SHA256withECDSA")
                sig.initVerify(pub)
                sig.update(payload)
                sig.verify(Base64.getDecoder().decode(signatureBase64))
            } catch (_: Exception) {
                false
            }
        }

        override fun resetIdentity() {
            resetCount++
            keyPair = generateKeyPair()
        }

        private fun generateKeyPair(): KeyPair {
            val gen = KeyPairGenerator.getInstance("EC")
            gen.initialize(ECGenParameterSpec("secp256r1"))
            return gen.generateKeyPair()
        }
    }

    private class InMemoryDeviceAuthVault : DeviceAuthVault {
        var creds: DeviceAuthCredentials? = null
        var clearCalls = 0
        override fun save(credentials: DeviceAuthCredentials) { creds = credentials }
        override fun load(): DeviceAuthCredentials? = creds
        override fun clear() {
            clearCalls++
            creds = null
        }
    }

    private class FakeDiagnosticsProvider(private val clock: TimeProvider) : DeviceDiagnosticsProvider {
        var captureCalls = 0
        override suspend fun captureSnapshot(): DeviceSnapshot {
            captureCalls++
            return DeviceSnapshot(
                manufacturer = "TARMS-Vendor",
                model = "TestDevice-P3",
                androidRelease = "15",
                sdkInt = 35,
                securityPatch = "2026-01-01",
                primaryAbi = "arm64-v8a",
                totalRamMb = 8192L,
                usedRamMb = 3072L,
                availableRamMb = 5120L,
                totalStorageGb = 128.0,
                availableStorageGb = 64.0,
                batteryPercent = 87,
                isCharging = true,
                networkTransport = NetworkTransport.WIFI,
                capturedAtEpochMs = clock.nowEpochMs(),
            )
        }

        override fun currentNetworkTransport(): NetworkTransport = NetworkTransport.WIFI
    }

    private class RecordingGateway : TelegramGatewayContract {
        val sessionEvents = mutableListOf<String>()
        val diagnosticPublishes = mutableListOf<String>()
        override suspend fun publishConsentedDiagnosticSummary(sessionId: String, snapshot: DeviceSnapshot): AppResult<Unit> {
            diagnosticPublishes += sessionId
            return AppResult.Success(Unit)
        }

        override suspend fun notifySessionStateChanged(sessionId: String, stateSummary: String): AppResult<Unit> {
            sessionEvents += "$sessionId:$stateSummary"
            return AppResult.Success(Unit)
        }

        override suspend fun authorizeGatewayCommand(command: TelegramGatewayCommand): AppResult<Unit> = AppResult.Success(Unit)
    }

    private data class Harness(
        val clock: MutableClock,
        val prefs: TarmsPreferencesDataSource,
        val identityManager: JvmEcdsaDeviceIdentityManager,
        val vault: InMemoryDeviceAuthVault,
        val diagnostics: FakeDiagnosticsProvider,
        val gateway: RecordingGateway,
        val auditRepo: DefaultAuditLogRepository,
        val consentRepo: DefaultConsentRepository,
        val settingsRepo: DefaultSettingsRepository,
        val pairingRepo: DefaultPairingRepository,
        val screenShareController: NoOpScreenShareController,
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    private fun buildHarness(name: String): Harness {
        val clock = MutableClock()
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "$name.preferences_pb") },
        )
        val prefs = TarmsPreferencesDataSource(dataStore, json)
        val redirectToMock = Interceptor { chain ->
            val req = chain.request()
            val targetBase = server.url("/")
            val newUrl = req.url.newBuilder()
                .scheme(targetBase.scheme)
                .host(targetBase.host)
                .port(targetBase.port)
                .build()
            chain.proceed(req.newBuilder().url(newUrl).build())
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .addInterceptor(redirectToMock)
            .build()
        val api = Retrofit.Builder()
            .baseUrl("https://mock.tarms.test/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TarmsBackendApi::class.java)
        val identityManager = JvmEcdsaDeviceIdentityManager()
        val vault = InMemoryDeviceAuthVault()
        val diagnostics = FakeDiagnosticsProvider(clock)
        val gateway = RecordingGateway()
        val auditRepo = DefaultAuditLogRepository(prefs, clock)
        val consentRepo = DefaultConsentRepository(prefs, auditRepo, clock)
        val settingsRepo = DefaultSettingsRepository(prefs, validator, auditRepo)
        val screenShareController = NoOpScreenShareController()
        val pairingRepo = DefaultPairingRepository(
            prefs = prefs,
            backendApi = api,
            backendCallHelper = BackendCallHelper(json, validator),
            deviceIdentityManager = identityManager,
            deviceAuthVault = vault,
            diagnosticsProvider = diagnostics,
            telegramGateway = gateway,
            validator = validator,
            auditLogRepository = auditRepo,
            timeProvider = clock,
            screenShareController = screenShareController,
            authSessionEventBus = AuthSessionEventBus(clock),
        )
        return Harness(clock, prefs, identityManager, vault, diagnostics, gateway, auditRepo, consentRepo, settingsRepo, pairingRepo, screenShareController)
    }

    @Test
    fun `device registration, ECDSA pairing verification, single-use replay protection, and idempotent unpair`() = runTest {
        val h = buildHarness("reg_pair_replay")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")

        // 1. Register (transient 503 retries once cleanly, then 200)
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"registered":true,"deviceId":"${id.deviceId}","deviceToken":"dev_tok_secret_1","registeredAtEpochMs":${h.clock.now},"serverTimeEpochMs":${h.clock.now},"status":"ACTIVE"}""",
            ),
        )
        // 2. Initiate pairing
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"accepted":true,"pairingRequestId":"pair_req_1","expiresAtEpochMs":${h.clock.now + 300_000L},"maxAttempts":3,"serverTimeEpochMs":${h.clock.now}}""",
            ),
        )
        // 3. Verify pairing
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_phase3_001","sessionToken":"sess_tok_secret_1","operatorLabel":"Enan Ops","pairedAtEpochMs":${h.clock.now},"expiresAtEpochMs":${h.clock.now + 1_800_000L},"serverTimeEpochMs":${h.clock.now},"scopes":["DIAGNOSTICS_READ_ONLY","SESSION_STATUS_SYNC"]}""",
            ),
        )

        val genUseCase = GeneratePairingCodeUseCase(
            h.consentRepo,
            h.pairingRepo,
            h.auditRepo,
            ConsentPolicy(),
            object : PairingCodeGenerator {
                override fun generate(ttlMs: Long) = PairingCode("KLMN-7892", h.clock.now, h.clock.now + ttlMs, codeId = "cid-1")
            },
            h.clock,
        )
        val verifyUseCase = VerifyPairingSessionUseCase(h.consentRepo, h.pairingRepo, h.auditRepo, ConsentPolicy(), validator, h.clock)

        assertTrue(genUseCase() is AppResult.Success)
        val pairedRes = verifyUseCase("KLMN-7892", "Enan Ops")
        assertTrue(pairedRes is AppResult.Success)
        val paired = (pairedRes as AppResult.Success).data
        assertEquals("sess_phase3_001", paired.sessionId)
        assertEquals(id.deviceId, paired.deviceId)
        assertEquals("sess_tok_secret_1", h.vault.load()?.sessionToken)

        // Verify cryptographic ECDSA signature sent on /v1/pairing/initiate
        server.takeRequest() // 503
        val regReq = server.takeRequest()
        assertEquals("/v1/devices/register", regReq.path)
        assertTrue(regReq.getHeader("Idempotency-Key")!!.startsWith("reg-"))

        val initReq = server.takeRequest()
        assertEquals("/v1/pairing/initiate", initReq.path)
        assertEquals("Bearer dev_tok_secret_1", initReq.getHeader("Authorization"))
        val codeHash = validator.sha256Hex("KLMN-7892")
        val initSig = Regex("\"deviceSignatureBase64\":\"([^\"]+)\"").find(initReq.body.readUtf8())!!.groupValues[1]
        assertTrue(
            h.identityManager.verifySignature(
                "INITIATE|${id.deviceId}|$codeHash|${h.clock.now + 300_000L}".toByteArray(Charsets.UTF_8),
                initSig,
                id.publicKeyBase64,
            ),
        )

        // Revoke then try replaying the already-consumed single-use code KLMN-7892
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"authorized":false,"revoked":true}"""))
        h.pairingRepo.revokePairing("Test replay guard")
        val replayResult = h.pairingRepo.verifyWithBackend("KLMN-7892", "ReplayAttempt")
        assertTrue(replayResult is AppResult.Failure)
        assertEquals("PAIRING_CODE_REPLAY", (replayResult as AppResult.Failure).code)

        // Unpair device (notifies backend, wipes vault, rotates Keystore identity) and verify idempotency offline
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"unpaired":true,"deviceId":"${id.deviceId}"}"""))
        h.pairingRepo.unpairDevice("User requested unpair")
        assertNull(h.vault.load())
        assertEquals(1, h.vault.clearCalls)
        assertEquals(1, h.identityManager.resetCount)
        assertFalse(h.pairingRepo.deviceRegistration.first().isRegistered)
        assertEquals(PairingState.Unpaired, h.pairingRepo.pairingState.first())
        assertNotEquals(id.deviceId, h.identityManager.getOrCreateDeviceIdentity().deviceId)

        // Second unpair while server offline remains idempotent without throwing
        server.shutdown()
        h.pairingRepo.unpairDevice("Idempotent second call")
        assertEquals(PairingState.Unpaired, h.pairingRepo.pairingState.first())
    }

    @Test
    fun `device identity mismatch and 401 auth failure do not retry and fail closed`() = runTest {
        val h = buildHarness("mismatch_and_401")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")

        // Backend returns wrong deviceId on registration -> blocked
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"registered":true,"deviceId":"dev_spoofed_other","deviceToken":"tok_1"}""",
            ),
        )
        val mismatch = h.pairingRepo.ensureDeviceRegistered()
        assertEquals("DEVICE_IDENTITY_MISMATCH", (mismatch as AppResult.Failure).code)
        assertNull(h.vault.load())

        // Valid registration followed by HTTP 401 Unauthorized on verify -> must NOT retry 4xx
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"registered":true,"deviceId":"${id.deviceId}","deviceToken":"tok_valid"}""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"code":"INVALID_TOKEN","message":"Bearer tok_secret_leak rejected by server"}""",
            ),
        )
        val authFail = h.pairingRepo.verifyWithBackend("ABCD-2345", "Op")
        assertEquals("INVALID_TOKEN", (authFail as AppResult.Failure).code)
        // Verify audit & failure redacted Bearer token
        assertFalse(authFail.message.contains("tok_secret_leak"))
        assertTrue(h.pairingRepo.pairingState.first() is PairingState.AuthFailed)
        // Exactly 3 requests total: 1 mismatch reg, 1 valid reg, 1 non-retried 401
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `session creation prevents duplicates, heartbeat handles offline fail-closed, clock-skew expiry, server revocation, and diagnostic approval`() = runTest {
        val h = buildHarness("session_heartbeat_diag")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")
        h.vault.save(DeviceAuthCredentials(deviceId = id.deviceId, deviceToken = "dev_tok", sessionId = "sess_1", sessionToken = "sess_tok_live"))
        h.prefs.saveDeviceRegistration(com.tarms.app.domain.model.DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, h.clock.now))
        h.prefs.savePairingState(
            PairingState.Paired(
                sessionId = "sess_1",
                operatorLabel = "Enan",
                pairedAtEpochMs = h.clock.now,
                expiresAtEpochMs = h.clock.now + 600_000L,
                grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.SESSION_STATUS_SYNC),
                deviceId = id.deviceId,
                keyFingerprint = id.publicKeyFingerprint,
            ),
        )

        // 1. Start support session
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_1","sessionToken":"sess_tok_live","status":"ACTIVE","activeScopes":["DIAGNOSTICS_READ_ONLY","SESSION_STATUS_SYNC"],"startedAtEpochMs":${h.clock.now},"expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now}}""",
            ),
        )

        val started = h.pairingRepo.startSupportSession(setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.SESSION_STATUS_SYNC))
        assertTrue(started is AppResult.Success)
        assertTrue(h.pairingRepo.remoteSessionState.first().isAuthorizedByServer)

        // 2. Duplicate session creation blocked without calling backend
        val dupSession = h.pairingRepo.startSupportSession(setOf(ManagedScope.DIAGNOSTICS_READ_ONLY))
        assertEquals("SESSION_ALREADY_ACTIVE", (dupSession as AppResult.Failure).code)

        // 3. Heartbeat receives server-authorized PendingDiagnosticRequest & server clock skew (+60s ahead of local clock)
        val serverTime = h.clock.now + 60_000L
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_1","status":"ACTIVE","expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":$serverTime,"revoked":false,"pendingDiagnosticRequest":{"requestId":"diag_req_42","deviceId":"${id.deviceId}","sessionId":"sess_1","requestedScope":"DIAGNOSTICS_READ_ONLY","reason":"Check battery & memory","requestedByOperator":"Enan","issuedAtEpochMs":$serverTime,"expiresAtEpochMs":${serverTime + 120_000L},"serverAuthorized":true}}""",
            ),
        )
        val hb1 = h.pairingRepo.sendHeartbeat()
        assertTrue(hb1 is AppResult.Success)
        assertEquals(60_000L, h.pairingRepo.remoteSessionState.first().serverClockOffsetMs)
        val pending = h.pairingRepo.pendingDiagnosticRequest.first()
        assertNotNull(pending)
        assertEquals("diag_req_42", pending!!.requestId)

        // 4. Owner approves pending diagnostic -> snapshot captured, uploaded with Bearer token, audit log redacted
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"accepted":true,"requestId":"diag_req_42"}"""))
        val approved = h.pairingRepo.approveDiagnosticRequest("diag_req_42")
        assertTrue(approved is AppResult.Success)
        assertEquals(1, h.diagnostics.captureCalls)
        assertNull(h.pairingRepo.pendingDiagnosticRequest.first())
        val logsText = h.auditRepo.logs.first().joinToString("\n") { "${it.title}:${it.detail}" }
        assertFalse(logsText.contains("sess_tok_live"))
        assertFalse(logsText.contains("87%")) // Never log raw diagnostic payload values in audit logs

        // 5. Heartbeat receives second pending diagnostic request, owner DENIES -> zero snapshot capture
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_1","status":"ACTIVE","expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":$serverTime,"revoked":false,"pendingDiagnosticRequest":{"requestId":"diag_req_deny","deviceId":"${id.deviceId}","sessionId":"sess_1","requestedScope":"DIAGNOSTICS_READ_ONLY","reason":"Second check","requestedByOperator":"Enan","issuedAtEpochMs":$serverTime,"expiresAtEpochMs":${serverTime + 120_000L},"serverAuthorized":true}}""",
            ),
        )
        assertTrue(h.pairingRepo.sendHeartbeat() is AppResult.Success)
        h.pairingRepo.denyDiagnosticRequest("diag_req_deny")
        assertEquals(1, h.diagnostics.captureCalls)
        assertNull(h.pairingRepo.pendingDiagnosticRequest.first())

        // 6. Server-pushed revocation on heartbeat immediately terminates session & clears access
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":false,"deviceId":"${id.deviceId}","sessionId":"sess_1","revoked":true,"revocationReason":"Operator closed support ticket"}""",
            ),
        )
        val revokedHb = h.pairingRepo.sendHeartbeat()
        assertEquals("SESSION_REVOKED", (revokedHb as AppResult.Failure).code)
        assertFalse(h.pairingRepo.remoteSessionState.first().isActive)
        assertTrue(h.pairingRepo.pairingState.first() is PairingState.Revoked)
    }

    @Test
    fun `offline heartbeat marks session unverified until reconnect and clock-skewed expiry closes session`() = runTest {
        val h = buildHarness("offline_and_skew")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")
        h.vault.save(DeviceAuthCredentials(deviceId = id.deviceId, deviceToken = "dev_tok", sessionId = "sess_off", sessionToken = "sess_tok"))
        h.prefs.saveDeviceRegistration(com.tarms.app.domain.model.DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, h.clock.now))
        h.prefs.savePairingState(
            PairingState.Paired("sess_off", "Enan", h.clock.now, h.clock.now + 120_000L, setOf(ManagedScope.DIAGNOSTICS_READ_ONLY), id.deviceId),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_off","status":"ACTIVE","activeScopes":["DIAGNOSTICS_READ_ONLY"],"startedAtEpochMs":${h.clock.now},"expiresAtEpochMs":${h.clock.now + 120_000L},"serverTimeEpochMs":${h.clock.now}}""",
            ),
        )
        assertTrue(h.pairingRepo.startSupportSession(setOf(ManagedScope.DIAGNOSTICS_READ_ONLY)) is AppResult.Success)

        // Simulate unreachable backend by shutting down server temporarily or closing socket -> fails closed
        val port = server.port
        server.shutdown()
        val offlineRes = h.pairingRepo.sendHeartbeat()
        assertEquals("HEARTBEAT_OFFLINE", (offlineRes as AppResult.Failure).code)
        val unverifiedState = h.pairingRepo.remoteSessionState.first()
        assertTrue(unverifiedState.isActive)
        assertFalse(unverifiedState.isAuthorizedByServer)
        assertEquals(1, unverifiedState.heartbeatFailureCount)

        // Reconnect on new server -> authorizes cleanly, then detects clock-skew expiry when server clock is ahead of local clock
        server = MockWebServer()
        server.start(port)
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_off","status":"ACTIVE","expiresAtEpochMs":${h.clock.now + 120_000L},"serverTimeEpochMs":${h.clock.now + 10_000L},"revoked":false}""",
            ),
        )
        val reconnected = h.pairingRepo.sendHeartbeat()
        assertTrue(reconnected is AppResult.Success)
        assertTrue(h.pairingRepo.remoteSessionState.first().isAuthorizedByServer)

        // Server clock says session is past expiry even though local clock is 20s earlier!
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_off","status":"ACTIVE","expiresAtEpochMs":${h.clock.now + 120_000L},"serverTimeEpochMs":${h.clock.now + 150_000L},"revoked":false}""",
            ),
        )
        val skewExpired = h.pairingRepo.sendHeartbeat()
        assertEquals("SESSION_EXPIRED", (skewExpired as AppResult.Failure).code)
        assertFalse(h.pairingRepo.remoteSessionState.first().isActive)
        assertTrue(h.pairingRepo.pairingState.first() is PairingState.Expired)
    }

    @Test
    fun `refreshSessionStatus verifies active session, handles server revocation, and consent revocation plus audit log redaction fail closed`() = runTest {
        val h = buildHarness("status_consent_redaction")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")
        h.vault.save(DeviceAuthCredentials(deviceId = id.deviceId, deviceToken = "dev_tok", sessionId = "sess_stat", sessionToken = "sess_stat_tok"))
        h.prefs.saveDeviceRegistration(com.tarms.app.domain.model.DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, h.clock.now))
        h.prefs.savePairingState(
            PairingState.Paired("sess_stat", "Enan", h.clock.now, h.clock.now + 600_000L, setOf(ManagedScope.DIAGNOSTICS_READ_ONLY), id.deviceId),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_stat","status":"ACTIVE","activeScopes":["DIAGNOSTICS_READ_ONLY"],"startedAtEpochMs":${h.clock.now},"expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now}}""",
            ),
        )
        assertTrue(h.pairingRepo.startSupportSession(setOf(ManagedScope.DIAGNOSTICS_READ_ONLY)) is AppResult.Success)

        // GET /v1/sessions/{id} confirms active status
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_stat","status":"ACTIVE","activeScopes":["DIAGNOSTICS_READ_ONLY"],"expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now + 5_000L},"revoked":false}""",
            ),
        )
        val statusRes = h.pairingRepo.refreshSessionStatus()
        assertTrue(statusRes is AppResult.Success)
        val req = server.takeRequest() // POST /v1/sessions
        val statusReq = server.takeRequest()
        assertEquals("GET", statusReq.method)
        assertEquals("/v1/sessions/sess_stat", statusReq.path)
        assertEquals("Bearer sess_stat_tok", statusReq.getHeader("Authorization"))
        assertNotNull(req.getHeader("X-Request-Id"))

        // AuditLogRepository scrubs any secrets directly at append() boundary
        h.auditRepo.append(
            category = com.tarms.app.domain.model.AuditCategory.CONNECTION,
            severity = com.tarms.app.domain.model.AuditSeverity.WARNING,
            title = "Secret Probe Bearer tok_abc123",
            detail = "Bot url https://api.telegram.org/bot123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefg {\"chatId\":\"99887766\"}",
        )
        val latestLog = h.auditRepo.logs.first().first()
        assertFalse(latestLog.title.contains("tok_abc123"))
        assertFalse(latestLog.detail.contains("ABCDEFGHIJKLMNOPQRSTUVWXYZ"))
        assertFalse(latestLog.detail.contains("99887766"))

        // Revoking consent immediately causes heartbeat to terminate active session fail-closed
        h.consentRepo.revokeAllConsent()
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"authorized":false,"revoked":true}"""))
        val afterConsentRevoke = h.pairingRepo.sendHeartbeat()
        assertEquals("CONSENT_REQUIRED", (afterConsentRevoke as AppResult.Failure).code)
        assertFalse(h.pairingRepo.remoteSessionState.first().isActive)
        assertTrue(h.pairingRepo.pairingState.first() is PairingState.Revoked)
    }

    @Test
    fun `refreshSessionToken rotates tokens securely and stops guided screen share on revocation`() = runTest {
        val h = buildHarness("refresh_and_screenshare")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")
        h.vault.save(
            DeviceAuthCredentials(
                deviceId = id.deviceId,
                deviceToken = "dev_tok",
                sessionId = "sess_ss",
                sessionToken = "sess_tok_v1",
                refreshToken = "ref_tok_v1",
            ),
        )
        h.prefs.saveDeviceRegistration(
            com.tarms.app.domain.model.DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, h.clock.now),
        )
        h.prefs.savePairingState(
            PairingState.Paired(
                sessionId = "sess_ss",
                operatorLabel = "Enan",
                pairedAtEpochMs = h.clock.now,
                expiresAtEpochMs = h.clock.now + 600_000L,
                grantedScopes = setOf(
                    ManagedScope.DIAGNOSTICS_READ_ONLY,
                    ManagedScope.GUIDED_SCREEN_SHARE,
                ),
                deviceId = id.deviceId,
            ),
        )

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_ss","sessionToken":"sess_tok_v1","status":"ACTIVE","activeScopes":["DIAGNOSTICS_READ_ONLY","GUIDED_SCREEN_SHARE"],"startedAtEpochMs":${h.clock.now},"expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now}}""",
            ),
        )
        assertTrue(
            h.pairingRepo.startSupportSession(
                setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.GUIDED_SCREEN_SHARE),
            ) is AppResult.Success,
        )

        // Token rotation stores new bearer + refresh token
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_ss","sessionToken":"sess_tok_v2","refreshToken":"ref_tok_v2","expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now + 1_000L}}""",
            ),
        )
        val rotated = h.pairingRepo.refreshSessionToken()
        assertTrue(rotated is AppResult.Success)
        assertEquals("sess_tok_v2", h.vault.load()?.sessionToken)
        assertEquals("ref_tok_v2", h.vault.load()?.refreshToken)

        // Guided screen share state sync uses rotated token & sends POST /screenshare
        assertTrue(h.screenShareController.startSharing(android.app.Activity.RESULT_OK, android.content.Intent(), "sess_ss"))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"accepted":true,"sessionId":"sess_ss","screenShareActive":true,"serverTimeEpochMs":${h.clock.now + 2_000L}}""",
            ),
        )
        assertTrue(h.pairingRepo.reportScreenShareState(true) is AppResult.Success)
        assertTrue(h.screenShareController.state.value.isSharing)

        // Take requests and verify rotated Bearer token on screenshare call
        server.takeRequest() // create session
        server.takeRequest() // refresh token
        val ssReq = server.takeRequest()
        assertEquals("/v1/sessions/sess_ss/screenshare", ssReq.path)
        assertEquals("Bearer sess_tok_v2", ssReq.getHeader("Authorization"))

        // Server-side 403 revocation on token refresh fails closed and stops screen sharing
        server.enqueue(
            MockResponse().setResponseCode(403).setBody(
                """{"authorized":false,"revoked":true,"code":"SESSION_REVOKED_OR_EXPIRED","message":"Session revoked by operator"}""",
            ),
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"authorized":false,"revoked":true}"""))
        val revokedRefresh = h.pairingRepo.refreshSessionToken()
        assertTrue(revokedRefresh is AppResult.Failure)
        assertFalse(h.screenShareController.state.value.isSharing)
        assertFalse(h.pairingRepo.remoteSessionState.first().isActive)
        assertTrue(h.pairingRepo.pairingState.first() is PairingState.Revoked)
    }

    @Test
    fun `reportScreenShareState(true) fails closed when credentials or backend endpoint are unavailable`() = runTest {
        val h = buildHarness("screenshare_fail_closed")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")
        h.vault.save(DeviceAuthCredentials(deviceId = id.deviceId, deviceToken = "dev_tok", sessionId = "sess_fc", sessionToken = "sess_fc_tok"))
        h.prefs.saveDeviceRegistration(com.tarms.app.domain.model.DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, h.clock.now))
        h.prefs.savePairingState(
            PairingState.Paired(
                sessionId = "sess_fc",
                operatorLabel = "Enan",
                pairedAtEpochMs = h.clock.now,
                expiresAtEpochMs = h.clock.now + 600_000L,
                grantedScopes = setOf(ManagedScope.GUIDED_SCREEN_SHARE),
                deviceId = id.deviceId,
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_fc","sessionToken":"sess_fc_tok","status":"ACTIVE","activeScopes":["GUIDED_SCREEN_SHARE"],"startedAtEpochMs":${h.clock.now},"expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now}}""",
            ),
        )
        assertTrue(h.pairingRepo.startSupportSession(setOf(ManagedScope.GUIDED_SCREEN_SHARE)) is AppResult.Success)
        assertTrue(h.screenShareController.startSharing(android.app.Activity.RESULT_OK, android.content.Intent(), "sess_fc"))

        // Clear vault credentials -> reportScreenShareState(true) must fail closed and stop sharing
        h.vault.clear()
        val failRes = h.pairingRepo.reportScreenShareState(true)
        assertTrue(failRes is AppResult.Failure)
        assertEquals("BACKEND_NOT_CONFIGURED", (failRes as AppResult.Failure).code)
        assertFalse(h.screenShareController.state.value.isSharing)
    }

    @Test
    fun `refreshAuthorizationStatus prefers deviceToken and stopSupportSession revokes local pairing consistently`() = runTest {
        val h = buildHarness("auth_and_stop_sync")
        val id = h.identityManager.getOrCreateDeviceIdentity()
        h.consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
        h.settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")
        h.vault.save(
            DeviceAuthCredentials(
                deviceId = id.deviceId,
                deviceToken = "dev_tok_long_lived",
                sessionId = "sess_sync",
                sessionToken = "sess_tok_short_lived",
                refreshToken = "ref_tok_sync",
            ),
        )
        h.prefs.saveDeviceRegistration(
            com.tarms.app.domain.model.DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, h.clock.now),
        )
        h.prefs.savePairingState(
            PairingState.Paired(
                sessionId = "sess_sync",
                operatorLabel = "Enan",
                pairedAtEpochMs = h.clock.now,
                expiresAtEpochMs = h.clock.now + 600_000L,
                grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
                deviceId = id.deviceId,
            ),
        )

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"deviceId":"${id.deviceId}","registered":true,"paired":true,"authorized":true,"revoked":false,"activeSessionId":"sess_sync","expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now},"grantedScopes":["DIAGNOSTICS_READ_ONLY"]}""",
            ),
        )
        val authRes = h.pairingRepo.refreshAuthorizationStatus()
        assertTrue(authRes is AppResult.Success)
        val authReq = server.takeRequest()
        assertEquals("Bearer dev_tok_long_lived", authReq.getHeader("Authorization"))

        // Start then stop session -> backend revoke + local PairingState.Revoked + vault session cleared
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_sync","sessionToken":"sess_tok_short_lived","status":"ACTIVE","activeScopes":["DIAGNOSTICS_READ_ONLY"],"startedAtEpochMs":${h.clock.now},"expiresAtEpochMs":${h.clock.now + 600_000L},"serverTimeEpochMs":${h.clock.now}}""",
            ),
        )
        assertTrue(h.pairingRepo.startSupportSession(setOf(ManagedScope.DIAGNOSTICS_READ_ONLY)) is AppResult.Success)

        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"authorized":false,"revoked":true}"""))
        h.pairingRepo.stopSupportSession("Owner ended support session")
        assertFalse(h.pairingRepo.remoteSessionState.first().isActive)
        assertTrue(h.pairingRepo.pairingState.first() is PairingState.Revoked)
        assertEquals("", h.vault.load()?.sessionToken)
        assertEquals("dev_tok_long_lived", h.vault.load()?.deviceToken)
    }
}
