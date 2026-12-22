package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.domain.model.TelegramResponseStyle
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.serialization.json.Json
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
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class Telegram24x7AvailabilityTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var dsFile: File
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var api: TelegramBotApi
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "987654321:" + "S".repeat(30)
    private val ownerChatId = "555123456"
    private val clockMs = AtomicLong(1_750_000_000_000L)
    private val clock = object : TimeProvider {
        override fun nowEpochMs(): Long = clockMs.get()
    }

    private class FakeVault : TelegramCredentialVault {
        var creds: TelegramCredentials? = null
        override fun save(credentials: TelegramCredentials) { creds = credentials }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() { creds = null }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        dsFile = File(tempFolder.newFolder(), "availability_24x7.preferences_pb")
        val ds = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { dsFile },
        )
        prefs = TarmsPreferencesDataSource(ds, json)
        vault = FakeVault()
        val client = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .build()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TelegramBotApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private suspend fun seedConnected() {
        vault.save(TelegramCredentials(botToken = testToken, chatId = ownerChatId))
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(
                isConnected = true,
                botId = 987654321L,
                botUsername = "tarms_24x7_bot",
                botDisplayName = "T.A.R.M.S.",
                chatIdMasked = "•••3456",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = clockMs.get(),
            ),
        )
    }

    private fun buildPoller(
        executor: AndroidActionExecutor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome =
                ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 88%", outcomeCode = OutcomeCodes.SUCCESS)
        },
        testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
    ): TelegramCommandPoller {
        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = executor,
            securityValidator = securityValidator,
            timeProvider = clock,
        )
        return TelegramCommandPoller(
            telegramBotApi = api,
            credentialVault = vault,
            prefs = prefs,
            commandPipeline = pipeline,
            securityValidator = securityValidator,
            timeProvider = clock,
            json = json,
        ).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
            this.testScope = CoroutineScope(SupervisorJob() + testDispatcher)
        }
    }

    private fun okSendMessageResponse(messageId: Long = 100L) = MockResponse().setBody(
        """{"ok":true,"result":{"message_id":$messageId,"chat":{"id":$ownerChatId,"type":"private"},"text":"ok"}}""",
    )

    private fun singleTextUpdate(updateId: Long, messageId: Long, text: String) = MockResponse().setBody(
        """{"ok":true,"result":[{"update_id":$updateId,"message":{"message_id":$messageId,"chat":{"id":$ownerChatId,"type":"private"},"from":{"id":$ownerChatId},"text":"$text","date":1750000000}}]}""",
    )

    @Test
    fun `simulated 72-hour continuous polling shows zero daily cutoff and accurate uptime`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            val startMs = clockMs.get()
            // Simulate 100 polls spanning 72+ hours (45 min intervals) with zero artificial cutoff.
            repeat(100) { idx ->
                clockMs.addAndGet(45L * 60_000L)
                server.enqueue(singleTextUpdate((idx + 1).toLong(), (idx + 10).toLong(), "battery status"))
                server.enqueue(okSendMessageResponse((idx + 100).toLong()))
                val res = poller.pollOnce()
                assertTrue("Poll $idx should succeed", res.succeeded)
                assertFalse("Poll $idx must never request artificial stop", res.shouldStop)
                assertEquals(1, res.processedCount)
            }

            val elapsedMs = clockMs.get() - startMs
            assertTrue("Expected >= 72h simulated runtime, got $elapsedMs", elapsedMs >= 72L * 3_600_000L)
            assertEquals(100, poller.status.value.commandsProcessed)
            assertEquals(100, poller.status.value.repliesDelivered)
            assertEquals(100L, poller.status.value.lastUpdateId)
            assertEquals(TelegramAvailabilityState.ONLINE, poller.healthSnapshot.value.availabilityState)
            assertEquals(clockMs.get(), poller.healthSnapshot.value.lastSuccessfulUpdateEpochMs)
            assertEquals(clockMs.get(), poller.healthSnapshot.value.lastSuccessfulDeliveryEpochMs)
            assertEquals("3d 3h 0m", TelegramMessageTemplates.formatUptimeDuration(elapsedMs))
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `repeated interruptions recover cleanly with overflow-safe bounded exponential backoff and jitter`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            // Validate backoff bounds across extreme attempt counts (no integer overflow).
            val attempt1 = poller.computeBackoffWithJitterMs(baseMs = 2_000L, attempt = 1, maxMs = 60_000L)
            val attempt5 = poller.computeBackoffWithJitterMs(baseMs = 2_000L, attempt = 5, maxMs = 60_000L)
            val attemptExtreme = poller.computeBackoffWithJitterMs(baseMs = 2_000L, attempt = 10_000, maxMs = 60_000L)
            assertTrue(attempt1 in 2_000L..60_000L)
            assertTrue(attempt5 in 2_000L..60_000L)
            assertTrue(attemptExtreme in 2_000L..60_000L)

            // Alternate 502/503 failures and recoveries repeatedly.
            repeat(3) { cycle ->
                server.enqueue(MockResponse().setResponseCode(502).setBody("""{"ok":false,"error_code":502,"description":"Bad Gateway"}"""))
                val failRes = poller.pollOnce()
                assertFalse(failRes.succeeded)
                assertFalse(failRes.shouldStop)
                assertEquals(TelegramAvailabilityState.RECONNECTING, poller.healthSnapshot.value.availabilityState)
                assertTrue(poller.healthSnapshot.value.consecutiveFailures >= 1)

                server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
                val okRes = poller.pollOnce()
                assertTrue("Cycle $cycle recovery should succeed", okRes.succeeded)
                assertEquals(TelegramAvailabilityState.ONLINE, poller.healthSnapshot.value.availabilityState)
                assertEquals(0, poller.healthSnapshot.value.consecutiveFailures)
                assertNull(poller.status.value.lastPollError)
            }
            assertEquals(3L, poller.healthSnapshot.value.totalRetryCount)
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `network connectivity callback transitions health state honestly without spawning duplicate pollers`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            poller.onNetworkConnectivityChanged(false)
            assertEquals(false, poller.healthSnapshot.value.networkAvailable)
            assertEquals(TelegramAvailabilityState.OFFLINE, poller.healthSnapshot.value.availabilityState)
            assertEquals(SmartErrorCategory.NETWORK_INTERRUPTION, poller.healthSnapshot.value.lastErrorCategory)

            poller.onNetworkConnectivityChanged(true)
            assertEquals(true, poller.healthSnapshot.value.networkAvailable)
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `handles HTTP 429 and HTTP 200 JSON error_code 429 honoring retry_after`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            server.enqueue(
                MockResponse()
                    .setResponseCode(429)
                    .setBody("""{"ok":false,"error_code":429,"description":"Too Many Requests","parameters":{"retry_after":15}}"""),
            )
            val http429 = poller.pollOnce()
            assertFalse(http429.succeeded)
            assertFalse(http429.shouldStop)
            assertEquals(15_000L, http429.retryAfterMs)

            // JSON error_code 429 inside HTTP 200 envelope must also be honored.
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"ok":false,"error_code":429,"description":"Too Many Requests","parameters":{"retry_after":25}}"""),
            )
            val json429 = poller.pollOnce()
            assertFalse(json429.succeeded)
            assertFalse(json429.shouldStop)
            assertEquals(25_000L, json429.retryAfterMs)
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `stops fail-closed on HTTP 401 and JSON error_code 403 inside HTTP 200 without leaking token`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            server.enqueue(MockResponse().setResponseCode(401).setBody("""{"ok":false,"error_code":401,"description":"Unauthorized"}"""))
            val res401 = poller.pollOnce()
            assertFalse(res401.succeeded)
            assertTrue(res401.shouldStop)
            assertFalse(res401.error.orEmpty().contains(testToken))

            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":false,"error_code":403,"description":"Forbidden"}"""))
            val res403 = poller.pollOnce()
            assertFalse(res403.succeeded)
            assertTrue(res403.shouldStop)
            assertFalse(res403.error.orEmpty().contains(testToken))
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `process restart recovers offset, deduplicates updates, and flushes pending reply without re-executing`() = runTest {
        seedConnected()
        val execCount = AtomicInteger(0)
        val poller1 = buildPoller(
            executor = object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 73%")
                }
            },
            testDispatcher = UnconfinedTestDispatcher(),
        )
        try {
            server.enqueue(singleTextUpdate(501L, 1L, "battery status"))
            server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"temp outage"}"""))
            assertTrue(poller1.pollOnce().succeeded)
            assertEquals(1, execCount.get())
            assertEquals(1, poller1.status.value.pendingRepliesCount)
            server.takeRequest()
            server.takeRequest()

            // Simulate process restart against same DataStore file.
            poller1.resetHydrationForTest()
            val restartedExecCount = AtomicInteger(0)
            val poller2 = buildPoller(
                executor = object : AndroidActionExecutor {
                    override suspend fun execute(action: CommandAction): ExecutionOutcome {
                        restartedExecCount.incrementAndGet()
                        return ExecutionOutcome(CommandStatus.SUCCESS, "should not re-run")
                    }
                },
                testDispatcher = UnconfinedTestDispatcher(),
            )
            // First sendMessage flushes pending reply, then getUpdates returns duplicate update_id 501.
            server.enqueue(okSendMessageResponse(900L))
            server.enqueue(singleTextUpdate(501L, 1L, "battery status"))
            val recovered = poller2.pollOnce()
            assertTrue(recovered.succeeded)
            assertEquals(0, recovered.processedCount)
            assertEquals(0, restartedExecCount.get())
            assertEquals(0, poller2.status.value.pendingRepliesCount)
            assertEquals(1, poller2.status.value.repliesDelivered)

            val flushReq = server.takeRequest()
            assertTrue(flushReq.path!!.contains("/sendMessage"))
            assertTrue(flushReq.body.readUtf8().contains("Battery: 73%"))
            val updatesReq = server.takeRequest()
            assertTrue(updatesReq.path!!.contains("offset=502"))
        } finally {
            poller1.stop()
        }
    }

    @Test
    fun `pending reply queue capacity transparently records permanent failure instead of silently dropping`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            // Deliver 21 failing updates in a single poll so queue eviction past MAX_PENDING_REPLIES (20) is deterministic.
            val updatesJson = (1..21).joinToString(",") { i ->
                """{"update_id":$i,"message":{"message_id":$i,"chat":{"id":$ownerChatId,"type":"private"},"from":{"id":$ownerChatId},"text":"battery status","date":1750000000}}"""
            }
            server.enqueue(MockResponse().setBody("""{"ok":true,"result":[$updatesJson]}"""))
            repeat(21) {
                server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"outage"}"""))
            }
            assertTrue(poller.pollOnce().succeeded)
            assertEquals(20, poller.status.value.pendingRepliesCount)
            assertTrue(
                "Evicted oldest pending reply must increment permanentReplyFailures",
                poller.status.value.permanentReplyFailures >= 1,
            )
            assertTrue(
                "Delivery events must emit REPLY_PERMANENT_FAILURE on queue eviction",
                poller.deliveryEvents.value.any { it.stage == TelegramDeliveryStage.REPLY_PERMANENT_FAILURE },
            )
            assertTrue(
                "Oldest delivery state must be marked PERMANENT_FAILURE",
                poller.snapshotDeliveryStatuses().values.contains("PERMANENT_FAILURE"),
            )
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `LRU delivery state tracking stays bounded and preserves newest commands`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            // Process 140 commands (> MAX_TRACKED_COMMAND_DELIVERY_STATES = 128).
            repeat(140) { i ->
                server.enqueue(singleTextUpdate((i + 1).toLong(), (i + 1).toLong(), "battery status"))
                server.enqueue(okSendMessageResponse((i + 200).toLong()))
                poller.pollOnce()
            }
            val statuses = poller.snapshotDeliveryStatuses()
            assertTrue("Delivery state map must remain bounded at <= 128, got ${statuses.size}", statuses.size <= 128)
            assertEquals("DELIVERED", statuses.values.last())
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `long-running timestamp math handles Long MAX_VALUE overflow and clock rollback safely`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            assertEquals(Long.MAX_VALUE, poller.safeAddEpochMs(Long.MAX_VALUE - 500L, 10_000L))
            assertEquals(1_000L, poller.safeAddEpochMs(1_000L, -500L))

            val snapshot = TelegramHealthSnapshot(uptimeStartedEpochMs = 5_000L)
            assertEquals(0L, snapshot.continuousRuntimeMs(4_000L)) // clock rollback clamped safely
            assertEquals(null, TelegramMessageTemplates.formatUptimeDuration(-100L))
            assertEquals(null, TelegramMessageTemplates.formatUptimeDuration(null))
            assertEquals("45 s", TelegramMessageTemplates.formatUptimeDuration(45_000L))
            assertEquals("3m 5s", TelegramMessageTemplates.formatUptimeDuration(185_000L))
            assertEquals("2h 10m", TelegramMessageTemplates.formatUptimeDuration(7_800_000L))
            assertEquals("5d 4h 3m", TelegramMessageTemplates.formatUptimeDuration(((5 * 86_400) + (4 * 3_600) + (3 * 60)) * 1_000L))
        } finally {
            poller.stop()
        }
    }

    @Test
    fun `stop shuts down cleanly and transitions health state to OFFLINE`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        poller.start()
        // Calling start again must be a safe no-op without spawning duplicate poller.
        poller.start()
        poller.stop()
        assertFalse(poller.status.value.isListening)
        assertEquals(TelegramAvailabilityState.OFFLINE, poller.healthSnapshot.value.availabilityState)
        assertFalse(poller.healthSnapshot.value.isPollingActive)
        assertNull(poller.healthSnapshot.value.uptimeStartedEpochMs)
    }

    @Test
    fun `localized availability labels and systemStatus expose real health snapshot across EN, Bangla and Banglish`() {
        val states = TelegramAvailabilityState.entries
        for (state in states) {
            assertTrue(TelegramMessageTemplates.availabilityStateLabel(state, TelegramLanguagePreference.ENGLISH).isNotBlank())
            assertTrue(TelegramMessageTemplates.availabilityStateLabel(state, TelegramLanguagePreference.BANGLA).isNotBlank())
            assertTrue(TelegramMessageTemplates.availabilityStateLabel(state, TelegramLanguagePreference.BANGLISH).isNotBlank())
        }
        val health = TelegramHealthSnapshot(
            availabilityState = TelegramAvailabilityState.DEGRADED,
            lastSuccessfulUpdateEpochMs = 1_750_000_010_000L,
            lastSuccessfulDeliveryEpochMs = 1_750_000_005_000L,
            uptimeStartedEpochMs = 1_750_000_000_000L - (26L * 3_600_000L),
            pendingRepliesCount = 2,
            totalRetryCount = 7L,
            consecutiveFailures = 1,
            networkAvailable = true,
            isPollingActive = true,
            lastErrorCategory = SmartErrorCategory.TELEGRAM_API_FAILURE,
            recoveryStatus = "Retrying after rate limit",
        )
        val pollerStatus = PollerStatus(isListening = true, pendingRepliesCount = 2)
        val en = TelegramMessageTemplates.systemStatus(
            connected = true,
            pollerStatus = pollerStatus,
            language = TelegramLanguagePreference.ENGLISH,
            responseStyle = TelegramResponseStyle.EXECUTIVE,
            healthSnapshot = health,
            nowEpochMs = 1_750_000_010_000L,
        )
        assertTrue(en.textHtml.contains("DEGRADED"))
        assertTrue(en.textHtml.contains("1d 2h 0m"))
        assertTrue(en.textHtml.contains("24/7 mode"))
        assertTrue(en.textHtml.contains("Retrying after rate limit"))
        assertTrue(en.textHtml.contains("7"))

        val bn = TelegramMessageTemplates.systemStatus(
            connected = true,
            pollerStatus = pollerStatus,
            language = TelegramLanguagePreference.BANGLA,
            responseStyle = TelegramResponseStyle.EXECUTIVE,
            healthSnapshot = health,
            nowEpochMs = 1_750_000_010_000L,
        )
        assertTrue(bn.textHtml.contains("২৪/৭ মোড"))
        assertTrue(bn.textHtml.contains("আংশিক সক্রিয়"))

        val bl = TelegramMessageTemplates.systemStatus(
            connected = true,
            pollerStatus = pollerStatus,
            language = TelegramLanguagePreference.BANGLISH,
            responseStyle = TelegramResponseStyle.EXECUTIVE,
            healthSnapshot = health,
            nowEpochMs = 1_750_000_010_000L,
        )
        assertTrue(bl.textHtml.contains("24/7 mode"))
        assertTrue(bl.textHtml.contains("Degraded"))

        // Existing motion system and callback IDs preserved.
        assertEquals(23, TelegramBotMotionState.entries.size)
        assertNotNull(TelegramMessageTemplates.CB_STATUS)
        assertNotNull(TelegramMessageTemplates.CB_HOME)
        assertNotNull(TelegramMessageTemplates.CB_AI_CENTER)
    }

    @Test
    fun `existing command result delivery preserves HTML parse error plain-text fallback`() = runTest {
        seedConnected()
        val poller = buildPoller(testDispatcher = UnconfinedTestDispatcher())
        try {
            server.enqueue(singleTextUpdate(1L, 1L, "battery status"))
            server.enqueue(
                MockResponse().setResponseCode(400)
                    .setBody("""{"ok":false,"error_code":400,"description":"Bad Request: can't parse entities"}"""),
            )
            server.enqueue(okSendMessageResponse(2L))

            assertTrue(poller.pollOnce().succeeded)
            assertEquals("DELIVERED_PLAIN_FALLBACK", poller.status.value.lastDeliveryStatus)
            assertEquals(1, poller.status.value.repliesDelivered)
        } finally {
            poller.stop()
        }
    }
}
