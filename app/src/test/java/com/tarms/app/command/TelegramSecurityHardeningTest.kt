package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.networking.dto.TelegramChatDto
import com.tarms.app.networking.dto.TelegramMessageDto
import com.tarms.app.networking.dto.TelegramUserDto
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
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
import java.util.concurrent.atomic.AtomicInteger

class TelegramSecurityHardeningTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var api: TelegramBotApi
    private lateinit var pipeline: CommandPipeline
    private lateinit var poller: TelegramCommandPoller

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "123456789:" + "S".repeat(30)
    private val ownerId = "555123456"
    private val attackerId = "999888777"
    private var executedCount = 0

    private class FakeVault : TelegramCredentialVault {
        var creds: TelegramCredentials? = null
        override fun save(credentials: TelegramCredentials) { creds = credentials }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() { creds = null }
    }

    @Before
    fun setUp() {
        executedCount = 0
        server = MockWebServer()
        server.start()

        val ds = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.newFolder(), "tg_sec.preferences_pb") },
        )
        prefs = TarmsPreferencesDataSource(ds, json)
        vault = FakeVault()
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .build()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TelegramBotApi::class.java)

        val clock = object : TimeProvider {
            override fun nowEpochMs(): Long = 1_700_000_000_000L
        }
        val executor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome {
                executedCount++
                return ExecutionOutcome(CommandStatus.SUCCESS, "ok")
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
        server.shutdown()
    }

    private suspend fun seedConnected() {
        vault.save(TelegramCredentials(botToken = testToken, chatId = ownerId))
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(
                isConnected = true,
                botId = 123456789L,
                botUsername = "tarms_sec_bot",
                botDisplayName = "T.A.R.M.S.",
                chatIdMasked = "555••••56",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 1_700_000_000_000L,
            ),
        )
    }

    @Test
    fun isAuthorizedMessageSender_enforcesPrivateChatAndMatchingFromId() {
        val validPrivate = TelegramMessageDto(
            messageId = 1L,
            chat = TelegramChatDto(id = ownerId.toLong(), type = "private"),
            from = TelegramUserDto(id = ownerId.toLong()),
            text = "check battery",
        )
        val groupSpoof = validPrivate.copy(
            chat = TelegramChatDto(id = ownerId.toLong(), type = "group"),
        )
        val supergroupSpoof = validPrivate.copy(
            chat = TelegramChatDto(id = ownerId.toLong(), type = "supergroup"),
        )
        val channelSpoof = validPrivate.copy(
            chat = TelegramChatDto(id = ownerId.toLong(), type = "channel"),
        )
        val wrongFromId = validPrivate.copy(
            from = TelegramUserDto(id = attackerId.toLong()),
        )
        val wrongChatId = validPrivate.copy(
            chat = TelegramChatDto(id = attackerId.toLong(), type = "private"),
        )
        val syntheticFixtureWithoutFrom = validPrivate.copy(from = null)

        assertTrue(poller.isAuthorizedMessageSender(validPrivate, ownerId))
        assertTrue(poller.isAuthorizedMessageSender(syntheticFixtureWithoutFrom, ownerId))
        assertFalse(poller.isAuthorizedMessageSender(groupSpoof, ownerId))
        assertFalse(poller.isAuthorizedMessageSender(supergroupSpoof, ownerId))
        assertFalse(poller.isAuthorizedMessageSender(channelSpoof, ownerId))
        assertFalse(poller.isAuthorizedMessageSender(wrongFromId, ownerId))
        assertFalse(poller.isAuthorizedMessageSender(wrongChatId, ownerId))
    }

    @Test
    fun pollOnce_rejectsGroupSupergroupChannelAndMismatchedSenderWithoutExecuting() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ok": true,
                  "result": [
                    {
                      "update_id": 10,
                      "message": {
                        "message_id": 1,
                        "chat": {"id": $ownerId, "type": "group"},
                        "from": {"id": $ownerId},
                        "text": "turn on flashlight"
                      }
                    },
                    {
                      "update_id": 11,
                      "message": {
                        "message_id": 2,
                        "chat": {"id": $ownerId, "type": "supergroup"},
                        "from": {"id": $ownerId},
                        "text": "turn on flashlight"
                      }
                    },
                    {
                      "update_id": 12,
                      "message": {
                        "message_id": 3,
                        "chat": {"id": $ownerId, "type": "channel"},
                        "from": {"id": $ownerId},
                        "text": "turn on flashlight"
                      }
                    },
                    {
                      "update_id": 13,
                      "message": {
                        "message_id": 4,
                        "chat": {"id": $ownerId, "type": "private"},
                        "from": {"id": $attackerId},
                        "text": "turn on flashlight"
                      }
                    },
                    {
                      "update_id": 14,
                      "message": {
                        "message_id": 5,
                        "chat": {"id": $ownerId, "type": "private"},
                        "from": {"id": $attackerId},
                        "voice": {"file_id": "bad", "duration": 2}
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
        assertEquals(0, executedCount)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun pollOnce_rejectsCallbackFromGroupChatEvenIfOwnerUserClicked() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "ok": true,
                  "result": [
                    {
                      "update_id": 20,
                      "callback_query": {
                        "id": "cb-group-1",
                        "from": {"id": $ownerId},
                        "message": {
                          "message_id": 9,
                          "chat": {"id": $ownerId, "type": "group"}
                        },
                        "data": "${TelegramMessageTemplates.CB_ACT_BATTERY}"
                      }
                    }
                  ]
                }
                """.trimIndent(),
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}"""))

        val result = poller.pollOnce()
        assertTrue(result.succeeded)
        assertEquals(0, result.processedCount)
        assertEquals(0, executedCount)
    }

    @Test
    fun pollOnce_serializesConcurrentCallsWithMutex() = runTest {
        seedConnected()
        val concurrentActive = AtomicInteger(0)
        val maxConcurrentSeen = AtomicInteger(0)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val nowActive = concurrentActive.incrementAndGet()
                maxConcurrentSeen.updateAndGet { prev -> maxOf(prev, nowActive) }
                Thread.sleep(120)
                concurrentActive.decrementAndGet()
                return MockResponse().setBody("""{"ok":true,"result":[]}""")
            }
        }

        val results = listOf(
            async(Dispatchers.IO) { poller.pollOnce() },
            async(Dispatchers.IO) { poller.pollOnce() },
        ).awaitAll()

        assertTrue(results.all { it.succeeded })
        assertEquals(1, maxConcurrentSeen.get())
    }
}
