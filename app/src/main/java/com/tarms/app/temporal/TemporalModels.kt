package com.tarms.app.temporal

import com.tarms.app.intelligence.CommandLanguageHint
import kotlinx.serialization.Serializable

@Serializable
enum class TemporalActionType {
    ALARM,
    TIMER,
    CALENDAR_EVENT,
    REMINDER,
}

@Serializable
enum class TemporalRecurrence {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    WEEKDAYS,
    CUSTOM_INTERVAL_DAYS,
}

@Serializable
enum class TimerStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED,
}

@Serializable
enum class ReminderStatus {
    SCHEDULED,
    FIRED,
    CANCELLED,
    NEEDS_NOTIFICATION_PERMISSION,
}

@Serializable
data class TemporalTimerRecord(
    val id: String,
    val label: String,
    val durationSeconds: Long,
    val startedAtEpochMs: Long,
    val endsAtEpochMs: Long,
    val status: TimerStatus = TimerStatus.ACTIVE,
)

@Serializable
data class TemporalReminderRecord(
    val id: String,
    val label: String,
    val triggerAtEpochMs: Long,
    val zoneId: String,
    val hour: Int,
    val minute: Int,
    val recurrence: TemporalRecurrence = TemporalRecurrence.NONE,
    val recurrenceDaysOfWeek: List<Int> = emptyList(), // ISO day-of-week: 1=Mon .. 7=Sun
    val recurrenceIntervalDays: Int? = null,
    val status: ReminderStatus = ReminderStatus.SCHEDULED,
    val lastFiredAtEpochMs: Long? = null,
    val createdAtEpochMs: Long,
    val dedupKey: String,
    val schedulingNote: String = "Scheduled via WorkManager (inexact; subject to OS Doze/battery optimization).",
)

data class ParsedTemporalExpression(
    val actionType: TemporalActionType,
    val isoDate: String? = null, // YYYY-MM-DD
    val hour24: Int? = null, // 0..23
    val minute: Int? = null, // 0..59
    val durationSeconds: Long? = null,
    val endIsoDate: String? = null,
    val endHour24: Int? = null,
    val endMinute: Int? = null,
    val recurrence: TemporalRecurrence = TemporalRecurrence.NONE,
    val recurrenceDaysOfWeek: Set<Int> = emptySet(),
    val recurrenceIntervalDays: Int? = null,
    val zoneId: String,
    val label: String = "",
    val description: String = "",
    val location: String = "",
    val detectedLanguage: CommandLanguageHint = CommandLanguageHint.AUTO,
    val rawText: String = "",
    val confidence: Float = 0.9f,
    val hasExplicitDate: Boolean = false,
    val hasExplicitTime: Boolean = false,
    val hasAmbiguousPeriod: Boolean = false,
)

sealed interface TemporalInterpretationResult {
    data class Complete(
        val parsed: ParsedTemporalExpression,
        val triggerAtEpochMs: Long?,
        val endAtEpochMs: Long? = null,
        val humanSummary: String,
    ) : TemporalInterpretationResult

    data class NeedsClarification(
        val partial: ParsedTemporalExpression,
        val question: String,
    ) : TemporalInterpretationResult

    data class Invalid(
        val reason: String,
    ) : TemporalInterpretationResult
}

data class PendingTemporalFollowUp(
    val actionType: TemporalActionType,
    val partial: ParsedTemporalExpression,
    val question: String,
    val createdAtEpochMs: Long,
    val origin: String = "",
    val senderChatId: String? = null,
)
