package com.mohammad.sport.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تصحيح قيم صنف: الأرقام العربية بتتقري، واللي مش مفهوم بيترفض برسالة
 * بدل ما يتحوّل لصفر صامت.
 */
class FoodValuesTest {

    @Test
    fun arabicIndicDigitsAreReadAndNormalized() {
        val result = validateFoodNutrition("١٦٥", "٣١", "٠", "٣.٦")
        assertTrue("لازم يتقري كقيم صحيحة", result is FoodNutritionValidation.Valid)
        val values = (result as FoodNutritionValidation.Valid).values
        assertEquals(165.0, values.kcal100, 0.001)
        assertEquals(31.0, values.protein100, 0.001)
        assertEquals(0.0, values.carbs100, 0.001)
        assertEquals(3.6, values.fat100, 0.001)
    }

    @Test
    fun anUnreadableNumberIsRejectedWithTheFieldNamed() {
        val result = validateFoodNutrition("كيلو", "31", "0", "3.6")
        assertEquals(
            "اكتب سعرات لكل 100 جم بين 1 و900.",
            (result as FoodNutritionValidation.Invalid).message
        )
    }

    @Test
    fun outOfRangeValuesAreRejected() {
        assertTrue(validateFoodNutrition("0", "31", "0", "3.6") is FoodNutritionValidation.Invalid)
        assertTrue(validateFoodNutrition("165", "101", "0", "3.6") is FoodNutritionValidation.Invalid)
        assertTrue(validateFoodNutrition("901", "31", "0", "3.6") is FoodNutritionValidation.Invalid)
    }
}
