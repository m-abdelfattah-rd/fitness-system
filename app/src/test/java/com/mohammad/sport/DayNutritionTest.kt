package com.mohammad.sport

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.AppDb
import com.mohammad.sport.data.FoodEntity
import com.mohammad.sport.data.MealEntryEntity
import com.mohammad.sport.data.repo.AppRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * `AppRepository.dayNutrition` is the one place the day's eaten totals are computed (#95):
 * stored columns first, then the nutrition snapshot, then the live food row, and an entry
 * that resolves to nothing is counted instead of being added as zero.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DayNutritionTest {
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository

    private val day = LocalDate.of(2026, 12, 19)

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    private fun food(id: String, kcal100: Double) = FoodEntity(
        id = id,
        nameAr = "صنف",
        kcal100 = kcal100,
        protein100 = 10.0,
        carbs100 = 20.0,
        fat100 = 5.0
    )

    @Test
    fun emptyDayReturnsZeroTotals() = runBlocking {
        val totals = repository.dayNutrition(day.toEpochDay()).first()
        assertEquals(0.0, totals.kcal, 0.0)
        assertEquals(0, totals.entriesCounted)
        assertEquals(0, totals.entriesWithMissingValues)
    }

    @Test
    fun storedColumnsWinOverTheLiveFoodRow() = runBlocking {
        db.foodDao().insertAll(listOf(food("food:oats", 999.0)))
        db.mealDao().insert(
            MealEntryEntity(
                id = "e1",
                dateEpochDay = day.toEpochDay(),
                meal = "BREAKFAST",
                foodId = "food:oats",
                grams = 100.0,
                loggedAt = 1L,
                kcal = 150.0,
                proteinG = 5.0,
                carbsG = 27.0,
                fatG = 3.0
            )
        )
        val totals = repository.dayNutrition(day.toEpochDay()).first()
        assertEquals(150.0, totals.kcal, 0.000001)
        assertEquals(5.0, totals.proteinG, 0.000001)
        assertEquals(1, totals.entriesCounted)
    }

    @Test
    fun snapshotResolvesWhenStoredColumnsAreMissingAndUnknownEntriesAreCounted() = runBlocking {
        db.foodDao().insertAll(listOf(food("food:snapshot", 200.0)))
        db.mealDao().insert(
            MealEntryEntity(
                id = "e2",
                dateEpochDay = day.toEpochDay(),
                meal = "LUNCH",
                foodId = "food:gone",
                grams = 50.0,
                loggedAt = 2L,
                nutritionFoodId = "food:snapshot"
            )
        )
        db.mealDao().insert(
            MealEntryEntity(
                id = "e3",
                dateEpochDay = day.toEpochDay(),
                meal = "LUNCH",
                foodId = "food:missing",
                grams = 100.0,
                loggedAt = 3L
            )
        )
        val totals = repository.dayNutrition(day.toEpochDay()).first()
        assertEquals(100.0, totals.kcal, 0.000001)
        assertEquals(1, totals.entriesCounted)
        assertEquals(1, totals.entriesWithMissingValues)
    }
}
