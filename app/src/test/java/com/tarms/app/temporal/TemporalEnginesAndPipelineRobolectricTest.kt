package com.tarms.app.temporal

import android.app.Application
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.tarms.app.control.controllers.AccessibilityController
import com.tarms.app.control.controllers.AppManagementController
import com.tarms.app.control.controllers.DiagnosticsActionController
import com.tarms.app.control.controllers.FileManagementController
import com.tarms.app.control.controllers.ScreenSessionController
import com.tarms.app.control.controllers.SystemSettingsController
import com.tarms.app.control.dispatch.AndroidActionDispatcher
import com.tarms.app.control.dispatch.NaturalLanguageCommandEnvelope
import com.tarms.app.control.ledger.CommandExecutionLedger
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.control.registry.AndroidActionRegistry
import com.tarms.app.control.registry.CommandOrigin
import com.tarms.app.control.validation.CommandValidator
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.data.preferences.TarmsPreferencesDataSource
import com.tarms.app.data.repository.DefaultAuditLogRepository
import com.tarms.app.domain.model.ConsentRecord
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator
import com.tarms.app.security.validation.SecurityValidator
import com.tarms.app.security.vault.TelegramCredentialVault
import com.tarms.app.security.vault.TelegramCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.lang.reflect.Proxy
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TemporalEnginesAndPipelineRobolectricTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var app: Application
    private lateinit var prefs: TarmsPreferencesDataSource
    private lateinit var store: TemporalStore
    private lateinit var ledger: CommandExecutionLedger
    private lateinit var fakeLauncher: FakeTemporalLauncher
    private lateinit var fakeScheduler: FakeTemporalScheduler
    private lateinit var temporalContext: TemporalConversationContext
    private lateinit var controller: AndroidTemporalActionController
    private lateinit var dispatcher: AndroidActionDispatcher

    private val dhakaZone = ZoneId.of("Asia/Dhaka")
    private val fixedClock = object : TimeProvider {
        var currentMs = ZonedDateTime.of(2026, 4, 8, 10, 0, 0, 0, dhakaZone).toInstant().toEpochMilli()
        override fun nowEpochMs(): Long = currentMs
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "temporal_pipeline_${System.nanoTime()}.preferences_pb") },
        )
        val ledgerStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "temporal_ledger_${System.nanoTime()}.preferences_pb") },
        )
        val temporalDataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
            produceFile = { File(tempFolder.root, "temporal_items_${System.nanoTime()}.preferences_pb") },
        )
        prefs = TarmsPreferencesDataSource(dataStore, json)
        store = TemporalStore(temporalDataStore, json)
        ledger = CommandExecutionLedger(ledgerStore, json)
        fakeLauncher = FakeTemporalLauncher()
        fakeScheduler = FakeTemporalScheduler(notifPermGranted = true)
        temporalContext = TemporalConversationContext()

        controller = AndroidTemporalActionController(
            interpreter = TemporalInterpreter { dhakaZone },
            store = store,
            launcher = fakeLauncher,
            scheduler = fakeScheduler,
            conversationContext = temporalContext,
            timeProvider = fixedClock,
        )

        val registry = AndroidActionRegistry()
        val validator = CommandValidator(registry, ledger, prefs, FakeVault())
        dispatcher = AndroidActionDispatcher(
            translator = OnDeviceAiCommandTranslator(),
            registry = registry,
            validator = validator,
            ledger = ledger,
            systemController = noOpProxy<SystemSettingsController>(),
            appController = noOpProxy<AppManagementController>(),
            accessibilityController = noOpProxy<AccessibilityController>(),
            screenController = noOpProxy<ScreenSessionController>(),
            fileController = noOpProxy<FileManagementController>(),
            diagnosticsController = noOpProxy<DiagnosticsActionController>(),
            temporalController = controller,
            temporalContext = temporalContext,
            auditLogRepository = DefaultAuditLogRepository(prefs, fixedClock),
            securityValidator = SecurityValidator(),
            timeProvider = fixedClock,
        )

        runBlocking {
            store.clearAll()
            prefs.saveConsent(ConsentRecord(isAccepted = true, acceptedAtEpochMs = fixedClock.currentMs))
        }
    }

    @Test
    fun `AlarmClock and CalendarContract intents are built faithfully and never claim saved`() {
        val androidLauncher = AndroidTemporalAlarmAndCalendarLauncher(app)
        val parsed = ParsedTemporalExpression(
            actionType = TemporalActionType.ALARM,
            isoDate = "2026-04-09",
            hour24 = 7,
            minute = 30,
            recurrence = TemporalRecurrence.WEEKDAYS,
            zoneId = "Asia/Dhaka",
            label = "Wake up",
        )
        val alarmIntent = androidLauncher.buildSetAlarmIntent(parsed)
        assertEquals(AlarmClock.ACTION_SET_ALARM, alarmIntent.action)
        assertEquals(7, alarmIntent.getIntExtra(AlarmClock.EXTRA_HOUR, -1))
        assertEquals(30, alarmIntent.getIntExtra(AlarmClock.EXTRA_MINUTES, -1))
        assertFalse(alarmIntent.getBooleanExtra(AlarmClock.EXTRA_SKIP_UI, true))
        assertEquals("Wake up", alarmIntent.getStringExtra(AlarmClock.EXTRA_MESSAGE))
        assertEquals(5, alarmIntent.getIntegerArrayListExtra(AlarmClock.EXTRA_DAYS)?.size)

        val calIntent = androidLauncher.buildCalendarInsertIntent(
            parsed = parsed.copy(actionType = TemporalActionType.CALENDAR_EVENT, location = "Room A"),
            beginEpochMs = fixedClock.currentMs + 3_600_000L,
            endEpochMs = fixedClock.currentMs + 7_200_000L,
        )
        assertEquals(Intent.ACTION_INSERT, calIntent.action)
        assertEquals(CalendarContract.Events.CONTENT_URI, calIntent.data)
        assertEquals("Room A", calIntent.getStringExtra(CalendarContract.Events.EVENT_LOCATION))
        assertEquals("FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR", calIntent.getStringExtra(CalendarContract.Events.RRULE))
    }

    @Test
    fun `missing Clock app returns UNSUPPORTED honestly`() = runTest(UnconfinedTestDispatcher()) {
        fakeLauncher.alarmShouldSucceed = false
        val first = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope(
                commandId = "alm_unavail_1",
                rawText = "Set alarm for tomorrow at 8:00 AM",
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
            ),
        )
        assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, first.status)
        assertEquals("OWNER_CONFIRMATION_REQUIRED", first.errorCode)

        val confirmed = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope(
                commandId = "alm_unavail_2",
                rawText = "yes",
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
            ),
        )
        assertEquals(ActionExecutionStatus.UNSUPPORTED, confirmed.status)
        assertEquals("CLOCK_APP_UNAVAILABLE", confirmed.errorCode)
    }

    @Test
    fun `multi-turn Bangla alarm confirmation flow and multi-turn reminder clarification flow work end-to-end`() =
        runBlocking {
            // 1) Alarm confirmation flow: "আগামীকাল সকাল ৮টায় অ্যালার্ম দাও।" -> "হ্যাঁ।"
            val alarmAsk = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "bn_alarm_1",
                    rawText = "আগামীকাল সকাল ৮টায় অ্যালার্ম দাও।",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals("OWNER_CONFIRMATION_REQUIRED", alarmAsk.errorCode)
            assertEquals(0, fakeLauncher.alarmLaunchCount)

            val alarmConfirmed = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "bn_alarm_2",
                    rawText = "হ্যাঁ।",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals(1, fakeLauncher.alarmLaunchCount)
            assertEquals(ActionExecutionStatus.NEEDS_USER_ACTION, alarmConfirmed.status)
            assertTrue(alarmConfirmed.summary.contains("Not confirmed saved", ignoreCase = true))

            // 2) Reminder clarification flow: "শুক্রবার একটা reminder দাও।" -> "সকাল ৯টা"
            val remAsk = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "bn_rem_1",
                    rawText = "শুক্রবার একটা reminder দাও।",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals("TEMPORAL_CLARIFICATION_REQUIRED", remAsk.errorCode)
            assertNotNull(temporalContext.pendingFollowUpFlow.value)

            val remCreated = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "bn_rem_2",
                    rawText = "সকাল ৯টা",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals("Expected SUCCESS, got ${remCreated.errorCode}: ${remCreated.summary}", ActionExecutionStatus.SUCCESS, remCreated.status)
            assertTrue(remCreated.summary.contains("WorkManager", ignoreCase = true))
            assertEquals(1, fakeScheduler.scheduledReminders.size)
            assertEquals(1, store.activeRemindersFlow.first().size)
        }

    @Test
    fun `timer create, list, cancel, duplicate prevention, and notification denial honesty work`() =
        runBlocking {
            // Create timer with denied notification permission -> honest NEEDS_USER_ACTION
            fakeScheduler.notifPermGranted = false
            val tmrDenied = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "tmr_1",
                    rawText = "Set a timer for 10 minutes",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals("Expected NEEDS_USER_ACTION, got ${tmrDenied.errorCode}: ${tmrDenied.summary}", ActionExecutionStatus.NEEDS_USER_ACTION, tmrDenied.status)
            assertTrue(tmrDenied.summary.contains("notification permission is denied", ignoreCase = true))

            // List & Cancel timer
            val listRes = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "tmr_list_1",
                    rawText = "List active timers",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals(ActionExecutionStatus.SUCCESS, listRes.status)
            assertTrue(listRes.summary.contains("10m"))

            val cancelRes = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "tmr_cancel_1",
                    rawText = "Cancel timer",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals(ActionExecutionStatus.SUCCESS, cancelRes.status)
            assertEquals(0, store.activeTimersFlow.first().size)
            assertEquals(1, fakeScheduler.cancelledTimers.size)

            // Duplicate reminder prevention
            fakeScheduler.notifPermGranted = true
            val rem1 = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "dup_rem_1",
                    rawText = "Remind me tomorrow at 9:00 AM to check email",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals(ActionExecutionStatus.SUCCESS, rem1.status)

            val rem2 = dispatcher.processNaturalLanguage(
                NaturalLanguageCommandEnvelope(
                    commandId = "dup_rem_2",
                    rawText = "Remind me tomorrow at 9:00 AM to check email",
                    origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
                ),
            )
            assertEquals(ActionExecutionStatus.REJECTED, rem2.status)
            assertEquals("DUPLICATE_REMINDER", rem2.errorCode)
        }

    @Test
    fun `calendar duplicate guard blocks rapid duplicate insert intents`() = runBlocking {
        dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope("cal_1", "Schedule meeting tomorrow at 3:00 PM", CommandOrigin.IN_APP_OWNER_CONSOLE),
        )
        val calRes = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope("cal_1_yes", "yes", CommandOrigin.IN_APP_OWNER_CONSOLE),
        )
        assertEquals("Expected calendar launch, got ${calRes.errorCode}: ${calRes.summary}", 1, fakeLauncher.calendarLaunchCount)

        dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope("cal_2", "Schedule meeting tomorrow at 3:00 PM", CommandOrigin.IN_APP_OWNER_CONSOLE),
        )
        val dup = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope("cal_2_yes", "yes", CommandOrigin.IN_APP_OWNER_CONSOLE),
        )
        assertEquals(ActionExecutionStatus.REJECTED, dup.status)
        assertEquals("DUPLICATE_CALENDAR_EVENT", dup.errorCode)
        assertEquals(1, fakeLauncher.calendarLaunchCount)
    }

    @Test
    fun `boot and timezone recovery reschedules persisted active reminders and timers`() = runTest(UnconfinedTestDispatcher()) {
        val futureMs = fixedClock.currentMs + 3_600_000L
        store.saveReminder(
            TemporalReminderRecord(
                id = "boot_rem_1",
                label = "Standup",
                triggerAtEpochMs = futureMs,
                zoneId = "Asia/Dhaka",
                hour = 11,
                minute = 0,
                recurrence = TemporalRecurrence.DAILY,
                createdAtEpochMs = fixedClock.currentMs,
                dedupKey = "standup|boot",
            ),
        )
        store.saveTimer(
            TemporalTimerRecord(
                id = "boot_tmr_1",
                label = "Oven",
                durationSeconds = 600L,
                startedAtEpochMs = fixedClock.currentMs,
                endsAtEpochMs = fixedClock.currentMs + 600_000L,
            ),
        )

        val count = TemporalSystemEventReceiver.reschedulePersistedItems(
            store = store,
            scheduler = fakeScheduler,
            nowEpochMs = fixedClock.currentMs,
            activeZone = ZoneId.of("America/New_York"),
            action = Intent.ACTION_TIMEZONE_CHANGED,
        )
        assertEquals(2, count)
        assertTrue(fakeScheduler.scheduledReminders.contains("boot_rem_1"))
        assertTrue(fakeScheduler.scheduledTimers.contains("boot_tmr_1"))
    }

    @Test
    fun `consent gate blocks temporal commands when owner consent is not accepted`() = runTest(UnconfinedTestDispatcher()) {
        runBlocking {
            prefs.saveConsent(ConsentRecord(isAccepted = false, acceptedAtEpochMs = 0L))
        }
        val res = dispatcher.processNaturalLanguage(
            NaturalLanguageCommandEnvelope(
                commandId = "blocked_tmr_1",
                rawText = "Set a timer for 5 minutes",
                origin = CommandOrigin.IN_APP_OWNER_CONSOLE,
            ),
        )
        assertEquals(ActionExecutionStatus.REJECTED, res.status)
        assertEquals("OWNER_CONSENT_REQUIRED", res.errorCode)
        assertEquals(0, fakeScheduler.scheduledTimers.size)
    }

    private class FakeTemporalLauncher : TemporalAlarmAndCalendarLauncher {
        var alarmLaunchCount = 0
        var calendarLaunchCount = 0
        var alarmShouldSucceed = true
        var calendarShouldSucceed = true

        override fun buildSetAlarmIntent(parsed: ParsedTemporalExpression): Intent = Intent(AlarmClock.ACTION_SET_ALARM)
        override fun buildSetTimerIntent(durationSeconds: Long, label: String): Intent = Intent(AlarmClock.ACTION_SET_TIMER)
        override fun buildCalendarInsertIntent(parsed: ParsedTemporalExpression, beginEpochMs: Long, endEpochMs: Long): Intent =
            Intent(Intent.ACTION_INSERT)

        override fun launchAlarmIntent(parsed: ParsedTemporalExpression): TemporalIntentLaunchOutcome {
            alarmLaunchCount++
            return if (alarmShouldSucceed) {
                TemporalIntentLaunchOutcome(
                    launched = true,
                    message = "Opened Clock app. Not confirmed saved until you save it inside the Clock app.",
                )
            } else {
                TemporalIntentLaunchOutcome(
                    launched = false,
                    errorCode = "CLOCK_APP_UNAVAILABLE",
                    message = "No compatible Clock app found.",
                )
            }
        }

        override fun launchCalendarIntent(
            parsed: ParsedTemporalExpression,
            beginEpochMs: Long,
            endEpochMs: Long,
        ): TemporalIntentLaunchOutcome {
            calendarLaunchCount++
            return if (calendarShouldSucceed) {
                TemporalIntentLaunchOutcome(
                    launched = true,
                    message = "Opened Calendar app. Not saved until you tap Save.",
                )
            } else {
                TemporalIntentLaunchOutcome(
                    launched = false,
                    errorCode = "CALENDAR_APP_UNAVAILABLE",
                    message = "No compatible Calendar app found.",
                )
            }
        }
    }

    private class FakeTemporalScheduler(var notifPermGranted: Boolean) : TemporalScheduler {
        val scheduledReminders = mutableListOf<String>()
        val cancelledReminders = mutableListOf<String>()
        val scheduledTimers = mutableListOf<String>()
        val cancelledTimers = mutableListOf<String>()

        override fun scheduleReminder(record: TemporalReminderRecord, nowEpochMs: Long) {
            scheduledReminders.add(record.id)
        }

        override fun cancelReminder(id: String) {
            cancelledReminders.add(id)
        }

        override fun scheduleTimer(record: TemporalTimerRecord, nowEpochMs: Long) {
            scheduledTimers.add(record.id)
        }

        override fun cancelTimer(id: String) {
            cancelledTimers.add(id)
        }

        override fun hasNotificationPermission(): Boolean = notifPermGranted
    }

    private class FakeVault(var creds: TelegramCredentials? = null) : TelegramCredentialVault {
        override fun save(credentials: TelegramCredentials) { creds = credentials }
        override fun load(): TelegramCredentials? = creds
        override fun hasCredentials(): Boolean = creds != null
        override fun clear() { creds = null }
    }

    @Suppress("UNCHECKED_CAST")
    private inline fun <reified T> noOpProxy(): T = Proxy.newProxyInstance(
        T::class.java.classLoader,
        arrayOf(T::class.java),
    ) { _, _, _ -> null } as T
}
