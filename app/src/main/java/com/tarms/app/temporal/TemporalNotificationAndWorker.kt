package com.tarms.app.temporal

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tarms.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

object TemporalNotificationHelper {
    const val CHANNEL_ID = "tarms_temporal_alerts"
    const val CHANNEL_NAME = "Timers & Reminders"
    const val CHANNEL_DESC = "Notifications delivered when T.A.R.M.S. timers or reminders fire."

    fun hasNotificationPermission(context: Context): Boolean {
        val permGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return permGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
                    description = CHANNEL_DESC
                },
            )
        }
    }

    /**
     * Posts a notification only when OS notification permission is granted.
     * Returns true iff actually handed to NotificationManagerCompat.
     */
    fun postAlert(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

interface TemporalScheduler {
    fun scheduleReminder(record: TemporalReminderRecord, nowEpochMs: Long)
    fun cancelReminder(id: String)
    fun scheduleTimer(record: TemporalTimerRecord, nowEpochMs: Long)
    fun cancelTimer(id: String)
    fun hasNotificationPermission(): Boolean
}

@Singleton
class WorkManagerTemporalScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : TemporalScheduler {

    override fun scheduleReminder(record: TemporalReminderRecord, nowEpochMs: Long) {
        val delayMs = (record.triggerAtEpochMs - nowEpochMs).coerceAtLeast(0L)
        val data = Data.Builder()
            .putString(TemporalWorkerKeys.KEY_ITEM_ID, record.id)
            .build()
        val request = OneTimeWorkRequestBuilder<TemporalReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(TAG_REMINDER)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueReminderWorkName(record.id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override fun cancelReminder(id: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueReminderWorkName(id))
    }

    override fun scheduleTimer(record: TemporalTimerRecord, nowEpochMs: Long) {
        val delayMs = (record.endsAtEpochMs - nowEpochMs).coerceAtLeast(0L)
        val data = Data.Builder()
            .putString(TemporalWorkerKeys.KEY_ITEM_ID, record.id)
            .build()
        val request = OneTimeWorkRequestBuilder<TemporalTimerWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(TAG_TIMER)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueTimerWorkName(record.id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override fun cancelTimer(id: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueTimerWorkName(id))
    }

    override fun hasNotificationPermission(): Boolean =
        TemporalNotificationHelper.hasNotificationPermission(context)

    companion object {
        const val TAG_REMINDER = "tarms_temporal_reminder"
        const val TAG_TIMER = "tarms_temporal_timer"
        fun uniqueReminderWorkName(id: String): String = "tarms_reminder_$id"
        fun uniqueTimerWorkName(id: String): String = "tarms_timer_$id"
    }
}

object TemporalWorkerKeys {
    const val KEY_ITEM_ID = "item_id"
}

/**
 * Pure DST-aware next-occurrence calculation for recurring reminders.
 */
object TemporalRecurrenceCalculator {
    fun computeNextOccurrence(
        record: TemporalReminderRecord,
        nowEpochMs: Long,
        zoneOverride: ZoneId? = null,
    ): Long? {
        if (record.recurrence == TemporalRecurrence.NONE) return null
        val zone = zoneOverride ?: runCatching { ZoneId.of(record.zoneId) }.getOrElse { ZoneId.systemDefault() }
        val nowZdt = Instant.ofEpochMilli(nowEpochMs).atZone(zone)
        val baseTime = LocalTime.of(record.hour.coerceIn(0, 23), record.minute.coerceIn(0, 59))
        var candidate = ZonedDateTime.of(
            Instant.ofEpochMilli(record.triggerAtEpochMs).atZone(zone).toLocalDate(),
            baseTime,
            zone,
        )

        var safety = 0
        while (!candidate.toInstant().toEpochMilli().let { it > nowEpochMs } && safety < 500) {
            safety++
            candidate = when (record.recurrence) {
                TemporalRecurrence.DAILY -> candidate.plusDays(1)
                TemporalRecurrence.CUSTOM_INTERVAL_DAYS -> candidate.plusDays((record.recurrenceIntervalDays ?: 1).coerceIn(1, 365).toLong())
                TemporalRecurrence.MONTHLY -> candidate.plusMonths(1)
                TemporalRecurrence.WEEKDAYS -> {
                    var next = candidate.plusDays(1)
                    while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                        next = next.plusDays(1)
                    }
                    next
                }
                TemporalRecurrence.WEEKLY -> {
                    val allowedDays = record.recurrenceDaysOfWeek.toSet()
                    if (allowedDays.isEmpty()) {
                        candidate.plusWeeks(1)
                    } else {
                        var next = candidate.plusDays(1)
                        var dayTries = 0
                        while (next.dayOfWeek.value !in allowedDays && dayTries < 8) {
                            next = next.plusDays(1)
                            dayTries++
                        }
                        next
                    }
                }
                TemporalRecurrence.NONE -> return null
            }
            candidate = ZonedDateTime.of(candidate.toLocalDate(), baseTime, zone)
        }
        return if (candidate.isAfter(nowZdt)) candidate.toInstant().toEpochMilli() else null
    }

    /**
     * Recomputes the next trigger after device timezone or clock change.
     */
    fun recomputeForClockOrZoneChange(
        record: TemporalReminderRecord,
        nowEpochMs: Long,
        activeZone: ZoneId,
    ): Long? {
        val originalZone = runCatching { ZoneId.of(record.zoneId) }.getOrElse { activeZone }
        val localDate = Instant.ofEpochMilli(record.triggerAtEpochMs).atZone(originalZone).toLocalDate()
        val adjusted = ZonedDateTime.of(localDate, LocalTime.of(record.hour.coerceIn(0, 23), record.minute.coerceIn(0, 59)), activeZone)
        val adjustedMs = adjusted.toInstant().toEpochMilli()
        return if (adjustedMs > nowEpochMs) {
            adjustedMs
        } else {
            computeNextOccurrence(record, nowEpochMs, activeZone)
        }
    }
}

class TemporalReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(TemporalWorkerKeys.KEY_ITEM_ID) ?: return Result.failure()
        val store = TemporalStoreFactory.create(applicationContext)
        val record = store.findReminderById(id) ?: return Result.success()
        if (record.status == ReminderStatus.CANCELLED) return Result.success()

        val now = System.currentTimeMillis()
        val notified = TemporalNotificationHelper.postAlert(
            context = applicationContext,
            notificationId = id.hashCode(),
            title = "Reminder: ${record.label.ifBlank { "Scheduled Reminder" }}",
            body = "${record.label.ifBlank { "Reminder" }} (delivered via WorkManager; timing may vary under OS battery optimization).",
        )

        if (record.recurrence != TemporalRecurrence.NONE) {
            val nextMs = TemporalRecurrenceCalculator.computeNextOccurrence(record, now)
            if (nextMs != null) {
                val nextStatus = if (notified || TemporalNotificationHelper.hasNotificationPermission(applicationContext)) {
                    ReminderStatus.SCHEDULED
                } else {
                    ReminderStatus.NEEDS_NOTIFICATION_PERMISSION
                }
                val updated = store.updateReminderStatus(
                    id = record.id,
                    status = nextStatus,
                    nextTriggerAtEpochMs = nextMs,
                    lastFiredAtEpochMs = now,
                )
                if (updated != null) {
                    WorkManagerTemporalScheduler(applicationContext).scheduleReminder(updated, now)
                }
                return Result.success()
            }
        }

        store.updateReminderStatus(
            id = record.id,
            status = if (notified) ReminderStatus.FIRED else ReminderStatus.NEEDS_NOTIFICATION_PERMISSION,
            lastFiredAtEpochMs = now,
        )
        return Result.success()
    }
}

class TemporalTimerWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(TemporalWorkerKeys.KEY_ITEM_ID) ?: return Result.failure()
        val store = TemporalStoreFactory.create(applicationContext)
        val record = store.findTimerById(id) ?: return Result.success()
        if (record.status != TimerStatus.ACTIVE) return Result.success()

        TemporalNotificationHelper.postAlert(
            context = applicationContext,
            notificationId = id.hashCode(),
            title = "Timer Complete: ${record.label.ifBlank { "Timer" }}",
            body = "Your ${record.durationSeconds}s timer has finished (WorkManager background timing).",
        )
        store.completeTimer(id)
        return Result.success()
    }
}

/**
 * Restores persisted reminders and active timers after reboot, timezone change, or manual time change.
 */
class TemporalSystemEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED
        ) {
            return
        }
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                reschedulePersistedItems(
                    store = TemporalStoreFactory.create(appContext),
                    scheduler = WorkManagerTemporalScheduler(appContext),
                    nowEpochMs = System.currentTimeMillis(),
                    activeZone = ZoneId.systemDefault(),
                    action = action,
                )
                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    runCatching {
                        val entryPoint = dagger.hilt.android.EntryPointAccessors.fromApplication(
                            appContext,
                            com.tarms.app.work.TelegramAvailabilityRecoveryWorker.RecoveryEntryPoint::class.java,
                        )
                        val repo = entryPoint.telegramConnectionRepository()
                        val status = repo.initializeFromStorage()
                        if (status is com.tarms.app.domain.model.TelegramConnectionStatus.Connected) {
                            com.tarms.app.work.TarmsWorkScheduler(appContext).updateTelegramRecoverySchedule(true)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        internal suspend fun reschedulePersistedItems(
            store: TemporalStore,
            scheduler: TemporalScheduler,
            nowEpochMs: Long,
            activeZone: ZoneId,
            action: String,
        ): Int {
            var rescheduled = 0
            val reminders = store.getAllReminders().filter {
                it.status == ReminderStatus.SCHEDULED || it.status == ReminderStatus.NEEDS_NOTIFICATION_PERMISSION
            }
            for (r in reminders) {
                val targetMs = if (action == Intent.ACTION_TIMEZONE_CHANGED || action == Intent.ACTION_TIME_CHANGED) {
                    TemporalRecurrenceCalculator.recomputeForClockOrZoneChange(r, nowEpochMs, activeZone)
                } else {
                    if (r.triggerAtEpochMs > nowEpochMs) r.triggerAtEpochMs
                    else TemporalRecurrenceCalculator.computeNextOccurrence(r, nowEpochMs, activeZone)
                }
                if (targetMs != null) {
                    val status = if (scheduler.hasNotificationPermission()) {
                        ReminderStatus.SCHEDULED
                    } else {
                        ReminderStatus.NEEDS_NOTIFICATION_PERMISSION
                    }
                    val updated = store.updateReminderStatus(
                        id = r.id,
                        status = status,
                        nextTriggerAtEpochMs = targetMs,
                    ) ?: r.copy(status = status, triggerAtEpochMs = targetMs)
                    scheduler.scheduleReminder(updated, nowEpochMs)
                    rescheduled++
                }
            }

            val timers = store.getAllTimers().filter { it.status == TimerStatus.ACTIVE }
            for (t in timers) {
                if (t.endsAtEpochMs > nowEpochMs) {
                    scheduler.scheduleTimer(t, nowEpochMs)
                    rescheduled++
                } else {
                    store.completeTimer(t.id)
                }
            }
            return rescheduled
        }
    }
}
