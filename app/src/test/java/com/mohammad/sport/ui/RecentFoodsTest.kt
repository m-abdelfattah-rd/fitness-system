package com.mohammad.sport.ui

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentFoodsTest {
    private fun food(id: String) = FoodEntity(
        id = id, nameAr = "صنف $id", kcal100 = 100.0,
        protein100 = 10.0, carbs100 = 10.0, fat100 = 5.0
    )

    private fun meal(id: String, foodId: String, grams: Double, at: Long, sourceType: String? = null) =
        MealEntryEntity(
            id = id, dateEpochDay = 20_000, meal = "غداء", foodId = foodId,
            grams = grams, loggedAt = at, sourceType = sourceType
        )

    @Test
    fun recentIsNewestFirstDedupedWithLastGrams() {
        val foods = listOf(food("a"), food("b"))
        val meals = listOf(
            meal("1", "a", 100.0, at = 10),
            meal("2", "b", 50.0, at = 30),
            meal("3", "a", 200.0, at = 20)
        )
        val recent = recentFoods(meals, foods)
        assertEquals(listOf("b", "a"), recent.map { it.id })
        assertEquals(200.0, recent[1].exactGrams!!, 0.0)
    }

    @Test
    fun recipeAndDeletedFoodMealsAreSkipped() {
        val foods = listOf(food("a"))
        val meals = listOf(
            meal("1", "a", 100.0, at = 30, sourceType = "RECIPE"),
            meal("2", "gone", 100.0, at = 20),
            meal("3", "a", 150.0, at = 10)
        )
        val recent = recentFoods(meals, foods)
        assertEquals(listOf("a"), recent.map { it.id })
        assertEquals(150.0, recent[0].exactGrams!!, 0.0)
    }

    @Test
    fun limitAndEmptyAreRespected() {
        val foods = (1..10).map { food("f$it") }
        val meals = foods.mapIndexed { i, f -> meal("m$i", f.id, 100.0, at = i.toLong()) }
        assertEquals(3, recentFoods(meals, foods, limit = 3).size)
        assertTrue(recentFoods(emptyList(), foods).isEmpty())
        assertTrue(recentFoods(meals, foods, limit = 0).isEmpty())
    }
}
