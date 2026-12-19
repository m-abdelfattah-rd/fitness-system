package com.mohammad.sport

import com.mohammad.sport.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class WaterFastingTest {

    // Water goal: 80kg * 35 = 2800; training +500 = 3300
    @Test fun waterGoalFromWeight() {
        assertEquals(2800, WaterGoal.goalMl(80.0, false))
        assertEquals(3300, WaterGoal.goalMl(80.0, true))
    }

    @Test fun waterGoalClamped() {
        assertEquals(1500, WaterGoal.goalMl(30.0, false))   // 1050 -> floor
        assertEquals(4500, WaterGoal.goalMl(150.0, true))   // 5750 -> cap
    }

    @Test(expected = IllegalArgumentException::class)
    fun waterGoalRejectsBadWeight() { WaterGoal.goalMl(10.0, false) }

    @Test fun resolveGoalFromWeightNotSavedDefault() {
        // 80 kg, non-training -> 2800 computed; training -> 3300
        assertEquals(2800, WaterGoal.resolveGoalMl(null, 80.0, false))
        assertEquals(3300, WaterGoal.resolveGoalMl(null, 80.0, true))
        // saved goal wins over computed
        assertEquals(2500, WaterGoal.resolveGoalMl(2500, 80.0, false))
        // no weight -> no goal at all, never a silent 2000
        assertNull(WaterGoal.resolveGoalMl(null, null, false))
        assertNull(WaterGoal.resolveGoalMl(null, 10.0, false))
    }

    @Test fun cupsForGoalRoundsUp() {
        assertEquals(12, WaterGoal.cupsForGoal(2800, 250))  // 11.2 -> 12
        assertEquals(8, WaterGoal.cupsForGoal(2000, 250))
    }

    @Test fun waterDayLogAndUndo() {
        var day = WaterDay(LocalDate.of(2026, 12, 17), 2000)
        day = day.addCup().addCup(500)
        assertEquals(750, day.totalMl)
        assertEquals(1250, day.remainingMl)
        assertEquals(37, day.percent)
        assertFalse(day.goalReached)
        day = day.removeLast()
        assertEquals(250, day.totalMl)
        assertEquals(250, WaterDay(day.date, 2000).removeLast().let { day.totalMl })
    }

    @Test fun waterGoalReached() {
        var day = WaterDay(LocalDate.of(2026, 12, 17), 500)
        day = day.addCup().addCup()
        assertTrue(day.goalReached)
        assertEquals(0, day.remainingMl)
        assertEquals(100, day.percent)
    }

    // Fasting 16:8 starting 20:00 ends 12:00 next day
    @Test fun fastingTargetAndProgress() {
        val start = LocalDateTime.of(2026, 12, 17, 20, 0)
        val fast = FastSession(start, FastingPlan.H16_8)
        assertEquals(LocalDateTime.of(2026, 12, 18, 12, 0), fast.targetEnd)
        val mid = LocalDateTime.of(2026, 12, 18, 4, 0)  // 8h in
        assertEquals(50, fast.percentAt(mid))
        assertEquals(8 * 60L, fast.remainingAt(mid).toMinutes())
        assertFalse(fast.isCompleteAt(mid))
        assertTrue(fast.isCompleteAt(fast.targetEnd))
    }

    @Test fun fastingFinishSuccessAndEarly() {
        val start = LocalDateTime.of(2026, 12, 17, 20, 0)
        val done = FastSession(start, FastingPlan.H16_8)
            .finish(LocalDateTime.of(2026, 12, 18, 12, 30))
        assertTrue(done.succeeded)
        val early = FastSession(start, FastingPlan.H16_8)
            .finish(LocalDateTime.of(2026, 12, 18, 8, 0))
        assertFalse(early.succeeded)
    }

    @Test(expected = IllegalArgumentException::class)
    fun fastingRejectsEndBeforeStart() {
        FastSession(LocalDateTime.of(2026, 12, 17, 20, 0), FastingPlan.H16_8)
            .finish(LocalDateTime.of(2026, 12, 17, 19, 0))
    }

    @Test fun eatingWindowWrapsMidnight() {
        // first meal 12:00, 16:8 -> eat 12..20
        assertTrue(FastingSchedule.isEatingHour(12, 12, FastingPlan.H16_8))
        assertTrue(FastingSchedule.isEatingHour(19, 12, FastingPlan.H16_8))
        assertFalse(FastingSchedule.isEatingHour(20, 12, FastingPlan.H16_8))
        assertFalse(FastingSchedule.isEatingHour(8, 12, FastingPlan.H16_8))
        // first meal 20:00, 12:12 -> eat 20..08
        assertTrue(FastingSchedule.isEatingHour(2, 20, FastingPlan.H12_12))
        assertFalse(FastingSchedule.isEatingHour(10, 20, FastingPlan.H12_12))
    }

    // الأنماط التلاتة اللي MFP بيدعمها، والافتراضي 16:8، وأي اسم قديم يرجع للافتراضي
    @Test fun fastingPlansMatchMfpAndOldNamesFallBack() {
        assertEquals(FastingPlan.H16_8, FastingPlan.Default)
        assertEquals(FastingPlan.H12_12, FastingPlan.fromStored("H12_12"))
        assertEquals(FastingPlan.H14_10, FastingPlan.fromStored("H14_10"))
        assertEquals(FastingPlan.H16_8, FastingPlan.fromStored("H16_8"))
        assertEquals(FastingPlan.H16_8, FastingPlan.fromStored("H18_6"))
        assertEquals(FastingPlan.H16_8, FastingPlan.fromStored("OMAD"))
        assertEquals(FastingPlan.H16_8, FastingPlan.fromStored(null))
    }

    // Hijri: 2026-12-17 Gregorian = 7 Rajab 1448 AH (java.time Umm al-Qura)
    @Test fun hijriConversionRoundTrip() {
        val g = LocalDate.of(2026, 12, 17)
        val h = HijriCalendar.fromGregorian(g)
        assertEquals(g, HijriCalendar.toGregorian(h))
        assertTrue(h.month in 1..12 && h.day in 1..30)
        assertTrue(h.formatAr().contains("هـ"))
    }

    @Test fun ramadanDetection() {
        // 1 Ramadan 1447 = 2026-02-18 (Umm al-Qura, may shift +-1 by sighting)
        val first = HijriCalendar.toGregorian(HijriDay(1447, 9, 1))
        assertTrue(HijriCalendar.isRamadan(first))
        assertEquals(0L, HijriCalendar.daysUntilRamadan(first))
        val before = first.minusDays(10)
        assertEquals(10L, HijriCalendar.daysUntilRamadan(before))
    }

    @Test fun whiteDaysAndWeekdayFast() {
        val white = HijriCalendar.toGregorian(HijriDay(1448, 7, 13))
        assertTrue(HijriCalendar.isWhiteDay(white))
        assertFalse(HijriCalendar.isWhiteDay(white.plusDays(5)))
        // 2026-12-17 is a Thursday
        assertTrue(HijriCalendar.isMondayOrThursday(LocalDate.of(2026, 12, 17)))
        assertFalse(HijriCalendar.isMondayOrThursday(LocalDate.of(2026, 12, 18)))
    }
}
