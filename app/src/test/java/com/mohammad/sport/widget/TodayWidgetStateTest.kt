package com.mohammad.sport.widget

import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.ProfileEntity
import com.mohammad.sport.ui.MealRowUi
import com.mohammad.sport.ui.TodayState
import com.mohammad.sport.ui.buildTodayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * الويدجت بياخد أرقامه من نفس TodayState اللي الشاشة بتقراه، والنموذج ده هو الحد الفاصل
 * بين الحالة والنص اللي بيتكتب على الشاشة الرئيسية. الاختبارات هنا بتقيس النص النهائي
 * نفسه (مش وجود الرقم في مكان ما)، عشان أي تغيير في الصيغة يبان.
 */
class TodayWidgetStateTest {

    private fun state(
        consumed: Int = 1290,
        target: Int = 2000,
        meals: Int = 3
    ) = TodayState(
        dateLabel = "2026-12-26",
        consumedKcal = consumed,
        targetKcal = target,
        proteinG = 90,
        carbsG = 120,
        fatG = 40,
        targetProteinG = 150,
        targetCarbsG = 200,
        targetFatG = 60,
        meals = (1..meals).map {
            MealRowUi(id = "m$it", name = "صنف $it", grams = 100, mealLabel = "فطار", kcal = 100)
        },
        currentWeightKg = 141.4
    )

    @Test
    fun remainingIsTargetMinusConsumed() {
        val model = TodayWidgetModel.from(state(consumed = 1290, target = 2000))
        assertTrue(model.hasData)
        assertEquals(710, model.remainingKcal)
        assertEquals("فاضل 710 سعرة", model.remainingLine)
        assertEquals("النهاردة", model.title)
    }

    @Test
    fun overTargetShowsTheOvershootNotZero() {
        val model = TodayWidgetModel.from(state(consumed = 2200, target = 2000))
        assertEquals(-200, model.remainingKcal)
        assertEquals("تجاوزت 200 سعرة", model.remainingLine)
    }

    @Test
    fun mealCountUsesArabicPluralsAndWesternDigits() {
        assertEquals("مفيش وجبات مسجلة النهاردة", TodayWidgetModel.from(state(meals = 0)).mealsLine)
        assertEquals("وجبة واحدة", TodayWidgetModel.from(state(meals = 1)).mealsLine)
        assertEquals("وجبتين", TodayWidgetModel.from(state(meals = 2)).mealsLine)
        assertEquals("5 وجبات", TodayWidgetModel.from(state(meals = 5)).mealsLine)
        assertEquals("11 وجبة", TodayWidgetModel.from(state(meals = 11)).mealsLine)

        val lines = listOf(
            TodayWidgetModel.from(state(meals = 0)),
            TodayWidgetModel.from(state(meals = 1)),
            TodayWidgetModel.from(state(meals = 2)),
            TodayWidgetModel.from(state(meals = 5)),
            TodayWidgetModel.from(state(meals = 11))
        ).joinToString(" ") { it.mealsLine + " " + it.remainingLine }
        assertFalse(
            "الأرقام لازم تفضل لاتينية زي باقي الشاشات: $lines",
            lines.any { c -> c in '\u0660'..'\u0669' || c in '\u06F0'..'\u06F9' }
        )
    }

    @Test
    fun noDataPromptWhenThereIsNoProfileOrWeight() {
        val model = TodayWidgetModel.noData()
        assertFalse(model.hasData)
        assertEquals("افتح التطبيق وسجّل وزنك عشان يظهر العدّ", model.remainingLine)
        assertEquals("", model.mealsLine)
    }

    @Test
    fun builderIsTheSharedCalculation() {
        val profile = ProfileEntity(
            id = 1, sex = "MALE", birthYear = 1990, heightCm = 175.0,
            activity = "LIGHT", goal = "CUT"
        )
        val chicken = FoodEntity(
            id = "f1", nameAr = "فراخ", kcal100 = 165.0,
            protein100 = 31.0, carbs100 = 0.0, fat100 = 3.6
        )
        val rice = FoodEntity(
            id = "f2", nameAr = "رز", kcal100 = 130.0,
            protein100 = 2.7, carbs100 = 28.0, fat100 = 0.3
        )
        val meals = listOf(
            MealEntryEntity(
                id = "m1", dateEpochDay = 1000L, meal = "LUNCH", foodId = "f1",
                grams = 200.0, loggedAt = 1L
            ),
            MealEntryEntity(
                id = "m2", dateEpochDay = 1000L, meal = "LUNCH", foodId = "f2",
                grams = 100.0, loggedAt = 2L
            )
        )

        val state = buildTodayState(
            profile = profile,
            weightKg = 80.0,
            weights = emptyList(),
            meals = meals,
            foods = listOf(chicken, rice),
            dayEpochDay = 1000L,
            burnedKcal = 0,
            loggedDays = 1
        )

        // 200 جم فراخ (165/100) + 100 جم رز (130/100) = 330 + 130 = 460 سعرة.
        assertEquals(460, state.consumedKcal)
        assertEquals(2, state.meals.size)
        assertEquals("فراخ", state.meals[0].name)
        assertEquals(330, state.meals[0].kcal)
        assertEquals("رز", state.meals[1].name)
        assertEquals(130, state.meals[1].kcal)
        assertTrue("الهدف لازم يتحسب من البروفايل مش صفر", state.targetKcal > 0)
        assertEquals("1972-09-27", state.dateLabel)
        assertEquals("غدا", state.meals[0].mealLabel)
    }
}
