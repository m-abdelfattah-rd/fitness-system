package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.ui.ManualFoodValidation
import com.mohammad.sport.ui.validateManualFood
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/** #207: copying a food saves a new MANUAL row; the original row is untouched. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class CopyFoodTest {
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository
    private val day = LocalDate.of(2026, 12, 21)

    private val original = FoodEntity(
        id = "catalog:chicken",
        nameAr = "فراخ مشوية",
        nameEn = "Grilled chicken",
        kcal100 = 165.0,
        protein100 = 31.0,
        carbs100 = 0.0,
        fat100 = 3.6,
        defaultPortionGrams = 150.0,
        portionLabel = "صدر",
        source = "CATALOG",
        barcode = "6221000000000",
        aliasesAr = listOf("دجاج"),
        kind = "direct",
        sourceNote = "مرجع",
        sourceLabel = "قاعدة الأكل"
    )

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
        runBlocking { db.foodDao().insertAll(listOf(original)) }
    }

    @After
    fun closeDatabase() = db.close()

    /** The save path of the copy form: prefilled values, edited name, MANUAL row. */
    private suspend fun saveCopy(name: String = "فراخ بيتي"): FoodEntity =
        repository.createManualFood(
            nameAr = name,
            kcal100 = original.kcal100,
            protein100 = original.protein100,
            carbs100 = original.carbs100,
            fat100 = original.fat100,
            defaultPortionGrams = original.defaultPortionGrams,
            portionLabel = original.portionLabel
        )

    @Test
    fun copyingCreatesManualRowAndOriginalStaysByteIdentical() = runBlocking {
        val before = db.foodDao().all().single { it.id == original.id }
        val copy = saveCopy()

        assertTrue(copy.id.startsWith("manual:"))
        assertNotEquals(original.id, copy.id)
        assertEquals("MANUAL", copy.source)
        assertNotEquals("USER_COPY", copy.source)
        assertEquals("فراخ بيتي", copy.nameAr)
        assertEquals(original.kcal100, copy.kcal100, 0.0)
        assertEquals(original.protein100, copy.protein100, 0.0)
        assertEquals(original.defaultPortionGrams, copy.defaultPortionGrams)
        assertEquals(original.portionLabel, copy.portionLabel)
        // A copy is the user's own entry: it must not inherit the barcode.
        assertNull(copy.barcode)

        val after = db.foodDao().all().single { it.id == original.id }
        assertEquals(before, after)
        assertEquals(original, after)
        assertEquals(2, db.foodDao().count())
        // The new row is there to be selected for a meal.
        assertTrue(repository.foods.first().any { it.id == copy.id })
    }

    @Test
    fun blankNameIsRefusedAndNothingIsWritten() = runBlocking {
        assertTrue(
            validateManualFood("   ", "165", "31", "0", "3.6", "150", "صدر")
                is ManualFoodValidation.Invalid
        )
        try {
            saveCopy(name = "   ")
            fail("blank name must be refused")
        } catch (expected: IllegalArgumentException) {
            // refused, and nothing below may have been written
        }
        assertEquals(1, db.foodDao().count())
        assertEquals(original, db.foodDao().all().single())
    }

    @Test
    fun copiedFoodLoggedInMealReachesDayTotals() = runBlocking {
        val copy = saveCopy()
        repository.addMeal(day.toEpochDay(), "LUNCH", copy, 200.0, 1L, "meal-copy-1")
        val totals = repository.dayNutrition(day.toEpochDay()).first()
        assertEquals(330.0, totals.kcal, 0.000001)
        assertEquals(62.0, totals.proteinG, 0.000001)
        assertEquals(1, totals.entriesCounted)
        assertEquals(0, totals.entriesWithMissingValues)
        assertEquals(original, db.foodDao().all().single { it.id == original.id })
    }
}
