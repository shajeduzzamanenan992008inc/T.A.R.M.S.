package com.tarms.app.command

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.domain.model.ManagedScope
import com.tarms.app.domain.model.PairingState
import com.tarms.app.domain.model.RemoteSessionState
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.PairingRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.domain.usecase.ConnectTelegramBotUseCase
import com.tarms.app.domain.usecase.DisconnectTelegramBotUseCase
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.presentation.brand.TARMSBrandSystem
import com.tarms.app.presentation.screens.telegramsetup.TelegramSetupViewModel
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
import java.util.concurrent.atomic.AtomicInteger

/**
 * Comprehensive MOCKED-API integration tests for T.A.R.M.S. official Telegram branding,
 * read-back verification, concurrency safety, welcome photo/fallback/dedup, Command Center
 * menu wiring, and TelegramSetupViewModel auto-sync behavior.
 *
 * NOTE: Uses OkHttp MockWebServer — does NOT execute against live Telegram servers.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TelegramBrandingIntegrationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var vault: FakeVault
    private lateinit var api: TelegramBotApi
    private lateinit var identityService: TelegramBotIdentityService
    private lateinit var poller: TelegramCommandPoller
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val securityValidator = SecurityValidator()
    private val testToken = "7123456789:MOCKTOKENABCDEFGHIJKLMNOPQRSTUVWX1234"
    private val ownerChatId = "555987654"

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
        val ds = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.newFolder(), "branding_tg.preferences_pb") },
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
            override fun nowEpochMs(): Long = 1_750_000_000_000L
        }
        val executor = object : AndroidActionExecutor {
            override suspend fun execute(action: CommandAction): ExecutionOutcome =
                ExecutionOutcome(CommandStatus.SUCCESS, "ok")
        }
        val pipeline = CommandPipeline(
            translator = LocalNaturalLanguageCommandTranslator(),
            validator = CommandValidator(securityValidator),
            executor = executor,
            securityValidator = securityValidator,
            timeProvider = clock,
        )
        identityService = TelegramBotIdentityService(api, vault, securityValidator).apply {
            telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
            nowEpochMsProvider = { 1_750_000_000_000L }
        }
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
                botId = 7123456789L,
                botUsername = "tarms_official_bot",
                botDisplayName = "Old Name",
                chatIdMasked = "555••••54",
                chatTitle = "Owner",
                chatType = "private",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 1_750_000_000_000L,
            ),
        )
    }

    private fun commandsJson(cmds: List<String>): String =
        cmds.joinToString(",") { """{"command":"$it","description":"desc"}""" }

    @Test
    fun `official brand constants and menu callbacks match specification`() {
        assertEquals("T.A.R.M.S. | AI Control System", TARMSBrandSystem.BOT_DISPLAY_NAME)
        assertTrue(TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION.contains("Shajeduzzaman Enan"))
        assertTrue(TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION.contains("Voice, Automation & Android Intelligence"))

        val menuCallbacks = TelegramMessageTemplates.mainMenuKeyboard().inlineKeyboard.flatten().mapNotNull { it.callbackData }
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_AI_CENTER))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_CONTROLS))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_VOICE))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_TASKS))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_HISTORY))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_DIAG))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_LANG_MENU))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_SETTINGS))
        assertTrue(menuCallbacks.contains(TelegramMessageTemplates.CB_HELP))

        val botCommands = identityService.officialBotCommands().map { it.command }.toSet()
        assertEquals(
            setOf("start", "menu", "controls", "tasks", "status", "voice", "lang", "settings", "help"),
            botCommands,
        )
    }

    @Test
    fun `applyAndVerifyOfficialIdentity updates all 4 fields and verifies via read-back`() = runTest {
        seedConnected()
        val expectedCmds = identityService.officialBotCommands().map { it.command }
        // 5 backup reads
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"id":1,"is_bot":true,"first_name":"OldName","username":"tarms_official_bot"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"name":"OldName"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"description":"OldDesc"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"short_description":"OldShort"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
        // 4 writes
        repeat(4) { server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}""")) }
        // 5 read-back verifies
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"id":1,"is_bot":true,"first_name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}","username":"tarms_official_bot"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[${commandsJson(expectedCmds)}]}"""))

        val result = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertTrue(result.succeeded)
        assertNotNull(result.verificationReport)
        val report = result.verificationReport!!
        assertEquals(BrandingSyncStatus.SUCCESS, report.botDisplayNameStatus.status)
        assertEquals(BrandingSyncStatus.SUCCESS, report.descriptionStatus.status)
        assertEquals(BrandingSyncStatus.SUCCESS, report.shortDescriptionStatus.status)
        assertEquals(BrandingSyncStatus.SUCCESS, report.commandMenuStatus.status)
        assertEquals(BrandingSyncStatus.OWNER_ACTION_REQUIRED, report.profilePhotoStatus.status)
        assertEquals(BrandingSyncStatus.OWNER_ACTION_REQUIRED, report.miniAppStatus.status)
        assertEquals(1_750_000_000_000L, report.verifiedAtEpochMs)
        assertFalse(result.message.contains(testToken))
    }

    @Test
    fun `applyAndVerifyOfficialIdentity detects read-back mismatch and HTTP 429 without leaking token`() = runTest {
        seedConnected()
        val expectedCmds = identityService.officialBotCommands().map { it.command }
        // Backup reads
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"id":1,"is_bot":true,"first_name":"Old","username":"tarms_official_bot"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"name":"Old"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"description":"Old"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"short_description":"Old"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[]}"""))
        // setMyName -> 429, setMyDescription -> ok, setMyShortDescription -> ok, setMyCommands -> ok
        server.enqueue(MockResponse().setResponseCode(429).setBody("""{"ok":false,"error_code":429,"description":"Too Many Requests","parameters":{"retry_after":30}}"""))
        repeat(3) { server.enqueue(MockResponse().setBody("""{"ok":true,"result":true}""")) }
        // Read-back returns mismatched description
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"id":1,"is_bot":true,"first_name":"Old","username":"tarms_official_bot"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"name":"Old"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"description":"DIFFERENT"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":[${commandsJson(expectedCmds)}]}"""))

        val result = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertFalse(result.succeeded)
        val report = result.verificationReport!!
        assertEquals(BrandingSyncStatus.FAILED, report.botDisplayNameStatus.status)
        assertTrue(report.botDisplayNameStatus.detail.contains("429"))
        assertEquals(BrandingSyncStatus.FAILED, report.descriptionStatus.status)
        assertEquals(BrandingSyncStatus.SUCCESS, report.shortDescriptionStatus.status)
        assertEquals(BrandingSyncStatus.SUCCESS, report.commandMenuStatus.status)
        assertFalse(result.message.contains(testToken))
    }

    @Test
    fun `concurrent identity updates are rejected safely by mutex`() = runTest {
        seedConnected()
        val concurrentHits = AtomicInteger(0)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.path?.contains("/setMyName") == true) {
                    concurrentHits.incrementAndGet()
                }
                Thread.sleep(60)
                return when {
                    request.path?.contains("/getMe") == true ->
                        MockResponse().setBody("""{"ok":true,"result":{"id":1,"is_bot":true,"first_name":"Old","username":"tarms_bot"}}""")
                    request.path?.contains("/getMyCommands") == true ->
                        MockResponse().setBody("""{"ok":true,"result":[]}""")
                    request.path?.contains("/getMyName") == true ->
                        MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}""")
                    request.path?.contains("/getMyDescription") == true ->
                        MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}""")
                    request.path?.contains("/getMyShortDescription") == true ->
                        MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}""")
                    else -> MockResponse().setBody("""{"ok":true,"result":true}""")
                }
            }
        }

        val results = listOf(
            async(Dispatchers.IO) { identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true) },
            async(Dispatchers.IO) { identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true) },
        ).awaitAll()

        assertEquals(1, concurrentHits.get())
        assertTrue(results.any { it.message.contains("already in progress") })
    }

    @Test
    fun `sendWelcomeExperience falls back to HTML when photo fails and deduplicates session sends`() = runTest {
        seedConnected()
        poller.customWelcomePhotoLoaderForTest = { byteArrayOf(1, 2, 3) }
        // Photo fails with 500 -> HTML sendMessage succeeds
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"ok":false}"""))
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"message_id":42,"chat":{"id":$ownerChatId,"type":"private"}}}"""))

        val first = poller.sendWelcomeExperience(force = false)
        assertTrue(first.delivered)
        assertFalse(first.usedPhoto)
        assertFalse(first.skippedDuplicate)

        // Second non-forced call skips duplicate without hitting network
        val second = poller.sendWelcomeExperience(force = false)
        assertTrue(second.delivered)
        assertTrue(second.skippedDuplicate)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `duplicate start update id sends welcome only once`() = runTest {
        seedConnected()
        poller.customWelcomePhotoLoaderForTest = { byteArrayOf(1, 2, 3) }
        server.enqueue(
            MockResponse().setBody(
                """{"ok":true,"result":[{"update_id":500,"message":{"message_id":1,"chat":{"id":$ownerChatId,"type":"private"},"text":"/start"}},{"update_id":500,"message":{"message_id":1,"chat":{"id":$ownerChatId,"type":"private"},"text":"/start"}}]}""",
            ),
        )
        server.enqueue(MockResponse().setBody("""{"ok":true,"result":{"message_id":2,"chat":{"id":$ownerChatId,"type":"private"}}}"""))

        val res = poller.pollOnce()
        assertTrue(res.succeeded)
        assertEquals(1, res.processedCount)
        assertEquals(2, server.requestCount) // getUpdates + 1 sendPhoto
    }

    @Test
    fun `TelegramSetupViewModel runs branding and welcome after connect and preserves connection on branding error`() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                seedConnected()
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    return if (request.path?.contains("/setMy") == true) {
                        MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"Server error"}""")
                    } else if (request.path?.contains("/sendMessage") == true) {
                        MockResponse().setBody("""{"ok":true,"result":{"message_id":7,"chat":{"id":$ownerChatId,"type":"private"}}}""")
                    } else if (request.path?.contains("/getMyCommands") == true) {
                        MockResponse().setBody("""{"ok":true,"result":[]}""")
                    } else {
                        MockResponse().setBody("""{"ok":true,"result":{"id":1,"is_bot":true,"first_name":"Old","username":"tarms_official_bot"}}""")
                    }
                }
            }

            val repo = object : TelegramConnectionRepository {
                private val flow = MutableStateFlow<TelegramConnectionStatus>(TelegramConnectionStatus.Disconnected())
                override val connectionState: Flow<TelegramConnectionStatus> = flow
                override suspend fun initializeFromStorage() = flow.value
                override suspend fun connect(rawBotToken: String, rawChatId: String): AppResult<TelegramConnectionStatus.Connected> {
                    val connected = TelegramConnectionStatus.Connected(
                        botId = 7123456789L,
                        botUsername = "tarms_official_bot",
                        botDisplayName = "Old",
                        chatIdMasked = "555••••54",
                        chatTitle = "Owner",
                        chatType = "private",
                        mode = TelegramConnectionMode.DIRECT_HTTPS,
                        verifiedAtEpochMs = 1_750_000_000_000L,
                    )
                    flow.value = connected
                    return AppResult.Success(connected)
                }
                override suspend fun verifyActiveConnection() = AppResult.Failure("NA", "NA")
                override suspend fun disconnect(reason: String) {
                    flow.value = TelegramConnectionStatus.Disconnected(reason)
                }
            }
            val pairingRepo = object : PairingRepository {
                override val pairingState: Flow<PairingState> = MutableStateFlow(PairingState.Unpaired)
                override val remoteSessionState: Flow<RemoteSessionState> = MutableStateFlow(RemoteSessionState())
                override suspend fun savePairingState(state: PairingState) {}
                override suspend fun verifyWithBackend(code: String, operatorHint: String) = AppResult.Failure("NA", "NA")
                override suspend fun revokePairing(reason: String) {}
                override suspend fun startSupportSession(scopes: Set<ManagedScope>) = AppResult.Failure("NA", "NA")
                override suspend fun stopSupportSession(reason: String) {}
            }

            val vm = TelegramSetupViewModel(
                telegramConnectionRepository = repo,
                connectTelegramBotUseCase = ConnectTelegramBotUseCase(securityValidator, repo),
                disconnectTelegramBotUseCase = DisconnectTelegramBotUseCase(repo, pairingRepo),
                botIdentityService = identityService,
                telegramCommandPoller = poller,
            )
            val collectJob = backgroundScope.launch { vm.uiState.collect { } }
            vm.onBotTokenChanged(testToken)
            vm.onChatIdChanged(ownerChatId)
            advanceUntilIdle()

            var navigated = 0
            vm.connectBot { navigated++ }
            val deadlineMs = System.currentTimeMillis() + 5_000L
            while (navigated == 0 && System.currentTimeMillis() < deadlineMs) {
                testScheduler.advanceUntilIdle()
                Thread.sleep(25)
            }
            testScheduler.advanceUntilIdle()

            // Connection MUST remain connected & navigate even though branding returned HTTP 500
            assertEquals(1, navigated)
            assertTrue(vm.uiState.value.connectionStatus is TelegramConnectionStatus.Connected)
            assertEquals(BrandingSyncStatus.FAILED, vm.uiState.value.brandingReport.botDisplayNameStatus.status)
            assertEquals(BrandingSyncStatus.SUCCESS, vm.uiState.value.brandingReport.welcomeExperienceStatus.status)
            assertFalse(prefs.telegramMetadataFlow.first().botUsername.isBlank())
                collectJob.cancel()
                testScheduler.advanceUntilIdle()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `setMyProfilePhoto uploads official JPEG multipart payload and verifies via getUserProfilePhotos`() = runTest {
        seedConnected()
        val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10)
        identityService.customBotAvatarLoaderForTest = { fakeJpeg }
        val expectedCmds = identityService.officialBotCommands().map { it.command }
        val capturedPhotoBodies = mutableListOf<String>()

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.contains("/setMyProfilePhoto") -> {
                        capturedPhotoBodies += request.body.readUtf8()
                        MockResponse().setBody("""{"ok":true,"result":true}""")
                    }
                    path.contains("/getUserProfilePhotos") ->
                        MockResponse().setBody("""{"ok":true,"result":{"total_count":1}}""")
                    path.contains("/getMe") ->
                        MockResponse().setBody("""{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}","username":"tarms_official_bot"}}""")
                    path.contains("/getMyName") ->
                        MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}""")
                    path.contains("/getMyDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}""")
                    path.contains("/getMyShortDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}""")
                    path.contains("/getMyCommands") ->
                        MockResponse().setBody("""{"ok":true,"result":[${commandsJson(expectedCmds)}]}""")
                    else -> MockResponse().setBody("""{"ok":true,"result":true}""")
                }
            }
        }

        val result = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertTrue(result.succeeded)
        assertTrue(result.appliedItems.contains("setMyProfilePhoto"))
        assertEquals(BrandingSyncStatus.SUCCESS, result.verificationReport?.profilePhotoStatus?.status)
        assertTrue(result.verificationReport?.profilePhotoStatus?.detail?.contains("getUserProfilePhotos") == true)
        assertEquals(1, capturedPhotoBodies.size)
        assertTrue(capturedPhotoBodies[0].contains("""{"type":"static","photo":"attach://avatar"}"""))
        assertTrue(capturedPhotoBodies[0].contains("image/jpeg"))
        assertTrue(capturedPhotoBodies[0].contains(TARMSBrandSystem.BOT_AVATAR_FILENAME))
        assertFalse(result.message.contains(testToken))
    }

    @Test
    fun `setMyProfilePhoto HTTP 404 reports NOT_SUPPORTED_BY_BOT_API honestly without fake success`() = runTest {
        seedConnected()
        identityService.customBotAvatarLoaderForTest = { byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) }
        val expectedCmds = identityService.officialBotCommands().map { it.command }

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.contains("/setMyProfilePhoto") ->
                        MockResponse().setResponseCode(404).setBody("""{"ok":false,"error_code":404,"description":"Not Found: method not found"}""")
                    path.contains("/getMe") ->
                        MockResponse().setBody("""{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}","username":"tarms_official_bot"}}""")
                    path.contains("/getMyName") ->
                        MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}""")
                    path.contains("/getMyDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}""")
                    path.contains("/getMyShortDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}""")
                    path.contains("/getMyCommands") ->
                        MockResponse().setBody("""{"ok":true,"result":[${commandsJson(expectedCmds)}]}""")
                    else -> MockResponse().setBody("""{"ok":true,"result":true}""")
                }
            }
        }

        val result = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertFalse(result.appliedItems.contains("setMyProfilePhoto"))
        assertFalse(result.failedItems.contains("setMyProfilePhoto"))
        val photoStatus = result.verificationReport?.profilePhotoStatus
        assertEquals(BrandingSyncStatus.NOT_SUPPORTED_BY_BOT_API, photoStatus?.status)
        assertTrue(photoStatus?.detail?.contains("/setuserpic") == true)
        assertTrue(result.message.contains("Bot API 9.4"))
        assertFalse(result.message.contains(testToken))
    }

    @Test
    fun `setMyProfilePhoto HTTP 429 reports FAILED with redacted token`() = runTest {
        seedConnected()
        identityService.customBotAvatarLoaderForTest = { byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) }
        val expectedCmds = identityService.officialBotCommands().map { it.command }

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.contains("/setMyProfilePhoto") ->
                        MockResponse().setResponseCode(429).setBody("""{"ok":false,"error_code":429,"description":"Too Many Requests for $testToken","parameters":{"retry_after":45}}""")
                    path.contains("/getMe") ->
                        MockResponse().setBody("""{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}","username":"tarms_official_bot"}}""")
                    path.contains("/getMyName") ->
                        MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}""")
                    path.contains("/getMyDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}""")
                    path.contains("/getMyShortDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}""")
                    path.contains("/getMyCommands") ->
                        MockResponse().setBody("""{"ok":true,"result":[${commandsJson(expectedCmds)}]}""")
                    else -> MockResponse().setBody("""{"ok":true,"result":true}""")
                }
            }
        }

        val result = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertFalse(result.succeeded)
        assertTrue(result.failedItems.contains("setMyProfilePhoto"))
        assertEquals(BrandingSyncStatus.FAILED, result.verificationReport?.profilePhotoStatus?.status)
        assertTrue(result.verificationReport?.profilePhotoStatus?.detail?.contains("429") == true)
        assertFalse(result.message.contains(testToken))
    }

    @Test
    fun `setMyProfilePhoto recovers cleanly on retry after HTTP 500 failure`() = runTest {
        seedConnected()
        identityService.customBotAvatarLoaderForTest = { byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) }
        val expectedCmds = identityService.officialBotCommands().map { it.command }
        val attempts = AtomicInteger(0)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.contains("/setMyProfilePhoto") -> {
                        if (attempts.incrementAndGet() == 1) {
                            MockResponse().setResponseCode(500).setBody("""{"ok":false,"description":"Internal Server Error"}""")
                        } else {
                            MockResponse().setBody("""{"ok":true,"result":true}""")
                        }
                    }
                    path.contains("/getUserProfilePhotos") ->
                        MockResponse().setBody("""{"ok":true,"result":{"total_count":1}}""")
                    path.contains("/getMe") ->
                        MockResponse().setBody("""{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}","username":"tarms_official_bot"}}""")
                    path.contains("/getMyName") ->
                        MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}""")
                    path.contains("/getMyDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}""")
                    path.contains("/getMyShortDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}""")
                    path.contains("/getMyCommands") ->
                        MockResponse().setBody("""{"ok":true,"result":[${commandsJson(expectedCmds)}]}""")
                    else -> MockResponse().setBody("""{"ok":true,"result":true}""")
                }
            }
        }

        val firstAttempt = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertFalse(firstAttempt.succeeded)
        assertEquals(BrandingSyncStatus.FAILED, firstAttempt.verificationReport?.profilePhotoStatus?.status)

        val secondAttempt = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertTrue(secondAttempt.succeeded)
        assertEquals(BrandingSyncStatus.SUCCESS, secondAttempt.verificationReport?.profilePhotoStatus?.status)
        assertEquals(2, attempts.get())
    }

    @Test
    fun `setMyProfilePhoto rejects empty avatar payload without hitting upload endpoint`() = runTest {
        seedConnected()
        identityService.customBotAvatarLoaderForTest = { ByteArray(0) }
        val expectedCmds = identityService.officialBotCommands().map { it.command }
        val uploadHits = AtomicInteger(0)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                if (path.contains("/setMyProfilePhoto")) uploadHits.incrementAndGet()
                return when {
                    path.contains("/getMe") ->
                        MockResponse().setBody("""{"ok":true,"result":{"id":7123456789,"is_bot":true,"first_name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}","username":"tarms_official_bot"}}""")
                    path.contains("/getMyName") ->
                        MockResponse().setBody("""{"ok":true,"result":{"name":"${TARMSBrandSystem.BOT_DISPLAY_NAME}"}}""")
                    path.contains("/getMyDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"description":"${TARMSBrandSystem.OFFICIAL_BOT_DESCRIPTION}"}}""")
                    path.contains("/getMyShortDescription") ->
                        MockResponse().setBody("""{"ok":true,"result":{"short_description":"${TARMSBrandSystem.OFFICIAL_BOT_SHORT_DESCRIPTION}"}}""")
                    path.contains("/getMyCommands") ->
                        MockResponse().setBody("""{"ok":true,"result":[${commandsJson(expectedCmds)}]}""")
                    else -> MockResponse().setBody("""{"ok":true,"result":true}""")
                }
            }
        }

        val result = identityService.applyAndVerifyOfficialIdentity(confirmedByOwner = true)
        assertFalse(result.succeeded)
        assertEquals(0, uploadHits.get())
        assertEquals(BrandingSyncStatus.FAILED, result.verificationReport?.profilePhotoStatus?.status)
        assertTrue(result.verificationReport?.profilePhotoStatus?.detail?.contains("empty") == true)
    }
}
