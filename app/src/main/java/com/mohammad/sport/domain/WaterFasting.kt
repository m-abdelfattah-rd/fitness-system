package com.mohammad.sport.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Duration
import java.time.chrono.HijrahDate
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import kotlin.math.roundToInt

/**
 * Phase 2: water goal/logging, intermittent fasting timer, Hijri dates.
 * Pure Kotlin/JVM logic, no external libraries. HijrahDate is java.time
 * (available on Android API 26+, minSdk of the app).
 * All functions are deterministic; "now" is always passed in.
 */

// ---------- Water ----------

object WaterGoal {
    /**
     * Daily water goal in ml from body weight: 35 ml/kg baseline,
     * +500 ml on training days. Clamped to 1500..4500 ml so a bad
     * weight entry cannot produce a dangerous or absurd goal.
     */
    fun goalMl(weightKg: Double, trainingDay: Boolean): Int {
        require(weightKg in 30.0..300.0) { "weightKg out of range: $weightKg" }
        val base = weightKg * 35.0
        val total = if (trainingDay) base + 500.0 else base
        return total.roundToInt().coerceIn(1500, 4500)
    }

    /**
     * Goal to display: the saved goal wins; otherwise compute from the
     * latest recorded weight (35 ml/kg, +500 training day, clamped).
     * Returns null when there is no saved goal and no usable weight —
     * callers must show no goal and ask, never a silent fixed default.
     * The computed value is display-only until the user confirms it.
     */
    fun resolveGoalMl(savedGoalMl: Int?, latestWeightKg: Double?, trainingDay: Boolean = false): Int? =
        savedGoalMl ?: latestWeightKg?.takeIf { it in 30.0..300.0 }?.let { goalMl(it, trainingDay) }

    /** Cups needed to reach goal with a given cup size (default 250 ml). */
    fun cupsForGoal(goalMl: Int, cupMl: Int = 250): Int {
        require(goalMl > 0 && cupMl > 0) { "goal/cup must be positive" }
        return (goalMl + cupMl - 1) / cupMl
    }
}

data class WaterDay(
    val date: LocalDate,
    val goalMl: Int,
    val entriesMl: List<Int> = emptyList()
) {
    val totalMl: Int get() = entriesMl.sum()
    val remainingMl: Int get() = (goalMl - totalMl).coerceAtLeast(0)
    val percent: Int get() = if (goalMl <= 0) 0 else (totalMl * 100 / goalMl).coerceAtMost(999)
    val goalReached: Boolean get() = totalMl >= goalMl

    fun addCup(cupMl: Int = 250): WaterDay {
        require(cupMl in 50..1000) { "cupMl out of range: $cupMl" }
        return copy(entriesMl = entriesMl + cupMl)
    }

    /** Undo last cup; no-op on empty day. */
    fun removeLast(): WaterDay =
        if (entriesMl.isEmpty()) this else copy(entriesMl = entriesMl.dropLast(1))
}

// ---------- Intermittent fasting ----------

/**
 * أنماط الصيام المتقطع — نفس التلاتة اللي MyFitnessPal Premium بيدعمها بالظبط:
 * 12:12 و14:10 و16:8، مفيش 18:6 عندهم.
 * المصدر: support.myfitnesspal.com/hc/en-us/articles/10983207647117
 * (Track Intermittent Fasting with MyFitnessPal Premium، اتقرأ 19 ديسمبر 2026).
 *
 * H18_6 وH20_4 وOMAD كانوا هنا قبل كده واتشالوا. أي قيمة محفوظة بالاسم القديم
 * بترجع [Default] من [fromStored] بدل ما تفضل حالة ميتة في الكود.
 */
enum class FastingPlan(val fastHours: Int) {
    H12_12(12), H14_10(14), H16_8(16);

    companion object {
        /** الافتراضي 16:8. */
        val Default: FastingPlan = H16_8

        /** يقرأ نمطًا محفوظًا بالاسم؛ أي اسم قديم أو مجهول أو null يرجع [Default]. */
        fun fromStored(name: String?): FastingPlan =
            values().firstOrNull { it.name == name } ?: Default
    }
}

data class FastSession(
    val start: LocalDateTime,
    val plan: FastingPlan,
    val end: LocalDateTime? = null
) {
    val targetEnd: LocalDateTime get() = start.plusHours(plan.fastHours.toLong())

    fun elapsedAt(now: LocalDateTime): Duration =
        Duration.between(start, end ?: now).let { if (it.isNegative) Duration.ZERO else it }

    fun remainingAt(now: LocalDateTime): Duration =
        Duration.between(now, targetEnd).let { if (it.isNegative) Duration.ZERO else it }

    fun percentAt(now: LocalDateTime): Int {
        val totalMin = plan.fastHours * 60L
        val doneMin = elapsedAt(now).toMinutes()
        return (doneMin * 100 / totalMin).toInt().coerceIn(0, 999)
    }

    fun isCompleteAt(now: LocalDateTime): Boolean = !now.isBefore(targetEnd)

    /** Close the fast; closing before start is rejected. */
    fun finish(at: LocalDateTime): FastSession {
        require(!at.isBefore(start)) { "fast end before start" }
        return copy(end = at)
    }

    /** True if the finished fast reached its target duration. */
    val succeeded: Boolean
        get() = end != null && !end.isBefore(targetEnd)
}

object FastingSchedule {
    /** Eating window start/end for a daily plan anchored at first meal hour. */
    fun eatingWindow(firstMealHour: Int, plan: FastingPlan): IntRange {
        require(firstMealHour in 0..23) { "hour out of range" }
        val eatHours = 24 - plan.fastHours
        return firstMealHour until (firstMealHour + eatHours)
    }

    /** Is [hour] inside the eating window (wraps past midnight)? */
    fun isEatingHour(hour: Int, firstMealHour: Int, plan: FastingPlan): Boolean {
        require(hour in 0..23 && firstMealHour in 0..23) { "hour out of range" }
        val eatHours = 24 - plan.fastHours
        val offset = (hour - firstMealHour + 24) % 24
        return offset < eatHours
    }
}

// ---------- Hijri ----------

data class HijriDay(val year: Int, val month: Int, val day: Int) {
    val monthNameAr: String get() = MONTHS_AR[month - 1]
    fun formatAr(): String = "$day $monthNameAr $year هـ"

    companion object {
        val MONTHS_AR = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
    }
}

object HijriCalendar {
    fun fromGregorian(date: LocalDate): HijriDay {
        val h = HijrahDate.from(date)
        return HijriDay(
            h.get(ChronoField.YEAR),
            h.get(ChronoField.MONTH_OF_YEAR),
            h.get(ChronoField.DAY_OF_MONTH)
        )
    }

    fun toGregorian(hijri: HijriDay): LocalDate {
        require(hijri.month in 1..12 && hijri.day in 1..30) { "invalid hijri date" }
        return LocalDate.from(HijrahChronology.INSTANCE.date(hijri.year, hijri.month, hijri.day))
    }

    fun isRamadan(date: LocalDate): Boolean = fromGregorian(date).month == 9

    /** Days until next Ramadan starts (0 if today is 1 Ramadan or inside Ramadan). */
    fun daysUntilRamadan(date: LocalDate): Long {
        val today = fromGregorian(date)
        if (today.month == 9) return 0
        val nextYear = if (today.month < 9) today.year else today.year + 1
        val ramadanStart = toGregorian(HijriDay(nextYear, 9, 1))
        return java.time.temporal.ChronoUnit.DAYS.between(date, ramadanStart)
    }

    /** White days (13,14,15 Hijri) — common voluntary fast days. */
    fun isWhiteDay(date: LocalDate): Boolean = fromGregorian(date).day in 13..15

    /** Monday/Thursday voluntary fast check. */
    fun isMondayOrThursday(date: LocalDate): Boolean =
        date.dayOfWeek == java.time.DayOfWeek.MONDAY ||
            date.dayOfWeek == java.time.DayOfWeek.THURSDAY
}
