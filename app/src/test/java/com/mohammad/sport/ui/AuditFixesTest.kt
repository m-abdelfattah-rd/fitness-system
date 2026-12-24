package com.mohammad.sport.ui

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** تدقيق 2026-12-24: مفتاح تاب مجهول، رجوع نظامي، ومجاميع وجبات الوصفات. */
class AuditFixesTest {

    @Test
    fun unknownTabResolvesToTodayNotBackup() {
        assertEquals("today", resolveTab("no-such-tab"))
        assertEquals("today", resolveTab(""))
        assertEquals("backup", resolveTab("backup"))
        assertEquals("diary", resolveTab("diary"))
    }

    @Test
    fun backReturnsSubScreensToParentAndOnlyTodayExits() {
        assertNull(parentTab("today"))
        assertNull(parentTab("no-such-tab"))
        assertEquals("more", parentTab("dashboard"))
        assertEquals("more", parentTab("assistant"))
        assertEquals("settings", parentTab("backup"))
        assertEquals("weight", parentTab("ble-devices"))
        assertEquals("exercises", parentTab("gym"))
        assertEquals("today", parentTab("water"))
        assertEquals("today", parentTab("recipes"))
        assertEquals("today", parentTab("more"))
    }

    @Test
    fun recipeMealSnapshotValuesCountInDayTotals() {
        // وجبة وصفة قيمها مخزنة على السطر وصف اللقطة مش موجود في foods:
        // لازم تتجمع في مجاميع اليوم (نفس حساب المساعد) ما تختفيش.
        val recipeMeal = MealEntryEntity(
            id = "m-recipe",
            dateEpochDay = 20_000L,
            meal = "LUNCH",
            foodId = "recipe-snapshot:7",
            grams = 250.0,
            loggedAt = 1L,
            nutritionFoodId = "recipe-snapshot:7",
            sourceType = "RECIPE",
            sourceId = "7",
            quantityG = 250.0,
            kcal = 620.0,
            proteinG = 41.0,
            carbsG = 55.0,
            fatG = 24.0
        )
        val totals = dayTotalsFor(listOf(recipeMeal), emptyList())
        assertEquals(620.0, totals.kcal, 0.000001)
        assertEquals(41.0, totals.proteinG, 0.000001)
        assertEquals(55.0, totals.carbsG, 0.000001)
        assertEquals(24.0, totals.fatG, 0.000001)
        assertEquals(1, totals.entriesCounted)
        assertEquals(620, mealRowKcal(recipeMeal, null))
        assertEquals("وصفة محفوظة", mealRowName(recipeMeal, null))
    }

    @Test
    fun recipeMealStoredValuesWinOverStaleSnapshotFoodRow() {
        // الوصفة اتعدلت بعد التسجيل وصف اللقطة قديم: المخزن وقت التسجيل يكسب.
        val staleSnapshot = FoodEntity(
            id = "recipe-snapshot:7",
            nameAr = "وصفة",
            kcal100 = 100.0,
            protein100 = 1.0,
            carbs100 = 1.0,
            fat100 = 1.0
        )
        val recipeMeal = MealEntryEntity(
            id = "m-recipe",
            dateEpochDay = 20_000L,
            meal = "LUNCH",
            foodId = "recipe-snapshot:7",
            grams = 250.0,
            loggedAt = 1L,
            nutritionFoodId = "recipe-snapshot:7",
            sourceType = "RECIPE",
            kcal = 620.0,
            proteinG = 41.0,
            carbsG = 55.0,
            fatG = 24.0
        )
        val totals = dayTotalsFor(listOf(recipeMeal), listOf(staleSnapshot))
        assertEquals(620.0, totals.kcal, 0.000001)
        assertEquals(620, mealRowKcal(recipeMeal, staleSnapshot))
    }
}
