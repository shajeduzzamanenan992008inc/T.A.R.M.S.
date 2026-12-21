package com.tarms.app.temporal

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.CalendarContract
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class TemporalIntentLaunchOutcome(
    val launched: Boolean,
    val errorCode: String? = null,
    val message: String,
    val intent: Intent? = null,
)

/**
 * Launches official Android Clock and Calendar apps using explicit user-visible intents.
 * Never skips system UI or claims an alarm/event was saved merely because an intent launched.
 */
interface TemporalAlarmAndCalendarLauncher {
    fun buildSetAlarmIntent(parsed: ParsedTemporalExpression): Intent
    fun buildSetTimerIntent(durationSeconds: Long, label: String): Intent
    fun buildCalendarInsertIntent(
        parsed: ParsedTemporalExpression,
        beginEpochMs: Long,
        endEpochMs: Long,
    ): Intent

    fun launchAlarmIntent(parsed: ParsedTemporalExpression): TemporalIntentLaunchOutcome
    fun launchCalendarIntent(
        parsed: ParsedTemporalExpression,
        beginEpochMs: Long,
        endEpochMs: Long,
    ): TemporalIntentLaunchOutcome
}

@Singleton
class AndroidTemporalAlarmAndCalendarLauncher @Inject constructor(
    @ApplicationContext private val context: Context,
) : TemporalAlarmAndCalendarLauncher {

    override fun buildSetAlarmIntent(parsed: ParsedTemporalExpression): Intent {
        val hour = (parsed.hour24 ?: 0).coerceIn(0, 23)
        val minute = (parsed.minute ?: 0).coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            if (parsed.label.isNotBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, parsed.label.take(80))
            }
            val alarmDays = mapRecurrenceToAlarmDays(parsed.recurrence, parsed.recurrenceDaysOfWeek)
            if (alarmDays.isNotEmpty()) {
                putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, ArrayList(alarmDays))
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return intent
    }

    override fun buildSetTimerIntent(durationSeconds: Long, label: String): Intent =
        Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, durationSeconds.coerceIn(1L, 86_400L).toInt())
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            if (label.isNotBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, label.take(80))
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    override fun buildCalendarInsertIntent(
        parsed: ParsedTemporalExpression,
        beginEpochMs: Long,
        endEpochMs: Long,
    ): Intent {
        val safeEnd = if (endEpochMs > beginEpochMs) endEpochMs else beginEpochMs + 3_600_000L
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, parsed.label.ifBlank { "Calendar Event" }.take(120))
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginEpochMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, safeEnd)
            putExtra(CalendarContract.Events.EVENT_TIMEZONE, parsed.zoneId)
            if (parsed.description.isNotBlank()) {
                putExtra(CalendarContract.Events.DESCRIPTION, parsed.description.take(500))
            }
            if (parsed.location.isNotBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, parsed.location.take(120))
            }
            buildRRule(parsed)?.let { rrule ->
                putExtra(CalendarContract.Events.RRULE, rrule)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    override fun launchAlarmIntent(parsed: ParsedTemporalExpression): TemporalIntentLaunchOutcome {
        val intent = buildSetAlarmIntent(parsed)
        val resolved = intent.resolveActivity(context.packageManager)
            ?: return TemporalIntentLaunchOutcome(
                launched = false,
                errorCode = "CLOCK_APP_UNAVAILABLE",
                message = "No compatible Clock app was found to handle SET_ALARM on this device.",
                intent = intent,
            )
        return try {
            context.startActivity(intent)
            TemporalIntentLaunchOutcome(
                launched = true,
                message = "Opened Clock app (${resolved.packageName}) to review and save the alarm. Not confirmed saved until you save it inside the Clock app.",
                intent = intent,
            )
        } catch (ex: Exception) {
            TemporalIntentLaunchOutcome(
                launched = false,
                errorCode = "CLOCK_LAUNCH_FAILED",
                message = "Unable to open Clock app: ${ex.message ?: "unknown error"}.",
                intent = intent,
            )
        }
    }

    override fun launchCalendarIntent(
        parsed: ParsedTemporalExpression,
        beginEpochMs: Long,
        endEpochMs: Long,
    ): TemporalIntentLaunchOutcome {
        val intent = buildCalendarInsertIntent(parsed, beginEpochMs, endEpochMs)
        val resolved = intent.resolveActivity(context.packageManager)
            ?: return TemporalIntentLaunchOutcome(
                launched = false,
                errorCode = "CALENDAR_APP_UNAVAILABLE",
                message = "No compatible Calendar app was found to create an event on this device.",
                intent = intent,
            )
        return try {
            context.startActivity(intent)
            TemporalIntentLaunchOutcome(
                launched = true,
                message = "Opened Calendar app (${resolved.packageName}) with pre-filled event details. Not saved until you tap Save in Calendar.",
                intent = intent,
            )
        } catch (ex: Exception) {
            TemporalIntentLaunchOutcome(
                launched = false,
                errorCode = "CALENDAR_LAUNCH_FAILED",
                message = "Unable to open Calendar app: ${ex.message ?: "unknown error"}.",
                intent = intent,
            )
        }
    }

    companion object {
        fun mapRecurrenceToAlarmDays(
            recurrence: TemporalRecurrence,
            isoDays: Set<Int>,
        ): List<Int> = when (recurrence) {
            TemporalRecurrence.DAILY -> listOf(
                Calendar.SUNDAY,
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY,
                Calendar.SATURDAY,
            )
            TemporalRecurrence.WEEKDAYS -> listOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY,
            )
            TemporalRecurrence.WEEKLY -> isoDays.mapNotNull { isoToCalendarDay(it) }.sorted()
            else -> emptyList()
        }

        fun buildRRule(parsed: ParsedTemporalExpression): String? = when (parsed.recurrence) {
            TemporalRecurrence.NONE -> null
            TemporalRecurrence.DAILY -> "FREQ=DAILY"
            TemporalRecurrence.MONTHLY -> "FREQ=MONTHLY"
            TemporalRecurrence.WEEKDAYS -> "FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR"
            TemporalRecurrence.CUSTOM_INTERVAL_DAYS -> {
                val interval = (parsed.recurrenceIntervalDays ?: 1).coerceIn(1, 365)
                "FREQ=DAILY;INTERVAL=$interval"
            }
            TemporalRecurrence.WEEKLY -> {
                val byDay = parsed.recurrenceDaysOfWeek.sorted().mapNotNull { isoToRRuleDay(it) }
                if (byDay.isNotEmpty()) "FREQ=WEEKLY;BYDAY=${byDay.joinToString(",")}" else "FREQ=WEEKLY"
            }
        }

        private fun isoToCalendarDay(iso: Int): Int? = when (iso) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            7 -> Calendar.SUNDAY
            else -> null
        }

        private fun isoToRRuleDay(iso: Int): String? = when (iso) {
            1 -> "MO"
            2 -> "TU"
            3 -> "WE"
            4 -> "TH"
            5 -> "FR"
            6 -> "SA"
            7 -> "SU"
            else -> null
        }
    }
}
