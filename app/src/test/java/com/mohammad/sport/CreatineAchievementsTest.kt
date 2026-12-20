package com.mohammad.sport

import com.mohammad.sport.domain.AchievementsCalendar
import com.mohammad.sport.domain.Creatine
import com.mohammad.sport.domain.DayAchievements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CreatineAchievementsTest {
    @Test fun noSilentDose() {
        assertNull(Creatine.validateGrams(null)); assertNull(Creatine.validateGrams(""))
        assertNull(Creatine.validateGrams("0")); assertNull(Creatine.validateGrams("-5"))
        assertEquals(5.0, Creatine.validateGrams("5")!!, 0.0)
        assertEquals(2.5, Creatine.validateGrams("٢٫٥")!!, 0.0)
        assertEquals(5.0, Creatine.validateGrams("٥")!!, 0.0)
        assertNull(Creatine.validateGrams("٤٠"))
    }
    @Test fun streakAndAdherence() {
        val t = LocalDate.of(2026, 12, 18)
        val days = (0..2).associate { t.minusDays(it.toLong()) to DayAchievements(t.minusDays(it.toLong()), creatineGrams = 5.0) }
        assertEquals(3, Creatine.currentStreak(days, t))
        assertEquals(9, Creatine.adherencePercent(days, YearMonth.from(t))) // 3/31
    }
    @Test fun calendarCells() {
        val cells = AchievementsCalendar.cells(YearMonth.of(2026, 12)) // Dec 1 2026 = Tuesday
        assertEquals(1, cells.takeWhile { it == null }.size)
        assertEquals(31, cells.count { it != null })
    }
}
