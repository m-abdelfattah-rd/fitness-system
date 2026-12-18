package com.mohammad.sport

import com.mohammad.sport.domain.Nutrition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class NutritionTest {

    @Test
    fun mifflinMale() {
        val bmr = Nutrition.bmrMifflin("MALE", 80.0, 175.0, 23)
        assertEquals(1783.75, bmr, 0.01)
    }

    @Test
    fun mifflinFemale() {
        val bmr = Nutrition.bmrMifflin("FEMALE", 60.0, 165.0, 30)
        assertEquals(600.0 + 1031.25 - 150.0 - 161.0, bmr, 0.01)
    }

    @Test
    fun cutTargetBelowTdee() {
        val bmr = Nutrition.bmrMifflin("MALE", 80.0, 175.0, 23)
        val tdee = Nutrition.tdee(bmr, "LIGHT")
        val target = Nutrition.baseTargetKcal(tdee, "CUT")
        assertEquals(tdee - 500.0, target, 0.01)
    }

    @Test
    fun macrosAddUpToTarget() {
        val m = Nutrition.macros(2000.0, 80.0, "CUT")
        assertTrue(kotlin.math.abs(m.kcal - 2000.0) < 25.0)
        assertEquals(160.0, m.proteinG, 0.01)
    }

    @Test
    fun adjustmentNeedsTenDays() {
        assertEquals(0, Nutrition.weeklyAdjustmentKcal(-0.5, 5))
    }

    @Test
    fun adjustmentIsCapped() {
        assertEquals(200, Nutrition.weeklyAdjustmentKcal(-1.5, 30))
        assertEquals(-200, Nutrition.weeklyAdjustmentKcal(1.5, 30))
    }

    @Test
    fun adjustmentInsideRange() {
        // 0.2 kg/week gain implies ~220 kcal/day surplus, so cut ~220 -> capped at -200
        val adj = Nutrition.weeklyAdjustmentKcal(0.2, 20)
        assertEquals(-200, adj)
    }

    @Test
    fun trendNeedsEnoughPoints() {
        assertNull(Nutrition.weightTrendKgPerWeek(listOf(1L to 80.0, 2L to 79.5)))
        val trend = Nutrition.weightTrendKgPerWeek(
            listOf(1L to 80.0, 3L to 79.8, 5L to 79.5, 8L to 79.2)
        )
        assertTrue(trend!! < 0)
    }

    @Test
    fun unknownProfileEnumsAreRejectedInsteadOfUsingFallbacks() {
        assertThrows(IllegalArgumentException::class.java) {
            Nutrition.bmrMifflin("UNKNOWN", 80.0, 175.0, 23)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Nutrition.activityFactor("UNKNOWN")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Nutrition.baseTargetKcal(2000.0, "UNKNOWN")
        }
        assertThrows(IllegalArgumentException::class.java) {
            Nutrition.macros(2000.0, 80.0, "UNKNOWN")
        }
    }
}
