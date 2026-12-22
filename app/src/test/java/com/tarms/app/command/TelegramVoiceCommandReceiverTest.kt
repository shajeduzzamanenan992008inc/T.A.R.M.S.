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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class TelegramVoiceCommandReceiverTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var telegramServer: MockWebServer
    private lateinit var sttServer: MockWebServer
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var api: TelegramBotApi
    private lateinit var okHttpClient: OkHttpClient
    private lateinit var pipeline: CommandPipeline
    private lateinit var clock: TimeProvider

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "987654321:" + "T".repeat(30)
    private val testApiKey = "sk-test-" + "K".repeat(20)
    private val ownerChatId = "555123456"
    private var batteryCalls = 0

    private class FakeVault : TelegramCredentialVault {
        var creds: TelegramCredentials? = null
        override fun save(credentials: TelegramCredentials) { creds = credentials }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() { creds = null }
    }

    @Before
    fun setUp() {
        batteryCalls = 0
        telegramServer = MockWebServer()
        telegramServer.start()
        sttServer = MockWebServer()
        sttServer.start()

        val ds = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.newFolder(), "voice_tg.preferences_pb") },
        )
        prefs = TarmsPreferencesDataSource(ds, json)
        vault = FakeVault()
        okHttpClient = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .build()
        api = Retrofit.Builder()
            .baseUrl(telegramServer.url("/"))
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TelegramBotApi::class.java)
        clock = object : TimeProvider {
            override fun nowEpochMs(): Long = 1_700_000_000_000L
        }
        val executor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome = when (action) {
                CommandAction.CheckBattery -> {
                    batteryCalls++
                    ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 92%")
                }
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
    }

    @After
    fun tearDown() {
        telegramServer.shutdown()
        sttServer.shutdown()
    }

    private suspend fun seedConnected() {
        vault.save(TelegramCredentials(botToken = testToken, chatId = ownerChatId))
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(
                isConnected = true,
                botId = 987654321L,
                botUsername = "tarms_test_bot",
                botDisplayName = "T.A.R.M.S.",
                chatIdMasked = "555••••56",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 1_700_000_000_000L,
            ),
        )
    }

    private fun buildEnabledReceiver(): TelegramVoiceCommandReceiver {
        val config = TelegramVoiceTranscriberConfig(
            enabled = true,
            endpointUrl = sttServer.url("/v1/audio/transcriptions").toString(),
            apiKey = testApiKey,
            model = "whisper-1",
            providerName = "test-whisper",
        )
        val transcriber = OkHttpTelegramVoiceTranscriber(
            config = config,
            baseClient = okHttpClient,
            json = json,
            securityValidator = securityValidator,
            allowInsecureForTests = true,
        )
        return TelegramVoiceCommandReceiver(
            telegramBotApi = api,
            voiceTranscriber = transcriber,
            config = config,
            securityValidator = securityValidator,
        )
    }

    private fun buildPoller(receiver: TelegramVoiceCommandReceiver): TelegramCommandPoller =
        TelegramCommandPoller(
            telegramBotApi = api,
            credentialVault = vault,
            prefs = prefs,
            commandPipeline = pipeline,
            securityValidator = securityValidator,
            timeProvider = clock,
            json = json,
            voiceCommandReceiver = receiver,
        ).apply {
            telegramApiBaseUrl = telegramServer.url("/").toString().trimEnd('/')
        }

    @Test
    fun `disabled transcriber makes zero Telegram file API requests`() = runTest {
        val receiver = TelegramVoiceCommandReceiver(
            telegramBotApi = api,
            voiceTranscriber = DisabledTelegramVoiceTranscriber,
            config = TelegramVoiceTranscriberConfig(enabled = false),
            securityValidator = securityValidator,
        )
        val result = receiver.receiveAndTranscribe(
            baseUrl = telegramServer.url("/").toString().trimEnd('/'),
            botToken = testToken,
            fileId = "voice-1",
            durationSeconds = 5,
            mimeType = "audio/ogg",
            fileSize = 1024L,
            fileName = null,
        )
        assertTrue(result is VoiceReceiveResult.TranscriberDisabled)
        assertEquals(0, telegramServer.requestCount)
    }

    @Test
    fun `voice receiver validates duration file size and rejects path traversal`() = runTest {
        val receiver = buildEnabledReceiver()
        val base = telegramServer.url("/").toString().trimEnd('/')

        val tooLong = receiver.receiveAndTranscribe(base, testToken, "v1", 90, "audio/ogg", 1000L, null)
        assertTrue(tooLong is VoiceReceiveResult.ValidationRejected)
        assertEquals(0, telegramServer.requestCount)

        val tooBig = receiver.receiveAndTranscribe(base, testToken, "v2", 5, "audio/ogg", 5L * 1024L * 1024L, null)
        assertTrue(tooBig is VoiceReceiveResult.ValidationRejected)
        assertEquals(0, telegramServer.requestCount)

        telegramServer.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":{"file_id":"v3","file_size":128,"file_path":"../secret/token"}}""",
            ),
        )
        val traversal = receiver.receiveAndTranscribe(base, testToken, "v3", 5, "audio/ogg", 128L, null)
        assertTrue(traversal is VoiceReceiveResult.ValidationRejected)
        assertEquals(1, telegramServer.requestCount)
    }

    @Test
    fun `authorized voice message downloads transcribes and executes via CommandPipeline`() = runTest {
        seedConnected()
        val poller = buildPoller(buildEnabledReceiver())

        // Update 201 (unauthorized voice note -> ignored completely)
        // Update 202 (authorized owner voice note -> getFile -> downloadFile -> STT -> execute CheckBattery -> sendMessage)
        telegramServer.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[
                    {"update_id":201,"message":{"message_id":30,"chat":{"id":999000111,"type":"private"},"voice":{"file_id":"unauth","duration":3}}},
                    {"update_id":202,"message":{"message_id":31,"chat":{"id":555123456,"type":"private"},"voice":{"file_id":"auth-voice","duration":4,"mime_type":"audio/ogg","file_size":16}}}
                ]}""",
            ),
        )
        telegramServer.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":{"file_id":"auth-voice","file_size":16,"file_path":"voice/file_1.oga"}}""",
            ),
        )
        telegramServer.enqueue(MockResponse().setBody("FAKE_OGG_PAYLOAD"))
        telegramServer.enqueue(
            MockResponse().setBody("""{"ok":true,"result":{"message_id":32,"chat":{"id":555123456,"type":"private"}}}"""),
        )
        sttServer.enqueue(MockResponse().setBody("""{"text":"battery status"}"""))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, res.processedCount)
        assertEquals(1, batteryCalls)
        assertEquals(1, poller.status.value.voiceCommandsExecuted)
        assertEquals(0, poller.status.value.voiceNoticesSent)

        // Verify Telegram request sequence: getUpdates, getFile, downloadFile, sendMessage
        val paths = (0 until telegramServer.requestCount).map { telegramServer.takeRequest() }
        assertTrue(paths[0].path!!.contains("/getUpdates"))
        assertTrue(paths[1].path!!.contains("/getFile"))
        assertTrue(paths[1].path!!.contains("file_id=auth-voice"))
        assertTrue(paths[2].path!!.contains("/file/bot"))
        assertTrue(paths[2].path!!.contains("voice/file_1.oga"))
        val sentBody = paths[3].body.readUtf8()
        assertTrue(sentBody.contains("Voice Command (4s)"))
        assertTrue(sentBody.contains("battery status"))
        assertTrue(sentBody.contains("Battery: 92%"))

        // Verify STT request used Bearer token and multipart audio payload
        val sttReq = sttServer.takeRequest()
        assertEquals("Bearer $testApiKey", sttReq.getHeader("Authorization"))
        assertTrue(sttReq.body.readUtf8().contains("FAKE_OGG_PAYLOAD"))
    }

    @Test
    fun `voice caption executes directly without needing transcriber`() = runTest {
        seedConnected()
        val disabledReceiver = TelegramVoiceCommandReceiver(
            telegramBotApi = api,
            voiceTranscriber = DisabledTelegramVoiceTranscriber,
            config = TelegramVoiceTranscriberConfig(enabled = false),
            securityValidator = securityValidator,
        )
        val poller = buildPoller(disabledReceiver)
        telegramServer.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[
                    {"update_id":203,"message":{"message_id":40,"chat":{"id":555123456,"type":"private"},"voice":{"file_id":"cap-voice","duration":3},"caption":"battery status"}}
                ]}""",
            ),
        )
        telegramServer.enqueue(
            MockResponse().setBody("""{"ok":true,"result":{"message_id":41,"chat":{"id":555123456,"type":"private"}}}"""),
        )

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, batteryCalls)
        assertEquals(0, poller.status.value.voiceNoticesSent)
        assertEquals(2, telegramServer.requestCount)
    }

    @Test
    fun `empty transcription notifies owner cleanly without running CommandPipeline`() = runTest {
        seedConnected()
        val poller = buildPoller(buildEnabledReceiver())
        telegramServer.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[
                    {"update_id":204,"message":{"message_id":50,"chat":{"id":555123456,"type":"private"},"audio":{"file_id":"silent-aud","duration":2,"mime_type":"audio/mpeg","file_name":"cmd.mp3","file_size":10}}}
                ]}""",
            ),
        )
        telegramServer.enqueue(
            MockResponse().setBody("""{"ok":true,"result":{"file_id":"silent-aud","file_size":10,"file_path":"music/cmd.mp3"}}"""),
        )
        telegramServer.enqueue(MockResponse().setBody("0123456789"))
        telegramServer.enqueue(
            MockResponse().setBody("""{"ok":true,"result":{"message_id":51,"chat":{"id":555123456,"type":"private"}}}"""),
        )
        sttServer.enqueue(MockResponse().setBody("""{"text":"   "}"""))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(0, batteryCalls)
        assertEquals(0, poller.status.value.voiceCommandsExecuted)
    }

    @Test
    fun `production transcriber refuses plaintext http endpoint`() = runTest {
        val insecureConfig = TelegramVoiceTranscriberConfig(
            enabled = true,
            endpointUrl = "http://example.com/v1/audio/transcriptions",
            apiKey = testApiKey,
        )
        val transcriber = OkHttpTelegramVoiceTranscriber(
            config = insecureConfig,
            baseClient = okHttpClient,
            json = json,
            securityValidator = securityValidator,
        )
        val result = transcriber.transcribe(
            TelegramVoicePayload(bytes = byteArrayOf(1, 2, 3), fileName = "v.ogg", mimeType = "audio/ogg", durationSeconds = 1),
        )
        assertTrue(result is TelegramVoiceTranscriptionResult.InsecureEndpoint)
    }
}
