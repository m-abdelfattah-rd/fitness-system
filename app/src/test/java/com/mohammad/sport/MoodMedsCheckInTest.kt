package com.mohammad.sport

import com.mohammad.sport.domain.CheckInRules
import com.mohammad.sport.domain.DailyCheckIn
import com.mohammad.sport.domain.IntakeKind
import com.mohammad.sport.domain.IntakeRules
import com.mohammad.sport.domain.IntakeSchedule
import com.mohammad.sport.domain.IntakeStatus
import com.mohammad.sport.domain.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

class MoodMedsCheckInTest {
    private val monday = LocalDate.of(2026, 12, 14) // Monday

    private fun schedule() = IntakeSchedule(
        id = "vit-d",
        name = "فيتامين د",
        kind = IntakeKind.SUPPLEMENT,
        doseText = "قرص واحد",
        times = listOf(LocalTime.of(21, 0), LocalTime.of(9, 0)),
        weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        startDate = monday,
        endDate = monday.plusDays(14),
    )

    @Test fun checkInNeverDefaultsAndParsesArabicScale() {
        assertEquals(4, CheckInRules.parseScale("٤"))
        assertNull(CheckInRules.parseScale(""))
        assertNull(CheckInRules.parseScale("0"))
        assertNull(CheckInRules.parseScale("6"))
        val partial = DailyCheckIn(monday, mood = Mood.GOOD, updatedAt = monday.atTime(22, 0))
        assertEquals(1, partial.answeredCount)
        assertTrue(!partial.isComplete)
        try {
            DailyCheckIn(monday, energy = 9, updatedAt = monday.atTime(22, 0)); fail("invalid scale accepted")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun moodAverageAndStreakUseOnlyRecordedDays() {
        val days = (0..2).associate { offset ->
            val date = monday.plusDays(offset.toLong())
            date to DailyCheckIn(
                date, mood = Mood.fromScore(3 + offset), energy = 3, stress = 2,
                updatedAt = date.atTime(22, 0),
            )
        }
        assertEquals(4.0, CheckInRules.averageMood(days.values, YearMonth.from(monday))!!, 0.0)
        assertEquals(3, CheckInRules.checkInStreak(days, monday.plusDays(2)))
        assertNull(CheckInRules.averageMood(emptyList(), YearMonth.from(monday)))
    }

    @Test fun scheduleRequiresExplicitDoseTimesAndDays() {
        try {
            schedule().copy(doseText = " "); fail("blank dose accepted")
        } catch (_: IllegalArgumentException) { }
        try {
            schedule().copy(times = emptyList()); fail("empty times accepted")
        } catch (_: IllegalArgumentException) { }
        assertEquals(
            listOf(monday.atTime(9, 0), monday.atTime(21, 0)),
            schedule().occurrencesOn(monday),
        )
        assertTrue(schedule().occurrencesOn(monday.plusDays(1)).isEmpty()) // Tuesday not selected
    }

    @Test fun dueNextMissedAndAdherenceExcludeSnoozedAndUnrecorded() {
        val s = schedule()
        val taken = IntakeRules.log(s, monday.atTime(9, 0), IntakeStatus.TAKEN, monday.atTime(9, 5))
        val skipped = IntakeRules.log(
            s, monday.plusDays(2).atTime(9, 0), IntakeStatus.SKIPPED, monday.plusDays(2).atTime(10, 0),
        )
        val snoozed = IntakeRules.log(
            s, monday.atTime(21, 0), IntakeStatus.SNOOZED, monday.atTime(21, 1),
            snoozeUntil = monday.atTime(22, 0),
        )
        val logs = listOf(taken, skipped, snoozed)
        assertEquals(50, IntakeRules.adherencePercent(logs, YearMonth.from(monday)))
        assertEquals(monday.atTime(21, 0), IntakeRules.nextDue(listOf(s), logs, monday.atTime(10, 0))!!.scheduledAt)
        val missed = IntakeRules.missed(listOf(s), logs, monday.plusDays(1).atTime(12, 0), graceMinutes = 60)
        assertEquals(listOf(monday.atTime(21, 0)), missed.map { it.scheduledAt })
        assertEquals("قرص واحد", taken.doseSnapshot)
    }

    @Test fun snoozeRequiresExplicitFutureTime() {
        val s = schedule()
        try {
            IntakeRules.log(s, monday.atTime(9, 0), IntakeStatus.SNOOZED, monday.atTime(9, 1))
            fail("snooze without time accepted")
        } catch (_: IllegalArgumentException) { }
    }
}
