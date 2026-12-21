package com.tarms.app.temporal

import com.tarms.app.intelligence.CommandLanguageHint
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Deterministic multilingual date/time/recurrence interpreter for English, Bangla,
 * Banglish, and mixed-language commands.
 *
 * Uses device/injected [ZoneId] and controllable epoch clock for DST-safe,
 * testable scheduling. Never silently guesses ambiguous times or missing fields.
 */
class TemporalInterpreter(
    private val zoneIdProvider: () -> ZoneId = { ZoneId.systemDefault() },
) {
    fun interpret(
        rawText: String,
        actionType: TemporalActionType,
        nowEpochMs: Long,
        languageHint: CommandLanguageHint = CommandLanguageHint.AUTO,
        existingPartial: ParsedTemporalExpression? = null,
    ): TemporalInterpretationResult {
        val zoneId = zoneIdProvider()
        val nowZdt = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
        val today = nowZdt.toLocalDate()
        val normalized = normalizeBanglaNumerals(rawText.trim())
        val lower = normalized.lowercase(Locale.ROOT)
        val detectedLang = detectLanguage(rawText, languageHint)

        // 1. Validate obviously invalid calendar dates or times before parsing.
        val invalidCheck = detectInvalidDateTime(lower)
        if (invalidCheck != null) {
            return TemporalInterpretationResult.Invalid(invalidCheck)
        }

        // 2. Parse duration expressions (e.g., "15 minutes", "৫ মিনিট", "2 hours").
        val parsedDuration = parseDurationSeconds(lower)

        // 3. Parse recurrence expressions.
        val recurrenceResult = parseRecurrence(lower)

        // 4. Parse explicit/relative date and weekday.
        val dateResult = parseDate(lower, today, recurrenceResult.daysOfWeek)

        // 5. Parse explicit time (24h, 12h AM/PM, Bangla/Banglish period words, "সাড়ে").
        val timeResult = parseTime(lower)

        // Merge with existing partial context when answering a follow-up clarification.
        val resolvedDate = dateResult.date ?: existingPartial?.isoDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val resolvedHasDate = dateResult.explicit || (existingPartial?.hasExplicitDate == true)
        val resolvedRecurrence = if (recurrenceResult.recurrence != TemporalRecurrence.NONE) {
            recurrenceResult.recurrence
        } else {
            existingPartial?.recurrence ?: TemporalRecurrence.NONE
        }
        val resolvedDays = recurrenceResult.daysOfWeek.ifEmpty {
            existingPartial?.recurrenceDaysOfWeek.orEmpty()
        }
        val resolvedIntervalDays = recurrenceResult.intervalDays ?: existingPartial?.recurrenceIntervalDays
        val resolvedDuration = parsedDuration ?: existingPartial?.durationSeconds
        val resolvedHour = timeResult.hour24 ?: existingPartial?.hour24
        val resolvedMinute = timeResult.minute ?: existingPartial?.minute
        val resolvedHasTime = timeResult.hasExplicitTime || (existingPartial?.hasExplicitTime == true)
        val resolvedAmbiguous = if (timeResult.hasExplicitTime) {
            timeResult.isAmbiguousPeriod
        } else {
            existingPartial?.hasAmbiguousPeriod == true
        }
        val label = extractLabel(normalized, actionType).ifBlank {
            existingPartial?.label.orEmpty()
        }
        val location = extractLocation(normalized).ifBlank {
            existingPartial?.location.orEmpty()
        }

        val partial = ParsedTemporalExpression(
            actionType = actionType,
            isoDate = resolvedDate?.toString(),
            hour24 = resolvedHour,
            minute = resolvedMinute,
            durationSeconds = resolvedDuration,
            recurrence = resolvedRecurrence,
            recurrenceDaysOfWeek = resolvedDays,
            recurrenceIntervalDays = resolvedIntervalDays,
            zoneId = zoneId.id,
            label = label,
            location = location,
            detectedLanguage = if (detectedLang == CommandLanguageHint.AUTO) {
                existingPartial?.detectedLanguage ?: CommandLanguageHint.AUTO
            } else {
                detectedLang
            },
            rawText = existingPartial?.let { "${it.rawText} | $rawText" } ?: rawText,
            confidence = 0.94f,
            hasExplicitDate = resolvedHasDate,
            hasExplicitTime = resolvedHasTime,
            hasAmbiguousPeriod = resolvedAmbiguous,
        )

        // 6. Action-specific validation & clarification rules.
        if (actionType == TemporalActionType.TIMER) {
            val dur = resolvedDuration
            if (dur == null || dur <= 0L) {
                val q = if (detectedLang == CommandLanguageHint.BANGLA) {
                    "টাইমার কত সময়ের জন্য চালু করব? (যেমন: ৫ মিনিট বা ৩০ সেকেন্ড)"
                } else {
                    "How long should the timer run? (e.g., 5 minutes or 30 seconds)"
                }
                return TemporalInterpretationResult.NeedsClarification(partial, q)
            }
            if (dur > MAX_TIMER_SECONDS) {
                return TemporalInterpretationResult.Invalid("Timer duration exceeds maximum supported limit of 24 hours.")
            }
            val triggerMs = nowEpochMs + (dur * 1_000L)
            return TemporalInterpretationResult.Complete(
                parsed = partial,
                triggerAtEpochMs = triggerMs,
                humanSummary = "Timer for ${formatDuration(dur)}",
            )
        }

        // For Alarm / Reminder / Calendar: handle relative duration ("in 15 minutes") as target timestamp.
        if (!resolvedHasTime && resolvedDuration != null && resolvedDuration > 0L && actionType != TemporalActionType.ALARM) {
            val targetZdt = nowZdt.plusSeconds(resolvedDuration)
            val endZdt = if (actionType == TemporalActionType.CALENDAR_EVENT) {
                targetZdt.plusMinutes(DEFAULT_CALENDAR_DURATION_MIN)
            } else {
                null
            }
            val filled = partial.copy(
                isoDate = targetZdt.toLocalDate().toString(),
                hour24 = targetZdt.hour,
                minute = targetZdt.minute,
                hasExplicitDate = true,
                hasExplicitTime = true,
                hasAmbiguousPeriod = false,
            )
            return TemporalInterpretationResult.Complete(
                parsed = filled,
                triggerAtEpochMs = targetZdt.toInstant().toEpochMilli(),
                endAtEpochMs = endZdt?.toInstant()?.toEpochMilli(),
                humanSummary = buildSummary(filled, targetZdt),
            )
        }

        // Ask clarification when essential time is missing (never silently guess).
        if (!resolvedHasTime || resolvedHour == null || resolvedMinute == null) {
            val datePrefix = resolvedDate?.let { formatDateLabel(it, detectedLang) } ?: when (actionType) {
                TemporalActionType.ALARM -> if (detectedLang == CommandLanguageHint.BANGLA) "অ্যালার্ম" else "alarm"
                TemporalActionType.CALENDAR_EVENT -> if (detectedLang == CommandLanguageHint.BANGLA) "ইভেন্ট" else "event"
                else -> if (detectedLang == CommandLanguageHint.BANGLA) "রিমাইন্ডার" else "reminder"
            }
            val question = if (detectedLang == CommandLanguageHint.BANGLA) {
                "$datePrefix কয়টায় সেট করব? (সকাল/দুপুর/বিকেল/রাত বা AM/PM সহ সময় বলুন)"
            } else {
                "What time should I set the $datePrefix? (Include AM/PM or morning/evening.)"
            }
            return TemporalInterpretationResult.NeedsClarification(partial, question)
        }

        // Ask clarification when hour 1..11 has no AM/PM or period hint.
        if (resolvedAmbiguous) {
            val minText = resolvedMinute.toString().padStart(2, '0')
            val question = if (detectedLang == CommandLanguageHint.BANGLA) {
                "$resolvedHour:$minText সকাল (AM) নাকি রাত/বিকেল (PM)?"
            } else {
                "Did you mean $resolvedHour:$minText AM or PM?"
            }
            return TemporalInterpretationResult.NeedsClarification(partial, question)
        }

        // Resolve final ZonedDateTime (DST-safe).
        val finalDate = resolvedDate ?: run {
            val candidateTime = LocalTime.of(resolvedHour, resolvedMinute)
            if (resolvedRecurrence == TemporalRecurrence.WEEKDAYS) {
                nextWeekday(today, nowZdt.toLocalTime(), candidateTime)
            } else if (candidateTime.isAfter(nowZdt.toLocalTime())) {
                today
            } else {
                today.plusDays(1)
            }
        }

        val targetZdt = try {
            ZonedDateTime.of(finalDate, LocalTime.of(resolvedHour, resolvedMinute), zoneId)
        } catch (ex: DateTimeException) {
            return TemporalInterpretationResult.Invalid("Invalid date or time: ${ex.message}")
        }

        if (resolvedHasDate &&
            resolvedRecurrence == TemporalRecurrence.NONE &&
            targetZdt.toInstant().toEpochMilli() <= nowEpochMs
        ) {
            return TemporalInterpretationResult.Invalid(
                "Requested time (${formatDateTime(targetZdt)}) is in the past. Please specify a future date or time.",
            )
        }

        val endZdt = if (actionType == TemporalActionType.CALENDAR_EVENT) {
            val durMin = resolvedDuration?.let { (it / 60L).coerceAtLeast(15L) } ?: DEFAULT_CALENDAR_DURATION_MIN
            targetZdt.plusMinutes(durMin)
        } else {
            null
        }

        val completed = partial.copy(
            isoDate = finalDate.toString(),
            endIsoDate = endZdt?.toLocalDate()?.toString(),
            endHour24 = endZdt?.hour,
            endMinute = endZdt?.minute,
            hasExplicitDate = true,
            hasExplicitTime = true,
            hasAmbiguousPeriod = false,
        )

        return TemporalInterpretationResult.Complete(
            parsed = completed,
            triggerAtEpochMs = targetZdt.toInstant().toEpochMilli(),
            endAtEpochMs = endZdt?.toInstant()?.toEpochMilli(),
            humanSummary = buildSummary(completed, targetZdt),
        )
    }

    private fun detectInvalidDateTime(lower: String): String? {
        // Explicit YYYY-MM-DD validation
        ISO_DATE_REGEX.find(lower)?.let { m ->
            val y = m.groupValues[1].toIntOrNull()
            val mo = m.groupValues[2].toIntOrNull()
            val d = m.groupValues[3].toIntOrNull()
            if (y != null && mo != null && d != null) {
                try {
                    LocalDate.of(y, mo, d)
                } catch (_: DateTimeException) {
                    return "Invalid calendar date: $y-$mo-$d."
                }
            }
        }
        // Explicit DD/MM/YYYY validation
        DMY_DATE_REGEX.find(lower)?.let { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mo = m.groupValues[2].toIntOrNull()
            val y = m.groupValues[3].toIntOrNull()
            if (y != null && mo != null && d != null) {
                try {
                    LocalDate.of(y, mo, d)
                } catch (_: DateTimeException) {
                    return "Invalid calendar date: $d/$mo/$y."
                }
            }
        }
        // Check invalid 24h HH:MM
        TIME_COLON_REGEX.find(lower)?.let { m ->
            val h = m.groupValues[1].toIntOrNull()
            val min = m.groupValues[2].toIntOrNull()
            if (h != null && h > 23) return "Invalid hour value: $h (must be 0-23)."
            if (min != null && min > 59) return "Invalid minute value: $min (must be 0-59)."
        }
        // Check month + day validity (e.g., "February 30", "32 January")
        MONTH_DAY_REGEX.find(lower)?.let { m ->
            val mo = resolveMonth(m.groupValues[1])
            val d = m.groupValues[2].toIntOrNull()
            if (mo != null && d != null && (d < 1 || d > mo.maxLength())) {
                return "Invalid date: ${mo.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }} $d."
            }
        }
        DAY_MONTH_REGEX.find(lower)?.let { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mo = resolveMonth(m.groupValues[2])
            if (mo != null && d != null && (d < 1 || d > mo.maxLength())) {
                return "Invalid date: $d ${mo.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }}."
            }
        }
        return null
    }

    private data class RecurrenceParse(
        val recurrence: TemporalRecurrence = TemporalRecurrence.NONE,
        val daysOfWeek: Set<Int> = emptySet(),
        val intervalDays: Int? = null,
    )

    private fun parseRecurrence(lower: String): RecurrenceParse {
        EVERY_N_DAYS_REGEX.find(lower)?.let { m ->
            val n = m.groupValues[1].toIntOrNull()?.coerceIn(1, 365)
            if (n != null) {
                return RecurrenceParse(
                    recurrence = if (n == 1) TemporalRecurrence.DAILY else TemporalRecurrence.CUSTOM_INTERVAL_DAYS,
                    intervalDays = n,
                )
            }
        }
        if (DAILY_PATTERNS.any { it.containsMatchIn(lower) }) {
            return RecurrenceParse(TemporalRecurrence.DAILY)
        }
        if (WEEKDAYS_PATTERNS.any { it.containsMatchIn(lower) }) {
            return RecurrenceParse(
                recurrence = TemporalRecurrence.WEEKDAYS,
                daysOfWeek = setOf(1, 2, 3, 4, 5),
            )
        }
        if (MONTHLY_PATTERNS.any { it.containsMatchIn(lower) }) {
            return RecurrenceParse(TemporalRecurrence.MONTHLY)
        }
        val weekdayMatches = parseWeekdays(lower)
        val hasEveryKeyword = EVERY_KEYWORD_REGEX.containsMatchIn(lower)
        if (hasEveryKeyword && weekdayMatches.isNotEmpty()) {
            return RecurrenceParse(
                recurrence = TemporalRecurrence.WEEKLY,
                daysOfWeek = weekdayMatches.map { it.value }.toSet(),
            )
        }
        if (WEEKLY_PATTERNS.any { it.containsMatchIn(lower) }) {
            return RecurrenceParse(
                recurrence = TemporalRecurrence.WEEKLY,
                daysOfWeek = weekdayMatches.map { it.value }.toSet(),
            )
        }
        return RecurrenceParse()
    }

    private data class DateParse(val date: LocalDate? = null, val explicit: Boolean = false)

    private fun parseDate(lower: String, today: LocalDate, recurringDays: Set<Int>): DateParse {
        ISO_DATE_REGEX.find(lower)?.let { m ->
            val y = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            return DateParse(LocalDate.of(y, mo, d), explicit = true)
        }
        DMY_DATE_REGEX.find(lower)?.let { m ->
            val d = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val y = m.groupValues[3].toInt()
            return DateParse(LocalDate.of(y, mo, d), explicit = true)
        }
        IN_N_DAYS_REGEX.find(lower)?.let { m ->
            val n = m.groupValues[1].ifBlank { m.groupValues[2] }.toLongOrNull() ?: return@let
            return DateParse(today.plusDays(n), explicit = true)
        }
        if (DAY_AFTER_TOMORROW_PATTERNS.any { it.containsMatchIn(lower) }) {
            return DateParse(today.plusDays(2), explicit = true)
        }
        if (TOMORROW_PATTERNS.any { it.containsMatchIn(lower) }) {
            return DateParse(today.plusDays(1), explicit = true)
        }
        if (TODAY_PATTERNS.any { it.containsMatchIn(lower) }) {
            return DateParse(today, explicit = true)
        }
        MONTH_DAY_REGEX.find(lower)?.let { m ->
            val mo = resolveMonth(m.groupValues[1]) ?: return@let
            val d = m.groupValues[2].toIntOrNull() ?: return@let
            val candidate = runCatching { LocalDate.of(today.year, mo, d) }.getOrNull() ?: return@let
            return DateParse(if (candidate.isBefore(today)) candidate.plusYears(1) else candidate, explicit = true)
        }
        DAY_MONTH_REGEX.find(lower)?.let { m ->
            val d = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = resolveMonth(m.groupValues[2]) ?: return@let
            val candidate = runCatching { LocalDate.of(today.year, mo, d) }.getOrNull() ?: return@let
            return DateParse(if (candidate.isBefore(today)) candidate.plusYears(1) else candidate, explicit = true)
        }
        val weekdays = parseWeekdays(lower)
        if (weekdays.isNotEmpty()) {
            val targetDow = weekdays.first()
            val nextDate = today.with(TemporalAdjusters.nextOrSame(targetDow))
            val forceNext = NEXT_WEEKDAY_PREFIX_REGEX.containsMatchIn(lower)
            val resolved = if (forceNext && nextDate == today) nextDate.plusWeeks(1) else nextDate
            return DateParse(resolved, explicit = true)
        }
        if (recurringDays.isNotEmpty()) {
            val targetDow = DayOfWeek.of(recurringDays.first())
            return DateParse(today.with(TemporalAdjusters.nextOrSame(targetDow)), explicit = true)
        }
        return DateParse()
    }

    private data class TimeParse(
        val hour24: Int? = null,
        val minute: Int? = null,
        val hasExplicitTime: Boolean = false,
        val isAmbiguousPeriod: Boolean = false,
    )

    private fun parseTime(lower: String): TimeParse {
        val period = detectPeriod(lower)
        val isHalfPast = HALF_PAST_REGEX.containsMatchIn(lower)

        // 1) Explicit HH:MM [am/pm]
        TIME_COLON_REGEX.find(lower)?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull() ?: return@let
            val rawMin = m.groupValues[2].toIntOrNull() ?: return@let
            val suffix = m.groupValues[3].lowercase(Locale.ROOT).replace(".", "")
            val effectivePeriod = when {
                suffix == "am" -> PeriodHint.AM
                suffix == "pm" -> PeriodHint.PM
                else -> period
            }
            return resolveHourMinute(rawHour, rawMin, effectivePeriod)
        }

        // 2) Explicit "9 am", "8 pm", "৮টায়", "৫ টা"
        TIME_UNIT_REGEX.find(lower)?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull() ?: return@let
            if (rawHour !in 0..23) return@let
            val suffix = m.groupValues[2].lowercase(Locale.ROOT).replace(".", "")
            val effectivePeriod = when {
                suffix == "am" -> PeriodHint.AM
                suffix == "pm" -> PeriodHint.PM
                else -> period
            }
            val min = if (isHalfPast) 30 else 0
            return resolveHourMinute(rawHour, min, effectivePeriod)
        }

        // 3) "at 8" / "tay 8" / "set alarm for 7"
        AT_HOUR_REGEX.find(lower)?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull() ?: return@let
            if (rawHour in 0..23) {
                return resolveHourMinute(rawHour, if (isHalfPast) 30 else 0, period)
            }
        }

        return TimeParse()
    }

    private fun resolveHourMinute(rawHour: Int, rawMin: Int, period: PeriodHint): TimeParse {
        // Already 24-hour unambiguous
        if (rawHour in 13..23 || rawHour == 0) {
            return TimeParse(rawHour, rawMin, hasExplicitTime = true, isAmbiguousPeriod = false)
        }
        return when (period) {
            PeriodHint.AM -> {
                val h = if (rawHour == 12) 0 else rawHour
                TimeParse(h, rawMin, hasExplicitTime = true, isAmbiguousPeriod = false)
            }
            PeriodHint.PM -> {
                val h = if (rawHour == 12) 12 else rawHour + 12
                TimeParse(h, rawMin, hasExplicitTime = true, isAmbiguousPeriod = false)
            }
            PeriodHint.NOON_OR_AFTERNOON -> {
                val h = if (rawHour == 12 || rawHour in 1..6) {
                    if (rawHour == 12) 12 else rawHour + 12
                } else {
                    rawHour
                }
                TimeParse(h, rawMin, hasExplicitTime = true, isAmbiguousPeriod = false)
            }
            PeriodHint.NIGHT -> {
                // Bangla/Banglish "রাত": 12 -> 00, 1..4 -> AM, 5..11 -> PM
                val h = when {
                    rawHour == 12 -> 0
                    rawHour in 1..4 -> rawHour
                    else -> rawHour + 12
                }
                TimeParse(h, rawMin, hasExplicitTime = true, isAmbiguousPeriod = false)
            }
            PeriodHint.NONE -> {
                // Hour 1..12 without AM/PM or period hint is ambiguous — ask user!
                TimeParse(rawHour, rawMin, hasExplicitTime = true, isAmbiguousPeriod = true)
            }
        }
    }

    private enum class PeriodHint { NONE, AM, PM, NOON_OR_AFTERNOON, NIGHT }

    private fun detectPeriod(lower: String): PeriodHint = when {
        MORNING_REGEX.containsMatchIn(lower) -> PeriodHint.AM
        NOON_AFTERNOON_REGEX.containsMatchIn(lower) -> PeriodHint.NOON_OR_AFTERNOON
        EVENING_REGEX.containsMatchIn(lower) -> PeriodHint.PM
        NIGHT_REGEX.containsMatchIn(lower) -> PeriodHint.NIGHT
        else -> PeriodHint.NONE
    }

    private fun parseDurationSeconds(lower: String): Long? {
        var total = 0L
        var matched = false
        DURATION_HOUR_REGEX.findAll(lower).forEach { m ->
            val v = m.groupValues[1].toLongOrNull() ?: return@forEach
            total += v * 3600L
            matched = true
        }
        DURATION_MIN_REGEX.findAll(lower).forEach { m ->
            val v = m.groupValues[1].toLongOrNull() ?: return@forEach
            total += v * 60L
            matched = true
        }
        DURATION_SEC_REGEX.findAll(lower).forEach { m ->
            val v = m.groupValues[1].toLongOrNull() ?: return@forEach
            total += v
            matched = true
        }
        return if (matched && total > 0L) total else null
    }

    private fun parseWeekdays(lower: String): List<DayOfWeek> = buildList {
        WEEKDAY_PATTERNS.forEach { (dow, regex) ->
            if (regex.containsMatchIn(lower)) add(dow)
        }
    }

    private fun resolveMonth(token: String): Month? = MONTH_MAP[token.lowercase(Locale.ROOT)]

    private fun detectLanguage(raw: String, hint: CommandLanguageHint): CommandLanguageHint {
        if (raw.any { it in '\u0980'..'\u09FF' }) return CommandLanguageHint.BANGLA
        if (hint != CommandLanguageHint.AUTO) return hint
        val lower = raw.lowercase(Locale.ROOT)
        if (BANGLISH_MARKER_REGEX.containsMatchIn(lower)) return CommandLanguageHint.BANGLISH
        return CommandLanguageHint.ENGLISH
    }

    private fun extractLabel(normalized: String, actionType: TemporalActionType): String {
        val quoted = Regex("[\"“”']([^\"“”']{2,60})[\"“”']").find(normalized)?.groupValues?.get(1)?.trim()
        if (!quoted.isNullOrBlank()) return quoted

        val stripped = normalized
            .replace(ISO_DATE_REGEX, " ")
            .replace(DMY_DATE_REGEX, " ")
            .replace(TIME_COLON_REGEX, " ")
            .replace(TIME_UNIT_REGEX, " ")
            .replace(DURATION_HOUR_REGEX, " ")
            .replace(DURATION_MIN_REGEX, " ")
            .replace(DURATION_SEC_REGEX, " ")
            .replace(LABEL_NOISE_REGEX, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return stripped.take(80).ifBlank {
            when (actionType) {
                TemporalActionType.ALARM -> "Alarm"
                TemporalActionType.TIMER -> "Timer"
                TemporalActionType.CALENDAR_EVENT -> "Calendar Event"
                TemporalActionType.REMINDER -> "Reminder"
            }
        }
    }

    private fun extractLocation(normalized: String): String {
        val match = LOCATION_REGEX.find(normalized)
        return match?.groupValues?.get(1)?.trim()?.take(80).orEmpty()
    }

    private fun nextWeekday(today: LocalDate, nowTime: LocalTime, targetTime: LocalTime): LocalDate {
        var candidate = if (targetTime.isAfter(nowTime)) today else today.plusDays(1)
        while (candidate.dayOfWeek == DayOfWeek.SATURDAY || candidate.dayOfWeek == DayOfWeek.SUNDAY) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    private fun buildSummary(parsed: ParsedTemporalExpression, zdt: ZonedDateTime): String {
        val recSuffix = when (parsed.recurrence) {
            TemporalRecurrence.NONE -> ""
            TemporalRecurrence.DAILY -> " (Daily)"
            TemporalRecurrence.WEEKLY -> " (Weekly)"
            TemporalRecurrence.MONTHLY -> " (Monthly)"
            TemporalRecurrence.WEEKDAYS -> " (Weekdays)"
            TemporalRecurrence.CUSTOM_INTERVAL_DAYS -> " (Every ${parsed.recurrenceIntervalDays ?: 1} days)"
        }
        val labelPart = parsed.label.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
        return "${formatDateTime(zdt)}$recSuffix$labelPart"
    }

    private fun formatDateTime(zdt: ZonedDateTime): String =
        zdt.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy 'at' h:mm a z", Locale.ENGLISH))

    private fun formatDateLabel(date: LocalDate, lang: CommandLanguageHint): String =
        if (lang == CommandLanguageHint.BANGLA) date.toString()
        else date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))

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

    companion object {
        const val MAX_TIMER_SECONDS = 24L * 3600L
        const val DEFAULT_CALENDAR_DURATION_MIN = 60L

        fun normalizeBanglaNumerals(input: String): String {
            val sb = StringBuilder(input.length)
            for (ch in input) {
                val mapped = when (ch) {
                    in '০'..'৯' -> ('0' + (ch - '০'))
                    else -> ch
                }
                sb.append(mapped)
            }
            return sb.toString()
        }

        private val ISO_DATE_REGEX = Regex("\\b(\\d{4})-(\\d{1,2})-(\\d{1,2})\\b")
        private val DMY_DATE_REGEX = Regex("\\b(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})\\b")
        private val TIME_COLON_REGEX = Regex("\\b(\\d{1,2}):(\\d{2})\\s*(a\\.?m\\.?|p\\.?m\\.?)?\\b", RegexOption.IGNORE_CASE)
        private val TIME_UNIT_REGEX = Regex("(\\d{1,2})\\s*(a\\.?m\\.?|p\\.?m\\.?|টায়|টা|টায়|taye|tay|ta)(?=$|\\s|[,.!?।])", RegexOption.IGNORE_CASE)
        private val AT_HOUR_REGEX = Regex("\\b(?:at|for|by)\\s+(\\d{1,2})\\b", RegexOption.IGNORE_CASE)
        private val HALF_PAST_REGEX = Regex("(সাড়ে|সাড়ে|sare|half\\s+past)", RegexOption.IGNORE_CASE)

        private val DURATION_HOUR_REGEX = Regex("(\\d{1,3})\\s*(?:hours?|hrs?|hr|ghonta|ঘণ্টা|ঘন্টা|ঘণ্টার|ঘন্টার)", RegexOption.IGNORE_CASE)
        private val DURATION_MIN_REGEX = Regex("(\\d{1,4})\\s*(?:minutes?|mins?|min|minit|মিনিট|মিনিটের)", RegexOption.IGNORE_CASE)
        private val DURATION_SEC_REGEX = Regex("(\\d{1,5})\\s*(?:seconds?|secs?|sec|সেকেন্ড|সেকেন্ডের)", RegexOption.IGNORE_CASE)

        private val IN_N_DAYS_REGEX = Regex("(?:in\\s+(\\d{1,3})\\s+days?|(\\d{1,3})\\s*দিন\\s*পর)", RegexOption.IGNORE_CASE)
        private val EVERY_N_DAYS_REGEX = Regex("\\bevery\\s+(\\d{1,3})\\s+days?\\b", RegexOption.IGNORE_CASE)
        private val EVERY_KEYWORD_REGEX = Regex("(\\bevery\\b|\\bproti\\b|প্রতি)", RegexOption.IGNORE_CASE)
        private val NEXT_WEEKDAY_PREFIX_REGEX = Regex("(\\bnext\\b|\\bagami\\b|আগামী)", RegexOption.IGNORE_CASE)

        private val DAY_AFTER_TOMORROW_PATTERNS = listOf(
            Regex("\\bday\\s+after\\s+tomorrow\\b"),
            Regex("\\b(?:porshu|poroshu)\\b"),
            Regex("(?<=^|\\s)পরশু(?:র)?(?=$|\\s|[,.!?।])"),
        )
        private val TOMORROW_PATTERNS = listOf(
            Regex("\\btomorrow\\b"),
            Regex("\\b(?:agamikal|kal|kalke)\\b"),
            Regex("(?<=^|\\s)(?:আগামীকাল|কালকে|কাল)(?:ের|ে)?(?=$|\\s|[,.!?।])"),
        )
        private val TODAY_PATTERNS = listOf(
            Regex("\\btoday\\b"),
            Regex("\\b(?:aj|ajke)\\b"),
            Regex("(?<=^|\\s)(?:আজকে|আজ)(?:ের|ে)?(?=$|\\s|[,.!?।])"),
        )

        private val DAILY_PATTERNS = listOf(
            Regex("\\b(?:daily|every\\s*day|everyday|protidin)\\b"),
            Regex("প্রতিদিন"),
        )
        private val WEEKLY_PATTERNS = listOf(
            Regex("\\b(?:weekly|every\\s+week|proti\\s+shoptaho)\\b"),
            Regex("প্রতি\\s*সপ্তাহে"),
        )
        private val MONTHLY_PATTERNS = listOf(
            Regex("\\b(?:monthly|every\\s+month|proti\\s+mashe)\\b"),
            Regex("প্রতি\\s*মাসে"),
        )
        private val WEEKDAYS_PATTERNS = listOf(
            Regex("\\b(?:weekdays?|every\\s+weekday)\\b"),
            Regex("কর্মদিবসে"),
        )

        private val MORNING_REGEX = Regex("(\\bmorning\\b|\\bsokal\\b|\\bshokal\\b|সকাল|ভোর)", RegexOption.IGNORE_CASE)
        private val NOON_AFTERNOON_REGEX = Regex("(\\bafternoon\\b|\\bnoon\\b|\\bdupur\\b|\\bbikel\\b|\\bbikal\\b|দুপুর|বিকেল|বিকাল)", RegexOption.IGNORE_CASE)
        private val EVENING_REGEX = Regex("(\\bevening\\b|\\bsondha\\b|\\bshondha\\b|সন্ধ্যা|সন্ধা)", RegexOption.IGNORE_CASE)
        private val NIGHT_REGEX = Regex("(\\bnight\\b|\\btonight\\b|\\brat\\b|\\braat\\b|রাত)", RegexOption.IGNORE_CASE)

        private val BANGLISH_MARKER_REGEX = Regex("\\b(agamikal|kal|kalke|porshu|ajke|sokal|shokal|dupur|bikel|sondha|raat|koro|dao|diyo|mone|koriye|chalu|baniye|shukrobar|shombar|mongolbar|budhbar|brihoshpotibar|shonibar|robibar|protidin)\\b")

        private val WEEKDAY_PATTERNS: List<Pair<DayOfWeek, Regex>> = listOf(
            DayOfWeek.MONDAY to Regex("(\\bmonday\\b|\\bmon\\b|\\bshombar\\b|\\bsombar\\b|সোমবার)", RegexOption.IGNORE_CASE),
            DayOfWeek.TUESDAY to Regex("(\\btuesday\\b|\\btue\\b|\\bmongolbar\\b|মঙ্গলবার)", RegexOption.IGNORE_CASE),
            DayOfWeek.WEDNESDAY to Regex("(\\bwednesday\\b|\\bwed\\b|\\bbudhbar\\b|বুধবার)", RegexOption.IGNORE_CASE),
            DayOfWeek.THURSDAY to Regex("(\\bthursday\\b|\\bthu\\b|\\bbrihoshpotibar\\b|বৃহস্পতিবার)", RegexOption.IGNORE_CASE),
            DayOfWeek.FRIDAY to Regex("(\\bfriday\\b|\\bfri\\b|\\bshukrobar\\b|\\bsukrobar\\b|শুক্রবার)", RegexOption.IGNORE_CASE),
            DayOfWeek.SATURDAY to Regex("(\\bsaturday\\b|\\bsat\\b|\\bshonibar\\b|\\bsonibar\\b|শনিবার)", RegexOption.IGNORE_CASE),
            DayOfWeek.SUNDAY to Regex("(\\bsunday\\b|\\bsun\\b|\\brobibar\\b|রবিবার)", RegexOption.IGNORE_CASE),
        )

        private val MONTH_MAP: Map<String, Month> = mapOf(
            "january" to Month.JANUARY, "jan" to Month.JANUARY, "জানুয়ারি" to Month.JANUARY, "জানুয়ারি" to Month.JANUARY,
            "february" to Month.FEBRUARY, "feb" to Month.FEBRUARY, "ফেব্রুয়ারি" to Month.FEBRUARY, "ফেব্রুয়ারি" to Month.FEBRUARY,
            "march" to Month.MARCH, "mar" to Month.MARCH, "মার্চ" to Month.MARCH,
            "april" to Month.APRIL, "apr" to Month.APRIL, "এপ্রিল" to Month.APRIL,
            "may" to Month.MAY, "মে" to Month.MAY,
            "june" to Month.JUNE, "jun" to Month.JUNE, "জুন" to Month.JUNE,
            "july" to Month.JULY, "jul" to Month.JULY, "জুলাই" to Month.JULY,
            "august" to Month.AUGUST, "aug" to Month.AUGUST, "আগস্ট" to Month.AUGUST,
            "september" to Month.SEPTEMBER, "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "সেপ্টেম্বর" to Month.SEPTEMBER,
            "october" to Month.OCTOBER, "oct" to Month.OCTOBER, "অক্টোবর" to Month.OCTOBER,
            "november" to Month.NOVEMBER, "nov" to Month.NOVEMBER, "নভেম্বর" to Month.NOVEMBER,
            "december" to Month.DECEMBER, "dec" to Month.DECEMBER, "ডিসেম্বর" to Month.DECEMBER,
        )

        private val MONTH_DAY_REGEX = Regex("(?<=^|\\s)(${MONTH_MAP.keys.joinToString("|")})\\s+(\\d{1,2})(?=$|\\s|[,.!?।])", RegexOption.IGNORE_CASE)
        private val DAY_MONTH_REGEX = Regex("(?<=^|\\s)(\\d{1,2})\\s+(${MONTH_MAP.keys.joinToString("|")})(?=$|\\s|[,.!?।])", RegexOption.IGNORE_CASE)

        private val LOCATION_REGEX = Regex("\\b(?:at\\s+location|location)\\s+([A-Za-z0-9 ,.-]{2,60})", RegexOption.IGNORE_CASE)

        private val LABEL_NOISE_REGEX = Regex(
            "(\\b(?:set|create|add|start|make|schedule|remind|reminder|alarm|timer|calendar|event|for|at|on|in|me|my|to|a|an|the|please|every|daily|weekly|monthly|weekdays?|next|today|tomorrow|yesterday|day after tomorrow|morning|afternoon|noon|evening|night|tonight|am|pm|monday|tuesday|wednesday|thursday|friday|saturday|sunday|mon|tue|wed|thu|fri|sat|sun|koro|dao|diyo|kore|chalu|baniye|ekta|amar|amake|mone|koriye|agamikal|kal|kalke|aj|ajke|porshu|sokal|shokal|dupur|bikel|sondha|rat|raat|shombar|mongolbar|budhbar|brihoshpotibar|shukrobar|shonibar|robibar|protidin|proti|er)\\b|আগামীকাল|কালকে|কাল|আজকে|আজ|পরশু|আগামী|সকাল|দুপুর|বিকেল|বিকাল|সন্ধ্যা|রাত|সোমবার|মঙ্গলবার|বুধবার|বৃহস্পতিবার|শুক্রবার|শনিবার|রবিবার|প্রতিদিন|প্রতি|অ্যালার্ম|এলার্ম|টাইমার|রিমাইন্ডার|ক্যালেন্ডার|ইভেন্ট|দাও|করো|দিও|মনে|করিয়ে|করিয়ে|তৈরি|চালু|সেট|আমাকে|একটা|আমার|জন্য|সাড়ে|সাড়ে|পর)",
            RegexOption.IGNORE_CASE,
        )
    }
}
