package com.mohammad.sport

import com.mohammad.sport.ui.visibleExerciseCategories
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * فلتر مجموعة العضلات في مكتبة التمارين: المجموعات اللي بتظهر تحت الشرايط.
 * null = كل المجموعات. أي مفتاح تاني = المجموعة دي بس، ومفتاح مش موجود = مفيش حاجة
 * (مش رجوع لكل المجموعات، عشان الشاشة ما تدّيش انطباع غلط إن الفلتر اشتغل).
 */
class ExerciseFilterTest {

    private val categories = linkedMapOf(
        "chest" to "الصدر",
        "back" to "الظهر",
        "legs" to "الرجل"
    )

    @Test
    fun noFilterShowsEveryGroupInCatalogOrder() {
        assertEquals(listOf("chest", "back", "legs"), visibleExerciseCategories(categories, null).map { it.first })
    }

    @Test
    fun oneGroupFilterShowsOnlyThatGroup() {
        assertEquals(listOf("back" to "الظهر"), visibleExerciseCategories(categories, "back"))
    }

    @Test
    fun unknownGroupShowsNothingInsteadOfFallingBackToAll() {
        assertEquals(emptyList<Pair<String, String>>(), visibleExerciseCategories(categories, "arms"))
    }

    @Test
    fun filterKeepsTheArabicLabelOfTheGroup() {
        assertEquals("الرجل", visibleExerciseCategories(categories, "legs").single().second)
    }

    @Test
    fun emptyCatalogStaysEmptyUnderEveryFilter() {
        assertEquals(emptyList<Pair<String, String>>(), visibleExerciseCategories(emptyMap(), null))
        assertEquals(emptyList<Pair<String, String>>(), visibleExerciseCategories(emptyMap(), "chest"))
    }
}
