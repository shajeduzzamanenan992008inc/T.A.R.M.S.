package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.AnimationIntensity
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.domain.model.TelegramResponseStyle
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.presentation.brand.TarmsVisualState
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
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

class TelegramUltraExperienceTest {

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
    private val testToken = "987654321:TESTTOKENABCDEFGHIJKLMNOPQRSTUVWX1234"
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
        server = MockWebServer()
        server.start()
        val ds = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.newFolder(), "ultra_tg.preferences_pb") },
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
        val clock = object : TimeProvider {
            override fun nowEpochMs(): Long = 1_700_000_000_000L
        }
        val executor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome = when (action) {
                CommandAction.CheckBattery -> {
                    batteryCalls++
                    ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 88%")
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
                botDisplayName = "T.A.R.M.S.",
                chatIdMasked = "•••3456",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 1_700_000_000_000L,
            ),
        )
    }

    @Test
    fun `brand system preserves official identity and reduced motion`() {
        assertEquals("T.A.R.M.S.", TARMSBrandSystem.OFFICIAL_NAME)
        assertTrue(TARMSBrandSystem.FOUNDER_CREDIT.contains("Shajeduzzaman Enan"))
        assertEquals(18, TarmsVisualState.entries.size)
        assertEquals(TarmsVisualState.BOOT_SEQUENCE, TarmsVisualState.STARTUP)
        assertEquals(TarmsVisualState.IDLE_AMBIENT, TarmsVisualState.IDLE)
        assertEquals(TarmsVisualState.AI_THINKING, TARMSBrandSystem.visualStateForLabel("TRANSLATING"))
        assertEquals(TarmsVisualState.CONFIRMATION_REQUIRED, TARMSBrandSystem.visualStateForLabel("WAITING_FOR_PERMISSION"))
        assertEquals(0, TarmsVisualState.AI_THINKING.effectiveDurationMs(reducedMotion = true))
        assertEquals(0, TarmsVisualState.AI_THINKING.effectiveDurationMs(reducedMotion = false, intensity = AnimationIntensity.REDUCED))
        assertTrue(TarmsVisualState.AI_THINKING.effectiveDurationMs(reducedMotion = false, intensity = AnimationIntensity.FULL) > 0)
        assertTrue(TARMSBrandSystem.isWelcomePhotoSizeSafe(104_000L))
        assertFalse(TARMSBrandSystem.isWelcomePhotoSizeSafe(12L * 1024L * 1024L))
    }

    @Test
    fun `message templates escape HTML and render localized welcome and styles`() {
        val escaped = TelegramMessageTemplates.escapeHtml("<script>\"a&b\"</script>")
        assertEquals("&lt;script&gt;&quot;a&amp;b&quot;&lt;/script&gt;", escaped)

        val bnWelcome = TelegramMessageTemplates.welcome(true, TelegramLanguagePreference.BANGLA, 3, 0)
        assertTrue(bnWelcome.textHtml.contains("T.A.R.M.S."))
        assertTrue(bnWelcome.textHtml.contains("Shajeduzzaman Enan"))
        assertTrue(bnWelcome.textHtml.contains("সংযুক্ত"))
        assertTrue(bnWelcome.textHtml.contains(TARMSBrandSystem.Symbols.DIVIDER))
        assertNotNull(bnWelcome.replyMarkup)
        assertTrue(bnWelcome.replyMarkup!!.inlineKeyboard.flatten().all { !it.callbackData.isNullOrBlank() })
        assertTrue(bnWelcome.replyMarkup!!.inlineKeyboard.flatten().any { it.text.contains("AI COMMAND CENTER") })

        val rec = CommandExecutionRecord(
            commandId = "cmd-1",
            telegramUpdateId = 10L,
            chatIdMasked = "•••123",
            sanitizedCommandText = "battery <status>",
            actionName = "CHECK_BATTERY",
            status = CommandStatus.SUCCESS,
            resultMessage = "Battery: <88%>",
            statusHistory = listOf(CommandStatus.RECEIVED, CommandStatus.SUCCESS),
            timestampEpochMs = 1_700_000_000_000L,
            languageTag = "en",
            translationSource = "offline-hybrid-v4",
        )
        val tech = TelegramMessageTemplates.commandResult(rec, TelegramResponseStyle.TECHNICAL)
        assertTrue(tech.textHtml.contains("&lt;88%&gt;"))
        assertTrue(tech.textHtml.contains("cmd-1"))
        assertTrue(tech.textHtml.contains("offline-hybrid-v4"))

        val tasks = TelegramMessageTemplates.taskMonitor(listOf(rec), PollerStatus(isListening = true, commandsProcessed = 1))
        assertTrue(tasks.textHtml.contains("CHECK_BATTERY"))
        assertTrue(tasks.textHtml.contains("cmd-1"))
    }

    @Test
    fun `start command sends official welcome photo and falls back to HTML sendMessage`() = runTest {
        seedConnected()
        poller.customWelcomePhotoLoaderForTest = { byteArrayOf(1, 2, 3, 4) }
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":100,"message":{"message_id":1,"chat":{"id":555123456,"type":"private"},"text":"/start"}}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"message_id":2,"chat":{"id":555123456,"type":"private"}}}"""))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, res.processedCount)
        server.takeRequest() // getUpdates
        val photoReq = server.takeRequest()
        assertTrue(photoReq.path!!.contains("/sendPhoto"))
        assertTrue(photoReq.body.readUtf8().contains("tarms-welcome.jpg"))
    }

    @Test
    fun `unauthorized callback query is blocked before executing actions`() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":101,"callback_query":{"id":"cb-unauth","from":{"id":999999999,"is_bot":false,"first_name":"X"},"message":{"message_id":5,"chat":{"id":555123456,"type":"private"}},"data":"act:battery"}}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}"""))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(0, res.processedCount)
        assertEquals(0, batteryCalls)
        server.takeRequest() // getUpdates
        val ansReq = server.takeRequest()
        assertTrue(ansReq.path!!.contains("/answerCallbackQuery"))
        assertTrue(ansReq.body.readUtf8().contains("Unauthorized"))
    }

    @Test
    fun `authorized callback navigates via editMessageText and runs real battery command`() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":102,"callback_query":{"id":"cb-nav","from":{"id":555123456,"is_bot":false,"first_name":"Owner"},"message":{"message_id":10,"chat":{"id":555123456,"type":"private"}},"data":"ui:controls"}},{"update_id":103,"callback_query":{"id":"cb-bat","from":{"id":555123456,"is_bot":false,"first_name":"Owner"},"message":{"message_id":10,"chat":{"id":555123456,"type":"private"}},"data":"act:battery"}},{"update_id":104,"callback_query":{"id":"cb-lang","from":{"id":555123456,"is_bot":false,"first_name":"Owner"},"message":{"message_id":10,"chat":{"id":555123456,"type":"private"}},"data":"pref:lang:BANGLA"}}]}""",
            ),
        )
        // answer + edit (ui:controls), answer + sendMessage (act:battery), answer + edit (pref:lang:BANGLA)
        repeat(6) { server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"message_id":10,"chat":{"id":555123456,"type":"private"}}}""")) }

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(3, res.processedCount)
        assertEquals(1, batteryCalls)
        assertEquals(TelegramLanguagePreference.BANGLA, prefs.settingsFlow.first().telegramLanguage)

        val paths = (0 until server.requestCount).map { server.takeRequest().path.orEmpty() }
        assertTrue(paths.any { it.contains("/editMessageText") })
        assertTrue(paths.any { it.contains("/sendMessage") })
    }

    @Test
    fun `voice message returns honest notice only for authorized owner`() = runTest {
        seedConnected()
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":105,"message":{"message_id":20,"chat":{"id":111111111,"type":"private"},"voice":{"file_id":"f1","duration":4}}},{"update_id":106,"message":{"message_id":21,"chat":{"id":555123456,"type":"private"},"voice":{"file_id":"f2","duration":6}}}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"message_id":22,"chat":{"id":555123456,"type":"private"}}}"""))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, res.processedCount)
        assertEquals(1, poller.status.value.voiceNoticesSent)
        server.takeRequest()
        val reply = server.takeRequest().body.readUtf8()
        assertTrue(reply.contains("Voice Note Received (6s)"))
        assertTrue(reply.contains("not enabled"))
    }

    @Test
    fun `bot identity service requires explicit confirmation and preserves backup`() = runTest {
        seedConnected()
        val service = TelegramBotIdentityService(api, vault, securityValidator).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
        }
        val denied = service.applyOfficialIdentity(confirmedByOwner = false)
        assertFalse(denied.succeeded)
        assertEquals(0, server.requestCount)

        // Backup reads (getMe, getMyName, getMyDescription, getMyShortDescription, getMyCommands) + updates (4)
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"id":1,"is_bot":true,"first_name":"OldName","username":"tarms_test_bot"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"name":"OldName"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"description":"OldDesc"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"short_description":"OldShort"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
        repeat(4) { server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}""")) }

        val applied = service.applyOfficialIdentity(confirmedByOwner = true)
        assertTrue(applied.succeeded)
        assertEquals("OldName", applied.backupSnapshot?.displayName)
        assertEquals(4, applied.appliedItems.size)
        assertFalse(applied.message.contains(testToken))
    }
}
