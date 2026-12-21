package com.tarms.app.control

import android.Manifest
import android.app.Application
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.tarms.app.control.controllers.AccessibilityController
import com.tarms.app.control.controllers.AndroidAccessibilityController
import com.tarms.app.control.controllers.AndroidAppManagementController
import com.tarms.app.control.controllers.AndroidDiagnosticsActionController
import com.tarms.app.control.controllers.AndroidFileManagementController
import com.tarms.app.control.controllers.AndroidScreenSessionController
import com.tarms.app.control.controllers.AndroidSystemSettingsController
import com.tarms.app.control.controllers.AppManagementController
import com.tarms.app.control.controllers.SystemSettingsController
import com.tarms.app.control.delivery.BackendDeliveredCommandBus
import com.tarms.app.control.delivery.TelegramCommandCoordinator
import com.tarms.app.control.dispatch.AndroidActionDispatcher
import com.tarms.app.control.dispatch.NaturalLanguageCommandEnvelope
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.validation.CommandValidator
import com.tarms.app.core.common.AppResult
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.core.diagnostics.AppInventoryProvider
import com.tarms.app.core.diagnostics.DeviceDiagnosticsProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.domain.model.DeviceSnapshot
import com.tarms.app.domain.model.InstalledAppInfo
import com.tarms.app.domain.model.NetworkTransport
import com.tarms.app.domain.model.TelegramConnectionMetadata
import com.tarms.app.domain.model.TelegramConnectionMode
import com.tarms.app.domain.model.TelegramConnectionStatus
import com.tarms.app.domain.repository.AdvancedManagementRepository
import com.tarms.app.domain.repository.TelegramConnectionRepository
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_ACCESSIBILITY_SCROLL
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CHECK_APP_INSTALLED
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_DIAGNOSTICS_SUMMARY
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_GET_STORAGE_USAGE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_INSTALLED_APPS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LOCK_DEVICE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_OPEN_APP_DETAILS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BLUETOOTH
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_BRIGHTNESS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_VOLUME
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_WIFI
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_START_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_STOP_SCREEN_SHARE
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_UNINSTALL_APP
import com.tarms.app.intelligence.StructuredCommand
import com.tarms.app.networking.api.TelegramBotApi
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import com.tarms.app.service.NoOpScreenShareController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.lang.reflect.Proxy
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ActionControllersAndDispatcherRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var app: Application
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var ledger: CommandExecutionLedger
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val timeProvider = object : TimeProvider {
        override fun nowEpochMs(): Long = 1_760_000_000_000L
    }

    private class FakeVault(var creds: TelegramCredentials? = null) : TelegramCredentialVault {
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
        app = ApplicationProvider.getApplicationContext()
        val prefsStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "ctrl_prefs.preferences_pb") },
        )
        val ledgerStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "ctrl_ledger.preferences_pb") },
        )
        prefs = TarmsPreferencesDataSource(prefsStore, json)
        ledger = CommandExecutionLedger(ledgerStore, json)
    }

    @After
    fun tearDown() = Unit

    private fun structured(actionId: String, params: Map<String, String> = emptyMap()) = StructuredCommand(
        actionId = actionId,
        parameters = params,
        confidence = 0.96f,
        detectedLanguage = CommandLanguageHint.ENGLISH,
        normalizedCommand = actionId.lowercase(),
        parserSource = "TEST",
    )

    @Test
    fun `SystemSettingsController executes real volume change, enforces WRITE_SETTINGS, and never fakes OS-restricted Wi-Fi or Bluetooth`() = runTest {
        var canWrite = false
        val controller = AndroidSystemSettingsController(app, timeProvider) { canWrite }

        val audio = app.getSystemService(AudioManager::class.java)
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

        val volRes = controller.execute("c_vol", structured(ACTION_SET_VOLUME, mapOf("level_percent" to "50")))
        assertEquals(ActionExecutionStatus.SUCCESS, volRes.status)
        val expectedIdx = kotlin.math.round((50f / 100f) * maxVol).toInt().coerceIn(0, maxVol)
        assertEquals(expectedIdx, audio.getStreamVolume(AudioManager.STREAM_MUSIC))

        // Brightness without WRITE_SETTINGS must report NEEDS_USER_ACTION
        val deniedBright = controller.execute("c_br_1", structured(ACTION_SET_BRIGHTNESS, mapOf("level_percent" to "80")))
        assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, deniedBright.status)
        assertEquals("WRITE_SETTINGS_REQUIRED", deniedBright.errorCode)

        // Brightness with WRITE_SETTINGS granted succeeds and updates Settings.System
        canWrite = true
        val grantedBright = controller.execute("c_br_2", structured(ACTION_SET_BRIGHTNESS, mapOf("level_percent" to "80")))
        assertEquals(ActionExecutionStatus.SUCCESS, grantedBright.status)
        assertTrue(Settings.System.getInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS) > 150)

        // Android 10+ Wi-Fi toggle never fakes SUCCESS
        val wifiRes = controller.execute("c_wifi", structured(ACTION_SET_WIFI, mapOf("state" to "on")))
        assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, wifiRes.status)
        assertEquals("ANDROID_Q_WIFI_RESTRICTED", wifiRes.errorCode)

        // Android 13+ Bluetooth toggle with permission granted still reports NEEDS_USER_ACTION (opens Settings)
        shadowOf(app).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val btRes = controller.execute("c_bt", structured(ACTION_SET_BLUETOOTH, mapOf("state" to "on")))
        assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, btRes.status)
        assertEquals("ANDROID_13_BLUETOOTH_RESTRICTED", btRes.errorCode)
    }

    @Test
    fun `AppManagementController, DiagnosticsActionController, AccessibilityController, and ScreenSessionController enforce safe OS boundaries`() = runTest {
        val fakeInventory = object : AppInventoryProvider {
            override suspend fun loadLauncherApps(): List<InstalledAppInfo> = listOf(
                InstalledAppInfo("com.google.android.youtube", "YouTube", "19.0", 1900L, false),
                InstalledAppInfo("com.android.chrome", "Chrome", "124.0", 12400L, false),
            )
        }
        val appCtrl = AndroidAppManagementController(app, fakeInventory, timeProvider)
        val listRes = appCtrl.execute("app_1", structured(ACTION_LIST_INSTALLED_APPS))
        assertEquals(ActionExecutionStatus.SUCCESS, listRes.status)
        assertTrue(listRes.summary.contains("YouTube"))
        assertEquals("2", listRes.diagnosticsData["launcherAppCount"])

        val checkRes = appCtrl.execute("app_2", structured(ACTION_CHECK_APP_INSTALLED, mapOf("app_query" to "Chrome")))
        assertEquals(ActionExecutionStatus.SUCCESS, checkRes.status)
        assertTrue(checkRes.summary.contains("com.android.chrome"))

        val detailsRes = appCtrl.execute("app_3", structured(ACTION_OPEN_APP_DETAILS, mapOf("app_query" to "YouTube")))
        // In unit Robolectric with default empty PackageManager, resolveActivity may be null -> UNSUPPORTED or SUCCESS if resolved.
        assertTrue(detailsRes.status == ActionExecutionStatus.SUCCESS || detailsRes.status == ActionExecutionStatus.UNSUPPORTED)

        val uninstallRes = appCtrl.execute("app_4", structured(ACTION_UNINSTALL_APP, mapOf("app_query" to "Chrome")))
        assertTrue(uninstallRes.status == ActionExecutionStatus.NEEDS_USER_ACTION || uninstallRes.status == ActionExecutionStatus.UNSUPPORTED)

        val fakeDiag = object : DeviceDiagnosticsProvider {
            override suspend fun captureSnapshot(): DeviceSnapshot = DeviceSnapshot(
                manufacturer = "Google",
                model = "Pixel 9",
                androidRelease = "15",
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                securityPatch = "2026-01-05",
                primaryAbi = "arm64-v8a",
                totalRamMb = 8192L,
                usedRamMb = 3072L,
                availableRamMb = 5120L,
                totalStorageGb = 128.0,
                availableStorageGb = 64.0,
                batteryPercent = 82,
                isCharging = true,
                networkTransport = NetworkTransport.WIFI,
                capturedAtEpochMs = 1_760_000_000_000L,
                isNetworkValidated = true,
            )
            override fun currentNetworkTransport(): NetworkTransport = NetworkTransport.WIFI
        }
        val diagCtrl = AndroidDiagnosticsActionController(fakeDiag, timeProvider)
        val storageRes = diagCtrl.execute("diag_1", structured(ACTION_GET_STORAGE_USAGE))
        assertEquals(ActionExecutionStatus.SUCCESS, storageRes.status)
        assertTrue(storageRes.summary.contains("64.0 GB free"))

        val summaryRes = diagCtrl.execute("diag_2", structured(ACTION_GET_DIAGNOSTICS_SUMMARY))
        assertEquals(ActionExecutionStatus.SUCCESS, summaryRes.status)
        assertTrue(summaryRes.summary.contains("Battery 82%"))

        val a11yCtrl = AndroidAccessibilityController(app, timeProvider)
        assertFalse(a11yCtrl.isServiceEnabled())
        val a11yRes = a11yCtrl.execute("a11y_1", structured(ACTION_ACCESSIBILITY_SCROLL, mapOf("direction" to "down")))
        assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, a11yRes.status)
        assertEquals("ACCESSIBILITY_SERVICE_DISABLED", a11yRes.errorCode)

        val shareCtrl = AndroidScreenSessionController(NoOpScreenShareController(), timeProvider)
        val shareStart = shareCtrl.execute("scr_1", structured(ACTION_START_SCREEN_SHARE))
        assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, shareStart.status)
        assertTrue(shareCtrl.pendingScreenSharePrompt.value)
        val shareStop = shareCtrl.execute("scr_2", structured(ACTION_STOP_SCREEN_SHARE))
        assertEquals(ActionExecutionStatus.SUCCESS, shareStop.status)
        assertFalse(shareCtrl.pendingScreenSharePrompt.value)
    }

    @Test
    fun `FileManagementController authorizes SAF URIs and creates readable ZIP archive`() = runTest {
        val safStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "saf_files.preferences_pb") },
        )
        val fileCtrl = AndroidFileManagementController(app, safStore, json, timeProvider)

        val sourceFile = File(tempFolder.root, "sample_report.txt").apply {
            writeText("TARMS authorized export payload")
        }
        val regResult = fileCtrl.registerUserSelectedUri(Uri.fromFile(sourceFile))
        assertTrue(regResult is AppResult.Success)
        assertEquals(1, fileCtrl.authorizedFilesFlow.first().size)

        val outZip = File(tempFolder.root, "export.zip")
        val zipResult = fileCtrl.createZipFromAuthorizedFiles(Uri.fromFile(outZip))
        assertTrue(zipResult is AppResult.Success)
        assertTrue(outZip.exists() && outZip.length() > 0L)

        ZipInputStream(outZip.inputStream()).use { zis ->
            val entry = zis.nextEntry
            assertEquals("sample_report.txt", entry?.name)
            val content = zis.readBytes().decodeToString()
            assertEquals("TARMS authorized export payload", content)
        }
    }

    @Test
    fun `AndroidActionDispatcher handles owner approval flow and action execution timeout`() = runTest {
        prefs.saveConsent(ConsentRecord(isAccepted = true, acceptedAtEpochMs = 100L))
        val registry = AndroidActionRegistry()
        val vault = FakeVault()
        val validator = CommandValidator(registry, ledger, prefs, vault)

        val slowDiagnostics = object : com.tarms.app.control.controllers.DiagnosticsActionController {
            override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
                if (command.actionId == ACTION_GET_STORAGE_USAGE) {
                    delay(15_000L) // exceeds registry timeout (10_000ms) -> tests timeout guard
                }
                return ActionExecutionResult(commandId, command.actionId, ActionExecutionStatus.SUCCESS, "OK", executedAtEpochMs = 1L)
            }
        }
        val stubSys = object : SystemSettingsController {
            override fun canWriteSystemSettings(): Boolean = true
            override fun hasBluetoothConnectPermission(): Boolean = true
            override fun currentVolumePercent(): Int = 50
            override fun currentBrightnessPercent(): Int = 50
            override suspend fun execute(commandId: String, command: StructuredCommand) =
                ActionExecutionResult(commandId, command.actionId, ActionExecutionStatus.SUCCESS, "Sys OK", executedAtEpochMs = 1L)
        }
        val stubApp = object : AppManagementController {
            override suspend fun execute(commandId: String, command: StructuredCommand) =
                ActionExecutionResult(commandId, command.actionId, ActionExecutionStatus.SUCCESS, "App OK", executedAtEpochMs = 1L)
        }
        val stubA11y = object : AccessibilityController {
            override fun isServiceEnabled(): Boolean = true
            override fun openAccessibilitySettingsIntent(): Intent = Intent()
            override suspend fun execute(commandId: String, command: StructuredCommand) =
                ActionExecutionResult(commandId, command.actionId, ActionExecutionStatus.SUCCESS, "Locked OK", executedAtEpochMs = 1L)
        }

        val dispatcher = AndroidActionDispatcher(
            translator = OnDeviceAiCommandTranslator(),
            registry = registry,
            validator = validator,
            ledger = ledger,
            systemController = stubSys,
            appController = stubApp,
            accessibilityController = stubA11y,
            screenController = AndroidScreenSessionController(NoOpScreenShareController(), timeProvider),
            fileController = AndroidFileManagementController(
                app,
                PreferenceDataStoreFactory.create(
                    scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                    produceFile = { File(tempFolder.root, "disp_saf.preferences_pb") },
                ),
                json,
                timeProvider,
            ),
            diagnosticsController = slowDiagnostics,
            temporalController = noOpTemporalController(),
            temporalContext = com.tarms.app.temporal.TemporalConversationContext(),
            auditLogRepository = DefaultAuditLogRepository(prefs, timeProvider),
            securityValidator = SecurityValidator(),
            timeProvider = timeProvider,
        )

        // Sensitive command queues for owner confirmation and runs after approve
        val pending = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope(
                commandId = "disp_lock_1",
                rawText = "Phone lock koro.",
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
            ),
        )
        assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, pending.status)
        assertEquals("OWNER_CONFIRMATION_REQUIRED", pending.errorCode)
        assertEquals(1, dispatcher.pendingOwnerApprovals.value.size)

        val approved = dispatcher.resolvePendingApproval("disp_lock_1", approve = true)!!
        assertEquals(ActionExecutionStatus.SUCCESS, approved.status)
        assertEquals(0, dispatcher.pendingOwnerApprovals.value.size)

        // Replay of approved commandId is rejected cleanly
        val replay = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope(
                commandId = "disp_lock_1",
                rawText = "Phone lock koro.",
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
            ),
        )
        assertEquals(ActionExecutionStatus.REJECTED, replay.status)
        assertEquals("DUPLICATE_COMMAND_REPLAY", replay.errorCode)

        // Timeout handling
        val timedOut = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope(
                commandId = "disp_timeout_1",
                rawText = "Phone storage check koro.",
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
            ),
        )
        assertEquals(ActionExecutionStatus.FAILED, timedOut.status)
        assertEquals("COMMAND_TIMEOUT", timedOut.errorCode)
    }

    @Test
    fun `TelegramCommandCoordinator polls getUpdates, executes NL command, sends Telegram reply, and advances offset`() = runTest {
        prefs.saveConsent(ConsentRecord(isAccepted = true, acceptedAtEpochMs = 100L))
        prefs.saveTelegramMetadata(
            TelegramConnectionMetadata(
                isConnected = true,
                botId = 12345L,
                botUsername = "tarms_test_bot",
                chatIdMasked = "555•••99",
                mode = TelegramConnectionMode.DIRECT_HTTPS,
                verifiedAtEpochMs = 100L,
            ),
        )
        val vault = FakeVault(TelegramCredentials(botToken = "12345:TEST_TOKEN", chatId = "55500099"))

        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """
                    {
                      "ok": true,
                      "result": [
                        {
                          "update_id": 701,
                          "message": {
                            "message_id": 44,
                            "chat": { "id": 55500099, "type": "private" },
                            "text": "Volume 50% koro."
                          }
                        }
                      ]
                    }
                    """.trimIndent(),
                ),
            )
            server.enqueue(
                MockResponse().setResponseCode(200).setBody(
                    """{"ok": true, "result": {"message_id": 45}}""",
                ),
            )

            val retrofit = Retrofit.Builder()
                .baseUrl(server.url("/"))
                .client(OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build())
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()

            val registry = AndroidActionRegistry()
            val dispatcher = AndroidActionDispatcher(
                translator = OnDeviceAiCommandTranslator(),
                registry = registry,
                validator = CommandValidator(registry, ledger, prefs, vault),
                ledger = ledger,
                systemController = AndroidSystemSettingsController(app, timeProvider),
                appController = AndroidAppManagementController(
                    app,
                    object : AppInventoryProvider {
                        override suspend fun loadLauncherApps(): List<InstalledAppInfo> = emptyList()
                    },
                    timeProvider,
                ),
                accessibilityController = AndroidAccessibilityController(app, timeProvider),
                screenController = AndroidScreenSessionController(NoOpScreenShareController(), timeProvider),
                fileController = AndroidFileManagementController(
                    app,
                    PreferenceDataStoreFactory.create(
                        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
                        produceFile = { File(tempFolder.root, "tg_saf.preferences_pb") },
                    ),
                    json,
                    timeProvider,
                ),
                diagnosticsController = AndroidDiagnosticsActionController(
                    object : DeviceDiagnosticsProvider {
                        override suspend fun captureSnapshot(): DeviceSnapshot = error("unused")
                        override fun currentNetworkTransport(): NetworkTransport = NetworkTransport.WIFI
                    },
                    timeProvider,
                ),
                auditLogRepository = DefaultAuditLogRepository(prefs, timeProvider),
                temporalController = noOpTemporalController(),
                temporalContext = com.tarms.app.temporal.TemporalConversationContext(),
                securityValidator = SecurityValidator(),
                timeProvider = timeProvider,
            )

            val tgRepo = object : TelegramConnectionRepository {
                override val connectionState: Flow<TelegramConnectionStatus> =
                    MutableStateFlow(TelegramConnectionStatus.Disconnected())
                override suspend fun initializeFromStorage(): TelegramConnectionStatus =
                    TelegramConnectionStatus.Disconnected()
                override suspend fun connect(rawBotToken: String, rawChatId: String) =
                    AppResult.Failure("NA", "NA")
                override suspend fun verifyActiveConnection() = AppResult.Failure("NA", "NA")
                override suspend fun disconnect(reason: String) = Unit
            }

            val advProxy = Proxy.newProxyInstance(
                AdvancedManagementRepository::class.java.classLoader,
                arrayOf(AdvancedManagementRepository::class.java),
            ) { _, _, _ -> AppResult.Success(Unit) } as AdvancedManagementRepository

            val coordinator = TelegramCommandCoordinator(
                telegramConnectionRepository = tgRepo,
                telegramVault = vault,
                telegramBotApi = retrofit.create(TelegramBotApi::class.java),
                backendDeliveredCommandBus = BackendDeliveredCommandBus(),
                advancedManagementRepository = advProxy,
                actionDispatcher = dispatcher,
                ledger = ledger,
                securityValidator = SecurityValidator(),
            ).apply {
                telegramApiBaseUrl = server.url("/").toString().trimEnd('/')
            }

            val processed = coordinator.pollDirectTelegramOnce()
            assertEquals(1, processed)
            assertEquals(702L, ledger.getLastTelegramUpdateOffset())

            val getUpdatesReq = server.takeRequest(2, TimeUnit.SECONDS)!!
            assertTrue(getUpdatesReq.path!!.contains("getUpdates"))

            val sendMsgReq = server.takeRequest(2, TimeUnit.SECONDS)!!
            assertTrue(sendMsgReq.path!!.contains("sendMessage"))
            val sentBody = sendMsgReq.body.readUtf8()
            assertTrue(sentBody.contains("SET_VOLUME"))
            assertTrue(sentBody.contains("SUCCESS"))
        } finally {
            server.shutdown()
        }
    }

    private fun noOpTemporalController(): com.tarms.app.temporal.TemporalActionController =
        object : com.tarms.app.temporal.TemporalActionController {
            override val activeTimersFlow = kotlinx.coroutines.flow.MutableStateFlow<List<com.tarms.app.temporal.TemporalTimerRecord>>(emptyList())
            override val activeRemindersFlow = kotlinx.coroutines.flow.MutableStateFlow<List<com.tarms.app.temporal.TemporalReminderRecord>>(emptyList())
            override val pendingFollowUpFlow = kotlinx.coroutines.flow.MutableStateFlow<com.tarms.app.temporal.PendingTemporalFollowUp?>(null)
            override suspend fun execute(commandId: String, command: StructuredCommand) =
                ActionExecutionResult(commandId, command.actionId, ActionExecutionStatus.SUCCESS, "Temporal OK", executedAtEpochMs = 1L)
            override suspend fun cancelTimerById(id: String) =
                ActionExecutionResult(id, "CANCEL_TIMER", ActionExecutionStatus.SUCCESS, "Cancelled", executedAtEpochMs = 1L)
            override suspend fun cancelReminderById(id: String) =
                ActionExecutionResult(id, "CANCEL_REMINDER", ActionExecutionStatus.SUCCESS, "Cancelled", executedAtEpochMs = 1L)
            override suspend fun rescheduleAllActive(): Int = 0
            override fun hasNotificationPermission(): Boolean = true
        }
}
