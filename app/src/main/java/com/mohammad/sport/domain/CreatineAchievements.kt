package com.mohammad.sport.domain

import java.time.LocalDate
import java.time.YearMonth

/** One day of explicit user-confirmed achievements. No silent defaults anywhere. */
data class DayAchievements(
    val date: LocalDate,
    val creatineGrams: Double? = null, // null = not taken / not recorded, never assumed
    val waterGoalMet: Boolean = false,
    val gymSession: Boolean = false,
    val fastingCompleted: Boolean = false,
    val sleepLogged: Boolean = false,
    val walkingLogged: Boolean = false,
    val foodLogged: Boolean = false
) {
    val score: Int get() = listOf(
        creatineGrams != null, waterGoalMet, gymSession,
        fastingCompleted, sleepLogged, walkingLogged, foodLogged
    ).count { it }
}

object Creatine {
    /** User sets their own dose explicitly; returns null for invalid input instead of inventing one. */
    /** جرعة الكرياتين: نفس قارئ الأرقام المستخدم في باقي التطبيق، وبعدين حد الجرعة. */
    fun validateGrams(raw: String?): Double? {
        val text = raw ?: return null
        return parseLocalizedDecimal(text)?.takeIf { it > 0.0 && it <= 30.0 }
    }

    fun currentStreak(days: Map<LocalDate, DayAchievements>, today: LocalDate): Int {
        var streak = 0
        var d = if (days[today]?.creatineGrams != null) today else today.minusDays(1)
        while (days[d]?.creatineGrams != null) { streak++; d = d.minusDays(1) }
        return streak
    }

    fun adherencePercent(days: Map<LocalDate, DayAchievements>, month: YearMonth): Int {
        val inMonth = days.values.filter { YearMonth.from(it.date) == month }
        if (inMonth.isEmpty()) return 0
        return inMonth.count { it.creatineGrams != null } * 100 / month.lengthOfMonth()
    }
}

object AchievementsCalendar {
    /** Monday-first cells; null = padding before month start. */
    fun cells(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        val pad = first.dayOfWeek.value - 1
        return List(pad) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
    }

    fun monthScore(days: Map<LocalDate, DayAchievements>, month: YearMonth): Int =
        days.values.filter { YearMonth.from(it.date) == month }.sumOf { it.score }
}
