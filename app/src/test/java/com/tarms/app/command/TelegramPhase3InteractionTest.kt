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
import java.util.concurrent.atomic.AtomicLong

class TelegramPhase3InteractionTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var api: TelegramBotApi
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "987654321:" + "E".repeat(30)
    private val ownerChatId = "555123456"
    private val clockMs = AtomicLong(1_700_000_000_000L)
    private val advancingClock = object : TimeProvider {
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
        val dsFile = File(tempFolder.newFolder(), "phase3_test.preferences_pb")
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
                botUsername = "tarms_phase3_bot",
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
            timeProvider = advancingClock,
        )
        val poller = TelegramCommandPoller(
            telegramBotApi = api,
            credentialVault = vault,
            prefs = prefs,
            commandPipeline = pipeline,
            securityValidator = securityValidator,
            timeProvider = advancingClock,
            json = json,
        ).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
        }
        return poller to pipeline
    }

    private fun record(
        id: String,
        action: String,
        text: String,
        status: CommandStatus = CommandStatus.SUCCESS,
        resultMsg: String = "Completed cleanly",
        durationMs: Long? = 142L,
        outcomeCode: String? = null,
    ) = CommandExecutionRecord(
        commandId = id,
        telegramUpdateId = 10L,
        chatIdMasked = "555••••56",
        sanitizedCommandText = text,
        actionName = action,
        status = status,
        resultMessage = resultMsg,
        statusHistory = listOf(CommandStatus.RECEIVED, status),
        timestampEpochMs = 1_700_000_000_000L,
        outcomeCode = outcomeCode,
        executionDurationMs = durationMs,
    )

    // 1. Context-aware progress hints (truthful, never premature success)
    @Test
    fun contextAwareProgressHintsStayTruthfulAcrossLocales() {
        for (lang in listOf(
            TelegramLanguagePreference.ENGLISH,
            TelegramLanguagePreference.BANGLA,
            TelegramLanguagePreference.BANGLISH,
        )) {
            val receivedHint = TelegramBotAnimationEngine.contextAwareProgressHint(
                "open youtube",
                CommandStatus.RECEIVED,
                lang,
            )
            val execHint = TelegramBotAnimationEngine.contextAwareProgressHint(
                "open youtube",
                CommandStatus.EXECUTING,
                lang,
            )
            assertTrue("hint blank for $lang", receivedHint.isNotBlank() && execHint.isNotBlank())
            assertFalse("must not claim success early: $execHint", execHint.contains("SUCCESS", ignoreCase = true))
            val rendered = TelegramMessageTemplates.commandProgress(
                stage = CommandStatus.EXECUTING,
                sanitizedInput = "open youtube",
                language = lang,
                contextHint = execHint,
            )
            assertTrue(rendered.textHtml.contains(execHint))
        }
    }

    // 2. Duplicate callback prevention & pagination callback roundtrip
    @Test
    fun paginationCallbackParsingAndDuplicateGuardWorkSafely() = runTest {
        seedConnected()
        val (poller, _) = buildPoller(object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction) =
                ExecutionOutcome(CommandStatus.SUCCESS, "OK")
        })

        assertEquals(2 to "FAILED", TelegramMessageTemplates.parseTasksPageCallback("ui:tasks:p:2:FAILED"))
        assertNull(TelegramMessageTemplates.parseTasksPageCallback("ui:tasks:p:abc:ALL"))
        assertNull(TelegramMessageTemplates.parseTasksPageCallback("ui:tasks:p:0:UNKNOWN"))
        assertNull(TelegramMessageTemplates.parseTasksPageCallback("ui:tasks:p:0"))
        assertEquals("ui:tasks:p:0:ALL", TelegramMessageTemplates.tasksPageCallback(-5, "INVALID"))

        val cbJson = """
            {"ok":true,"result":[{"update_id":101,"callback_query":{"id":"cb-dup-1","from":{"id":555123456},"message":{"message_id":7,"chat":{"id":555123456,"type":"private"}},"data":"ui:tasks:p:0:FAILED"}}]}
        """.trimIndent()
        val cbDupJson = """
            {"ok":true,"result":[{"update_id":102,"callback_query":{"id":"cb-dup-1","from":{"id":555123456},"message":{"message_id":7,"chat":{"id":555123456,"type":"private"}},"data":"ui:tasks:p:0:FAILED"}}]}
        """.trimIndent()
        // Poll 1: getUpdates -> answerCallbackQuery -> editMessageText
        server.enqueue(MockResponse().setBody(cbJson))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"message_id":7,"chat":{"id":555123456,"type":"private"}}}"""))
        // Poll 2: duplicate callback id -> answerCallbackQuery ("Already handled.") only
        server.enqueue(MockResponse().setBody(cbDupJson))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}"""))

        poller.pollOnce()
        poller.pollOnce()
        assertEquals(1, poller.status.value.callbacksHandled)
    }

    // 3. History privacy masking (phone digits, tokens, secrets)
    @Test
    fun historyPrivacyMaskingRedactsPhoneNumbersAndSecrets() {
        val masked = TelegramMessageTemplates.maskSensitivePreview(
            "call 01712345678 token=abc123SECRET Bearer eyJhbGciOiJIUzI1NiJ9 https://api.telegram.org/bot$testToken/sendMessage",
            maxLen = 200,
        )
        assertFalse(masked.contains("01712345678"))
        assertFalse(masked.contains("abc123SECRET"))
        assertFalse(masked.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(masked.contains(testToken))
        assertTrue(masked.contains("••••"))
        assertTrue(masked.contains("[REDACTED]"))

        // Non-sensitive commands remain readable
        assertEquals("open youtube", TelegramMessageTemplates.maskSensitivePreview("open youtube"))

        val rendered = TelegramMessageTemplates.taskMonitor(
            records = listOf(record("cmd-sec", "DIAL_NUMBER", "call 01712345678")),
            pollerStatus = PollerStatus(),
        )
        assertFalse(rendered.textHtml.contains("01712345678"))
        assertTrue(rendered.textHtml.contains("••••"))
    }

    // 4. History filtering & pagination with bounds clamping
    @Test
    fun taskMonitorFiltersAndPaginatesSafely() {
        val records = listOf(
            record("c1", "OPEN_APP", "open youtube", CommandStatus.SUCCESS),
            record("c2", "LOCK_DEVICE", "lock phone", CommandStatus.FAILED, "Device admin missing"),
            record("c3", "CHECK_BATTERY", "battery status", CommandStatus.SUCCESS),
            record("c4", "FLASHLIGHT_ON", "flashlight on", CommandStatus.WAITING_FOR_PERMISSION),
            record("c5", "UNKNOWN", "fly to mars", CommandStatus.UNSUPPORTED),
            record("c6", "CHECK_STORAGE", "storage check", CommandStatus.SUCCESS),
        )
        val page0 = TelegramMessageTemplates.taskMonitor(records, PollerStatus(), page = 0, pageSize = 3, statusFilter = "ALL")
        assertTrue(page0.textHtml.contains("Page: <code>1/2</code>"))
        assertTrue(page0.textHtml.contains("c1"))
        assertFalse(page0.textHtml.contains("c6"))
        val callbacksPage0 = page0.replyMarkup!!.inlineKeyboard.flatten().mapNotNull { it.callbackData }
        assertTrue(callbacksPage0.contains("ui:tasks:p:1:ALL"))

        val pageClamped = TelegramMessageTemplates.taskMonitor(records, PollerStatus(), page = 99, pageSize = 3, statusFilter = "ALL")
        assertTrue(pageClamped.textHtml.contains("Page: <code>2/2</code>"))
        assertTrue(pageClamped.textHtml.contains("c6"))

        val failedOnly = TelegramMessageTemplates.taskMonitor(
            records,
            PollerStatus(),
            statusFilter = "FAILED",
            deliveryStatusByCommandId = mapOf("c6" to "PERMANENT_FAILURE"),
        )
        assertTrue(failedOnly.textHtml.contains("c2"))
        assertTrue(failedOnly.textHtml.contains("c5"))
        assertTrue(failedOnly.textHtml.contains("c6"))
        assertFalse(failedOnly.textHtml.contains("c1"))

        val pendingOnly = TelegramMessageTemplates.taskMonitor(
            records,
            PollerStatus(),
            statusFilter = "PENDING",
            deliveryStatusByCommandId = mapOf("c1" to "QUEUED_FOR_RETRY"),
            retryAttemptsByCommandId = mapOf("c1" to 2),
        )
        assertTrue(pendingOnly.textHtml.contains("c1"))
        assertTrue(pendingOnly.textHtml.contains("c4"))
        assertTrue(pendingOnly.textHtml.contains("QUEUED_FOR_RETRY"))
        assertTrue(pendingOnly.textHtml.contains("retries: 2"))
        assertFalse(pendingOnly.textHtml.contains("c3"))
    }

    // 5. Delivery status vs. execution status separation
    @Test
    fun deliveryFailureIsTrackedSeparatelyFromActionSuccess() = runTest {
        seedConnected()
        val (poller, pipeline) = buildPoller(object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction) =
                ExecutionOutcome(CommandStatus.SUCCESS, "Battery is 88%.")
        })
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":201,"message":{"message_id":9,"chat":{"id":555123456,"type":"private"},"from":{"id":555123456},"text":"battery status"}}]}""",
            ),
        )
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"error_code":500,"description":"Internal error"}"""))
        poller.pollOnce()

        val execRecord = pipeline.executionHistory.value.first()
        assertEquals(CommandStatus.SUCCESS, execRecord.status)
        assertEquals("QUEUED_FOR_RETRY", poller.status.value.lastDeliveryStatus)
        assertEquals(1, poller.status.value.pendingRepliesCount)

        // Poll 2: flushPendingReplies retries first (fails again -> RETRY_SCHEDULED, retries: 2),
        // then getUpdates delivers ui:tasks callback -> answerCallbackQuery -> editMessageText.
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false,"error_code":500,"description":"Still failing"}"""))
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":202,"callback_query":{"id":"cb-mon-1","from":{"id":555123456},"message":{"message_id":10,"chat":{"id":555123456,"type":"private"}},"data":"ui:tasks"}}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"message_id":10,"chat":{"id":555123456,"type":"private"}}}"""))
        poller.pollOnce()

        assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // getUpdates 201
        assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // failed sendMessage (attempt 1)
        assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // flushPendingReplies sendMessage (attempt 2)
        assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // getUpdates 202
        assertNotNull(server.takeRequest(2, TimeUnit.SECONDS)) // answerCallbackQuery
        val taskMonitorBody = server.takeRequest(2, TimeUnit.SECONDS)?.body?.readUtf8().orEmpty()
        assertTrue("Expected SUCCESS in body: $taskMonitorBody", taskMonitorBody.contains("SUCCESS"))
        assertTrue("Expected RETRY_SCHEDULED in body: $taskMonitorBody", taskMonitorBody.contains("RETRY_SCHEDULED"))
        assertTrue("Expected retries: 2 in body: $taskMonitorBody", taskMonitorBody.contains("retries: 2"))
    }

    // 6. Real executionDurationMs measurement (null when unavailable, never negative or fabricated)
    @Test
    fun executionDurationIsMeasuredHonestlyAndFormattedOnlyWhenPresent() = runTest {
        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = object : AndroidActionExecutor {
                override suspend fun execute(action: CommandAction): ExecutionOutcome {
                    clockMs.addAndGet(185L)
                    return ExecutionOutcome(CommandStatus.SUCCESS, "Battery 90%.")
                }
            },
            securityValidator = securityValidator,
            timeProvider = advancingClock,
        )
        val rec = pipeline.process(
            command = IncomingTelegramCommand(
                commandId = "dur-1",
                telegramUpdateId = 301L,
                senderChatId = ownerChatId,
                text = "battery status",
                receivedAtEpochMs = clockMs.get(),
            ),
            authorizedChatId = ownerChatId,
            isTelegramConnected = true,
        )
        assertEquals(185L, rec.executionDurationMs)
        assertEquals("185 ms", TelegramMessageTemplates.formatDurationMs(rec.executionDurationMs))
        assertEquals("1.5 s", TelegramMessageTemplates.formatDurationMs(1_500L))
        assertNull(TelegramMessageTemplates.formatDurationMs(null))
        assertNull(TelegramMessageTemplates.formatDurationMs(-10L))

        val execHtml = TelegramMessageTemplates.commandResult(rec, TelegramResponseStyle.EXECUTIVE).textHtml
        assertTrue(execHtml.contains("185 ms"))
        val noDurHtml = TelegramMessageTemplates.commandResult(rec.copy(executionDurationMs = null), TelegramResponseStyle.EXECUTIVE).textHtml
        assertFalse(noDurHtml.contains("Duration:"))
    }

    // 7. Voice feedback polish
    @Test
    fun voiceFeedbackCardsIncludeSafeGuidanceAndPermissionButtons() {
        val permErr = TelegramMessageTemplates.voiceCommandErrorNotice(
            reason = "java.lang.SecurityException: Missing RECORD_AUDIO permission\n\tat com.tarms.Voice.start(Voice.kt:42)",
            durationSeconds = 4,
            language = TelegramLanguagePreference.ENGLISH,
            category = SmartErrorCategory.PERMISSION_REQUIRED,
        )
        assertFalse(permErr.textHtml.contains("SecurityException"))
        assertFalse(permErr.textHtml.contains("Voice.kt:42"))
        val cbs = permErr.replyMarkup!!.inlineKeyboard.flatten().mapNotNull { it.callbackData }
        assertTrue(cbs.contains(TelegramMessageTemplates.CB_ACT_PERMS))
        assertTrue(cbs.contains(TelegramMessageTemplates.CB_VOICE))

        val listening = TelegramMessageTemplates.voiceListeningNotice(TelegramLanguagePreference.BANGLA)
        assertTrue(listening.textHtml.contains("ভয়েস"))

        val processing = TelegramMessageTemplates.voiceProcessingNotice(6, TelegramLanguagePreference.BANGLISH)
        assertTrue(processing.textHtml.contains("6s"))
    }

    // 8. Smart error safety across all 7 categories (zero stack traces / tokens)
    @Test
    fun allSevenSmartErrorCategoriesRenderSafelyAcrossLocales() {
        assertEquals(7, SmartErrorCategory.entries.size)
        val rawDanger = "java.io.IOException: Failed at /bot$testToken/sendMessage\n\tat okhttp3.Call.execute(Call.kt:99)\nCaused by: token=secretXYZ"
        for (category in SmartErrorCategory.entries) {
            for (lang in listOf(
                TelegramLanguagePreference.ENGLISH,
                TelegramLanguagePreference.BANGLA,
                TelegramLanguagePreference.BANGLISH,
            )) {
                val card = TelegramMessageTemplates.smartErrorCard(category, rawDanger, lang)
                assertFalse("token leaked for $category/$lang", card.textHtml.contains(testToken))
                assertFalse("secret leaked for $category/$lang", card.textHtml.contains("secretXYZ"))
                assertFalse("stack trace leaked for $category/$lang", card.textHtml.contains("Call.kt:99"))
                assertFalse("IOException leaked for $category/$lang", card.textHtml.contains("IOException"))
                assertTrue("title missing for $category/$lang", card.textHtml.contains(TelegramMessageTemplates.escapeHtml(category.title(lang))))
                assertTrue("hint missing for $category/$lang", card.textHtml.contains(TelegramMessageTemplates.escapeHtml(category.actionHint(lang))))
                assertTrue("plain hint missing for $category/$lang", card.plainFallback.contains(category.actionHint(lang)))
            }
        }
    }

    // 9. Localization completeness across EN/BN/Banglish (preserving ◈ AI COMMAND CENTER)
    @Test
    fun localizationPreservesBrandedPrimaryButtonAcrossAllLocales() {
        for (lang in listOf(
            TelegramLanguagePreference.ENGLISH,
            TelegramLanguagePreference.BANGLA,
            TelegramLanguagePreference.BANGLISH,
        )) {
            val welcome = TelegramMessageTemplates.welcome(true, lang, commandsProcessed = 3, pendingReplies = 0)
            val labels = welcome.replyMarkup!!.inlineKeyboard.flatten().map { it.text }
            assertTrue("Missing branded button in $lang", labels.contains("◈ AI COMMAND CENTER"))
            assertTrue(welcome.plainFallback.isNotBlank())
        }
    }

    // 10. Callback backward compatibility on mainMenuKeyboard
    @Test
    fun mainMenuKeyboardPreservesExactBackwardCompatibleCallbackIds() {
        val expected = setOf(
            TelegramMessageTemplates.CB_AI_CENTER,
            TelegramMessageTemplates.CB_CONTROLS,
            TelegramMessageTemplates.CB_VOICE,
            TelegramMessageTemplates.CB_TASKS,
            TelegramMessageTemplates.CB_DIAG,
            TelegramMessageTemplates.CB_LANG_MENU,
            TelegramMessageTemplates.CB_SETTINGS,
            TelegramMessageTemplates.CB_HISTORY,
            TelegramMessageTemplates.CB_HELP,
        )
        val actual = TelegramMessageTemplates.mainMenuKeyboard(TelegramLanguagePreference.ENGLISH)
            .inlineKeyboard.flatten().mapNotNull { it.callbackData }.toSet()
        assertEquals(expected, actual)
    }

    // 11. Concurrent command fingerprint isolation
    @Test
    fun concurrentProgressFingerprintsDoNotCollide() {
        val msgA = TelegramMessageTemplates.commandProgress(CommandStatus.RECEIVED, "open youtube")
        val msgB = TelegramMessageTemplates.commandProgress(CommandStatus.EXECUTING, "battery status")
        assertTrue(TelegramBotAnimationEngine.shouldEmitProgressEdit(null, msgA))
        assertFalse(TelegramBotAnimationEngine.shouldEmitProgressEdit(TelegramBotAnimationEngine.fingerprint(msgA), msgA))
        assertTrue(TelegramBotAnimationEngine.shouldEmitProgressEdit(TelegramBotAnimationEngine.fingerprint(msgA), msgB))
    }

    // 12. HTTP 429 rate-limit + 23-state motion compatibility
    @Test
    fun rateLimitRetryAfterAnd23StateMotionEngineRemainCompatible() = runTest {
        assertEquals(23, TelegramBotMotionState.entries.size)
        seedConnected()
        val (poller, _) = buildPoller(object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction) =
                ExecutionOutcome(CommandStatus.SUCCESS, "OK")
        })
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setHeader("Retry-After", "2")
                .setBody("""{"ok":false,"error_code":429,"description":"Too Many Requests","parameters":{"retry_after":2}}"""),
        )
        poller.pollOnce()
        val lastErr = poller.status.value.lastPollError.orEmpty()
        assertTrue("expected 429/rate-limit error, got: $lastErr", lastErr.contains("429") || lastErr.contains("Too Many Requests", ignoreCase = true))
        assertEquals(0L, TelegramBotAnimationEngine.effectiveFrameIntervalMs(TelegramBotMotionState.EXECUTING, reducedMotion = true))
    }
}
