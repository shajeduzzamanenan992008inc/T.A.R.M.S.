package com.tarms.app.security

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.BuildConfig
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.core.system.AppUninstallHelper
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.data.repository.DefaultConsentRepository
import com.tarms.app.data.repository.DefaultPairingRepository
import com.tarms.app.security.session.AuthSessionEventBus
import com.tarms.app.data.repository.DefaultSettingsRepository
import com.tarms.app.domain.model.ConnectionStatusSnapshot
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceRegistrationSummary
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.PendingUninstallRequest
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.ThemePreference
import com.tarms.app.domain.model.UninstallOutcome
import com.tarms.app.domain.usecase.RevokeSessionUseCase
import com.tarms.app.networking.BackendCallHelper
import com.tarms.app.networking.TelegramGatewayCommand
import com.tarms.app.networking.TelegramGatewayContract
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.presentation.screens.dashboard.DashboardContent
import com.tarms.app.presentation.screens.dashboard.DashboardUiState
import com.tarms.app.presentation.screens.session.RemoteSessionContent
import com.tarms.app.presentation.screens.session.RemoteSessionUiState
import com.tarms.app.presentation.screens.session.RemoteSessionViewModel
import com.tarms.app.presentation.theme.TarmsTheme
import com.tarms.app.security.identity.DeviceIdentity
import com.tarms.app.security.identity.DeviceIdentityManager
import com.tarms.app.security.validation.AuthorizationDecision
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.DeviceAuthCredentials
import com.tarms.app.security.vault.DeviceAuthVault
import com.tarms.app.service.NoOpScreenShareController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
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

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-xxhdpi")
class OwnerUninstallSecurityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var server: MockWebServer
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val validator = SecurityValidator()

    private class MutableClock(var now: Long = 1_760_000_000_000L) : TimeProvider {
        override fun nowEpochMs(): Long = now
    }

    private class JvmEcdsaDeviceIdentityManager : DeviceIdentityManager {
        private var keyPair: KeyPair = generateEcKeyPair()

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
                val pub = KeyFactory.getInstance("EC")
                    .generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyBase64)))
                val sig = Signature.getInstance("SHA256withECDSA")
                sig.initVerify(pub)
                sig.update(payload)
                sig.verify(Base64.getDecoder().decode(signatureBase64))
            } catch (_: Exception) {
                false
            }
        }

        override fun resetIdentity() {
            keyPair = generateEcKeyPair()
        }
    }

    private companion object {
        fun generateEcKeyPair(): KeyPair {
            val gen = KeyPairGenerator.getInstance("EC")
            gen.initialize(ECGenParameterSpec("secp256r1"))
            return gen.generateKeyPair()
        }

        fun signServerPayload(serverKeyPair: KeyPair, payload: String): String {
            val sig = Signature.getInstance("SHA256withECDSA")
            sig.initSign(serverKeyPair.private)
            sig.update(payload.toByteArray(Charsets.UTF_8))
            return Base64.getEncoder().encodeToString(sig.sign())
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    @Test
    fun `evaluateUninstallRequest enforces signature, package scope, expiry, replay, device, session, and consent fail-closed`() {
        val now = 1_760_000_000_000L
        val serverKeyPair = generateEcKeyPair()
        val serverPubBase64 = Base64.getEncoder().encodeToString(serverKeyPair.public.encoded)
        val deviceMgr = JvmEcdsaDeviceIdentityManager()
        val deviceId = "dev_owner_test_1"
        val sessionId = "sess_owner_test_1"

        val consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = now - 10_000L)
        val paired = PairingState.Paired(
            sessionId = sessionId,
            operatorLabel = "Owner",
            pairedAtEpochMs = now - 10_000L,
            expiresAtEpochMs = now + 600_000L,
            grantedScopes = setOf(ManagedScope.SESSION_STATUS_SYNC),
            deviceId = deviceId,
            serverSigningPublicKeyBase64 = serverPubBase64,
        )
        val session = RemoteSessionState(
            isActive = true,
            sessionId = sessionId,
            deviceId = deviceId,
            expiresAtEpochMs = now + 600_000L,
            isAuthorizedByServer = true,
            activeScopes = setOf(ManagedScope.SESSION_STATUS_SYNC),
        )

        val baseReq = PendingUninstallRequest(
            requestId = "uninst_req_1",
            deviceId = deviceId,
            sessionId = sessionId,
            targetPackageName = BuildConfig.APPLICATION_ID,
            requestedByOperator = "Owner",
            reason = "Owner-controlled uninstall",
            nonce = "nonce_abc_123",
            issuedAtEpochMs = now,
            expiresAtEpochMs = now + 120_000L,
            serverAuthorized = true,
            serverSignatureBase64 = "",
        )
        val validReq = baseReq.copy(
            serverSignatureBase64 = signServerPayload(serverKeyPair, baseReq.canonicalSigningPayload()),
        )

        // 1. Valid signed request succeeds
        assertEquals(
            AuthorizationDecision.Authorized,
            validator.evaluateUninstallRequest(
                request = validReq,
                consent = consent,
                pairingState = paired,
                sessionState = session,
                expectedDeviceId = deviceId,
                expectedPackageName = BuildConfig.APPLICATION_ID,
                nowEpochMs = now,
                consumedRequestIds = emptySet(),
                verifyServerSignature = deviceMgr::verifySignature,
            ),
        )

        // 2. Tampered signature / unauthorized / missing key rejected
        val tampered = validReq.copy(reason = "Changed", serverSignatureBase64 = "invalid_sig")
        assertEquals(
            "INVALID_SERVER_SIGNATURE",
            (validator.evaluateUninstallRequest(
                tampered, consent, paired, session, deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "SERVER_AUTH_REQUIRED",
            (validator.evaluateUninstallRequest(
                validReq.copy(serverAuthorized = false), consent, paired, session, deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "SERVER_SIGNING_KEY_MISSING",
            (validator.evaluateUninstallRequest(
                validReq, consent, paired.copy(serverSigningPublicKeyBase64 = ""), session, deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )

        // 3. Replayed / duplicate request rejected
        assertEquals(
            "UNINSTALL_REQUEST_REPLAYED",
            (validator.evaluateUninstallRequest(
                validReq, consent, paired, session, deviceId, BuildConfig.APPLICATION_ID, now, setOf("uninst_req_1"), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )

        // 4. Expired request rejected
        assertEquals(
            "UNINSTALL_REQUEST_EXPIRED",
            (validator.evaluateUninstallRequest(
                validReq, consent, paired, session, deviceId, BuildConfig.APPLICATION_ID, now + 120_001L, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )

        // 5. External package rejected (must only target T.A.R.M.S.)
        assertEquals(
            "TARGET_PACKAGE_FORBIDDEN",
            (validator.evaluateUninstallRequest(
                validReq.copy(targetPackageName = "com.example.other"),
                consent, paired, session, deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )

        // 6. Wrong device / wrong or inactive session / revoked consent / unverified heartbeat rejected
        assertEquals(
            "DEVICE_IDENTITY_MISMATCH",
            (validator.evaluateUninstallRequest(
                validReq.copy(deviceId = "dev_wrong"),
                consent, paired, session, deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "SESSION_MISMATCH",
            (validator.evaluateUninstallRequest(
                validReq.copy(sessionId = "sess_wrong"),
                consent, paired, session, deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "CONSENT_REQUIRED",
            (validator.evaluateUninstallRequest(
                validReq, consent.copy(isAccepted = false), paired, session, deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )
        assertEquals(
            "HEARTBEAT_UNVERIFIED",
            (validator.evaluateUninstallRequest(
                validReq, consent, paired, session.copy(isAuthorizedByServer = false), deviceId, BuildConfig.APPLICATION_ID, now, emptySet(), deviceMgr::verifySignature,
            ) as AuthorizationDecision.Denied).code,
        )
    }

    @Test
    fun `AppUninstallHelper strictly launches ACTION_DELETE for com tarms app and manifest exposes no uninstall blockers`() {
        val intent = AppUninstallHelper.createSelfUninstallIntent(BuildConfig.APPLICATION_ID)
        assertEquals(Intent.ACTION_DELETE, intent.action)
        assertEquals("package:${BuildConfig.APPLICATION_ID}", intent.dataString)

        val rejected = runCatching {
            AppUninstallHelper.createSelfUninstallIntent("com.whatsapp")
        }.exceptionOrNull()
        assertTrue(rejected is IllegalArgumentException)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS,
        )
        val requestedPermissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(requestedPermissions.contains("android.permission.REQUEST_DELETE_PACKAGES"))
        assertFalse(requestedPermissions.contains("android.permission.BIND_DEVICE_ADMIN"))
        assertFalse(requestedPermissions.contains("android.permission.BIND_ACCESSIBILITY_SERVICE"))

        val accessibilityServices = pkgInfo.services
            ?.filter { it.permission == "android.permission.BIND_ACCESSIBILITY_SERVICE" }
            ?.map { it.name }
            .orEmpty()
        assertEquals(
            listOf("com.tarms.app.control.TarmsAccessibilityService"),
            accessibilityServices,
        )
        val deviceAdminServices = pkgInfo.services
            ?.filter { it.permission == "android.permission.BIND_DEVICE_ADMIN" }
            .orEmpty()
        assertTrue(deviceAdminServices.isEmpty())

        val deviceAdminReceivers = pkgInfo.receivers
            ?.filter { it.permission == "android.permission.BIND_DEVICE_ADMIN" }
            ?.map { it.name }
            .orEmpty()
        assertEquals(
            listOf("com.tarms.app.control.TarmsDeviceAdminReceiver"),
            deviceAdminReceivers,
        )

        val a11yXml = context.resources.getXml(com.tarms.app.R.xml.tarms_accessibility_service)
        var event = a11yXml.eventType
        var sawRetrieveAttr = false
        var sawGesturesAttr = false
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                val retrieve = a11yXml.getAttributeValue("http://schemas.android.com/apk/res/android", "canRetrieveWindowContent")
                val gestures = a11yXml.getAttributeValue("http://schemas.android.com/apk/res/android", "canPerformGestures")
                if (retrieve != null) {
                    sawRetrieveAttr = true
                    assertEquals("false", retrieve)
                }
                if (gestures != null) {
                    sawGesturesAttr = true
                    assertEquals("true", gestures)
                }
            }
            event = a11yXml.next()
        }
        assertTrue("Accessibility XML must explicitly set canRetrieveWindowContent=false", sawRetrieveAttr)
        assertTrue("Accessibility XML must explicitly set canPerformGestures=true", sawGesturesAttr)

        val adminXml = context.resources.getXml(com.tarms.app.R.xml.tarms_device_admin)
        val policies = mutableListOf<String>()
        var adminEvent = adminXml.eventType
        var insideUsesPolicies = false
        while (adminEvent != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (adminEvent == org.xmlpull.v1.XmlPullParser.START_TAG) {
                if (adminXml.name == "uses-policies") {
                    insideUsesPolicies = true
                } else if (insideUsesPolicies) {
                    policies += adminXml.name
                }
            } else if (adminEvent == org.xmlpull.v1.XmlPullParser.END_TAG && adminXml.name == "uses-policies") {
                insideUsesPolicies = false
            }
            adminEvent = adminXml.next()
        }
        assertEquals(listOf("force-lock"), policies)
    }

    @Test
    fun `DefaultPairingRepository and RemoteSessionViewModel handle signed uninstall, honest unconfirmed state, cancellation, and replay block`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val clock = MutableClock()
            val dataStore = PreferenceDataStoreFactory.create(
                scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                produceFile = { File(tempFolder.root, "uninstall_repo.preferences_pb") },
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
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .addInterceptor(redirectToMock)
                .build()
            val api = Retrofit.Builder()
                .baseUrl("https://mock.tarms.test/")
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(TarmsBackendApi::class.java)

            val identityManager = JvmEcdsaDeviceIdentityManager()
            val id = identityManager.getOrCreateDeviceIdentity()
            val serverKeyPair = generateEcKeyPair()
            val serverPubBase64 = Base64.getEncoder().encodeToString(serverKeyPair.public.encoded)
            val vault = object : DeviceAuthVault {
                var creds: DeviceAuthCredentials? = DeviceAuthCredentials(
                    deviceId = id.deviceId,
                    deviceToken = "dev_tok",
                    sessionId = "sess_uninst",
                    sessionToken = "sess_tok_uninst",
                )
                override fun save(credentials: DeviceAuthCredentials) { creds = credentials }
                override fun load(): DeviceAuthCredentials? = creds
                override fun clear() { creds = null }
            }
            val diagnostics = object : DeviceDiagnosticsProvider {
                override suspend fun captureSnapshot() = DeviceSnapshot(
                    "M", "D", "15", 35, "2026", "arm64", 8000, 3000, 5000, 128.0, 64.0, 90, true, NetworkTransport.WIFI, clock.now,
                )
                override fun currentNetworkTransport() = NetworkTransport.WIFI
            }
            val gateway = object : TelegramGatewayContract {
                override suspend fun publishConsentedDiagnosticSummary(sessionId: String, snapshot: DeviceSnapshot) = AppResult.Success(Unit)
                override suspend fun notifySessionStateChanged(sessionId: String, stateSummary: String) = AppResult.Success(Unit)
                override suspend fun authorizeGatewayCommand(command: TelegramGatewayCommand) = AppResult.Success(Unit)
            }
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

            consentRepo.acceptConsent(allowDiagnostics = true, allowSessionNotifications = true)
            settingsRepo.setBackendEndpointUrl("https://mock.tarms.test")
            prefs.saveDeviceRegistration(DeviceRegistrationSummary(id.deviceId, id.publicKeyFingerprint, true, clock.now))
            prefs.saveServerSigningPublicKey(serverPubBase64)
            prefs.savePairingState(
                PairingState.Paired(
                    sessionId = "sess_uninst",
                    operatorLabel = "Owner",
                    pairedAtEpochMs = clock.now,
                    expiresAtEpochMs = clock.now + 600_000L,
                    grantedScopes = setOf(ManagedScope.SESSION_STATUS_SYNC),
                    deviceId = id.deviceId,
                    serverSigningPublicKeyBase64 = serverPubBase64,
                ),
            )
            prefs.saveRemoteSessionState(
                RemoteSessionState(
                    isActive = true,
                    sessionId = "sess_uninst",
                    deviceId = id.deviceId,
                    expiresAtEpochMs = clock.now + 600_000L,
                    isAuthorizedByServer = true,
                    activeScopes = setOf(ManagedScope.SESSION_STATUS_SYNC),
                ),
            )

            val pendingReq = PendingUninstallRequest(
                requestId = "uninst_live_1",
                deviceId = id.deviceId,
                sessionId = "sess_uninst",
                targetPackageName = BuildConfig.APPLICATION_ID,
                requestedByOperator = "Owner (@owner)",
                reason = "Owner-controlled uninstall",
                nonce = "nonce_live_1",
                issuedAtEpochMs = clock.now,
                expiresAtEpochMs = clock.now + 120_000L,
                serverAuthorized = true,
                serverSignatureBase64 = "",
            )
            val validSig = signServerPayload(serverKeyPair, pendingReq.canonicalSigningPayload())

            // 1. Heartbeat delivers signed pendingUninstallRequest
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_uninst","status":"ACTIVE","expiresAtEpochMs":${clock.now + 600_000L},"serverTimeEpochMs":${clock.now},"revoked":false,"pendingUninstallRequest":{"requestId":"uninst_live_1","deviceId":"${id.deviceId}","sessionId":"sess_uninst","targetPackageName":"${BuildConfig.APPLICATION_ID}","requestedByOperator":"Owner (@owner)","reason":"Owner-controlled uninstall","nonce":"nonce_live_1","issuedAtEpochMs":${clock.now},"expiresAtEpochMs":${clock.now + 120_000L},"serverAuthorized":true,"serverSignatureBase64":"$validSig"}}""",
                ),
            )
            assertTrue(pairingRepo.sendHeartbeat() is AppResult.Success)
            val storedPending = pairingRepo.pendingUninstallRequest.first()
            assertNotNull(storedPending)
            assertEquals("uninst_live_1", storedPending!!.requestId)

            val vmStore = ViewModelStore()
            val vm = ViewModelProvider(
                vmStore,
                object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T = RemoteSessionViewModel(
                        consentRepository = consentRepo,
                        pairingRepository = pairingRepo,
                        revokeSessionUseCase = RevokeSessionUseCase(pairingRepo),
                        screenShareController = screenShareController,
                        securityValidator = validator,
                        timeProvider = clock,
                    ) as T
                },
            )[RemoteSessionViewModel::class.java]
            val collectJob = backgroundScope.launch { vm.uiState.collect {} }
            try {
                runCurrent()

                // 2. Launching system uninstall reports honest UNINSTALL_REQUESTED_UNCONFIRMED state first
                server.enqueue(
                    MockResponse().setResponseCode(200).setBody(
                        """{"accepted":true,"requestId":"uninst_live_1","outcome":"UNINSTALL_REQUESTED_UNCONFIRMED"}""",
                    ),
                )
                vm.prepareSystemUninstallLaunch("uninst_live_1")
                val step2Deadline = System.currentTimeMillis() + 5_000L
                while (server.requestCount < 2 && System.currentTimeMillis() < step2Deadline) {
                    runCurrent()
                    Thread.sleep(10L)
                }
                runCurrent()
                assertTrue(vm.uiState.value.feedbackMessage!!.contains("Uninstall requested — final status unconfirmed"))

                // 3. System dialog returns (user pressed Cancel) -> app reports CANCELLED_BY_USER and stays installed
                server.enqueue(
                    MockResponse().setResponseCode(200).setBody(
                        """{"accepted":true,"requestId":"uninst_live_1","outcome":"CANCELLED_BY_USER"}""",
                    ),
                )
                vm.onSystemUninstallDialogReturned()
                val step3Deadline = System.currentTimeMillis() + 5_000L
                while ((server.requestCount < 3 || pairingRepo.pendingUninstallRequest.first() != null) &&
                    System.currentTimeMillis() < step3Deadline
                ) {
                    runCurrent()
                    Thread.sleep(10L)
                }
                runCurrent()
                assertTrue(vm.uiState.value.feedbackMessage!!.contains("T.A.R.M.S. remains installed"))
                assertNull(pairingRepo.pendingUninstallRequest.first())

                assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // heartbeat
                val unconfirmedReq = server.takeRequest(2, TimeUnit.SECONDS)!!
                assertEquals("/v1/uninstall/ack", unconfirmedReq.path)
                assertTrue(unconfirmedReq.body.readUtf8().contains("UNINSTALL_REQUESTED_UNCONFIRMED"))
                val cancelReq = server.takeRequest(2, TimeUnit.SECONDS)!!
                assertEquals("/v1/uninstall/ack", cancelReq.path)
                assertTrue(cancelReq.body.readUtf8().contains("CANCELLED_BY_USER"))
            } finally {
                collectJob.cancel()
                vmStore.clear()
                runCurrent()
            }

            // 4. Replaying the same requestId on heartbeat is ignored locally (never re-surfaces)
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_uninst","status":"ACTIVE","expiresAtEpochMs":${clock.now + 600_000L},"serverTimeEpochMs":${clock.now},"revoked":false,"pendingUninstallRequest":{"requestId":"uninst_live_1","deviceId":"${id.deviceId}","sessionId":"sess_uninst","targetPackageName":"${BuildConfig.APPLICATION_ID}","requestedByOperator":"Owner (@owner)","reason":"Replay attempt","nonce":"nonce_live_1","issuedAtEpochMs":${clock.now},"expiresAtEpochMs":${clock.now + 120_000L},"serverAuthorized":true,"serverSignatureBase64":"$validSig"}}""",
                ),
            )
            assertTrue(pairingRepo.sendHeartbeat() is AppResult.Success)
            assertNull(pairingRepo.pendingUninstallRequest.first())

            // 5. Invalid-signature uninstall request is auto-rejected and acknowledged with REJECTED_INVALID
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"authorized":true,"deviceId":"${id.deviceId}","sessionId":"sess_uninst","status":"ACTIVE","expiresAtEpochMs":${clock.now + 600_000L},"serverTimeEpochMs":${clock.now},"revoked":false,"pendingUninstallRequest":{"requestId":"uninst_bad_sig","deviceId":"${id.deviceId}","sessionId":"sess_uninst","targetPackageName":"${BuildConfig.APPLICATION_ID}","requestedByOperator":"Attacker","reason":"Forged","nonce":"nonce_bad","issuedAtEpochMs":${clock.now},"expiresAtEpochMs":${clock.now + 120_000L},"serverAuthorized":true,"serverSignatureBase64":"Zm9yZ2Vk"}}""",
                ),
            )
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"accepted":true,"requestId":"uninst_bad_sig","outcome":"REJECTED_INVALID"}""",
                ),
            )
            val step5Result = pairingRepo.sendHeartbeat()
            assertTrue("Expected Success at step 5, got $step5Result", step5Result is AppResult.Success)
            assertNull(pairingRepo.pendingUninstallRequest.first())
            assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // replay heartbeat
            assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // bad sig heartbeat
            val rejectAck = server.takeRequest(2, TimeUnit.SECONDS)!!
            assertEquals("/v1/uninstall/ack", rejectAck.path)
            assertTrue(rejectAck.body.readUtf8().contains("REJECTED_INVALID"))
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `RemoteSessionContent and DashboardContent display uninstall card with physical confirmation explanation and action callbacks`() {
        val now = 1_760_000_000_000L
        val pending = PendingUninstallRequest(
            requestId = "uninst_ui_1",
            deviceId = "dev_ui_998877665544",
            sessionId = "sess_ui_112233",
            targetPackageName = BuildConfig.APPLICATION_ID,
            requestedByOperator = "Owner",
            reason = "Owner-controlled uninstall",
            nonce = "nonce_ui",
            issuedAtEpochMs = now,
            expiresAtEpochMs = now + 120_000L,
            serverAuthorized = true,
            serverSignatureBase64 = "SIG",
        )
        var screenMode by mutableStateOf("SESSION")
        var confirmedId: String? = null
        var cancelledId: String? = null
        var openedSessionFromDashboard = 0

        composeRule.setContent {
            TarmsTheme(themePreference = ThemePreference.DARK) {
                if (screenMode == "SESSION") {
                    RemoteSessionContent(
                        state = RemoteSessionUiState(
                            consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = now),
                            pairingState = PairingState.Paired(
                                sessionId = "sess_ui_112233",
                                operatorLabel = "Owner",
                                pairedAtEpochMs = now,
                                expiresAtEpochMs = now + 600_000L,
                                grantedScopes = setOf(ManagedScope.SESSION_STATUS_SYNC),
                                deviceId = "dev_ui_998877665544",
                            ),
                            sessionState = RemoteSessionState(
                                isActive = true,
                                sessionId = "sess_ui_112233",
                                deviceId = "dev_ui_998877665544",
                                isAuthorizedByServer = true,
                                activeScopes = setOf(ManagedScope.SESSION_STATUS_SYNC),
                            ),
                            pendingUninstallRequest = pending,
                            authorizationDecision = AuthorizationDecision.Authorized,
                        ),
                        onNavigateBack = {},
                        onOpenPairing = {},
                        onOpenPermissions = {},
                        onToggleScope = {},
                        onStartSession = {},
                        onSendHeartbeat = {},
                        onStopSession = {},
                        onRevokeEverything = {},
                        onApproveDiagnostic = {},
                        onDenyDiagnostic = {},
                        onConfirmUninstall = { confirmedId = it },
                        onCancelUninstall = { cancelledId = it },
                    )
                } else {
                    DashboardContent(
                        state = DashboardUiState(
                            consent = ConsentRecord(isAccepted = true, acceptedAtEpochMs = now),
                            connection = ConnectionStatusSnapshot(backendBaseUrl = "https://api.tarms.example"),
                            isLoadingDiagnostics = false,
                            pendingUninstallRequest = pending,
                        ),
                        onRefreshDiagnostics = {},
                        onEmergencyRevoke = {},
                        onOpenPairing = {},
                        onOpenSession = { openedSessionFromDashboard++ },
                        onOpenDeviceInfo = {},
                        onOpenPermissions = {},
                        onOpenConnection = {},
                        onOpenAuditLogs = {},
                        onOpenTelegramSetup = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag("session_pending_uninstall_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("com.tarms.app").assertIsDisplayed()
        composeRule.onNodeWithTag("session_confirm_uninstall_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("session_cancel_uninstall_button").performScrollTo().performClick()
        assertEquals("uninst_ui_1", confirmedId)
        assertEquals("uninst_ui_1", cancelledId)

        screenMode = "DASHBOARD"
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_pending_uninstall_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_review_uninstall_button").performScrollTo().performClick()
        assertEquals(1, openedSessionFromDashboard)
    }
}
