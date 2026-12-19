package com.mohammad.sport.domain

/**
 * Exercise-calorie estimation, ported from SparkyFitness
 * (`SparkyFitnessServer/services/CalorieCalculationService.ts`, `MET_VALUES`
 * and `prepareCalorieEstimator`): a MET table per category and level, and
 * kcal/min = MET x 3.5 x weightKg / 200, with a female x0.9 factor and an
 * age reduction above 30. Strength intensity via Brzycki 1RM is NOT ported
 * (it needs logged sets); this slice uses duration x MET by category/level.
 * No silent defaults: a missing/invalid weight or a non-positive duration
 * returns [BurnResult.Missing] naming the gap. A computed value is stored
 * once at logging time (`WorkoutEntity.kcalBurned`); `null` means unknown.
 */
object ExerciseCalories {

    /** SparkyFitness MET categories; OTHER is its default row. */
    enum class Category { CARDIO, STRENGTH, OLYMPIC, POWERLIFTING, STRONGMAN, PLYOMETRICS, STRETCHING, OTHER }

    /** SparkyFitness levels: beginner / intermediate / expert. */
    enum class Level { BEGINNER, INTERMEDIATE, EXPERT }

    enum class MissingInput { WEIGHT, DURATION }

    sealed interface BurnResult {
        data class Computed(val kcal: Double) : BurnResult
        data class Missing(val reasons: Set<MissingInput>) : BurnResult
    }

    // SparkyFitness MET_VALUES: (beginner, intermediate, expert) per category.
    private val metTable: Map<Category, Triple<Double, Double, Double>> = mapOf(
        Category.CARDIO to Triple(6.0, 7.0, 8.0), Category.STRENGTH to Triple(4.0, 5.0, 6.0),
        Category.OLYMPIC to Triple(5.0, 6.0, 7.0), Category.POWERLIFTING to Triple(5.0, 6.0, 7.0),
        Category.STRONGMAN to Triple(7.0, 8.0, 9.0), Category.PLYOMETRICS to Triple(6.0, 7.0, 8.0),
        Category.STRETCHING to Triple(2.0, 2.5, 3.0), Category.OTHER to Triple(3.0, 3.5, 4.0)
    )

    /** MET for a category and level; floored at 1.0 like the source. */
    fun metFor(category: Category, level: Level): Double {
        val (beginner, intermediate, expert) = metTable.getValue(category)
        return when (level) {
            Level.BEGINNER -> beginner
            Level.INTERMEDIATE -> intermediate
            Level.EXPERT -> expert
        }.coerceAtLeast(1.0)
    }

    /** Estimated burn for [durationMinutes] at the given MET; [ageYears] is the year-precision age. */
    fun estimateKcal(
        category: Category,
        level: Level,
        weightKg: Double?,
        durationMinutes: Double,
        sex: String,
        ageYears: Int
    ): BurnResult {
        val missing = buildSet {
            if (weightKg == null || !weightKg.isFinite() || weightKg <= 0.0) add(MissingInput.WEIGHT)
            if (!durationMinutes.isFinite() || durationMinutes <= 0.0) add(MissingInput.DURATION)
        }
        if (missing.isNotEmpty()) return BurnResult.Missing(missing)
        var kcal = metFor(category, level) * 3.5 * weightKg!! / 200.0 * durationMinutes
        if (sex == "FEMALE") kcal *= 0.9
        if (ageYears > 30) {
            // 0.5% per full 5 years over 30, reduction capped at 15%.
            val factor = 1.0 - ((ageYears - 30) / 5) * 0.005
            kcal *= maxOf(0.85, factor)
        }
        return BurnResult.Computed(kcal)
    }

    /** Maps a catalog body region to a MET category (upper/lower/core are resistance work, posture is stretching). */
    fun categoryFor(catalogCategory: String): Category = when (catalogCategory) {
        "upper", "lower", "core" -> Category.STRENGTH
        "posture" -> Category.STRETCHING
        else -> Category.OTHER
    }

    /**
     * Dynamic/net remaining calories: goal − eaten + burned, floored at 0.
     * When the calorie engine (PR #65) lands on main, this moves into
     * CalorieEngine and the hook calls it there.
     */
    fun netRemainingKcal(targetKcal: Int, eatenKcal: Int, burnedKcal: Int): Int =
        maxOf(0, targetKcal - eatenKcal + burnedKcal)
}
