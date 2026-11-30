package com.tarms.app.networking

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.security.identity.DeviceIdentity
import com.tarms.app.security.identity.DeviceIdentityManager
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.DeviceAuthCredentials
import com.tarms.app.security.vault.DeviceAuthVault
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class TelegramGatewayContractTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val validator = SecurityValidator()

    private val fixedClock = object : TimeProvider {
        override fun nowEpochMs(): Long = 1_750_000_000_000L
    }

    private val fixedIdentity = DeviceIdentity(
        deviceId = "dev_gateway_test_001",
        publicKeyBase64 = "PUBKEY",
        publicKeyFingerprint = "AA:BB:CC:DD",
    )

    private val fakeIdentityManager = object : DeviceIdentityManager {
        override fun getOrCreateDeviceIdentity(): DeviceIdentity = fixedIdentity
        override fun hasDeviceIdentity(): Boolean = true
        override fun signPayload(payload: ByteArray): String = "SIG"
        override fun verifySignature(payload: ByteArray, signatureBase64: String, publicKeyBase64: String): Boolean = true
        override fun resetIdentity() = Unit
    }

    private val fakeVault = object : DeviceAuthVault {
        var creds: DeviceAuthCredentials? = DeviceAuthCredentials(
            deviceId = fixedIdentity.deviceId,
            deviceToken = "dev_tok_1",
            sessionId = "sess_gw_1",
            sessionToken = "sess_tok_gw_secret",
        )
        override fun save(credentials: DeviceAuthCredentials) { creds = credentials }
        override fun load(): DeviceAuthCredentials? = creds
        override fun clear() { creds = null }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private suspend fun createGateway(name: String): Triple<TarmsPreferencesDataSource, DefaultAuditLogRepository, DefaultTelegramGateway> {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "$name.preferences_pb") },
        )
        val prefs = TarmsPreferencesDataSource(dataStore, json)
        prefs.setBackendEndpointUrl("https://mock.tarms.test")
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
        val audit = DefaultAuditLogRepository(prefs, fixedClock)
        val gateway = DefaultTelegramGateway(
            prefs = prefs,
            backendApi = api,
            backendCallHelper = BackendCallHelper(json, validator),
            deviceIdentityManager = fakeIdentityManager,
            deviceAuthVault = fakeVault,
            validator = validator,
            auditLogRepository = audit,
            timeProvider = fixedClock,
        )
        return Triple(prefs, audit, gateway)
    }

    @Test
    fun `telegram bot connection alone cannot authorize remote management commands or gateway events`() = runTest {
        val (prefs, _, gateway) = createGateway("bot_alone_blocked")
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(
                isConnected = true,
                botId = 1234L,
                botUsername = "tarms_bot",
                mode = TelegramConnectionMode.BACKEND_PROXY,
            ),
        )
        // Missing consent & unpaired -> blocked
        val cmd = TelegramGatewayCommand(
            requestId = "cmd-1",
            deviceId = fixedIdentity.deviceId,
            sessionId = "sess_gw_1",
            action = "DIAGNOSTICS_SNAPSHOT",
            requestedBy = "@admin",
            serverAuthorized = true,
            issuedAtEpochMs = fixedClock.nowEpochMs(),
            expiresAtEpochMs = fixedClock.nowEpochMs() + 60_000L,
        )
        val noConsent = gateway.authorizeGatewayCommand(cmd)
        assertEquals("CONSENT_REQUIRED", (noConsent as AppResult.Failure).code)

        // Consent accepted, still unpaired -> blocked
        prefs.saveConsent(ConsentRecord(isAccepted = true, allowDiagnosticsSharing = true, allowSessionNotifications = true))
        val unpaired = gateway.authorizeGatewayCommand(cmd)
        assertEquals("DEVICE_NOT_PAIRED", (unpaired as AppResult.Failure).code)
    }

    @Test
    fun `gateway rejects direct-https mode, unauthenticated commands, device mismatch, disallowed actions, and forwards authorized proxy events cleanly`() = runTest {
        val (prefs, audit, gateway) = createGateway("gateway_auth_matrix")
        val now = fixedClock.nowEpochMs()
        prefs.saveConsent(ConsentRecord(isAccepted = true, allowDiagnosticsSharing = true, allowSessionNotifications = true, acceptedAtEpochMs = now))
        prefs.savePairingState(
            PairingState.Paired(
                sessionId = "sess_gw_1",
                operatorLabel = "Enan",
                pairedAtEpochMs = now,
                expiresAtEpochMs = now + 300_000L,
                grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.SESSION_STATUS_SYNC),
                deviceId = fixedIdentity.deviceId,
            ),
        )
        prefs.saveRemoteSessionState(
            RemoteSessionState(
                isActive = true,
                sessionId = "sess_gw_1",
                deviceId = fixedIdentity.deviceId,
                expiresAtEpochMs = now + 300_000L,
                isAuthorizedByServer = true,
                activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY, ManagedScope.SESSION_STATUS_SYNC),
            ),
        )

        val baseCmd = TelegramGatewayCommand(
            requestId = "cmd-2",
            deviceId = fixedIdentity.deviceId,
            sessionId = "sess_gw_1",
            action = "DIAGNOSTICS_SNAPSHOT",
            requestedBy = "Enan",
            serverAuthorized = true,
            issuedAtEpochMs = now,
            expiresAtEpochMs = now + 60_000L,
        )

        // Direct HTTPS mode strictly isolated from backend proxy gateway
        prefs.saveTelegramMetadata(TelegramConnectionMetadata(isConnected = true, mode = TelegramConnectionMode.DIRECT_HTTPS))
        assertEquals("BACKEND_PROXY_REQUIRED", (gateway.authorizeGatewayCommand(baseCmd) as AppResult.Failure).code)

        // Switch to BACKEND_PROXY mode
        prefs.saveTelegramMetadata(TelegramConnectionMetadata(isConnected = true, mode = TelegramConnectionMode.BACKEND_PROXY))

        // Reject bot token leakage, unauthenticated command, device mismatch, session mismatch, disallowed covert action
        assertEquals(
            "PROHIBITED_BOT_TOKEN",
            (gateway.authorizeGatewayCommand(baseCmd.copy(payloadSummary = "123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZ12345")) as AppResult.Failure).code,
        )
        assertEquals(
            "SERVER_AUTH_REQUIRED",
            (gateway.authorizeGatewayCommand(baseCmd.copy(serverAuthorized = false)) as AppResult.Failure).code,
        )
        assertEquals(
            "DEVICE_IDENTITY_MISMATCH",
            (gateway.authorizeGatewayCommand(baseCmd.copy(deviceId = "other_device")) as AppResult.Failure).code,
        )
        assertEquals(
            "SESSION_MISMATCH",
            (gateway.authorizeGatewayCommand(baseCmd.copy(sessionId = "other_sess")) as AppResult.Failure).code,
        )
        assertEquals(
            "ACTION_NOT_PERMITTED",
            (gateway.authorizeGatewayCommand(baseCmd.copy(action = "SILENT_CAMERA_CAPTURE")) as AppResult.Failure).code,
        )

        // Valid authorized commands pass
        assertTrue(gateway.authorizeGatewayCommand(baseCmd) is AppResult.Success)
        assertTrue(gateway.authorizeGatewayCommand(baseCmd.copy(action = "UNINSTALL_APP")) is AppResult.Success)

        // Consented diagnostic summary posts over HTTPS with Bearer token and zero bot tokens in request or logs
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"delivered":true,"requestId":"gw-1"}"""))
        val snapshot = DeviceSnapshot("M", "D", "15", 35, "2026", "arm64", 8000, 3000, 5000, 128.0, 64.0, 91, false, NetworkTransport.WIFI, now)
        assertTrue(gateway.publishConsentedDiagnosticSummary("sess_gw_1", snapshot) is AppResult.Success)
        val req = server.takeRequest()
        assertEquals("/v1/telegram/gateway/events", req.path)
        assertEquals("Bearer sess_tok_gw_secret", req.getHeader("Authorization"))
        val auditText = audit.logs.first().joinToString("\n") { it.detail }
        assertFalse(auditText.contains("sess_tok_gw_secret"))
        assertFalse(auditText.contains("ABCDEFGHIJKLMNOPQRSTUVWXYZ"))
    }

    @Test
    fun `disconnecting the telegram configuration blocks every gateway command until reconnect`() = runTest {
        val (prefs, _, gateway) = createGateway("gateway_after_disconnect")
        val now = fixedClock.nowEpochMs()
        prefs.saveConsent(
            ConsentRecord(isAccepted = true, allowDiagnosticsSharing = true, allowSessionNotifications = true, acceptedAtEpochMs = now),
        )
        prefs.savePairingState(
            PairingState.Paired(
                sessionId = "sess_gw_1",
                operatorLabel = "Enan",
                pairedAtEpochMs = now,
                expiresAtEpochMs = now + 300_000L,
                grantedScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
                deviceId = fixedIdentity.deviceId,
            ),
        )
        prefs.saveRemoteSessionState(
            RemoteSessionState(
                isActive = true,
                sessionId = "sess_gw_1",
                deviceId = fixedIdentity.deviceId,
                expiresAtEpochMs = now + 300_000L,
                isAuthorizedByServer = true,
                activeScopes = setOf(ManagedScope.DIAGNOSTICS_READ_ONLY),
            ),
        )
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(isConnected = true, botId = 1234L, botUsername = "tarms_bot", mode = TelegramConnectionMode.BACKEND_PROXY),
        )

        val command = TelegramGatewayCommand(
            requestId = "cmd-after-disconnect",
            deviceId = fixedIdentity.deviceId,
            sessionId = "sess_gw_1",
            action = "DIAGNOSTICS_SNAPSHOT",
            requestedBy = "Enan",
            serverAuthorized = true,
            issuedAtEpochMs = now,
            expiresAtEpochMs = now + 60_000L,
        )
        assertTrue(gateway.authorizeGatewayCommand(command) is AppResult.Success)

        // Explicit disconnect wipes the Telegram metadata and Keystore credentials
        prefs.clearTelegramMetadata()
        assertFalse(prefs.telegramMetadataFlow.first().isConnected)

        val blocked = gateway.authorizeGatewayCommand(command)
        assertTrue(blocked is AppResult.Failure)
        assertEquals("TELEGRAM_NOT_CONNECTED", (blocked as AppResult.Failure).code)

        // Even a later authorized command is refused while the configuration stays disconnected
        val later = gateway.authorizeGatewayCommand(command.copy(requestId = "cmd-after-disconnect-2"))
        assertEquals("TELEGRAM_NOT_CONNECTED", (later as AppResult.Failure).code)
    }
}
