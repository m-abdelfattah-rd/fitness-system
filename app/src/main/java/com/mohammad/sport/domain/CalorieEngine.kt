package com.mohammad.sport.domain

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.ProfileEntity
import kotlin.math.roundToInt

/**
 * Calorie and macro engine, ported from SparkyFitness (CodeWithCJ/SparkyFitness).
 * BMR is Mifflin-St Jeor, the SparkyFitness default; activity multipliers are
 * SparkyFitness ACTIVITY_MULTIPLIERS (none 1.0, sedentary 1.2, light 1.375,
 * moderate 1.55, heavy 1.725, extra 1.9); the safety floor is max(RMR, 1200
 * kcal female / 1500 kcal male). A computed target below the floor is raised
 * to it ([TargetResult.Computed.wasClampedToFloor] + belowFloor flag surfaced
 * in UI); an explicit user override is never auto-clamped, only flagged. Day totals sum the values stored
 * at logging time: a meal entry's own stored columns when present, else its
 * nutrition snapshot (FoodDatasetUpgrade.snapshot), never the live food row.
 * Editing a food therefore never changes a past day's totals. Kept from the
 * app's verified behaviour: CUT/BULK/MAINTAIN keep fixed offsets (-500/+300/0)
 * and the per-kg protein rule (2.0/1.8/1.6 g/kg, fat 25% of kcal, carbs
 * remainder); SparkyFitness percentage goal modes are not adopted. Age is
 * year-precision (birthYear only). A fasting day does not change targets.
 * Missing input never invents a number: [dailyTargets] returns
 * [TargetResult.Missing] naming every missing input (no silent 80 kg, no
 * silent 1.375). Adaptive TDEE (SparkyFitness: avgIntake - dailyWeightChange
 * * 6000 over 28 days, released with >= 2 weights spanning >= 14 days and
 * >= 14 calorie days >= 200 kcal, clamped +/- 500 kcal) is not in this PR;
 * it lands with the 4-week trend series in D3, which provides its history.
 */
object CalorieEngine {

    // Ported constants (SparkyFitness shared/src/constants/calorieConstants.ts).
    const val CLINICAL_MIN_FEMALE_KCAL = 1200
    const val CLINICAL_MIN_MALE_KCAL = 1500
    const val MIN_MEASURED_BMR_KCAL = 600
    const val MAX_MEASURED_BMR_KCAL = 6000
    const val MEASURED_BMR_MIN_RATIO = 0.6
    const val MEASURED_BMR_MAX_RATIO = 1.6

    private val VALID_ACTIVITIES = setOf("NONE", "SEDENTARY", "LIGHT", "MODERATE", "ACTIVE", "VERY_ACTIVE")

    enum class MissingInput { PROFILE, WEIGHT, HEIGHT, AGE, SEX, ACTIVITY, GOAL }

    sealed interface TargetResult {
        data class Computed(
            val bmrKcal: Double,
            val tdeeKcal: Double,
            val targetKcal: Int,
            val macros: Macros,
            val recommendedFloorKcal: Int,
            val wasClampedToFloor: Boolean,
            val belowFloor: Boolean,
            val fastingDay: Boolean,
        ) : TargetResult

        data class Missing(val reasons: Set<MissingInput>) : TargetResult
    }

    data class DayTotals(
        val kcal: Double,
        val proteinG: Double,
        val carbsG: Double,
        val fatG: Double,
        val entriesCounted: Int,
        val entriesWithMissingValues: Int,
        val entriesResolvedFromLiveFood: Int,
        val hasUnknownKcal: Boolean,
    )

    fun dailyTargets(
        profile: ProfileEntity?,
        latestWeightKg: Double?,
        measuredBmrKcal: Int? = null,
        currentYear: Int,
        isFastingDay: Boolean = false,
    ): TargetResult {
        if (profile == null) return TargetResult.Missing(setOf(MissingInput.PROFILE))
        val reasons = mutableSetOf<MissingInput>()
        if (latestWeightKg == null || !latestWeightKg.isFinite() || latestWeightKg <= 0.0) reasons += MissingInput.WEIGHT
        if (!profile.heightCm.isFinite() || profile.heightCm <= 0.0) reasons += MissingInput.HEIGHT
        val age = currentYear - profile.birthYear
        if (age !in 12..90) reasons += MissingInput.AGE
        if (profile.sex != "MALE" && profile.sex != "FEMALE") reasons += MissingInput.SEX
        if (profile.activity !in VALID_ACTIVITIES) reasons += MissingInput.ACTIVITY
        if (profile.goal !in setOf("CUT", "BULK", "MAINTAIN")) reasons += MissingInput.GOAL
        if (reasons.isNotEmpty()) return TargetResult.Missing(reasons)
        val weightKg = latestWeightKg!!
        val bmr = Nutrition.bmrMifflin(profile.sex, weightKg, profile.heightCm, age)
        val rmr = if (usableMeasuredBmr(measuredBmrKcal, bmr)) measuredBmrKcal!!.toDouble() else bmr
        val tdee = Nutrition.tdee(bmr, profile.activity)
        val override = profile.targetKcalOverride?.toDouble()
        var target = override ?: Nutrition.baseTargetKcal(tdee, profile.goal)
        val floor = maxOf(rmr, clinicalMinimumKcal(profile.sex).toDouble()).roundToInt()
        val belowFloor = target < floor
        // Safety floor is enforced on the computed path: a CUT target under
        // max(RMR, clinical minimum) is raised to the floor and flagged, so
        // the UI can say so instead of silently prescribing it. An explicit
        // override is the user's manual choice: flagged, never auto-clamped
        // (except a non-positive value, which is never a real target).
        var clamped = false
        if (target < floor && (override == null || target <= 0.0)) {
            target = floor.toDouble()
            clamped = true
        }
        return TargetResult.Computed(
            bmrKcal = bmr,
            tdeeKcal = tdee,
            targetKcal = target.roundToInt(),
            macros = Nutrition.macros(target, weightKg, profile.goal),
            recommendedFloorKcal = floor,
            wasClampedToFloor = clamped,
            belowFloor = belowFloor,
            fastingDay = isFastingDay,
        )
    }

    /**
     * Today's totals from meal entries, using the values stored at logging
     * time. A recipe entry uses its stored columns (null kcal contributes 0
     * and is flagged via [DayTotals.hasUnknownKcal], null macro columns count
     * as 0); any other entry uses its stored columns when all four are
     * present, else its nutrition snapshot resolved through [resolveFood]
     * (snapshot id first, live food id only when no snapshot was recorded).
     * Entries that resolve to nothing contribute 0 and are counted in
     * [DayTotals.entriesWithMissingValues]; entries resolved from the live
     * food row are counted in [DayTotals.entriesResolvedFromLiveFood] so the
     * legacy gap stays visible instead of silently changing past totals.
     */
    fun dayTotals(
        entries: List<MealEntryEntity>,
        resolveFood: (String) -> FoodEntity?,
    ): DayTotals {
        var kcal = 0.0
        var protein = 0.0
        var carbs = 0.0
        var fat = 0.0
        var counted = 0
        var missing = 0
        var live = 0
        var unknownKcal = false
        for (entry in entries) {
            if (entry.sourceType == "RECIPE") {
                val storedKcal = entry.kcal
                if (storedKcal == null) {
                    unknownKcal = true
                    missing++
                    continue
                }
                kcal += storedKcal
                protein += entry.proteinG ?: 0.0
                carbs += entry.carbsG ?: 0.0
                fat += entry.fatG ?: 0.0
                counted++
                continue
            }
            val storedKcal = entry.kcal
            val storedProtein = entry.proteinG
            val storedCarbs = entry.carbsG
            val storedFat = entry.fatG
            if (storedKcal != null && storedProtein != null && storedCarbs != null && storedFat != null) {
                kcal += storedKcal
                protein += storedProtein
                carbs += storedCarbs
                fat += storedFat
                counted++
                continue
            }
            val snapshotId = entry.nutritionFoodId
            val food = resolveFood(snapshotId ?: entry.foodId)
            if (food == null) {
                missing++
                continue
            }
            if (snapshotId == null) live++
            val factor = entry.grams / 100.0
            kcal += food.kcal100 * factor
            protein += food.protein100 * factor
            carbs += food.carbs100 * factor
            fat += food.fat100 * factor
            counted++
        }
        return DayTotals(kcal, protein, carbs, fat, counted, missing, live, unknownKcal)
    }

    /** SparkyFitness isUsableMeasuredBmr: absolute bounds plus a ratio band. */
    fun usableMeasuredBmr(measuredBmrKcal: Int?, formulaBmrKcal: Double): Boolean {
        if (measuredBmrKcal == null) return false
        if (measuredBmrKcal < MIN_MEASURED_BMR_KCAL || measuredBmrKcal > MAX_MEASURED_BMR_KCAL) return false
        if (!formulaBmrKcal.isFinite() || formulaBmrKcal <= 0.0) return true
        val ratio = measuredBmrKcal / formulaBmrKcal
        return ratio in MEASURED_BMR_MIN_RATIO..MEASURED_BMR_MAX_RATIO
    }

    fun clinicalMinimumKcal(sex: String): Int = when (sex) {
        "FEMALE" -> CLINICAL_MIN_FEMALE_KCAL
        "MALE" -> CLINICAL_MIN_MALE_KCAL
        else -> throw IllegalArgumentException("Unknown sex: $sex")
    }
}
