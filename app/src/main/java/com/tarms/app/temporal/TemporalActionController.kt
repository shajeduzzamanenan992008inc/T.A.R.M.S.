package com.tarms.app.temporal

import com.tarms.app.control.registry.ActionExecutionResult
import com.tarms.app.control.registry.ActionExecutionStatus
import com.tarms.app.core.common.TimeProvider
import com.tarms.app.intelligence.CommandLanguageHint
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CANCEL_REMINDER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CANCEL_TIMER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_CALENDAR_EVENT
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_CREATE_REMINDER
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_REMINDERS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_LIST_TIMERS
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_ALARM
import com.tarms.app.intelligence.OnDeviceAiCommandTranslator.Companion.ACTION_SET_TIMER
import com.tarms.app.intelligence.StructuredCommand
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface TemporalActionController {
    val activeTimersFlow: Flow<List<TemporalTimerRecord>>
    val activeRemindersFlow: Flow<List<TemporalReminderRecord>>
    val pendingFollowUpFlow: Flow<PendingTemporalFollowUp?>

    suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult
    suspend fun cancelTimerById(id: String): ActionExecutionResult
    suspend fun cancelReminderById(id: String): ActionExecutionResult
    suspend fun rescheduleAllActive(): Int
    fun hasNotificationPermission(): Boolean
}

@Singleton
class AndroidTemporalActionController @Inject constructor(
    private val interpreter: TemporalInterpreter,
    private val store: TemporalStore,
    private val launcher: TemporalAlarmAndCalendarLauncher,
    private val scheduler: TemporalScheduler,
    private val conversationContext: TemporalConversationContext,
    private val timeProvider: TimeProvider,
) : TemporalActionController {

    override val activeTimersFlow: Flow<List<TemporalTimerRecord>> = store.activeTimersFlow
    override val activeRemindersFlow: Flow<List<TemporalReminderRecord>> = store.activeRemindersFlow
    override val pendingFollowUpFlow: Flow<PendingTemporalFollowUp?> = conversationContext.pendingFollowUpFlow

    override fun hasNotificationPermission(): Boolean = scheduler.hasNotificationPermission()

    override suspend fun execute(commandId: String, command: StructuredCommand): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        val rawText = command.parameters[PARAM_RAW_TEXT].orEmpty().ifBlank { command.normalizedCommand }
        val lang = command.detectedLanguage

        return when (command.actionId) {
            ACTION_SET_ALARM -> handleSetAlarm(commandId, rawText, lang, now)
            ACTION_SET_TIMER -> handleSetTimer(commandId, rawText, lang, now)
            ACTION_CANCEL_TIMER -> handleCancelTimer(commandId, command.parameters[PARAM_TARGET].orEmpty(), now)
            ACTION_LIST_TIMERS -> handleListTimers(commandId, now)
            ACTION_CREATE_CALENDAR_EVENT -> handleCreateCalendarEvent(commandId, rawText, lang, now)
            ACTION_CREATE_REMINDER -> handleCreateReminder(commandId, rawText, lang, now)
            ACTION_LIST_REMINDERS -> handleListReminders(commandId, now)
            ACTION_CANCEL_REMINDER -> handleCancelReminder(commandId, command.parameters[PARAM_TARGET].orEmpty(), now)
            else -> ActionExecutionResult(
                commandId = commandId,
                actionId = command.actionId,
                status = ActionExecutionStatus.UNSUPPORTED,
                summary = "Unsupported temporal action '${command.actionId}'.",
                errorCode = "UNSUPPORTED_TEMPORAL_ACTION",
                executedAtEpochMs = now,
            )
        }
    }

    private suspend fun handleSetAlarm(
        commandId: String,
        rawText: String,
        lang: CommandLanguageHint,
        now: Long,
    ): ActionExecutionResult {
        return when (val parsed = interpreter.interpret(rawText, TemporalActionType.ALARM, now, lang)) {
            is TemporalInterpretationResult.Invalid -> invalidResult(commandId, ACTION_SET_ALARM, parsed.reason, now)
            is TemporalInterpretationResult.NeedsClarification -> clarificationResult(commandId, ACTION_SET_ALARM, parsed, now)
            is TemporalInterpretationResult.Complete -> {
                val launchOutcome = launcher.launchAlarmIntent(parsed.parsed)
                if (launchOutcome.launched) {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_SET_ALARM,
                        status = ActionExecutionStatus.NEEDS_USER_ACTION,
                        summary = "${parsed.humanSummary}. ${launchOutcome.message}",
                        userActionHint = "Confirm and save the alarm inside your Clock app.",
                        executedAtEpochMs = now,
                    )
                } else {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_SET_ALARM,
                        status = ActionExecutionStatus.UNSUPPORTED,
                        summary = launchOutcome.message,
                        errorCode = launchOutcome.errorCode ?: "CLOCK_APP_UNAVAILABLE",
                        executedAtEpochMs = now,
                    )
                }
            }
        }
    }

    private suspend fun handleSetTimer(
        commandId: String,
        rawText: String,
        lang: CommandLanguageHint,
        now: Long,
    ): ActionExecutionResult {
        return when (val parsed = interpreter.interpret(rawText, TemporalActionType.TIMER, now, lang)) {
            is TemporalInterpretationResult.Invalid -> invalidResult(commandId, ACTION_SET_TIMER, parsed.reason, now)
            is TemporalInterpretationResult.NeedsClarification -> clarificationResult(commandId, ACTION_SET_TIMER, parsed, now)
            is TemporalInterpretationResult.Complete -> {
                val durationSec = parsed.parsed.durationSeconds ?: return invalidResult(
                    commandId, ACTION_SET_TIMER, "Missing timer duration.", now,
                )
                val timerId = "tmr_${now}_${UUID.randomUUID().toString().take(6)}"
                val endsAt = now + durationSec * 1_000L
                val record = TemporalTimerRecord(
                    id = timerId,
                    label = parsed.parsed.label.ifBlank { "Timer" },
                    durationSeconds = durationSec,
                    startedAtEpochMs = now,
                    endsAtEpochMs = endsAt,
                    status = TimerStatus.ACTIVE,
                )
                store.saveTimer(record)
                scheduler.scheduleTimer(record, now)
                val hasNotifPerm = scheduler.hasNotificationPermission()
                val permNote = if (hasNotifPerm) {
                    "Scheduled via WorkManager (inexact; subject to OS Doze/process limits)."
                } else {
                    "Timer saved, but notification permission is denied — completion alert will not display until notifications are enabled."
                }
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_SET_TIMER,
                    status = if (hasNotifPerm) ActionExecutionStatus.SUCCESS else ActionExecutionStatus.NEEDS_USER_ACTION,
                    summary = "Started timer '${record.label}' for ${formatDuration(durationSec)}. $permNote",
                    userActionHint = if (hasNotifPerm) "" else "Enable notification permission to receive timer completion alerts.",
                    executedAtEpochMs = now,
                )
            }
        }
    }

    private suspend fun handleListTimers(commandId: String, now: Long): ActionExecutionResult {
        val active = store.getAllTimers().filter { it.status == TimerStatus.ACTIVE }.sortedBy { it.endsAtEpochMs }
        val summary = if (active.isEmpty()) {
            "No active timers."
        } else {
            active.joinToString("\n") { t ->
                val remaining = ((t.endsAtEpochMs - now) / 1_000L).coerceAtLeast(0L)
                "• ${t.label}: ${formatDuration(remaining)} remaining (id: ${t.id})"
            }
        }
        return ActionExecutionResult(
            commandId = commandId,
            actionId = ACTION_LIST_TIMERS,
            status = ActionExecutionStatus.SUCCESS,
            summary = summary,
            executedAtEpochMs = now,
        )
    }

    private suspend fun handleCancelTimer(commandId: String, target: String, now: Long): ActionExecutionResult {
        val active = store.getAllTimers().filter { it.status == TimerStatus.ACTIVE }.sortedByDescending { it.startedAtEpochMs }
        if (active.isEmpty()) {
            return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_CANCEL_TIMER,
                status = ActionExecutionStatus.SUCCESS,
                summary = "No active timers to cancel.",
                executedAtEpochMs = now,
            )
        }
        val query = target.trim().lowercase(Locale.ROOT)
        val matched = if (query.isBlank() || query == "latest" || query == "all") {
            active.first()
        } else {
            active.firstOrNull {
                it.id.equals(query, ignoreCase = true) ||
                    it.label.lowercase(Locale.ROOT).contains(query)
            }
        } ?: return ActionExecutionResult(
            commandId = commandId,
            actionId = ACTION_CANCEL_TIMER,
            status = ActionExecutionStatus.FAILED,
            summary = "No active timer matched '$target'.",
            errorCode = "TIMER_NOT_FOUND",
            executedAtEpochMs = now,
        )
        return cancelTimerById(matched.id, commandId, ACTION_CANCEL_TIMER)
    }

    override suspend fun cancelTimerById(id: String): ActionExecutionResult =
        cancelTimerById(id, "ui_cancel_timer_$id", ACTION_CANCEL_TIMER)

    private suspend fun cancelTimerById(id: String, commandId: String, actionId: String): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        scheduler.cancelTimer(id)
        val cancelled = store.cancelTimer(id)
        return if (cancelled != null) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Cancelled timer '${cancelled.label}' (${cancelled.id}).",
                executedAtEpochMs = now,
            )
        } else {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.FAILED,
                summary = "Timer '$id' was not found.",
                errorCode = "TIMER_NOT_FOUND",
                executedAtEpochMs = now,
            )
        }
    }

    private suspend fun handleCreateCalendarEvent(
        commandId: String,
        rawText: String,
        lang: CommandLanguageHint,
        now: Long,
    ): ActionExecutionResult {
        return when (val parsed = interpreter.interpret(rawText, TemporalActionType.CALENDAR_EVENT, now, lang)) {
            is TemporalInterpretationResult.Invalid -> invalidResult(commandId, ACTION_CREATE_CALENDAR_EVENT, parsed.reason, now)
            is TemporalInterpretationResult.NeedsClarification -> clarificationResult(commandId, ACTION_CREATE_CALENDAR_EVENT, parsed, now)
            is TemporalInterpretationResult.Complete -> {
                val beginMs = parsed.triggerAtEpochMs ?: return invalidResult(
                    commandId, ACTION_CREATE_CALENDAR_EVENT, "Missing event start time.", now,
                )
                val endMs = parsed.endAtEpochMs ?: (beginMs + 3_600_000L)
                val fingerprint = "${parsed.parsed.label.lowercase(Locale.ROOT)}|${beginMs / 60_000L}|${parsed.parsed.recurrence.name}"
                if (store.hasRecentCalendarEvent(fingerprint, now)) {
                    return ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_CREATE_CALENDAR_EVENT,
                        status = ActionExecutionStatus.REJECTED,
                        summary = "Duplicate calendar event prevented: '${parsed.parsed.label}' was already opened recently.",
                        errorCode = "DUPLICATE_CALENDAR_EVENT",
                        executedAtEpochMs = now,
                    )
                }
                val launchOutcome = launcher.launchCalendarIntent(parsed.parsed, beginMs, endMs)
                if (launchOutcome.launched) {
                    store.recordCalendarEvent(fingerprint, now)
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_CREATE_CALENDAR_EVENT,
                        status = ActionExecutionStatus.NEEDS_USER_ACTION,
                        summary = "${parsed.humanSummary}. ${launchOutcome.message}",
                        userActionHint = "Review and tap Save inside your Calendar app.",
                        executedAtEpochMs = now,
                    )
                } else {
                    ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_CREATE_CALENDAR_EVENT,
                        status = ActionExecutionStatus.UNSUPPORTED,
                        summary = launchOutcome.message,
                        errorCode = launchOutcome.errorCode ?: "CALENDAR_APP_UNAVAILABLE",
                        executedAtEpochMs = now,
                    )
                }
            }
        }
    }

    private suspend fun handleCreateReminder(
        commandId: String,
        rawText: String,
        lang: CommandLanguageHint,
        now: Long,
    ): ActionExecutionResult {
        return when (val parsed = interpreter.interpret(rawText, TemporalActionType.REMINDER, now, lang)) {
            is TemporalInterpretationResult.Invalid -> invalidResult(commandId, ACTION_CREATE_REMINDER, parsed.reason, now)
            is TemporalInterpretationResult.NeedsClarification -> clarificationResult(commandId, ACTION_CREATE_REMINDER, parsed, now)
            is TemporalInterpretationResult.Complete -> {
                val triggerMs = parsed.triggerAtEpochMs ?: return invalidResult(
                    commandId, ACTION_CREATE_REMINDER, "Missing reminder trigger time.", now,
                )
                val label = parsed.parsed.label.ifBlank { "Reminder" }
                val dedupKey = "${label.lowercase(Locale.ROOT)}|${triggerMs / 60_000L}|${parsed.parsed.recurrence.name}"
                if (store.hasDuplicateReminder(dedupKey)) {
                    return ActionExecutionResult(
                        commandId = commandId,
                        actionId = ACTION_CREATE_REMINDER,
                        status = ActionExecutionStatus.REJECTED,
                        summary = "Duplicate reminder prevented: '$label' is already scheduled for that time.",
                        errorCode = "DUPLICATE_REMINDER",
                        executedAtEpochMs = now,
                    )
                }

                val hasNotifPerm = scheduler.hasNotificationPermission()
                val reminderId = "rem_${now}_${UUID.randomUUID().toString().take(6)}"
                val record = TemporalReminderRecord(
                    id = reminderId,
                    label = label,
                    triggerAtEpochMs = triggerMs,
                    zoneId = parsed.parsed.zoneId,
                    hour = parsed.parsed.hour24 ?: 0,
                    minute = parsed.parsed.minute ?: 0,
                    recurrence = parsed.parsed.recurrence,
                    recurrenceDaysOfWeek = parsed.parsed.recurrenceDaysOfWeek.sorted(),
                    recurrenceIntervalDays = parsed.parsed.recurrenceIntervalDays,
                    status = if (hasNotifPerm) ReminderStatus.SCHEDULED else ReminderStatus.NEEDS_NOTIFICATION_PERMISSION,
                    createdAtEpochMs = now,
                    dedupKey = dedupKey,
                )
                store.saveReminder(record)
                scheduler.scheduleReminder(record, now)

                val honestNote = if (hasNotifPerm) {
                    "Scheduled via WorkManager (inexact; timing may vary under OS Doze/battery optimization)."
                } else {
                    "Reminder persisted, but notification permission is denied — enable notifications to receive alerts."
                }
                ActionExecutionResult(
                    commandId = commandId,
                    actionId = ACTION_CREATE_REMINDER,
                    status = if (hasNotifPerm) ActionExecutionStatus.SUCCESS else ActionExecutionStatus.NEEDS_USER_ACTION,
                    summary = "Saved reminder: ${parsed.humanSummary}. $honestNote",
                    userActionHint = if (hasNotifPerm) "" else "Enable POST_NOTIFICATIONS permission in Android settings.",
                    executedAtEpochMs = now,
                )
            }
        }
    }

    private suspend fun handleListReminders(commandId: String, now: Long): ActionExecutionResult {
        val active = store.getAllReminders()
            .filter { it.status == ReminderStatus.SCHEDULED || it.status == ReminderStatus.NEEDS_NOTIFICATION_PERMISSION }
            .sortedBy { it.triggerAtEpochMs }
        val summary = if (active.isEmpty()) {
            "No upcoming reminders."
        } else {
            active.joinToString("\n") { r ->
                val zone = runCatching { ZoneId.of(r.zoneId) }.getOrElse { ZoneId.systemDefault() }
                val whenText = Instant.ofEpochMilli(r.triggerAtEpochMs).atZone(zone)
                    .format(DateTimeFormatter.ofPattern("EEE, d MMM h:mm a z", Locale.ENGLISH))
                val rec = if (r.recurrence == TemporalRecurrence.NONE) "" else " [${r.recurrence.name}]"
                "• ${r.label} — $whenText$rec (id: ${r.id})"
            }
        }
        return ActionExecutionResult(
            commandId = commandId,
            actionId = ACTION_LIST_REMINDERS,
            status = ActionExecutionStatus.SUCCESS,
            summary = summary,
            executedAtEpochMs = now,
        )
    }

    private suspend fun handleCancelReminder(commandId: String, target: String, now: Long): ActionExecutionResult {
        val active = store.getAllReminders()
            .filter { it.status == ReminderStatus.SCHEDULED || it.status == ReminderStatus.NEEDS_NOTIFICATION_PERMISSION }
            .sortedByDescending { it.createdAtEpochMs }
        if (active.isEmpty()) {
            return ActionExecutionResult(
                commandId = commandId,
                actionId = ACTION_CANCEL_REMINDER,
                status = ActionExecutionStatus.SUCCESS,
                summary = "No upcoming reminders to cancel.",
                executedAtEpochMs = now,
            )
        }
        val query = target.trim().lowercase(Locale.ROOT)
        val matched = if (query.isBlank() || query == "latest") {
            active.first()
        } else {
            active.firstOrNull {
                it.id.equals(query, ignoreCase = true) ||
                    it.label.lowercase(Locale.ROOT).contains(query)
            }
        } ?: return ActionExecutionResult(
            commandId = commandId,
            actionId = ACTION_CANCEL_REMINDER,
            status = ActionExecutionStatus.FAILED,
            summary = "No upcoming reminder matched '$target'.",
            errorCode = "REMINDER_NOT_FOUND",
            executedAtEpochMs = now,
        )
        return cancelReminderById(matched.id, commandId, ACTION_CANCEL_REMINDER)
    }

    override suspend fun cancelReminderById(id: String): ActionExecutionResult =
        cancelReminderById(id, "ui_cancel_reminder_$id", ACTION_CANCEL_REMINDER)

    private suspend fun cancelReminderById(id: String, commandId: String, actionId: String): ActionExecutionResult {
        val now = timeProvider.nowEpochMs()
        scheduler.cancelReminder(id)
        val cancelled = store.cancelReminder(id)
        return if (cancelled != null) {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.SUCCESS,
                summary = "Cancelled reminder '${cancelled.label}' (${cancelled.id}).",
                executedAtEpochMs = now,
            )
        } else {
            ActionExecutionResult(
                commandId = commandId,
                actionId = actionId,
                status = ActionExecutionStatus.FAILED,
                summary = "Reminder '$id' was not found.",
                errorCode = "REMINDER_NOT_FOUND",
                executedAtEpochMs = now,
            )
        }
    }

    override suspend fun rescheduleAllActive(): Int =
        TemporalSystemEventReceiver.reschedulePersistedItems(
            store = store,
            scheduler = scheduler,
            nowEpochMs = timeProvider.nowEpochMs(),
            activeZone = ZoneId.systemDefault(),
            action = android.content.Intent.ACTION_BOOT_COMPLETED,
        )

    private fun clarificationResult(
        commandId: String,
        actionId: String,
        needs: TemporalInterpretationResult.NeedsClarification,
        now: Long,
    ): ActionExecutionResult {
        conversationContext.setPendingFollowUp(
            PendingTemporalFollowUp(
                actionType = needs.partial.actionType,
                partial = needs.partial,
                question = needs.question,
                createdAtEpochMs = now,
            ),
        )
        return ActionExecutionResult(
            commandId = commandId,
            actionId = actionId,
            status = ActionExecutionStatus.NEEDS_USER_ACTION,
            summary = needs.question,
            errorCode = "TEMPORAL_CLARIFICATION_REQUIRED",
            userActionHint = needs.question,
            executedAtEpochMs = now,
        )
    }

    private fun invalidResult(
        commandId: String,
        actionId: String,
        reason: String,
        now: Long,
    ): ActionExecutionResult = ActionExecutionResult(
        commandId = commandId,
        actionId = actionId,
        status = ActionExecutionStatus.REJECTED,
        summary = reason,
        errorCode = "INVALID_TEMPORAL_EXPRESSION",
        executedAtEpochMs = now,
    )

    companion object {
        const val PARAM_RAW_TEXT = "raw_text"
        const val PARAM_TARGET = "target"

        private fun formatDuration(totalSeconds: Long): String {
            val h = totalSeconds / 3600
            val m = (totalSeconds % 3600) / 60
            val s = totalSeconds % 60
            return buildList {
                if (h > 0) add("${h}h")
                if (m > 0) add("${m}m")
                if (s > 0 || isEmpty()) add("${s}s")
            }.joinToString(" ")
        }
    }
}
