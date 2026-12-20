package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.ui.ManualFoodValidation
import com.mohammad.sport.ui.validateManualFood
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/** #204: quick manual entry — a MANUAL row, invalid input refused, values reach the day total. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class ManualFoodTest {
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository
    private val day = LocalDate.of(2026, 12, 21)

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
    }

    @After
    fun closeDatabase() = db.close()

    @Test
    fun savingManualFoodWritesManualRowAndItAppearsForSelection() = runBlocking {
        val food = repository.createManualFood(
            nameAr = "  زبادي بيتي  ", kcal100 = 60.0, protein100 = 3.5,
            carbs100 = 4.7, fat100 = 3.3, defaultPortionGrams = 170.0, portionLabel = "علبة"
        )
        assertTrue(food.id.startsWith("manual:"))
        assertEquals("MANUAL", food.source)
        assertEquals("إدخال يدوي", food.sourceLabel)
        assertEquals("زبادي بيتي", food.nameAr)
        val shown = repository.foods.first().single { it.id == food.id }
        assertEquals(170.0, shown.defaultPortionGrams!!, 0.0)
        assertEquals("علبة", shown.portionLabel)
    }

    @Test
    fun invalidInputIsRefusedBeforeAnyRowIsWritten() = runBlocking {
        assertTrue(
            validateManualFood("", "60", "3.5", "4.7", "3.3", "", "")
                is ManualFoodValidation.Invalid
        )
        assertTrue(
            validateManualFood("زبادي", "مش رقم", "3.5", "4.7", "3.3", "", "")
                is ManualFoodValidation.Invalid
        )
        assertTrue(
            validateManualFood("زبادي", "60", "3.5", "4.7", "3.3", "0", "")
                is ManualFoodValidation.Invalid
        )
        try {
            repository.createManualFood("زبادي", 0.0, 3.5, 4.7, 3.3)
            fail("kcal 0 must be refused")
        } catch (expected: IllegalArgumentException) {
            // refused, and nothing below may have been written
        }
        assertEquals(0, db.foodDao().count())
    }

    @Test
    fun manualFoodLoggedInMealReachesDayTotals() = runBlocking {
        val food = repository.createManualFood(
            nameAr = "تمر محشي", kcal100 = 300.0, protein100 = 2.0, carbs100 = 75.0, fat100 = 0.5
        )
        repository.addMeal(day.toEpochDay(), "SNACK", food, 50.0, 1L, "meal-manual-1")
        val totals = repository.dayNutrition(day.toEpochDay()).first()
        assertEquals(150.0, totals.kcal, 0.000001)
        assertEquals(1.0, totals.proteinG, 0.000001)
        assertEquals(1, totals.entriesCounted)
        assertEquals(0, totals.entriesWithMissingValues)
    }
}
