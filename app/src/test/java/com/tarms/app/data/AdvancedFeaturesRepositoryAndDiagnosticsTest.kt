package com.tarms.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.AndroidAppInventoryProvider
import com.tarms.app.core.diagnostics.AndroidDeviceDiagnosticsProvider
import com.tarms.app.core.diagnostics.AndroidNetworkDiagnosticsProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAdvancedManagementRepository
import com.tarms.app.security.session.AuthSessionEventBus
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.networking.BackendCallHelper
import com.tarms.app.networking.api.TarmsBackendApi
import com.tarms.app.networking.webrtc.WebRtcSignalingClient
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.DeviceAuthCredentials
import com.tarms.app.security.vault.DeviceAuthVault
import com.tarms.app.work.TarmsWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AdvancedFeaturesRepositoryAndDiagnosticsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var context: Context
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val validator = SecurityValidator()

    private class MutableClock(var now: Long = 1_760_000_000_000L) : TimeProvider {
        override fun nowEpochMs(): Long = now
    }

    private class FakeVault(
        private var creds: DeviceAuthCredentials? = DeviceAuthCredentials(
            deviceId = "dev_adv_1",
            deviceToken = "tok_dev_abc1234567890",
            sessionId = "sess_adv_1",
            sessionToken = "tok_sess_abc1234567890",
        ),
    ) : DeviceAuthVault {
        override fun save(credentials: DeviceAuthCredentials) { creds = credentials }
        override fun load(): DeviceAuthCredentials? = creds
        override fun clear() { creds = null }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        context = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    private fun buildRepo(name: String, clock: TimeProvider = MutableClock()): Pair<TarmsPreferencesDataSource, DefaultAdvancedManagementRepository> {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "$name.preferences_pb") },
        )
        val prefs = TarmsPreferencesDataSource(dataStore, json)
        val redirect = Interceptor { chain ->
            val req = chain.request()
            val target = server.url("/")
            val rewritten = req.url.newBuilder()
                .scheme(target.scheme)
                .host(target.host)
                .port(target.port)
                .build()
            chain.proceed(req.newBuilder().url(rewritten).build())
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .addInterceptor(redirect)
            .build()
        val api = Retrofit.Builder()
            .baseUrl("https://mock.tarms.test/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TarmsBackendApi::class.java)

        val repo = DefaultAdvancedManagementRepository(
            prefs = prefs,
            deviceAuthVault = FakeVault(),
            backendApi = api,
            callHelper = BackendCallHelper(json, validator),
            diagnosticsProvider = AndroidDeviceDiagnosticsProvider(context, clock),
            appInventoryProvider = AndroidAppInventoryProvider(context),
            networkDiagnosticsProvider = AndroidNetworkDiagnosticsProvider(context, client, clock),
            auditLogRepository = DefaultAuditLogRepository(prefs, clock),
            validator = validator,
            timeProvider = clock,
            json = json,
            authSessionEventBus = AuthSessionEventBus(clock),
        )
        return prefs to repo
    }

    @Test
    fun `AndroidDeviceDiagnosticsProvider captures B1 health fields and evaluates stale threshold`() = runTest {
        val clock = MutableClock(2_000_000L)
        val provider = AndroidDeviceDiagnosticsProvider(context, clock)
        val snap = provider.captureSnapshot()

        assertTrue(snap.batteryHealth.isNotBlank())
        assertTrue(snap.uptimeMs >= 0L)
        assertFalse(snap.isStale(2_100_000L, staleThresholdMs = 300_000L))
        assertTrue(snap.isStale(2_400_000L, staleThresholdMs = 300_000L))

        val uncaptured = DeviceSnapshot(
            manufacturer = "M",
            model = "D",
            androidRelease = "15",
            sdkInt = 35,
            securityPatch = "2026",
            primaryAbi = "arm64-v8a",
            totalRamMb = 100,
            usedRamMb = 50,
            availableRamMb = 50,
            totalStorageGb = 10.0,
            availableStorageGb = 5.0,
            batteryPercent = 80,
            isCharging = false,
            networkTransport = NetworkTransport.WIFI,
            capturedAtEpochMs = 0L,
        )
        assertTrue(uncaptured.isStale(1_000L))
    }

    @Test
    fun `DefaultAdvancedManagementRepository enforces consent for app inventory and syncs telemetry, fleet, commands, security, and WebRTC`() = runTest {
        val clock = MutableClock()
        val (prefs, repo) = buildRepo("adv_full", clock)
        prefs.setBackendEndpointUrl("https://mock.tarms.test")

        // App inventory requires explicit opt-in consent
        val deniedApps = repo.loadLocalLauncherApps()
        assertTrue(deniedApps is AppResult.Failure)
        assertEquals("CONSENT_REQUIRED", (deniedApps as AppResult.Failure).code)

        prefs.setAppInventoryConsentGranted(true)
        val loadedApps = repo.loadLocalLauncherApps()
        assertTrue(loadedApps is AppResult.Success)

        // Upload telemetry + fetch history
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"accepted":true}"""))
        assertTrue(repo.uploadTelemetrySample() is AppResult.Success)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"samples":[{"sampleId":"s1","batteryPercent":85,"batteryHealth":"Good","batteryTemperatureC":31.2,"isCharging":true,"ramUsedMb":3100,"ramTotalMb":8192,"storageUsedGb":42.5,"storageTotalGb":128.0,"networkTransport":"WIFI","uptimeMs":60000,"capturedAtEpochMs":1760000000000}]}""",
            ),
        )
        val history = repo.fetchTelemetryHistory()
        assertTrue(history is AppResult.Success)
        assertEquals(85, (history as AppResult.Success).data.single().batteryPercent)

        // Fleet devices
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"devices":[{"deviceId":"dev_adv_1","deviceModel":"Pixel","androidRelease":"15","sdkInt":35,"status":"ACTIVE","isCurrentDevice":true,"hasActiveSession":true,"activeSessionId":"sess_adv_1","lastSeenEpochMs":1760000000000,"stale":false,"groupIds":["g1"],"tags":["ops"],"openAlertCount":1}]}""",
            ),
        )
        val fleet = repo.fetchFleetDevices()
        assertTrue(fleet is AppResult.Success)
        assertEquals("dev_adv_1", (fleet as AppResult.Success).data.single().deviceId)

        // Command enqueue + authorize
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"command":{"commandId":"cmd_1","deviceId":"dev_adv_1","sessionId":"sess_adv_1","commandType":"REFRESH_TELEMETRY","source":"ANDROID","status":"PENDING_APPROVAL","requiresApproval":true,"requiresTotp":false,"requiresBiometric":true,"createdAtEpochMs":1000,"expiresAtEpochMs":2000,"resultSummary":""}}""",
            ),
        )
        val cmd = repo.enqueueCommand(commandType = "REFRESH_TELEMETRY")
        assertTrue(cmd is AppResult.Success)
        assertEquals("PENDING_APPROVAL", (cmd as AppResult.Success).data.status)

        // Security TOTP enroll + verify + WebRTC signaling
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"secretBase32":"JBSWY3DPEHPK3PXP","otpauthUri":"otpauth://totp/TARMS:owner?secret=JBSWY3DPEHPK3PXP","backupCodes":["ABCD-1234"]}""",
            ),
        )
        val totp = repo.enrollTotp()
        assertTrue(totp is AppResult.Success)
        assertEquals("JBSWY3DPEHPK3PXP", (totp as AppResult.Success).data.secretBase32)

        val signalingClient = WebRtcSignalingClient(
            advancedRepository = repo,
            mediaBackend = object : com.tarms.app.networking.webrtc.WebRtcMediaBackend {
                override fun startCaptureAndCreateOffer(
                    projectionData: android.content.Intent,
                    iceServers: List<com.tarms.app.domain.model.WebRtcIceServerConfig>,
                    profile: com.tarms.app.networking.webrtc.CaptureProfile,
                    callbacks: com.tarms.app.networking.webrtc.WebRtcMediaCallbacks,
                ) = Unit
                override fun applyRemoteAnswer(answerSdp: String): Boolean = false
                override fun addRemoteIceCandidate(candidate: com.tarms.app.networking.webrtc.LocalIceCandidatePayload): Boolean = false
                override fun restartIce(): Boolean = false
                override fun stopAndRelease() = Unit
            },
        )
        val blockedOffer = signalingClient.startSignalingSession("sess_adv_1", consentGranted = false)
        assertTrue(blockedOffer is AppResult.Failure)

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"turnConfigured":true,"iceServers":[{"urls":["stun:stun.example.org:3478"]},{"urls":["turn:turn.example.org:3478"],"username":"u","credential":"p"}]}""",
            ),
        )
        val iceRes = signalingClient.loadIceConfiguration()
        assertTrue(iceRes is AppResult.Success)
        assertTrue(signalingClient.state.value.turnConfigured)
        assertEquals(2, signalingClient.state.value.iceServers.size)
    }

    @Test
    fun `TarmsWorkScheduler enqueues and cancels unique periodic telemetry work`() {
        val scheduler = TarmsWorkScheduler(context)
        val wm = WorkManager.getInstance(context)

        scheduler.updatePeriodicTelemetrySchedule(true)
        val activeInfos = wm.getWorkInfosForUniqueWork(TarmsWorkScheduler.UNIQUE_TELEMETRY_WORK).get()
        assertTrue(activeInfos.any { it.state == WorkInfo.State.ENQUEUED || it.state == WorkInfo.State.RUNNING })

        scheduler.updatePeriodicTelemetrySchedule(false)
        val cancelledInfos = wm.getWorkInfosForUniqueWork(TarmsWorkScheduler.UNIQUE_TELEMETRY_WORK).get()
        assertTrue(cancelledInfos.all { it.state == WorkInfo.State.CANCELLED })
    }
}
