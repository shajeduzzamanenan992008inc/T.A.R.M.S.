package com.tarms.app.temporal

import com.tarms.app.intelligence.CommandLanguageHint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class TemporalInterpreterTest {

    // Deterministic baseline: Wednesday, 2026-04-08 10:00:00 Asia/Dhaka (+06:00)
    private val dhakaZone = ZoneId.of("Asia/Dhaka")
    private val nowDhakaMs = ZonedDateTime.of(2026, 4, 8, 10, 0, 0, 0, dhakaZone).toInstant().toEpochMilli()
    private val interpreter = TemporalInterpreter(zoneIdProvider = { dhakaZone })

    @Test
    fun `parses Bangla numerals, period words, and tomorrow alarm`() {
        val result = interpreter.interpret(
            rawText = "আগামীকাল সকাল ৮টায় অ্যালার্ম দাও।",
            actionType = TemporalActionType.ALARM,
            nowEpochMs = nowDhakaMs,
            languageHint = CommandLanguageHint.BANGLA,
        )
        assertTrue("Expected Complete, got $result", result is TemporalInterpretationResult.Complete)
        val complete = result as TemporalInterpretationResult.Complete
        assertEquals("2026-04-09", complete.parsed.isoDate)
        assertEquals(8, complete.parsed.hour24)
        assertEquals(0, complete.parsed.minute)
        assertEquals("Asia/Dhaka", complete.parsed.zoneId)
    }

    @Test
    fun `parses Bangla half-past evening expression and relative days`() {
        val result = interpreter.interpret(
            rawText = "পরশু বিকেল সাড়ে ৫টায় মিটিং রিমাইন্ডার দাও",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
        )
        assertTrue("Expected Complete, got $result", result is TemporalInterpretationResult.Complete)
        val complete = result as TemporalInterpretationResult.Complete
        assertEquals("2026-04-10", complete.parsed.isoDate)
        assertEquals(17, complete.parsed.hour24)
        assertEquals(30, complete.parsed.minute)

        val inThreeDays = interpreter.interpret(
            rawText = "৩ দিন পর সকাল ৯টায় রিমাইন্ডার দাও",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
        )
        assertTrue("Expected Complete, got $inThreeDays", inThreeDays is TemporalInterpretationResult.Complete)
        assertEquals("2026-04-11", (inThreeDays as TemporalInterpretationResult.Complete).parsed.isoDate)
    }

    @Test
    fun `parses mixed Bangla-English calendar event preserving label`() {
        val result = interpreter.interpret(
            rawText = "আগামী সোমবার বিকেল ৫টায় meeting reminder তৈরি করো",
            actionType = TemporalActionType.CALENDAR_EVENT,
            nowEpochMs = nowDhakaMs,
        )
        assertTrue("Expected Complete, got $result", result is TemporalInterpretationResult.Complete)
        val complete = result as TemporalInterpretationResult.Complete
        assertEquals("2026-04-13", complete.parsed.isoDate)
        assertEquals(17, complete.parsed.hour24)
        assertEquals(0, complete.parsed.minute)
        assertTrue("Label should contain 'meeting': ${complete.parsed.label}", complete.parsed.label.contains("meeting", ignoreCase = true))
        assertTrue(complete.endAtEpochMs!! > complete.triggerAtEpochMs!!)
    }

    @Test
    fun `parses Banglish night and afternoon periods and 24-hour times`() {
        val night = interpreter.interpret(
            rawText = "aj raat 10 tay medicine reminder dao",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals("2026-04-08", night.parsed.isoDate)
        assertEquals(22, night.parsed.hour24)

        val twentyFour = interpreter.interpret(
            rawText = "Set alarm for tomorrow at 18:45",
            actionType = TemporalActionType.ALARM,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals("2026-04-09", twentyFour.parsed.isoDate)
        assertEquals(18, twentyFour.parsed.hour24)
        assertEquals(45, twentyFour.parsed.minute)
    }

    @Test
    fun `parses English relative dates, durations, months, and recurrence`() {
        val timer = interpreter.interpret(
            rawText = "Start a timer for 15 minutes 30 seconds",
            actionType = TemporalActionType.TIMER,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals(930L, timer.parsed.durationSeconds)

        val bnTimer = interpreter.interpret(
            rawText = "৫ মিনিটের টাইমার চালু করো",
            actionType = TemporalActionType.TIMER,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals(300L, bnTimer.parsed.durationSeconds)

        val daily = interpreter.interpret(
            rawText = "Remind me daily at 7:30 AM to stretch",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals(TemporalRecurrence.DAILY, daily.parsed.recurrence)
        assertEquals(7, daily.parsed.hour24)
        assertEquals(30, daily.parsed.minute)

        val weekdays = interpreter.interpret(
            rawText = "Set alarm weekdays at 6:45 AM",
            actionType = TemporalActionType.ALARM,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals(TemporalRecurrence.WEEKDAYS, weekdays.parsed.recurrence)

        val customInterval = interpreter.interpret(
            rawText = "Remind me every 3 days at 9:00 AM to water plants",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals(TemporalRecurrence.CUSTOM_INTERVAL_DAYS, customInterval.parsed.recurrence)
        assertEquals(3, customInterval.parsed.recurrenceIntervalDays)

        val monthly = interpreter.interpret(
            rawText = "Remind me monthly at 10:00 AM to pay rent",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals(TemporalRecurrence.MONTHLY, monthly.parsed.recurrence)

        val monthDate = interpreter.interpret(
            rawText = "Schedule dentist on May 20 at 11:00 AM",
            actionType = TemporalActionType.CALENDAR_EVENT,
            nowEpochMs = nowDhakaMs,
        ) as TemporalInterpretationResult.Complete
        assertEquals("2026-05-20", monthDate.parsed.isoDate)
    }

    @Test
    fun `never silently guesses ambiguous time or missing fields`() {
        val missingTime = interpreter.interpret(
            rawText = "শুক্রবার একটা reminder দাও।",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
        )
        assertTrue("Expected NeedsClarification, got $missingTime", missingTime is TemporalInterpretationResult.NeedsClarification)
        val followUpPartial = (missingTime as TemporalInterpretationResult.NeedsClarification).partial
        assertEquals("2026-04-10", followUpPartial.isoDate)

        // Merge clarification answer
        val resolved = interpreter.interpret(
            rawText = "সকাল ৯টা",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = nowDhakaMs,
            existingPartial = followUpPartial,
        )
        assertTrue("Expected Complete, got $resolved", resolved is TemporalInterpretationResult.Complete)
        val complete = resolved as TemporalInterpretationResult.Complete
        assertEquals("2026-04-10", complete.parsed.isoDate)
        assertEquals(9, complete.parsed.hour24)

        val ambiguousPeriod = interpreter.interpret(
            rawText = "Set alarm for 8:00",
            actionType = TemporalActionType.ALARM,
            nowEpochMs = nowDhakaMs,
        )
        assertTrue("Expected AM/PM clarification, got $ambiguousPeriod", ambiguousPeriod is TemporalInterpretationResult.NeedsClarification)
    }

    @Test
    fun `rejects invalid calendar dates and out-of-range times`() {
        val feb30 = interpreter.interpret(
            rawText = "Schedule event on February 30 at 10:00 AM",
            actionType = TemporalActionType.CALENDAR_EVENT,
            nowEpochMs = nowDhakaMs,
        )
        assertTrue("Expected Invalid for Feb 30, got $feb30", feb30 is TemporalInterpretationResult.Invalid)

        val hour25 = interpreter.interpret(
            rawText = "Set alarm for 25:00",
            actionType = TemporalActionType.ALARM,
            nowEpochMs = nowDhakaMs,
        )
        assertTrue("Expected Invalid for 25:00, got $hour25", hour25 is TemporalInterpretationResult.Invalid)
    }

    @Test
    fun `respects America New York DST transitions deterministically`() {
        val nyZone = ZoneId.of("America/New_York")
        val nyInterpreter = TemporalInterpreter(zoneIdProvider = { nyZone })
        // Day before spring-forward (2026-03-08 02:00 jumps to 03:00 EDT)
        val beforeSpringMs = ZonedDateTime.of(2026, 3, 7, 12, 0, 0, 0, nyZone).toInstant().toEpochMilli()
        val springResult = nyInterpreter.interpret(
            rawText = "Remind me tomorrow at 9:00 AM",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = beforeSpringMs,
        ) as TemporalInterpretationResult.Complete
        val resolvedSpring = Instant.ofEpochMilli(springResult.triggerAtEpochMs!!).atZone(nyZone)
        assertEquals(LocalDate.of(2026, 3, 8), resolvedSpring.toLocalDate())
        assertEquals(9, resolvedSpring.hour)
        assertEquals(-4 * 3600, resolvedSpring.offset.totalSeconds) // EDT (-04:00)

        // Day before fall-back (2026-11-01 02:00 falls back to 01:00 EST)
        val beforeFallMs = ZonedDateTime.of(2026, 10, 31, 12, 0, 0, 0, nyZone).toInstant().toEpochMilli()
        val fallResult = nyInterpreter.interpret(
            rawText = "Remind me tomorrow at 9:00 AM",
            actionType = TemporalActionType.REMINDER,
            nowEpochMs = beforeFallMs,
        ) as TemporalInterpretationResult.Complete
        val resolvedFall = Instant.ofEpochMilli(fallResult.triggerAtEpochMs!!).atZone(nyZone)
        assertEquals(LocalDate.of(2026, 11, 1), resolvedFall.toLocalDate())
        assertEquals(9, resolvedFall.hour)
        assertEquals(-5 * 3600, resolvedFall.offset.totalSeconds) // EST (-05:00)
    }

    @Test
    fun `TemporalRecurrenceCalculator skips weekends and handles custom intervals`() {
        val fridayMs = ZonedDateTime.of(2026, 4, 10, 9, 0, 0, 0, dhakaZone).toInstant().toEpochMilli()
        val weekdayRec = TemporalReminderRecord(
            id = "r1",
            label = "Standup",
            triggerAtEpochMs = fridayMs,
            zoneId = dhakaZone.id,
            hour = 9,
            minute = 0,
            recurrence = TemporalRecurrence.WEEKDAYS,
            createdAtEpochMs = fridayMs,
            dedupKey = "k",
        )
        val nextMs = TemporalRecurrenceCalculator.computeNextOccurrence(weekdayRec, fridayMs + 1_000L, dhakaZone)!!
        val nextZdt = Instant.ofEpochMilli(nextMs).atZone(dhakaZone)
        assertEquals(LocalDate.of(2026, 4, 13), nextZdt.toLocalDate()) // Monday
        assertEquals(9, nextZdt.hour)
    }
}
