package com.mohammad.sport.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipesQuickAddTest {
    private val recipe = Recipe(
        id = "recipe-1",
        name = "رز وفراخ",
        ingredients = listOf(
            RecipeIngredient(
                foodId = "rice",
                nameSnapshot = "رز مطبوخ",
                grams = 200.0,
                // Source kcal intentionally does not equal 4/4/9 macro kcal.
                nutritionPer100g = RecipeNutritionPer100g(kcal = 130.0, proteinG = 2.7, carbsG = 28.0, fatG = 0.3)
            ),
            RecipeIngredient(
                foodId = "chicken",
                nameSnapshot = "صدور فراخ",
                grams = 150.0,
                nutritionPer100g = RecipeNutritionPer100g(kcal = 165.0, proteinG = 31.0, carbsG = 0.0, fatG = 3.6)
            )
        ),
        servings = 2.0,
        cookedYieldGrams = 320.0
    )

    @Test
    fun recipeTotalUsesSourceKcalNotMacroRecalculation() {
        val total = recipe.totalNutrition
        // 200g * 130/100 + 150g * 165/100 = 260 + 247.5.
        assertEquals(507.5, total.kcal, 0.000001)
        assertEquals(51.9, total.proteinG, 0.000001)
        assertEquals(56.0, total.carbsG, 0.000001)
        assertEquals(6.0, total.fatG, 0.000001)
    }

    @Test
    fun nutritionPerServingAndRequestedServings() {
        assertEquals(253.75, recipe.nutritionPerServing.kcal, 0.000001)
        assertEquals(25.95, recipe.nutritionPerServing.proteinG, 0.000001)
        assertEquals(380.625, recipe.nutritionForServings(1.5).kcal, 0.000001)
    }

    @Test
    fun nutritionPer100gUsesCookedYield() {
        val per100 = recipe.nutritionPer100g
        assertEquals(158.59375, per100.kcal, 0.000001)
        assertEquals(253.75, recipe.nutritionForCookedGrams(160.0).kcal, 0.000001)
    }

    @Test
    fun scalingRecipeKeepsPerServingNutrition() {
        val scaled = recipe.scaledToServings(4.0)
        assertEquals(400.0, scaled.ingredients[0].grams, 0.000001)
        assertEquals(640.0, scaled.cookedYieldGrams!!, 0.000001)
        assertTrue(recipe.nutritionPerServing.approxEquals(scaled.nutritionPerServing))
        assertEquals(1015.0, scaled.totalNutrition.kcal, 0.000001)
    }

    @Test
    fun quickAddStoresEnteredKcalAndOptionalMacros() {
        val item = QuickAdd.calories(
            id = "qa-1",
            dateEpochDay = 20_000,
            mealType = RecipeMealType.SNACK,
            kcal = 250.0,
            proteinG = 10.0,
            carbsG = 30.0,
            fatG = 5.0,
            label = "حاجة سريعة",
            loggedAtEpochMs = 123L
        )
        assertEquals(250.0, item.nutrition.kcal, 0.000001)
        assertEquals(10.0, item.nutrition.proteinG, 0.000001)
        assertEquals(null, item.foodId)
        assertEquals(null, item.grams)
    }

    @Test
    fun recipeServingsBecomeSnapshotDiaryItem() {
        val item = QuickAdd.recipeServings(
            id = "meal-1",
            dateEpochDay = 20_000,
            mealType = RecipeMealType.LUNCH,
            recipe = recipe,
            servings = 1.5,
            loggedAtEpochMs = 456L
        )
        assertEquals("recipe-1", item.foodId)
        assertEquals(240.0, item.grams!!, 0.000001)
        assertEquals(380.625, item.nutrition.kcal, 0.000001)
    }

    @Test
    fun copyMealToAnotherDayPreservesSnapshotsAndChangesIdentity() {
        val source = listOf(
            QuickAdd.calories("a", 20_000, RecipeMealType.LUNCH, 300.0, 20.0, 30.0, 10.0, "أ", 100L),
            QuickAdd.recipeServings("b", 20_000, RecipeMealType.LUNCH, recipe, 1.0, 200L)
        )
        val copied = MealCopy.copyMealToDay(
            sourceItems = source,
            targetDateEpochDay = 20_001,
            targetMealType = RecipeMealType.DINNER,
            loggedAtEpochMs = 999L
        ) { _, index -> "copy-$index" }

        assertEquals(listOf("copy-0", "copy-1"), copied.map { it.id })
        assertTrue(copied.all { it.dateEpochDay == 20_001L && it.mealType == RecipeMealType.DINNER })
        assertTrue(copied.all { it.loggedAtEpochMs == 999L })
        assertEquals(source.map { it.nutrition }, copied.map { it.nutrition })
        assertEquals(source.map { it.labelSnapshot }, copied.map { it.labelSnapshot })
        assertEquals(553.75, MealCopy.totalNutrition(copied).kcal, 0.000001)
        assertNotSame(source[0], copied[0])
        assertEquals(20_000L, source[0].dateEpochDay)
    }

    @Test
    fun copyMealRejectsMixedMealsAndReusedIds() {
        val mixed = listOf(
            QuickAdd.calories("a", 20_000, RecipeMealType.LUNCH, 100.0, loggedAtEpochMs = 1L),
            QuickAdd.calories("b", 20_000, RecipeMealType.DINNER, 100.0, loggedAtEpochMs = 2L)
        )
        assertThrows(IllegalArgumentException::class.java) {
            MealCopy.copyMealToDay(mixed, 20_001, loggedAtEpochMs = 3L) { _, i -> "x-$i" }
        }

        val one = listOf(QuickAdd.calories("a", 20_000, RecipeMealType.LUNCH, 100.0, loggedAtEpochMs = 1L))
        assertThrows(IllegalArgumentException::class.java) {
            MealCopy.copyMealToDay(one, 20_001, loggedAtEpochMs = 3L) { _, _ -> "a" }
        }
    }

    @Test
    fun invalidRecipeAndQuickAddValuesFail() {
        assertThrows(IllegalArgumentException::class.java) {
            Recipe("r", "فاضية", emptyList())
        }
        assertThrows(IllegalArgumentException::class.java) {
            recipe.copy(servings = 0.0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            QuickAdd.calories("qa", 1, RecipeMealType.SNACK, kcal = -1.0, loggedAtEpochMs = 1L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecipeIngredient("x", "صنف", 0.0, RecipeNutritionPer100g(100.0))
        }
    }
}
