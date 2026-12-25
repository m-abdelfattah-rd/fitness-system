package com.mohammad.sport.domain

import kotlin.math.abs

/** Pure trend + estimated-1RM analysis over logged gym sets. No silent defaults:
 *  invalid sets are dropped, high-rep sets get no 1RM estimate (unreliable). */
data class GymSetPoint(val exerciseName: String, val reps: Int, val weightKg: Double, val loggedAtMillis: Long)

enum class TrendDirection { UP, FLAT, DOWN, NOT_ENOUGH_DATA }

/** ملخص تقدير 1RM لتمرين واحد زي ما شاشة التقدم بتعرضه. */
data class OneRmSummary(
    val exerciseName: String,
    val bestKg: Double?,
    val latestKg: Double?,
    val direction: TrendDirection
)

data class ExerciseTrend(
    val exerciseName: String,
    val sessions: Int,
    val bestWeightKg: Double,
    val bestEstimatedOneRmKg: Double?,
    val latestEstimatedOneRmKg: Double?,
    val slopeKgPerWeek: Double?,
    val direction: TrendDirection,
    val totalVolumeKg: Double,
    val personalRecordCount: Int,
    val plateau: Boolean,
)

object StrengthTrends {
    /** Epley estimate; exact at 1 rep; null outside 1..12 reps or weight<=0 (bodyweight). */
    fun estimatedOneRmKg(weightKg: Double, reps: Int): Double? = when {
        !weightKg.isFinite() || weightKg <= 0.0 || reps !in 1..12 -> null
        reps == 1 -> weightKg
        else -> weightKg * (1.0 + reps / 30.0)
    }

    /** التمارين اللي ليها تقدير 1RM، الأعلى تقدير الأول. */
    fun oneRmSummaries(trends: List<ExerciseTrend>): List<OneRmSummary> =
        trends.mapNotNull { trend ->
            trend.bestEstimatedOneRmKg?.let { best ->
                OneRmSummary(
                    exerciseName = trend.exerciseName,
                    bestKg = best,
                    latestKg = trend.latestEstimatedOneRmKg,
                    direction = trend.direction
                )
            }
        }.sortedByDescending { it.bestKg ?: 0.0 }

    /** سطر واحد للعرض: أعلى تقدير، وآخر جلسة، والاتجاه — أرقام غربية وتسميات عربية. */
    fun oneRmLine(summary: OneRmSummary): String {
        val best = summary.bestKg?.let { formatKg(it) } ?: "—"
        val latest = summary.latestKg?.let { formatKg(it) } ?: "—"
        return "${summary.exerciseName}: أعلى تقدير $best كجم · آخر جلسة $latest كجم · " +
            directionLabel(summary.direction)
    }

    /** كلمة الاتجاه بالعربي. */
    fun directionLabel(direction: TrendDirection): String = when (direction) {
        TrendDirection.UP -> "في تحسن"
        TrendDirection.FLAT -> "ثابت"
        TrendDirection.DOWN -> "في نزول"
        TrendDirection.NOT_ENOUGH_DATA -> "محتاج بيانات أكتر"
    }

    /** عدد عشري واحد على الأكثر، والأرقام لاتينية زي باقي الشاشات. */
    private fun formatKg(value: Double): String {
        val rounded = kotlin.math.round(value * 10.0) / 10.0
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            rounded.toString()
        }
    }

    fun analyze(sets: List<GymSetPoint>): List<ExerciseTrend> =
        sets.filter { it.exerciseName.isNotBlank() && it.reps in 1..1000 && it.weightKg.isFinite() && it.weightKg >= 0.0 && it.loggedAtMillis >= 0L }
            .groupBy { it.exerciseName.trim() }
            .map { (name, own) -> trend(name, own.sortedBy { it.loggedAtMillis }) }
            .sortedByDescending { it.bestEstimatedOneRmKg ?: 0.0 }

    private fun trend(name: String, sets: List<GymSetPoint>): ExerciseTrend {
        val dayMs = 86_400_000L
        // Best e1RM per training day.
        val dailyBest = sets.mapNotNull { s -> estimatedOneRmKg(s.weightKg, s.reps)?.let { (s.loggedAtMillis / dayMs) to it } }
            .groupBy({ it.first }, { it.second }).mapValues { it.value.max() }.toSortedMap()
        val points = dailyBest.entries.map { (day, best) -> day.toDouble() to best }
        val slopePerWeek = linearSlope(points)?.times(7.0)
        val direction = when {
            points.size < 3 || slopePerWeek == null -> TrendDirection.NOT_ENOUGH_DATA
            slopePerWeek > 0.25 -> TrendDirection.UP
            slopePerWeek < -0.25 -> TrendDirection.DOWN
            else -> TrendDirection.FLAT
        }
        var runningBest = Double.NEGATIVE_INFINITY; var prs = 0
        for ((_, best) in points) if (best > runningBest) { runningBest = best; prs++ }
        val lastThree = points.takeLast(3).map { it.second }
        val plateau = lastThree.size == 3 && (lastThree.max() - lastThree.min()) <= 0.5
        return ExerciseTrend(
            exerciseName = name,
            sessions = sets.map { it.loggedAtMillis / dayMs }.distinct().size,
            bestWeightKg = sets.maxOf { it.weightKg },
            bestEstimatedOneRmKg = points.maxOfOrNull { it.second },
            latestEstimatedOneRmKg = points.lastOrNull()?.second,
            slopeKgPerWeek = slopePerWeek,
            direction = direction,
            totalVolumeKg = sets.sumOf { it.reps * it.weightKg },
            personalRecordCount = prs,
            plateau = plateau,
        )
    }

    private fun linearSlope(points: List<Pair<Double, Double>>): Double? {
        if (points.size < 2) return null
        val mx = points.map { it.first }.average(); val my = points.map { it.second }.average()
        val den = points.sumOf { (it.first - mx) * (it.first - mx) }
        if (abs(den) < 1e-9) return null
        return points.sumOf { (it.first - mx) * (it.second - my) } / den
    }
}
