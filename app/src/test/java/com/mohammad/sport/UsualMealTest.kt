package com.mohammad.sport

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.Backup
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.MealTimes
import com.mohammad.sport.data.UsualMealStore
import com.mohammad.sport.ui.AddFoodForm
import com.mohammad.sport.ui.SportTheme
import com.mohammad.sport.ui.TodayContent
import com.mohammad.sport.ui.TodayState
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
class UsualMealTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val food = FoodEntity("usual-fixture", "بيض مسلوق", kcal100 = 155.0,
        protein100 = 13.0, carbs100 = 1.1, fat100 = 11.0)
    private val zone = ZoneId.of("Africa/Cairo")

    @Test fun defaultMealUsesDeviceZoneAndAllFourBoundaries() {
        val cases = mapOf(0 to "SNACK", 4 to "SNACK", 5 to "BREAKFAST", 10 to "BREAKFAST",
            11 to "LUNCH", 15 to "LUNCH", 16 to "DINNER", 21 to "DINNER", 22 to "SNACK", 23 to "SNACK")
        cases.forEach { (hour, result) ->
            val local = ZonedDateTime.of(2026, 12, 17, hour, 0, 0, 0, zone)
            assertEquals("local hour $hour", result, MealTimes.suggest(Clock.fixed(local.toInstant(), zone)))
        }
        val sameInstant = Instant.parse("2026-12-17T09:00:00Z")
        assertEquals("BREAKFAST", MealTimes.suggest(Clock.fixed(sameInstant, ZoneId.of("UTC"))))
        assertEquals("LUNCH", MealTimes.suggest(Clock.fixed(sameInstant, zone)))
    }

    @Test fun oneActionLogsAllSavedServingsWithOriginalNutritionAndNewLocalDay() = runBlocking {
        context.deleteSharedPreferences("usual_meal")
        val db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java).build()
        try {
            val store = UsualMealStore(context, db)
            val savedDay = 20_800L
            db.foodDao().insertAll(listOf(food))
            db.mealDao().insert(MealEntryEntity("first", savedDay, "LUNCH", food.id, 62.5, 1L))
            db.mealDao().insert(MealEntryEntity("second", savedDay, "LUNCH", food.id, 99.0, 2L))
            assertEquals(2, store.saveFrom(savedDay, "LUNCH"))
            db.foodDao().insertAll(listOf(food.copy(kcal100 = 999.0)))
            val clock = Clock.fixed(Instant.parse("2026-12-17T20:30:00Z"), zone)
            val (day, kind) = UsualMealStore(context, db).logNow(clock)
            assertEquals("SNACK", kind)
            val entries = db.mealDao().all().filter { it.dateEpochDay == day }
            assertEquals(listOf(62.5, 99.0), entries.map { it.grams }.sorted())
            val foods = db.foodDao().all().associateBy { it.id }
            entries.forEach { e ->
                assertEquals(kind, e.meal)
                assertNotNull(e.nutritionFoodId)
                assertEquals(155.0, foods.getValue(requireNotNull(e.nutritionFoodId)).kcal100, 0.0)
            }
        } finally {
            db.close()
            context.deleteSharedPreferences("usual_meal")
        }
    }

    @Test fun versionThreeBackupRestoresTemplateAndVersionTwoDoesNotRemoveIt() = runBlocking {
        context.deleteSharedPreferences("usual_meal")
        val db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java).build()
        try {
            val store = UsualMealStore(context, db)
            db.foodDao().insertAll(listOf(food))
            db.mealDao().insert(MealEntryEntity("backup-fixture", 20800, "DINNER", food.id, 72.5, 1L))
            assertEquals(1, store.saveFrom(20800, "DINNER"))
            val initial = store.backupItems()
            val backup = Backup.build(0, null, db.foodDao().all(), db.mealDao().all(), emptyList(), usualMeal = initial)
            assertEquals(Backup.backupFormatVersion, backup.schema)
            assertEquals(initial, Backup.decode(Backup.encode(backup)).usualMeal)
            store.replaceFromBackup(emptyList())
            assertEquals(0, store.count())
            Backup.restore(db, Backup.encode(backup), store)
            assertEquals(initial, store.backupItems())
            Backup.restore(db, """{"schema":2}""", store)
            assertEquals(initial, store.backupItems())
            Backup.restore(db, Backup.encode(backup.copy(usualMeal = emptyList())), store)
            assertEquals(0, store.count())
        } finally {
            db.close()
            context.deleteSharedPreferences("usual_meal")
        }
    }

    @Test fun usualMealButtonSavesThenAddsWithOneTapAndCapturesToday() {
        val chosen = mutableStateOf<String?>(null)
        var clicked = 0
        compose.setContent {
            SportTheme {
                TodayContent(TodayState("2026-12-17", 155, 2300, 13, 125, 1, 250, 11, 80,
                    emptyList(), 80.0, showUsualMeal = true, usualMealCount = if (chosen.value == null) 0 else 2,
                    usualMealOptions = listOf("LUNCH" to "غدا"),
                    usualMealNote = if (chosen.value == null) null else "الوجبة اتحفظت في أكلي المعتاد."),
                    onAddUsual = { clicked += 1 }, onSaveUsual = { chosen.value = it }, onDelete = {})
            }
        }
        compose.onNodeWithTag("usual-choose").performClick()
        compose.onNodeWithTag("usual-save-LUNCH").performClick()
        compose.onNodeWithTag("usual-add").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals("LUNCH", chosen.value); assertEquals(1, clicked) }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/17-usual-meal-today.png")
    }

    @Test fun suggestedMealIsVisibleAndEditableInFoodConfirmation() {
        compose.setContent { SportTheme { AddFoodForm(listOf(food), suggestedMeal = { "DINNER" }) { _, _, _ -> } } }
        compose.onNodeWithTag("food-query").performTextReplacement("بيض مسلوق")
        compose.onNodeWithTag("food-candidate-usual-fixture").performClick()
        compose.onNodeWithText("عشا").assertIsSelected()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/18-default-meal-time.png")
        compose.onNodeWithText("سناك").performClick().assertIsSelected()
        compose.onNodeWithTag("food-query").performTextReplacement("بيض")
        compose.onNodeWithTag("food-candidate-usual-fixture").performClick()
        compose.onNodeWithText("سناك").assertIsSelected()
    }
}
