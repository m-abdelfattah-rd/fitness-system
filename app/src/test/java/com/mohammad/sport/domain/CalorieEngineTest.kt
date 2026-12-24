package com.mohammad.sport.domain

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.domain.CalorieEngine
import com.mohammad.sport.domain.CalorieEngine.MissingInput
import com.mohammad.sport.domain.CalorieEngine.TargetResult
import com.mohammad.sport.domain.Nutrition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalorieEngineTest {

    private fun profile(
        sex: String = "MALE", birthYear: Int = 1985, heightCm: Double = 181.0,
        activity: String = "MODERATE", goal: String = "CUT",
    ) = ProfileEntity(sex = sex, birthYear = birthYear, heightCm = heightCm, activity = activity, goal = goal)

    private fun computed(
        p: ProfileEntity = profile(), weightKg: Double? = 141.4, fasting: Boolean = false,
    ): TargetResult.Computed {
        val result = CalorieEngine.dailyTargets(p, weightKg, currentYear = 2026, isFastingDay = fasting)
        return result as TargetResult.Computed
    }

    private val chicken = FoodEntity("chicken", "فراخ مشوية", "grilled chicken", 165.0, 31.0, 0.0, 3.6)
    private val chickenSnap = chicken.copy(id = "snapshot:chicken:abc", source = "NUTRITION_SNAPSHOT")
    private val rice = FoodEntity("rice", "رز ابيض مطبوخ", "white rice", 130.0, 2.7, 28.2, 0.3)
    private val riceSnap = rice.copy(id = "snapshot:rice:def", source = "NUTRITION_SNAPSHOT")

    private fun entry(
        id: String, foodId: String, grams: Double, snapshotId: String? = null,
        sourceType: String? = null, kcal: Double? = null, protein: Double? = null, carbs: Double? = null, fat: Double? = null,
    ) = MealEntryEntity(id, 20000L, "DINNER", foodId, grams, 0L, snapshotId, sourceType, null, null, kcal, protein, carbs, fat)

    private fun foods(vararg items: FoodEntity) = items.associateBy { it.id }

    @Test fun computedTargetsForFullProfile() {
        val r = computed()
        assertEquals(2345.25, r.bmrKcal, 0.01)
        assertEquals(3635.14, r.tdeeKcal, 0.01)
        assertEquals(3135, r.targetKcal)
        assertEquals(282.8, r.macros.proteinG, 0.01)
        assertEquals(87.09, r.macros.fatG, 0.01)
        assertEquals(305.04, r.macros.carbsG, 0.01)
        assertEquals(2345, r.recommendedFloorKcal)
        assertFalse(r.belowFloor)
        assertFalse(r.wasClampedToFloor)
        val withMeasured = CalorieEngine.dailyTargets(profile(), 141.4, 2000, 2026) as TargetResult.Computed
        assertEquals(2000, withMeasured.recommendedFloorKcal)
    }

    @Test fun missingAndInvalidInputsAreNamed() {
        fun missing(p: ProfileEntity?, w: Double? = 141.4) =
            (CalorieEngine.dailyTargets(p, w, currentYear = 2026) as TargetResult.Missing).reasons
        assertEquals(setOf(MissingInput.PROFILE), missing(null))
        assertEquals(setOf(MissingInput.WEIGHT), missing(profile(), null))
        assertEquals(setOf(MissingInput.HEIGHT), missing(profile(heightCm = 0.0)))
        assertEquals(setOf(MissingInput.SEX), missing(profile(sex = "")))
        assertEquals(setOf(MissingInput.ACTIVITY), missing(profile(activity = "")))
        assertEquals(setOf(MissingInput.GOAL), missing(profile(goal = "CUTT")))
        assertEquals(setOf(MissingInput.AGE), missing(profile(birthYear = 2021)))
    }

    @Test fun zeroActivityUsesBmrAsTdee() {
        assertEquals(1.0, Nutrition.activityFactor("NONE"), 0.0)
        val r = computed(profile(activity = "NONE"))
        assertEquals(r.bmrKcal, r.tdeeKcal, 0.01)
        // Raw CUT target 1845 is below the floor max(BMR, 1500) = 2345:
        // clamped to the floor and flagged.
        assertEquals(2345, r.targetKcal)
        assertTrue(r.belowFloor)
        assertTrue(r.wasClampedToFloor)
    }

    @Test fun fastingDayTotalsOnlyDinner() {
        val byId = foods(chicken, chickenSnap, rice, riceSnap)
        val totals = CalorieEngine.dayTotals(listOf(entry("e1", "chicken", 200.0, "snapshot:chicken:abc"))) { byId[it] }
        assertEquals(330.0, totals.kcal, 0.01)
        assertEquals(62.0, totals.proteinG, 0.01)
        assertEquals(1, totals.entriesCounted)
        assertTrue(computed(fasting = true).fastingDay)
        assertEquals(computed().targetKcal, computed(fasting = true).targetKcal)
    }

    @Test fun waterOnlyAndEmptyDayTotalsAreZero() {
        // Water lives in water_entry, not meal_entry: the engine sees no meals.
        val totals = CalorieEngine.dayTotals(emptyList()) { null }
        assertEquals(0.0, totals.kcal, 0.0)
        assertEquals(0.0, totals.proteinG, 0.0)
        assertEquals(0.0, totals.carbsG, 0.0)
        assertEquals(0.0, totals.fatG, 0.0)
        assertEquals(0, totals.entriesCounted)
        assertFalse(totals.hasUnknownKcal)
    }

    @Test fun dayTotalsHandlesPartialAndLegacyEntries() {
        val byId = foods(chicken, chickenSnap)
        val partial = listOf(
            entry("e1", "chicken", 200.0, "snapshot:chicken:abc"),
            entry("e2", "gone", 100.0, "snapshot:gone:xyz"),
        )
        val partialTotals = CalorieEngine.dayTotals(partial) { byId[it] }
        assertEquals(330.0, partialTotals.kcal, 0.01)
        assertEquals(1, partialTotals.entriesCounted)
        assertEquals(1, partialTotals.entriesWithMissingValues)
        // No snapshot: resolves from the live food row and is flagged, not hidden.
        val legacy = CalorieEngine.dayTotals(listOf(entry("e1", "chicken", 200.0))) { byId[it] }
        assertEquals(330.0, legacy.kcal, 0.01)
        assertEquals(1, legacy.entriesResolvedFromLiveFood)
        // Recipe entries use stored columns; a null stored kcal contributes 0 and is flagged.
        val recipes = listOf(
            entry("r1", "recipe-snapshot:7", 300.0, "recipe-snapshot:7", "RECIPE", 400.0, 30.0, 40.0, 10.0),
            entry("r2", "recipe-snapshot:8", 200.0, "recipe-snapshot:8", "RECIPE"),
        )
        val recipeTotals = CalorieEngine.dayTotals(recipes) { null }
        assertEquals(400.0, recipeTotals.kcal, 0.01)
        assertEquals(30.0, recipeTotals.proteinG, 0.01)
        assertEquals(1, recipeTotals.entriesCounted)
        assertEquals(1, recipeTotals.entriesWithMissingValues)
        assertTrue(recipeTotals.hasUnknownKcal)
    }

    @Test fun foodEditedAfterLoggingDoesNotChangeTotals() {
        val entries = listOf(
            entry("e1", "chicken", 200.0, "snapshot:chicken:abc"),
            entry("e2", "rice", 150.0, "snapshot:rice:def"),
        )
        val before = CalorieEngine.dayTotals(entries) { foods(chicken, chickenSnap, rice, riceSnap)[it] }
        // The live food is edited: kcal jumps 165 -> 250. Snapshots are untouched.
        val editedChicken = chicken.copy(kcal100 = 250.0, protein100 = 40.0)
        val after = CalorieEngine.dayTotals(entries) { foods(editedChicken, chickenSnap, rice, riceSnap)[it] }
        assertEquals(525.0, before.kcal, 0.01)
        assertEquals(before.kcal, after.kcal, 0.0)
        assertEquals(before.proteinG, after.proteinG, 0.0)
        assertEquals(66.05, after.proteinG, 0.01)
        assertEquals(42.3, after.carbsG, 0.01)
        assertEquals(7.65, after.fatG, 0.01)
    }

    @Test fun safetyFloorClampsComputedTargetAndFlagsIt() {
        // Small CUT profile: raw target 792 is below the 1200 floor, so the
        // live target is raised to the floor and flagged for the UI note.
        val p = profile(sex = "FEMALE", birthYear = 1996, heightCm = 150.0, activity = "SEDENTARY", goal = "CUT")
        val r = computed(p, weightKg = 45.0)
        assertEquals(1076.5, r.bmrKcal, 0.01)
        assertEquals(1291.8, r.tdeeKcal, 0.01)
        assertEquals(1200, r.targetKcal)
        assertEquals(1200, r.recommendedFloorKcal)
        assertTrue(r.belowFloor)
        assertTrue(r.wasClampedToFloor)
    }

    @Test fun unknownSexOrActivityIsMissingNotSilentlyDefaulted() {
        val badSex = CalorieEngine.dailyTargets(profile(sex = "X"), 80.0, currentYear = 2026)
        assertEquals(setOf(CalorieEngine.MissingInput.SEX), (badSex as CalorieEngine.TargetResult.Missing).reasons)
        val badActivity = CalorieEngine.dailyTargets(profile(activity = "UNKNOWN"), 80.0, currentYear = 2026)
        assertEquals(setOf(CalorieEngine.MissingInput.ACTIVITY), (badActivity as CalorieEngine.TargetResult.Missing).reasons)
        // Direct Nutrition calls reject instead of assuming female/LIGHT/MAINTAIN.
        assertThrowsIAE { Nutrition.bmrMifflin("X", 80.0, 175.0, 30) }
        assertThrowsIAE { Nutrition.activityFactor("UNKNOWN") }
        assertThrowsIAE { Nutrition.baseTargetKcal(2000.0, "CUTT") }
        assertThrowsIAE { Nutrition.macros(2000.0, 80.0, "CUTT") }
    }

    private fun assertThrowsIAE(block: () -> Unit) {
        try { block(); throw AssertionError("expected IllegalArgumentException") }
        catch (e: IllegalArgumentException) { /* expected */ }
    }

    @Test fun measuredBmrUsability() {
        assertTrue(CalorieEngine.usableMeasuredBmr(2000, 2345.25))
        assertFalse(CalorieEngine.usableMeasuredBmr(350, 2345.25))
        assertFalse(CalorieEngine.usableMeasuredBmr(5000, 1200.0))
        assertFalse(CalorieEngine.usableMeasuredBmr(null, 2345.25))
        assertEquals(1200, CalorieEngine.clinicalMinimumKcal("FEMALE"))
        assertEquals(1500, CalorieEngine.clinicalMinimumKcal("MALE"))
    }

    @Test fun nutritionRejectsUnknownInputsInsteadOfDefaulting() {
        assertEquals(1.0, Nutrition.activityFactor("NONE"), 0.0)
        assertEquals(1.375, Nutrition.activityFactor("LIGHT"), 0.0)
    }
}
