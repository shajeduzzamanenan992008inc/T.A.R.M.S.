package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class TelegramCommandPollerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var poller: TelegramCommandPoller
    private lateinit var pipeline: CommandPipeline
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "987654321:TESTTOKENABCDEFGHIJKLMNOPQRSTUVWX1234"
    private val ownerChatId = "555123456"

    private class FakeVault : TelegramCredentialVault {
        var creds: TelegramCredentials? = null
        override fun save(credentials: TelegramCredentials) {
            creds = credentials
        }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() {
            creds = null
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        val ds = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.newFolder(), "poller_test.preferences_pb") },
        )
        prefs = TarmsPreferencesDataSource(ds, json)
        vault = FakeVault()

        val client = OkHttpClient.Builder()
            .connectTimeout(1, TimeUnit.SECONDS)
            .readTimeout(1, TimeUnit.SECONDS)
            .build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(com.tarms.app.networking.api.TelegramBotApi::class.java)

        val clock = object : TimeProvider {
            override fun nowEpochMs(): Long = 1_700_000_000_000L
        }
        val executor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome = when (action) {
                CommandAction.CheckBattery -> ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 92%")
                is CommandAction.SetBluetooth -> ExecutionOutcome(
                    CommandStatus.WAITING_FOR_PERMISSION,
                    "Opened Bluetooth settings.",
                    requiresUserInteraction = true,
                )
                else -> ExecutionOutcome(CommandStatus.SUCCESS, "Executed ${action.actionName}")
            }
        }
        pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = executor,
            securityValidator = securityValidator,
            timeProvider = clock,
        )
        poller = TelegramCommandPoller(
            telegramBotApi = api,
            credentialVault = vault,
            prefs = prefs,
            commandPipeline = pipeline,
            securityValidator = securityValidator,
            timeProvider = clock,
            json = json,
        ).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
        }
    }

    @After
    fun tearDown() {
        poller.stop()
        server.shutdown()
    }

    private suspend fun seedConnected() {
        vault.save(TelegramCredentials(botToken = testToken, chatId = ownerChatId))
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(
                isConnected = true,
                botId = 987654321L,
                botUsername = "tarms_test_bot",
                botDisplayName = "TARMS Test",
                chatIdMasked = "•••3456",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 1_700_000_000_000L,
            ),
        )
    }

    @Test
    fun `polls owner command, executes it, and sends reply via sendMessage`() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ok": true,
                  "result": [
                    {
                      "update_id": 42,
                      "message": {
                        "message_id": 7,
                        "chat": { "id": 555123456, "type": "private" },
                        "text": "Battery status",
                        "date": 1700000000
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        server.enqueue(
            MockResponse().setBody("""{ "ok": true, "result": { "message_id": 8, "chat": { "id": 555123456, "type": "private" }, "text": "ok" } }"""),
        )

        val result = poller.pollOnce()
        assertTrue(result.succeeded)
        assertEquals(1, result.processedCount)
        assertFalse(result.shouldStop)

        val getUpdatesReq = server.takeRequest()
        assertTrue(getUpdatesReq.path!!.contains("/getUpdates"))

        val sendMsgReq = server.takeRequest()
        assertTrue(sendMsgReq.path!!.contains("/sendMessage"))
        val sentBody = sendMsgReq.body.readUtf8()
        assertTrue(sentBody.contains(ownerChatId))
        assertTrue(sentBody.contains("Battery: 92%"))
    }

    @Test
    fun `silently drops unauthorized sender without calling sendMessage`() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ok": true,
                  "result": [
                    {
                      "update_id": 43,
                      "message": {
                        "message_id": 9,
                        "chat": { "id": 111111111, "type": "private" },
                        "text": "Battery status",
                        "date": 1700000000
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )

        val result = poller.pollOnce()
        assertTrue(result.succeeded)
        assertEquals(0, result.processedCount)
        assertEquals(1, server.requestCount)
        assertEquals(CommandStatus.CANCELLED, pipeline.executionHistory.value.first().status)
    }

    @Test
    fun `handles HTTP 500 as recoverable and resumes cleanly on next poll`() = runTest {
        seedConnected()
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{ "ok": false, "description": "temporary error" }"""))
        val failed = poller.pollOnce()
        assertFalse(failed.succeeded)
        assertFalse(failed.shouldStop)
        assertNotNull(failed.error)

        server.enqueue(MockResponse().setBody("""{ "ok": true, "result": [] }"""))
        val recovered = poller.pollOnce()
        assertTrue(recovered.succeeded)
        assertFalse(recovered.shouldStop)
        assertEquals(null, poller.status.value.lastPollError)
    }

    @Test
    fun `stops immediately on HTTP 401 without leaking bot token`() = runTest {
        seedConnected()
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{ "ok": false, "description": "Unauthorized" }"""))

        val result = poller.pollOnce()
        assertFalse(result.succeeded)
        assertTrue(result.shouldStop)
        assertFalse(result.error.orEmpty().contains(testToken))
        assertFalse(poller.status.value.lastPollError.orEmpty().contains(testToken))
    }

    @Test
    fun `stops immediately when vault credentials are cleared or disconnected`() = runTest {
        val result = poller.pollOnce()
        assertFalse(result.succeeded)
        assertTrue(result.shouldStop)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `persists offset and processed command IDs across poller restart without replaying`() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ok": true,
                  "result": [
                    {
                      "update_id": 77,
                      "message": {
                        "message_id": 10,
                        "chat": { "id": 555123456, "type": "private" },
                        "text": "Battery status",
                        "date": 1700000000
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        server.enqueue(
            MockResponse().setBody("""{ "ok": true, "result": { "message_id": 11, "chat": { "id": 555123456, "type": "private" }, "text": "ok" } }"""),
        )
        val first = poller.pollOnce()
        assertEquals(1, first.processedCount)
        server.takeRequest()
        server.takeRequest()

        // Simulate full process restart: fresh validator, pipeline, and poller sharing same DataStore.
        var restartedExecutions = 0
        val freshClock = object : TimeProvider {
            override fun nowEpochMs(): Long = 1_700_000_005_000L
        }
        val freshPipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    restartedExecutions++
                    return ExecutionOutcome(CommandStatus.SUCCESS, "should not run")
                }
            },
            securityValidator = securityValidator,
            timeProvider = freshClock,
        )
        val freshApi = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(com.tarms.app.networking.api.TelegramBotApi::class.java)
        val restartedPoller = TelegramCommandPoller(
            telegramBotApi = freshApi,
            credentialVault = vault,
            prefs = prefs,
            commandPipeline = freshPipeline,
            securityValidator = securityValidator,
            timeProvider = freshClock,
            json = json,
        ).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
        }

        // Server returns the exact same update_id 77 again — restarted poller must request offset=78 AND deduplicate it!
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ok": true,
                  "result": [
                    {
                      "update_id": 77,
                      "message": {
                        "message_id": 10,
                        "chat": { "id": 555123456, "type": "private" },
                        "text": "Battery status",
                        "date": 1700000000
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        val second = restartedPoller.pollOnce()
        assertTrue(second.succeeded)
        assertEquals(0, second.processedCount)
        assertEquals(0, restartedExecutions)
        val replayReq = server.takeRequest()
        assertTrue("Restarted poller must pass persisted offset=78, got ${replayReq.path}", replayReq.path!!.contains("offset=78"))
    }

    @Test
    fun `retries failed sendMessage reply on next poll without re-executing Android action`() = runTest {
        seedConnected()
        var execCount = 0
        val countingPipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount++
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 91%")
                }
            },
            securityValidator = securityValidator,
            timeProvider = object : TimeProvider {
                override fun nowEpochMs(): Long = 1_700_000_000_000L
            },
        )
        val retryApi = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().build())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(com.tarms.app.networking.api.TelegramBotApi::class.java)
        val retryPoller = TelegramCommandPoller(
            telegramBotApi = retryApi,
            credentialVault = vault,
            prefs = prefs,
            commandPipeline = countingPipeline,
            securityValidator = securityValidator,
            timeProvider = object : TimeProvider {
                override fun nowEpochMs(): Long = 1_700_000_000_000L
            },
            json = json,
        ).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
        }

        // First poll: getUpdates succeeds, sendMessage fails with HTTP 500 -> queued for retry.
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ok": true,
                  "result": [
                    {
                      "update_id": 90,
                      "message": {
                        "message_id": 20,
                        "chat": { "id": 555123456, "type": "private" },
                        "text": "Battery status",
                        "date": 1700000000
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{ "ok": false, "description": "temporary" }"""))
        val p1 = retryPoller.pollOnce()
        assertTrue(p1.succeeded)
        assertEquals(1, execCount)
        assertEquals(1, retryPoller.status.value.pendingRepliesCount)
        server.takeRequest()
        server.takeRequest()

        // Second poll: queued reply flushes FIRST (succeeds), getUpdates returns [] -> action NOT re-run!
        server.enqueue(
            MockResponse().setBody("""{ "ok": true, "result": { "message_id": 21, "chat": { "id": 555123456, "type": "private" }, "text": "ok" } }"""),
        )
        server.enqueue(MockResponse().setBody("""{ "ok": true, "result": [] }"""))
        val p2 = retryPoller.pollOnce()
        assertTrue(p2.succeeded)
        assertEquals(1, execCount)
        assertEquals(0, retryPoller.status.value.pendingRepliesCount)
        val flushedReq = server.takeRequest()
        assertTrue(flushedReq.path!!.contains("/sendMessage"))
        assertTrue(flushedReq.body.readUtf8().contains("Battery: 91%"))
    }

    @Test
    fun `parses HTTP 429 retry_after seconds into retryAfterMs`() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{ "ok": false, "error_code": 429, "description": "Too Many Requests", "parameters": { "retry_after": 12 } }"""),
        )

        val result = poller.pollOnce()
        assertFalse(result.succeeded)
        assertFalse(result.shouldStop)
        assertEquals(12_000L, result.retryAfterMs)
    }
}
