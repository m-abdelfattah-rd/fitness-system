package com.mohammad.sport.ui

import android.content.Context
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.ui.screens.DiaryScreen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * تعديل سطر مسجل في اليوميات: ضغطة على السطر بتفتح محرر، الوزن بيتقرأ
 * بالأرقام العربية، والوجبة بتتغيّر في نفس الحفظ. والقاعدة نفسها بتتأكد
 * إن التعديل بيحفظ الجرامات والوجبة وبيسيب القيم الغذائية المثبتة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class MealEditTest {

    @get:Rule
    val compose = createComposeRule()

    private fun state() = TodayState(
        dateLabel = "2026-12-20",
        consumedKcal = 330,
        targetKcal = 1950,
        proteinG = 62,
        carbsG = 0,
        fatG = 7,
        targetProteinG = 160,
        targetCarbsG = 206,
        targetFatG = 54,
        meals = listOf(MealRowUi("m1", "فراخ مشوية", 200, "غدا", 330, mealKey = "LUNCH")),
        currentWeightKg = 92.4
    )

    @Test
    fun tappingARowOpensTheEditorAndSavingSendsGramsAndMeal() {
        var saved: Triple<String, Double, String>? = null
        compose.setContent {
            SportTheme {
                DiaryScreen(state = state(), onEdit = { id, grams, meal -> saved = Triple(id, grams, meal) })
            }
        }
        compose.onNodeWithTag("diary-edit-m1").assertDoesNotExist()
        compose.onNodeWithTag("diary-row-m1").performClick()
        compose.onNodeWithTag("diary-edit-m1").assertExists()
        compose.onNodeWithTag("diary-edit-grams-m1").performTextReplacement("٢٥٠")
        compose.onNodeWithText("عشا").performClick()
        compose.onNodeWithTag("diary-edit-save-m1").performClick()
        assertEquals(Triple("m1", 250.0, "DINNER"), saved)
    }

    @Test
    fun anUnreadableWeightStopsTheSaveAndSaysWhy() {
        var saved: Triple<String, Double, String>? = null
        compose.setContent {
            SportTheme {
                DiaryScreen(state = state(), onEdit = { id, grams, meal -> saved = Triple(id, grams, meal) })
            }
        }
        compose.onNodeWithTag("diary-row-m1").performClick()
        compose.onNodeWithTag("diary-edit-grams-m1").performTextReplacement("كيلو")
        compose.onNodeWithTag("diary-edit-error-m1").assertExists()
        compose.onNodeWithTag("diary-edit-save-m1").assertIsNotEnabled()
        assertNull(saved)
    }

    @Test
    fun theDaoUpdateKeepsThePinnedNutritionAndTheFoodId() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        try {
            db.mealDao().insert(
                MealEntryEntity(
                    id = "m1",
                    dateEpochDay = 1L,
                    meal = "LUNCH",
                    foodId = "f1",
                    grams = 100.0,
                    loggedAt = 5L,
                    nutritionFoodId = "snap1"
                )
            )
            assertEquals(1, db.mealDao().updateGramsAndMeal("m1", 250.0, "DINNER"))
            val row = db.mealDao().all().single()
            assertEquals(250.0, row.grams, 0.001)
            assertEquals("DINNER", row.meal)
            assertEquals("snap1", row.nutritionFoodId)
            assertEquals("f1", row.foodId)
            assertEquals(0, db.mealDao().updateGramsAndMeal("مش موجود", 10.0, "LUNCH"))
        } finally {
            db.close()
        }
    }
}
