package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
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

class TelegramCommandResultDeliveryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var dsFile: File
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var api: TelegramBotApi
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "987654321:" + "D".repeat(30)
    private val ownerChatId = "555123456"
    private val clockMs = AtomicLong(1_700_000_000_000L)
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
        dsFile = File(tempFolder.newFolder(), "delivery_test.preferences_pb")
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
                botUsername = "tarms_delivery_bot",
                botDisplayName = "T.A.R.M.S.",
                chatIdMasked = "•••3456",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = clockMs.get(),
            ),
        )
    }

    private fun buildPoller(executor: AndroidActionExecutor): Pair<TelegramCommandPoller, CommandPipeline> {
        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = executor,
            securityValidator = securityValidator,
            timeProvider = clock,
        )
        val poller = TelegramCommandPoller(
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
        return poller to pipeline
    }

    private fun okSendMessageResponse(messageId: Long = 100L) = MockResponse().setBody(
        """{"ok":true,"result":{"message_id":$messageId,"chat":{"id":$ownerChatId,"type":"private"},"text":"ok"}}""",
    )

    private fun singleTextUpdate(updateId: Long, messageId: Long, text: String, chatId: String = ownerChatId) =
        MockResponse().setBody(
            """{"ok":true,"result":[{"update_id":$updateId,"message":{"message_id":$messageId,"chat":{"id":$chatId,"type":"private"},"from":{"id":$chatId},"text":"$text","date":1700000000}}]}""",
        )

    @Test
    fun `open youtube success sends branded SUCCESS reply to owner chat`() = runTest {
        seedConnected()
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.", outcomeCode = OutcomeCodes.SUCCESS)
            },
        )
        server.enqueue(singleTextUpdate(1, 10, "open youtube"))
        server.enqueue(okSendMessageResponse(11))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, res.processedCount)
        assertEquals(1, poller.status.value.repliesDelivered)
        assertEquals(0, poller.status.value.pendingRepliesCount)
        assertEquals("DELIVERED", poller.status.value.lastDeliveryStatus)

        server.takeRequest() // getUpdates
        val sendBody = server.takeRequest().body.readUtf8()
        assertTrue(sendBody.contains(ownerChatId))
        assertTrue(sendBody.contains("SUCCESS"))
        assertTrue(sendBody.contains("Opened YouTube."))
        assertTrue(sendBody.contains("Completed"))
        assertTrue(poller.deliveryEvents.value.any { it.stage == TelegramDeliveryStage.REPLY_DELIVERED })
    }

    @Test
    fun `youtube launch failure sends FAILED reply with reason`() = runTest {
        seedConnected()
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome = ExecutionOutcome(
                    CommandStatus.FAILED,
                    "App 'youtube' was not found among installed launcher apps.",
                    outcomeCode = OutcomeCodes.NOT_FOUND,
                )
            },
        )
        server.enqueue(singleTextUpdate(2, 20, "open youtube"))
        server.enqueue(okSendMessageResponse(21))

        assertTrue(poller.pollOnce().succeeded)
        server.takeRequest()
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("FAILED"))
        assertTrue(body.contains("not found"))
        assertTrue(body.contains("NOT_FOUND"))
    }

    @Test
    fun `permission required command sends WAITING FOR PERMISSION reply`() = runTest {
        seedConnected()
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome = ExecutionOutcome(
                    CommandStatus.WAITING_FOR_PERMISSION,
                    "Enable Accessibility service to lock the screen.",
                    requiresUserInteraction = true,
                    outcomeCode = OutcomeCodes.PERMISSION_REQUIRED,
                )
            },
        )
        server.enqueue(singleTextUpdate(3, 30, "lock phone"))
        server.enqueue(okSendMessageResponse(31))

        assertTrue(poller.pollOnce().succeeded)
        server.takeRequest()
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("WAITING FOR PERMISSION"))
        assertTrue(body.contains("Permission required"))
    }

    @Test
    fun `unsupported command sends UNSUPPORTED COMMAND reply`() = runTest {
        seedConnected()
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome = ExecutionOutcome(
                    CommandStatus.UNSUPPORTED,
                    "I could not identify a supported action for this request.",
                    outcomeCode = OutcomeCodes.UNSUPPORTED,
                )
            },
        )
        server.enqueue(singleTextUpdate(4, 40, "fly me to the moon"))
        server.enqueue(okSendMessageResponse(41))

        assertTrue(poller.pollOnce().succeeded)
        server.takeRequest()
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("UNSUPPORTED COMMAND"))
    }

    @Test
    fun `pipeline passes exact execution record to resultSender unchanged and rethrows CancellationException`() = runTest {
        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.", outcomeCode = OutcomeCodes.SUCCESS)
            },
            securityValidator = securityValidator,
            timeProvider = clock,
        )
        var captured: CommandExecutionRecord? = null
        val returned = pipeline.process(
            command = IncomingTelegramCommand("cmd-yt-1", 10L, ownerChatId, "open youtube", clockMs.get()),
            authorizedChatId = ownerChatId,
            isTelegramConnected = true,
            resultSender = { chatId, record ->
                assertEquals(ownerChatId, chatId)
                captured = record
            },
        )
        assertEquals(returned, captured)

        // Verify CancellationException from resultSender is NOT swallowed
        try {
            pipeline.process(
                command = IncomingTelegramCommand("cmd-cancel-1", 11L, ownerChatId, "open youtube", clockMs.get()),
                authorizedChatId = ownerChatId,
                isTelegramConnected = true,
                resultSender = { _, _ -> throw CancellationException("cancelled") },
            )
            fail("Expected CancellationException to be rethrown from resultSender")
        } catch (_: CancellationException) {
            // Expected
        }

        // Verify CancellationException from executor is NOT swallowed
        val cancelPipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    throw CancellationException("executor cancelled")
                }
            },
            securityValidator = securityValidator,
            timeProvider = clock,
        )
        try {
            cancelPipeline.process(
                command = IncomingTelegramCommand("cmd-cancel-2", 12L, ownerChatId, "open youtube", clockMs.get()),
                authorizedChatId = ownerChatId,
                isTelegramConnected = true,
            )
            fail("Expected CancellationException to be rethrown from executor")
        } catch (_: CancellationException) {
            // Expected
        }
    }

    @Test
    fun `HTTP 200 with ok=false and HTTP 500 capture exact API error and enqueue without re-executing`() = runTest {
        seedConnected()
        val execCount = AtomicInteger(0)
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
                }
            },
        )
        server.enqueue(singleTextUpdate(5, 50, "open youtube"))
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"ok":false,"error_code":403,"description":"Forbidden: bot was blocked by the user"}"""),
        )

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, execCount.get())
        assertEquals(0, poller.status.value.repliesDelivered)
        assertEquals(1, poller.status.value.repliesFailed)
        assertEquals(1, poller.status.value.pendingRepliesCount)
        assertTrue(poller.status.value.lastReplyError.orEmpty().contains("403"))
        assertTrue(poller.status.value.lastReplyError.orEmpty().contains("blocked by the user"))
        assertFalse(poller.status.value.lastReplyError.orEmpty().contains(testToken))

        // Flush on next poll with HTTP 500 -> still queued, still NOT re-executed
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"error_code":500,"description":"Internal Server Error"}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
        poller.pollOnce()
        assertEquals(1, execCount.get())
        assertEquals(1, poller.status.value.pendingRepliesCount)
        assertTrue(poller.status.value.lastReplyError.orEmpty().contains("500"))
    }

    @Test
    fun `network exception during reply delivery queues safely and never re-executes action`() = runTest {
        seedConnected()
        val execCount = AtomicInteger(0)
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
                }
            },
        )
        server.enqueue(singleTextUpdate(6, 60, "open youtube"))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, execCount.get())
        assertEquals(1, poller.status.value.repliesFailed)
        assertEquals(1, poller.status.value.pendingRepliesCount)
        assertNotNull(poller.status.value.lastReplyError)

        // Next poll flushes successfully -> execCount remains 1
        server.enqueue(okSendMessageResponse(61))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
        poller.pollOnce()
        assertEquals(1, execCount.get())
        assertEquals(0, poller.status.value.pendingRepliesCount)
        assertEquals(1, poller.status.value.repliesDelivered)
    }

    @Test
    fun `permanent reply failure after MAX_REPLY_ATTEMPTS is tracked honestly`() = runTest {
        seedConnected()
        val execCount = AtomicInteger(0)
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
                }
            },
        )
        // Initial command delivery fails (attempt 1)
        server.enqueue(singleTextUpdate(7, 70, "open youtube"))
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"server down"}"""))
        poller.pollOnce()
        assertEquals(1, poller.status.value.pendingRepliesCount)

        // Advance clock past backoff on each retry until attempts == 5 (4 more flush attempts)
        repeat(4) {
            clockMs.addAndGet(60_000L)
            server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"server down"}"""))
            server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
            poller.pollOnce()
        }
        assertEquals(1, execCount.get())
        assertEquals(0, poller.status.value.pendingRepliesCount)
        assertEquals(1, poller.status.value.permanentReplyFailures)
        assertEquals("PERMANENT_FAILURE", poller.status.value.lastDeliveryStatus)
        assertTrue(poller.deliveryEvents.value.any { it.stage == TelegramDeliveryStage.REPLY_PERMANENT_FAILURE })
    }

    @Test
    fun `process restart preserves pending replies and flushes them without re-executing`() = runTest {
        seedConnected()
        val (poller1, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
            },
        )
        server.enqueue(singleTextUpdate(8, 80, "open youtube"))
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"temp"}"""))
        poller1.pollOnce()
        assertEquals(1, poller1.status.value.pendingRepliesCount)
        server.takeRequest()
        server.takeRequest()

        val restartedExecs = AtomicInteger(0)
        val (poller2, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    restartedExecs.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "should not run")
                }
            },
        )
        server.enqueue(okSendMessageResponse(81))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
        assertTrue(poller2.pollOnce().succeeded)
        assertEquals(0, restartedExecs.get())
        assertEquals(0, poller2.status.value.pendingRepliesCount)
        assertEquals(1, poller2.status.value.repliesDelivered)
        val flushed = server.takeRequest().body.readUtf8()
        assertTrue(flushed.contains("Opened YouTube."))
    }

    @Test
    fun `HTML parse failure falls back to plain text preserving replyMarkup`() = runTest {
        seedConnected()
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
            },
        )
        server.enqueue(singleTextUpdate(9, 90, "open youtube"))
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody("""{"ok":false,"error_code":400,"description":"Bad Request: can't parse entities"}"""),
        )
        server.enqueue(okSendMessageResponse(91))

        assertTrue(poller.pollOnce().succeeded)
        assertEquals(1, poller.status.value.repliesDelivered)
        assertEquals("DELIVERED_PLAIN_FALLBACK", poller.status.value.lastDeliveryStatus)
        server.takeRequest() // getUpdates
        val htmlReq = server.takeRequest().body.readUtf8()
        val plainReq = server.takeRequest().body.readUtf8()
        assertTrue(htmlReq.contains("\"parse_mode\":\"HTML\""))
        assertFalse(plainReq.contains("\"parse_mode\":\"HTML\""))
        assertTrue(plainReq.contains("reply_markup"))
        assertTrue(plainReq.contains("Opened YouTube."))
        assertTrue(poller.deliveryEvents.value.any { it.stage == TelegramDeliveryStage.REPLY_HTML_FALLBACK })
    }

    @Test
    fun `multiple commands in one poll never swap replies and duplicate update never executes twice`() = runTest {
        seedConnected()
        val execCount = AtomicInteger(0)
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount.incrementAndGet()
                    return when (action) {
                        is CommandAction.OpenApp -> ExecutionOutcome(CommandStatus.SUCCESS, "Opened ${action.appQuery}.")
                        CommandAction.CheckBattery -> ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 77%")
                        else -> ExecutionOutcome(CommandStatus.SUCCESS, "Executed ${action.actionName}")
                    }
                }
            },
        )
        server.enqueue(
            MockResponse().setBody(
                """
                {"ok":true,"result":[
                  {"update_id":10,"message":{"message_id":1,"chat":{"id":$ownerChatId,"type":"private"},"from":{"id":$ownerChatId},"text":"open youtube"}},
                  {"update_id":11,"message":{"message_id":2,"chat":{"id":$ownerChatId,"type":"private"},"from":{"id":$ownerChatId},"text":"battery status"}},
                  {"update_id":10,"message":{"message_id":1,"chat":{"id":$ownerChatId,"type":"private"},"from":{"id":$ownerChatId},"text":"open youtube"}}
                ]}
                """.trimIndent(),
            ),
        )
        server.enqueue(okSendMessageResponse(101))
        server.enqueue(okSendMessageResponse(102))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(2, execCount.get())
        assertEquals(2, poller.status.value.repliesDelivered)

        server.takeRequest() // getUpdates
        val firstReply = server.takeRequest().body.readUtf8()
        val secondReply = server.takeRequest().body.readUtf8()
        assertTrue(firstReply.contains("Opened youtube."))
        assertFalse(firstReply.contains("Battery: 77%"))
        assertTrue(secondReply.contains("Battery: 77%"))
        assertFalse(secondReply.contains("Opened youtube."))
    }

    @Test
    fun `enableProgressEdits sends single progress message and edits to final result`() = runTest {
        seedConnected()
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
            },
        )
        poller.enableProgressEdits = true

        server.enqueue(singleTextUpdate(12, 120, "open youtube"))
        server.enqueue(okSendMessageResponse(500)) // RECEIVED
        server.enqueue(okSendMessageResponse(500)) // edit -> PROCESSING
        server.enqueue(okSendMessageResponse(500)) // edit -> EXECUTING
        server.enqueue(okSendMessageResponse(500)) // edit -> SUCCESS

        assertTrue(poller.pollOnce().succeeded)
        assertEquals(1, poller.status.value.repliesDelivered)
        server.takeRequest() // getUpdates
        val recvReq = server.takeRequest()
        val procReq = server.takeRequest()
        val execReq = server.takeRequest()
        val finalReq = server.takeRequest()
        assertTrue(recvReq.path!!.contains("/sendMessage"))
        assertTrue(recvReq.body.readUtf8().contains("Command received"))
        assertTrue(procReq.path!!.contains("/editMessageText"))
        assertTrue(procReq.body.readUtf8().contains("Processing command"))
        assertTrue(execReq.path!!.contains("/editMessageText"))
        assertTrue(execReq.body.readUtf8().contains("Executing"))
        assertTrue(finalReq.path!!.contains("/editMessageText"))
        val finalBody = finalReq.body.readUtf8()
        assertTrue(finalBody.contains("SUCCESS"))
        assertTrue(finalBody.contains("Opened YouTube."))
    }

    @Test
    fun `failed callback action reply is queued and flushed on next poll without re-executing`() = runTest {
        seedConnected()
        val execCount = AtomicInteger(0)
        val (poller, _) = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 66%")
                }
            },
        )
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":13,"callback_query":{"id":"cb-bat-fail","from":{"id":$ownerChatId,"is_bot":false},"message":{"message_id":1,"chat":{"id":$ownerChatId,"type":"private"}},"data":"act:battery"}}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}""")) // answerCallbackQuery
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"boom"}""")) // sendMessage fails

        poller.pollOnce()
        assertEquals(1, execCount.get())
        assertEquals(1, poller.status.value.pendingRepliesCount)

        server.enqueue(okSendMessageResponse(131))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
        poller.pollOnce()
        assertEquals(1, execCount.get())
        assertEquals(0, poller.status.value.pendingRepliesCount)
        assertEquals(1, poller.status.value.repliesDelivered)
    }
}
