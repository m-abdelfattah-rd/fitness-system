package com.mohammad.sport

import com.mohammad.sport.domain.ExerciseCalories
import com.mohammad.sport.domain.ExerciseCalories.BurnResult
import com.mohammad.sport.domain.ExerciseCalories.Category
import com.mohammad.sport.domain.ExerciseCalories.Level
import com.mohammad.sport.domain.ExerciseCalories.MissingInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseCaloriesTest {

    @Test fun metTableMatchesSparkyFitness() {
        assertEquals(7.0, ExerciseCalories.metFor(Category.CARDIO, Level.INTERMEDIATE), 0.0)
        assertEquals(4.0, ExerciseCalories.metFor(Category.STRENGTH, Level.BEGINNER), 0.0)
        assertEquals(2.5, ExerciseCalories.metFor(Category.STRETCHING, Level.INTERMEDIATE), 0.0)
    }

    @Test fun workedExampleCardioIntermediate() {
        // MET 7 x 3.5 x 70 / 200 x 30 = 257.25 kcal
        val r = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 70.0, 30.0, "MALE", 30)
        assertEquals(257.25, (r as BurnResult.Computed).kcal, 0.001)
    }

    @Test fun strengthExampleWithRealWeight() {
        // MET 4 x 3.5 x 141.4 / 200 x 45 = 445.41 kcal
        val r = ExerciseCalories.estimateKcal(Category.STRENGTH, Level.BEGINNER, 141.4, 45.0, "MALE", 23)
        assertEquals(445.41, (r as BurnResult.Computed).kcal, 0.001)
    }

    @Test fun femaleFactorIsPointNine() {
        val r = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 70.0, 30.0, "FEMALE", 30)
        assertEquals(231.525, (r as BurnResult.Computed).kcal, 0.001)
    }

    @Test fun ageReductionUsesFullFiveYearStepsAndCaps() {
        // 45y: floor(15/5)=3 steps -> x0.985 -> 253.39125; 180y: 30 steps -> 1-0.15=0.85 -> 218.6625
        val at45 = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 70.0, 30.0, "MALE", 45)
        assertEquals(253.39125, (at45 as BurnResult.Computed).kcal, 0.00001)
        val at180 = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 70.0, 30.0, "MALE", 180)
        assertEquals(218.6625, (at180 as BurnResult.Computed).kcal, 0.00001)
    }

    @Test fun missingInputsAreNamedNeverDefaulted() {
        val noWeight = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, null, 30.0, "MALE", 30) as BurnResult.Missing
        assertEquals(setOf(MissingInput.WEIGHT), noWeight.reasons)
        val zeroWeight = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 0.0, 30.0, "MALE", 30) as BurnResult.Missing
        assertEquals(setOf(MissingInput.WEIGHT), zeroWeight.reasons)
        val zeroDuration = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 70.0, 0.0, "MALE", 30) as BurnResult.Missing
        assertEquals(setOf(MissingInput.DURATION), zeroDuration.reasons)
        val both = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, null, -5.0, "MALE", 30) as BurnResult.Missing
        assertEquals(setOf(MissingInput.WEIGHT, MissingInput.DURATION), both.reasons)
    }

    @Test fun catalogCategoryMapping() {
        assertEquals(Category.STRENGTH, ExerciseCalories.categoryFor("upper"))
        assertEquals(Category.STRENGTH, ExerciseCalories.categoryFor("lower"))
        assertEquals(Category.STRENGTH, ExerciseCalories.categoryFor("core"))
        assertEquals(Category.STRETCHING, ExerciseCalories.categoryFor("posture"))
        assertEquals(Category.OTHER, ExerciseCalories.categoryFor("cardio"))
        assertEquals(Category.OTHER, ExerciseCalories.categoryFor(""))
    }

    @Test fun netRemainingIsDynamic() {
        assertEquals(710, ExerciseCalories.netRemainingKcal(1950, 1240, 0))
        assertEquals(1010, ExerciseCalories.netRemainingKcal(1950, 1240, 300))
        assertEquals(0, ExerciseCalories.netRemainingKcal(2000, 2200, 0))
        assertEquals(300, ExerciseCalories.netRemainingKcal(2000, 2200, 500))
        assertEquals(2000, ExerciseCalories.netRemainingKcal(2000, 0, 0))
    }

    // Non-finite inputs are named, never computed: the finiteness check
    // mirrors CalorieEngine.dailyTargets (weight: null || !isFinite() ||
    // <= 0; duration: !isFinite() || <= 0). NaN <= 0 is false, so without
    // the isFinite() check these would return Computed(NaN).
    @Test fun nonFiniteDurationIsMissing() {
        val r = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 70.0, Double.NaN, "MALE", 30)
        assertTrue("NaN duration must be Missing(DURATION)", r is BurnResult.Missing)
        assertEquals(setOf(MissingInput.DURATION), (r as BurnResult.Missing).reasons)
    }

    @Test fun infiniteDurationIsMissing() {
        val r = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, 70.0, Double.POSITIVE_INFINITY, "MALE", 30)
        assertTrue("infinite duration must be Missing(DURATION)", r is BurnResult.Missing)
        assertEquals(setOf(MissingInput.DURATION), (r as BurnResult.Missing).reasons)
    }

    @Test fun nonFiniteWeightIsMissing() {
        val r = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, Double.NaN, 30.0, "MALE", 30)
        assertTrue("NaN weight must be Missing(WEIGHT)", r is BurnResult.Missing)
        assertEquals(setOf(MissingInput.WEIGHT), (r as BurnResult.Missing).reasons)
    }

    @Test fun infiniteWeightIsMissing() {
        val r = ExerciseCalories.estimateKcal(Category.CARDIO, Level.INTERMEDIATE, Double.POSITIVE_INFINITY, 30.0, "MALE", 30)
        assertTrue("infinite weight must be Missing(WEIGHT)", r is BurnResult.Missing)
        assertEquals(setOf(MissingInput.WEIGHT), (r as BurnResult.Missing).reasons)
    }
}
