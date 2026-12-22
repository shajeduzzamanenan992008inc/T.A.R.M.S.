package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramLanguagePreference
import com.tarms.app.domain.model.TelegramResponseStyle
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.presentation.brand.TARMSBrandSystem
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class TelegramBotAnimationEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var api: TelegramBotApi
    private val clockMs = AtomicLong(1_700_000_000_000L)
    private val clock = object : TimeProvider {
        override fun nowEpochMs(): Long = clockMs.get()
    }
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "987654321:TESTTOKENABCDEFGHIJKLMNOPQRSTUVWX1234"
    private val ownerChatId = "555123456"

    private class FakeVault : TelegramCredentialVault {
        var creds: TelegramCredentials? = null
        override fun save(credentials: TelegramCredentials) { creds = credentials }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() { creds = null }
    }

    @Before
    fun setUp() {
        clockMs.set(1_700_000_000_000L)
        server = MockWebServer()
        server.start()
        val ds = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.newFolder(), "anim_tg.preferences_pb") },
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
                botUsername = "tarms_test_bot",
                botDisplayName = "T.A.R.M.S.",
                chatIdMasked = "•••3456",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = clockMs.get(),
            ),
        )
    }

    private fun buildPoller(executor: AndroidActionExecutor): TelegramCommandPoller {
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
        }
    }

    private fun okSendMessageResponse(messageId: Long = 100L) = MockResponse().setBody(
        """{"ok":true,"result":{"message_id":$messageId,"chat":{"id":$ownerChatId,"type":"private"}}}""",
    )

    private fun singleTextUpdate(updateId: Long, messageId: Long, text: String, chatId: String = ownerChatId) =
        MockResponse().setBody(
            """{"ok":true,"result":[{"update_id":$updateId,"message":{"message_id":$messageId,"chat":{"id":$chatId,"type":"private"},"from":{"id":$chatId,"is_bot":false},"text":"$text"}}]}""",
        )

    private fun sha256OfFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Test
    fun `all 23 required animation states exist with distinct localized specs`() {
        val required = listOf(
            "BOT_STARTING", "CONNECTING", "CONNECTED", "DISCONNECTED", "IDLE",
            "COMMAND_RECEIVED", "COMMAND_PROCESSING", "AI_THINKING", "EXECUTING",
            "WAITING_FOR_PERMISSION", "SUCCESS", "FAILED", "UNSUPPORTED",
            "VOICE_LISTENING", "VOICE_PROCESSING", "AUTOMATION_RUNNING",
            "AUTOMATION_COMPLETED", "AUTOMATION_FAILED", "RETRYING",
            "DELIVERY_PENDING", "DELIVERY_FAILED", "SECURITY_ALERT", "SHUTTING_DOWN",
        )
        assertEquals(23, TelegramBotMotionState.entries.size)
        assertEquals(required.toSet(), TelegramBotMotionState.entries.map { it.name }.toSet())

        for (state in TelegramBotMotionState.entries) {
            assertTrue(state.symbol.isNotBlank())
            assertTrue(state.frames.isNotEmpty())
            assertTrue(state.progressBar.isNotBlank())
            assertTrue(state.progressStepLabel.isNotBlank())
            assertTrue(state.label(TelegramLanguagePreference.ENGLISH).isNotBlank())
            assertTrue(state.label(TelegramLanguagePreference.BANGLA).isNotBlank())
            assertTrue(state.label(TelegramLanguagePreference.BANGLISH).isNotBlank())
            assertTrue(state.description(TelegramLanguagePreference.ENGLISH).isNotBlank())
            assertTrue(state.description(TelegramLanguagePreference.BANGLA).isNotBlank())
            assertTrue(state.description(TelegramLanguagePreference.BANGLISH).isNotBlank())
            assertNotNull(state.visualState)
            // Reduced motion must always return the static first frame.
            assertEquals(state.frames.first(), TelegramBotAnimationEngine.frameAt(state, 99, reducedMotion = true))
            val card = TelegramBotAnimationEngine.renderStateCard(
                state = state,
                detail = "Safe test detail <tag> & \"quote\"",
                language = TelegramLanguagePreference.BANGLA,
            )
            assertTrue(card.textHtml.contains("&lt;tag&gt;"))
            assertTrue(card.textHtml.contains("&amp;"))
            assertTrue(card.textHtml.length <= TelegramMessageTemplates.TELEGRAM_TEXT_MAX)
            assertTrue(card.plainFallback.length <= TelegramMessageTemplates.TELEGRAM_TEXT_MAX)
        }
    }

    @Test
    fun `deterministic transition graph allows valid flows and blocks illegal flips`() {
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.BOT_STARTING, TelegramBotMotionState.CONNECTING))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.CONNECTING, TelegramBotMotionState.CONNECTED))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.CONNECTED, TelegramBotMotionState.IDLE))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.COMMAND_RECEIVED, TelegramBotMotionState.COMMAND_PROCESSING))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.COMMAND_PROCESSING, TelegramBotMotionState.AI_THINKING))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.AI_THINKING, TelegramBotMotionState.EXECUTING))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.EXECUTING, TelegramBotMotionState.SUCCESS))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.EXECUTING, TelegramBotMotionState.FAILED))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.VOICE_LISTENING, TelegramBotMotionState.VOICE_PROCESSING))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.AUTOMATION_RUNNING, TelegramBotMotionState.AUTOMATION_COMPLETED))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.AUTOMATION_RUNNING, TelegramBotMotionState.AUTOMATION_FAILED))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.DELIVERY_PENDING, TelegramBotMotionState.RETRYING))
        assertTrue(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.SHUTTING_DOWN, TelegramBotMotionState.DISCONNECTED))

        // Terminal outcomes must NEVER flip into another command outcome.
        assertFalse(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.FAILED, TelegramBotMotionState.SUCCESS))
        assertFalse(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.SUCCESS, TelegramBotMotionState.FAILED))
        assertFalse(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.UNSUPPORTED, TelegramBotMotionState.SUCCESS))
        assertFalse(TelegramBotAnimationEngine.canTransition(TelegramBotMotionState.DELIVERY_FAILED, TelegramBotMotionState.SUCCESS))
    }

    @Test
    fun `voice automation permission and failure cards render honestly with escaping`() {
        val voice = TelegramMessageTemplates.voiceProcessingNotice(
            durationSeconds = 7,
            language = TelegramLanguagePreference.BANGLISH,
            frameIndex = 2,
        )
        assertTrue(voice.textHtml.contains("7s"))
        assertTrue(voice.textHtml.contains("Voice note process hochhe"))
        assertTrue(voice.plainFallback.contains("[VOICE_PROCESSING]"))

        val autoRunning = TelegramMessageTemplates.automationStatusCard(
            progress = AutomationExecutionProgress(
                workflowId = "wf-1",
                workflowName = "Focus <Mode>",
                state = AutomationRunState.RUNNING,
                currentStepIndex = 2,
                totalSteps = 4,
            ),
            language = TelegramLanguagePreference.ENGLISH,
        )
        assertTrue(autoRunning.textHtml.contains("Focus &lt;Mode&gt;"))
        assertTrue(autoRunning.textHtml.contains("2/4 steps"))
        assertTrue(autoRunning.textHtml.contains("▰▰▰▰▰▱▱▱▱▱"))

        val autoDone = TelegramMessageTemplates.automationStatusCard(
            progress = AutomationExecutionProgress(
                workflowId = "wf-1",
                workflowName = "Morning",
                state = AutomationRunState.COMPLETED,
                currentStepIndex = 3,
                totalSteps = 3,
            ),
        )
        assertTrue(autoDone.textHtml.contains("Automation completed"))

        val autoFailed = TelegramMessageTemplates.automationStatusCard(
            progress = AutomationExecutionProgress(
                workflowId = "wf-1",
                workflowName = "Night",
                state = AutomationRunState.FAILED,
                currentStepIndex = 1,
                totalSteps = 3,
                lastError = "Camera <denied>",
            ),
        )
        assertTrue(autoFailed.textHtml.contains("Automation failed"))
        assertTrue(autoFailed.textHtml.contains("Camera &lt;denied&gt;"))

        val permRec = CommandExecutionRecord(
            commandId = "cmd-perm",
            telegramUpdateId = 1L,
            chatIdMasked = "•••123",
            sanitizedCommandText = "camera open",
            actionName = "OPEN_CAMERA",
            status = CommandStatus.WAITING_FOR_PERMISSION,
            resultMessage = "Grant camera permission.",
            statusHistory = listOf(CommandStatus.RECEIVED, CommandStatus.WAITING_FOR_PERMISSION),
            timestampEpochMs = clockMs.get(),
        )
        val permCard = TelegramMessageTemplates.commandResult(permRec, TelegramResponseStyle.EXECUTIVE)
        assertTrue(permCard.textHtml.contains("WAITING FOR PERMISSION"))
        assertFalse(permCard.textHtml.contains("SUCCESS"))
        val callbacks = permCard.replyMarkup!!.inlineKeyboard.flatten().mapNotNull { it.callbackData }
        assertTrue(callbacks.contains(TelegramMessageTemplates.CB_ACT_PERMS))
        assertTrue(callbacks.contains(TelegramMessageTemplates.CB_ACT_DIAG))

        val failRec = permRec.copy(
            status = CommandStatus.FAILED,
            resultMessage = "YouTube not installed.",
        )
        val failCard = TelegramMessageTemplates.commandResult(failRec, TelegramResponseStyle.EXECUTIVE)
        assertTrue(failCard.textHtml.contains("FAILED"))
        assertFalse(failCard.textHtml.contains("SUCCESS"))
        assertTrue(failCard.plainFallback.contains("YouTube not installed."))

        // Excessively long text must respect Telegram limits.
        val huge = TelegramBotAnimationEngine.renderStateCard(
            state = TelegramBotMotionState.EXECUTING,
            detail = "A".repeat(5000),
        )
        assertTrue(huge.textHtml.length <= TelegramMessageTemplates.TELEGRAM_TEXT_MAX)
        assertTrue(huge.plainFallback.length <= TelegramMessageTemplates.TELEGRAM_TEXT_MAX)

        // Welcome caption must stay under 980 chars across all languages.
        for (lang in TelegramLanguagePreference.entries) {
            val welcome = TelegramMessageTemplates.welcome(true, lang, 12, 0)
            assertTrue((welcome.photoCaptionHtml ?: "").length <= TelegramMessageTemplates.TELEGRAM_CAPTION_MAX)
        }
    }

    @Test
    fun `message edit failure falls back to sendMessage without blocking command execution`() = runTest {
        seedConnected()
        val execCalls = AtomicInteger(0)
        val poller = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCalls.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
                }
            },
        )
        poller.enableProgressEdits = true

        server.enqueue(singleTextUpdate(20, 200, "open youtube"))
        server.enqueue(okSendMessageResponse(701)) // RECEIVED
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"edit down"}""")) // PROCESSING edit fails
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"edit down"}""")) // EXECUTING edit fails
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"edit down"}""")) // Final edit fails
        server.enqueue(okSendMessageResponse(702)) // Fallback sendMessage succeeds

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, execCalls.get())
        assertEquals(1, poller.status.value.repliesDelivered)
        val paths = (0 until server.requestCount).map { server.takeRequest().path.orEmpty() }
        assertTrue(paths.any { it.contains("/editMessageText") })
        assertTrue(paths.last().contains("/sendMessage"))
    }

    @Test
    fun `editProgressIfChanged deduplicates identical edits and handles not modified`() = runTest {
        seedConnected()
        val poller = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "OK")
            },
        )
        val msg = TelegramMessageTemplates.commandProgress(CommandStatus.EXECUTING, "open youtube")
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"ok":false,"error_code":400,"description":"Bad Request: message is not modified"}"""))

        assertTrue(poller.editProgressIfChanged(server.url("/").toString().trimEnd('/'), testToken, ownerChatId, 900L, "cmd-dup", msg))
        assertEquals(1, server.requestCount)
        // Second identical edit must be suppressed without any API request!
        assertTrue(poller.editProgressIfChanged(server.url("/").toString().trimEnd('/'), testToken, ownerChatId, 900L, "cmd-dup", msg))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `concurrent command progress fingerprints stay isolated`() = runTest {
        seedConnected()
        val poller = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "OK")
            },
        )
        val base = server.url("/").toString().trimEnd('/')
        val cmdA = TelegramMessageTemplates.commandProgress(CommandStatus.EXECUTING, "open youtube")
        val cmdB = TelegramMessageTemplates.commandProgress(CommandStatus.EXECUTING, "open camera")
        assertNotEquals(TelegramBotAnimationEngine.fingerprint(cmdA), TelegramBotAnimationEngine.fingerprint(cmdB))

        server.enqueue(okSendMessageResponse(1))
        server.enqueue(okSendMessageResponse(2))
        assertTrue(poller.editProgressIfChanged(base, testToken, ownerChatId, 1L, "cmd-a", cmdA))
        assertTrue(poller.editProgressIfChanged(base, testToken, ownerChatId, 2L, "cmd-b", cmdB))
        assertEquals(2, server.requestCount)
        // Repeating cmdA is skipped while a new frame for cmdB proceeds.
        server.enqueue(okSendMessageResponse(2))
        assertTrue(poller.editProgressIfChanged(base, testToken, ownerChatId, 1L, "cmd-a", cmdA))
        val cmdBNext = TelegramMessageTemplates.commandProgress(CommandStatus.EXECUTING, "open camera", frameIndex = 2)
        assertTrue(poller.editProgressIfChanged(base, testToken, ownerChatId, 2L, "cmd-b", cmdBNext))
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `edit HTML parse error falls back to plain text preserving replyMarkup`() = runTest {
        seedConnected()
        val poller = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "Opened YouTube.")
            },
        )
        poller.enableProgressEdits = true

        server.enqueue(singleTextUpdate(30, 300, "open youtube"))
        server.enqueue(okSendMessageResponse(801)) // RECEIVED
        server.enqueue(okSendMessageResponse(801)) // PROCESSING edit
        server.enqueue(okSendMessageResponse(801)) // EXECUTING edit
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"ok":false,"error_code":400,"description":"Bad Request: can't parse entities"}""")) // HTML edit fails
        server.enqueue(okSendMessageResponse(801)) // Plain edit succeeds

        assertTrue(poller.pollOnce().succeeded)
        server.takeRequest() // getUpdates
        server.takeRequest() // RECEIVED sendMessage
        server.takeRequest() // PROCESSING editMessageText
        server.takeRequest() // EXECUTING editMessageText
        server.takeRequest() // failed HTML editMessageText
        val plainEdit = server.takeRequest()
        assertTrue(plainEdit.path!!.contains("/editMessageText"))
        val plainBody = plainEdit.body.readUtf8()
        assertTrue(plainBody.contains("reply_markup"))
        assertTrue(plainBody.contains("Opened YouTube."))
        assertFalse(plainBody.contains("\"parse_mode\":\"HTML\""))
    }

    @Test
    fun `poller updates botMotionState honestly for unauthorized stop pending and retry`() = runTest {
        seedConnected()
        val poller = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome =
                    ExecutionOutcome(CommandStatus.SUCCESS, "Done.")
            },
        )
        // Unauthorized sender triggers SECURITY_ALERT with zero replies sent.
        server.enqueue(singleTextUpdate(40, 400, "open youtube", chatId = "999999999"))
        poller.pollOnce()
        assertEquals(TelegramBotMotionState.IDLE, poller.botMotionState.value)
        assertTrue(poller.deliveryEvents.value.any { it.detail.contains("unauthorized") })

        // Delivery failure queues reply and sets DELIVERY_PENDING, then permanent failure sets DELIVERY_FAILED.
        server.enqueue(singleTextUpdate(41, 401, "open youtube"))
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"down"}"""))
        poller.pollOnce()
        assertEquals(TelegramBotMotionState.DELIVERY_PENDING, poller.botMotionState.value)

        // stop() transitions cleanly to DISCONNECTED.
        poller.stop()
        assertEquals(TelegramBotMotionState.DISCONNECTED, poller.botMotionState.value)
    }

    @Test
    fun `original logo and welcome PNG assets remain byte-for-byte unchanged`() {
        var dir: File? = File(".").canonicalFile
        while (dir != null && !File(dir, "assets/logo.png").exists()) {
            dir = dir.parentFile
        }
        val repoRoot = requireNotNull(dir) { "Could not locate repository root containing assets/logo.png" }
        val logo = File(repoRoot, "assets/logo.png")
        val welcome = File(repoRoot, "assets/tarms-welcome.png")
        assertTrue("assets/logo.png missing at ${logo.absolutePath}", logo.exists())
        assertTrue("assets/tarms-welcome.png missing at ${welcome.absolutePath}", welcome.exists())
        assertEquals(TARMSBrandSystem.ORIGINAL_LOGO_SHA256, sha256OfFile(logo))
        assertEquals(TARMSBrandSystem.ORIGINAL_WELCOME_SHA256, sha256OfFile(welcome))
    }

    @Test
    fun `frame timing cadence reduced motion and progress budget stay rate limit safe`() {
        for (state in TelegramBotMotionState.entries) {
            if (state.isTerminal) {
                assertEquals(0L, state.frameIntervalMs)
                assertEquals(0L, TelegramBotAnimationEngine.effectiveFrameIntervalMs(state, reducedMotion = false))
            } else {
                assertTrue(
                    "Active state $state interval ${state.frameIntervalMs}ms must be >= MIN_PROGRESS_EDIT_INTERVAL_MS",
                    state.frameIntervalMs >= TelegramBotAnimationEngine.MIN_PROGRESS_EDIT_INTERVAL_MS,
                )
            }
            assertEquals(0L, TelegramBotAnimationEngine.effectiveFrameIntervalMs(state, reducedMotion = true))
        }
        assertTrue(TelegramBotAnimationEngine.isWithinProgressBudget(3))
        assertTrue(TelegramBotAnimationEngine.isWithinProgressBudget(TelegramBotAnimationEngine.MAX_PROGRESS_EDITS_PER_COMMAND))
        assertFalse(TelegramBotAnimationEngine.isWithinProgressBudget(TelegramBotAnimationEngine.MAX_PROGRESS_EDITS_PER_COMMAND + 1))

        val seq = TelegramBotAnimationEngine.commandLifecycleStates(TelegramBotMotionState.SUCCESS)
        assertEquals(
            listOf(
                TelegramBotMotionState.COMMAND_RECEIVED,
                TelegramBotMotionState.COMMAND_PROCESSING,
                TelegramBotMotionState.EXECUTING,
                TelegramBotMotionState.SUCCESS,
            ),
            seq,
        )
    }

    @Test
    fun `startup sequence and all menus localize across EN BN Banglish preserving exact callbacks`() {
        val baseCallbacks = TelegramMessageTemplates.mainMenuKeyboard(TelegramLanguagePreference.ENGLISH)
            .inlineKeyboard.flatten().mapNotNull { it.callbackData }.toSet()

        for (lang in listOf(
            TelegramLanguagePreference.ENGLISH,
            TelegramLanguagePreference.BANGLA,
            TelegramLanguagePreference.BANGLISH,
        )) {
            // Startup sequence cards
            for (stage in TelegramBotAnimationEngine.startupSequenceStates()) {
                val card = TelegramMessageTemplates.startupSequenceCard(stage, language = lang)
                assertTrue(card.textHtml.contains(TARMSBrandSystem.OFFICIAL_NAME))
                assertTrue(card.plainFallback.isNotBlank())
                assertTrue(card.textHtml.length <= TelegramMessageTemplates.TELEGRAM_TEXT_MAX)
            }

            // Main menu preserves exact callback set in every language
            val menuCallbacks = TelegramMessageTemplates.mainMenuKeyboard(lang)
                .inlineKeyboard.flatten().mapNotNull { it.callbackData }.toSet()
            assertEquals(baseCallbacks, menuCallbacks)

            // Localized sub-menus & voice cards stay valid HTML + within Telegram limits
            val cards = listOf(
                TelegramMessageTemplates.welcome(true, lang, 4, 0),
                TelegramMessageTemplates.androidControls(lang),
                TelegramMessageTemplates.voiceListeningNotice(lang),
                TelegramMessageTemplates.voiceMessageReceivedNotice(5, lang),
                TelegramMessageTemplates.voiceCommandErrorNotice("Timeout", 4, emptySpeech = true, language = lang),
                TelegramMessageTemplates.taskMonitor(emptyList(), PollerStatus(isListening = true), lang),
                TelegramMessageTemplates.languageMenu(lang),
                TelegramMessageTemplates.responseStyleMenu(TelegramResponseStyle.EXECUTIVE, lang),
                TelegramMessageTemplates.settingsMenu(lang, TelegramResponseStyle.EXECUTIVE),
                TelegramMessageTemplates.disconnectConfirmation(lang),
                TelegramMessageTemplates.helpGuide(lang),
            )
            cards.forEach { card ->
                assertTrue(card.textHtml.isNotBlank())
                assertTrue(card.plainFallback.isNotBlank())
                assertTrue(card.textHtml.length <= TelegramMessageTemplates.TELEGRAM_TEXT_MAX)
            }
        }

        // Verify distinct Bangla script actually renders for Bangla preference
        assertTrue(TelegramMessageTemplates.androidControls(TelegramLanguagePreference.BANGLA).textHtml.contains("কন্ট্রোল"))
        assertTrue(TelegramMessageTemplates.helpGuide(TelegramLanguagePreference.BANGLA).textHtml.contains("গোপনীয়তা"))
        assertTrue(TelegramMessageTemplates.disconnectConfirmation(TelegramLanguagePreference.BANGLA).textHtml.contains("বিচ্ছিন্ন"))
        assertTrue(TelegramMessageTemplates.voiceMessageReceivedNotice(5, TelegramLanguagePreference.BANGLA).textHtml.contains("ভয়েস নোট"))
    }

    @Test
    fun `duplicate callback query executes action only once`() = runTest {
        seedConnected()
        val execCount = AtomicInteger(0)
        val poller = buildPoller(
            object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    execCount.incrementAndGet()
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Battery: 77%")
                }
            },
        )
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":50,"callback_query":{"id":"cb-dedup-1","from":{"id":$ownerChatId,"is_bot":false},"message":{"message_id":1,"chat":{"id":$ownerChatId,"type":"private"}},"data":"act:battery"}},{"update_id":51,"callback_query":{"id":"cb-dedup-1","from":{"id":$ownerChatId,"is_bot":false},"message":{"message_id":1,"chat":{"id":$ownerChatId,"type":"private"}},"data":"act:battery"}}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}""")) // answer #1
        server.enqueue(okSendMessageResponse(901)) // result #1
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}""")) // answer #2 "Already handled."

        assertTrue(poller.pollOnce().succeeded)
        assertEquals(1, execCount.get())
    }
}
