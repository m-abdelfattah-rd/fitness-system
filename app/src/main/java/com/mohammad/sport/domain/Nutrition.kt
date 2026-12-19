package com.mohammad.sport.domain

data class Macros(val proteinG: Double, val carbsG: Double, val fatG: Double) {
    val kcal: Double get() = proteinG * 4 + carbsG * 4 + fatG * 9
}

object Nutrition {

    fun bmrMifflin(sex: String, weightKg: Double, heightCm: Double, ageYears: Int): Double {
        require(weightKg.isFinite() && weightKg > 0.0) { "Weight must be positive" }
        require(heightCm.isFinite() && heightCm > 0.0) { "Height must be positive" }
        require(ageYears in 12..90) { "Age is outside the supported range" }
        val sexOffset = when (sex) {
            "MALE" -> 5.0
            "FEMALE" -> -161.0
            else -> throw IllegalArgumentException("Unknown sex: $sex")
        }
        return 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears + sexOffset
    }

    // SparkyFitness ACTIVITY_MULTIPLIERS: "none" is 1.0 (zero activity: TDEE = BMR).
    fun activityFactor(activity: String): Double = when (activity) {
        "NONE" -> 1.0
        "SEDENTARY" -> 1.2
        "LIGHT" -> 1.375
        "MODERATE" -> 1.55
        "ACTIVE" -> 1.725
        "VERY_ACTIVE" -> 1.9
        else -> throw IllegalArgumentException("Unknown activity: $activity")
    }

    fun tdee(bmr: Double, activity: String): Double {
        require(bmr.isFinite() && bmr > 0.0) { "BMR must be positive" }
        return bmr * activityFactor(activity)
    }

    fun baseTargetKcal(tdee: Double, goal: String): Double {
        require(tdee.isFinite() && tdee > 0.0) { "TDEE must be positive" }
        return when (goal) {
            "CUT" -> tdee - 500.0
            "BULK" -> tdee + 300.0
            "MAINTAIN" -> tdee
            else -> throw IllegalArgumentException("Unknown goal: $goal")
        }
    }

    fun macros(targetKcal: Double, weightKg: Double, goal: String): Macros {
        require(targetKcal.isFinite() && targetKcal > 0.0) { "Calorie target must be positive" }
        require(weightKg.isFinite() && weightKg > 0.0) { "Weight must be positive" }
        val proteinPerKg = when (goal) {
            "CUT" -> 2.0
            "BULK" -> 1.8
            "MAINTAIN" -> 1.6
            else -> throw IllegalArgumentException("Unknown goal: $goal")
        }
        val protein = proteinPerKg * weightKg
        val fat = (targetKcal * 0.25) / 9.0
        val carbs = ((targetKcal - protein * 4.0 - fat * 9.0) / 4.0).coerceAtLeast(0.0)
        return Macros(protein, carbs, fat)
    }

    /**
     * Guard-railed weekly adjustment, in kcal/day.
     * Needs at least 10 logged days and a 7-day weight trend.
     * Capped at +/- 200 kcal/day so water-weight swings cannot wreck the target.
     */
    fun weeklyAdjustmentKcal(trendKgPerWeek: Double?, loggedDays: Int): Int {
        if (trendKgPerWeek == null || loggedDays < 10) return 0
        val impliedDailySurplus = trendKgPerWeek * 7700.0 / 7.0
        return (-impliedDailySurplus).coerceIn(-200.0, 200.0).toInt()
    }

    fun weightTrendKgPerWeek(points: List<Pair<Long, Double>>): Double? {
        if (points.size < 4) return null
        val sorted = points.sortedBy { it.first }
        val first = sorted.first()
        val last = sorted.last()
        val days = (last.first - first.first).toDouble()
        if (days < 5.0) return null
        return (last.second - first.second) / days * 7.0
    }
}
