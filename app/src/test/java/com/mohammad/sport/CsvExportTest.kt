package com.mohammad.sport

import com.mohammad.sport.data.BackupFile
import com.mohammad.sport.data.CsvExport
import com.mohammad.sport.data.FoodDto
import com.mohammad.sport.data.MealDto
import com.mohammad.sport.data.WeightDto
import com.mohammad.sport.data.WeeklyBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvExportTest {
    private val file = BackupFile(
        foods = listOf(
            FoodDto("f1", "بيض, مسلوق", kcal100 = 155.0, protein100 = 13.0, carbs100 = 1.1, fat100 = 11.0)
        ),
        meals = listOf(
            MealDto("m1", LocalDate.of(2026, 12, 18).toEpochDay(), "breakfast", "f1", 100.0, 1L),
            MealDto("m2", LocalDate.of(2026, 12, 18).toEpochDay(), "lunch", "missing", 50.0, 2L)
        ),
        weights = listOf(WeightDto("w1", LocalDate.of(2026, 12, 18).toEpochDay(), 80.5))
    )

    @Test
    fun mealsCsvEscapesAndScalesFromSource() {
        val csv = CsvExport.meals(file)
        assertTrue(csv.startsWith("\uFEFFdate,meal"))
        assertTrue(csv.contains("\"بيض, مسلوق\""))
        assertTrue(csv.contains(",100,155,13,1.1,11,"))
    }

    @Test
    fun unknownFoodKcalIsEmptyNotZero() {
        val line = CsvExport.meals(file).lines().first { it.contains("missing") }
        assertTrue(line.contains(",50,,,,,سعرات غير معروفة"))
        assertFalse(line.contains(",0,"))
    }

    @Test
    fun weightsKeepNullsEmpty() {
        assertTrue(CsvExport.weights(file).contains("2026-12-18,80.5,,,,,,MANUAL"))
        assertEquals(setOf("meals.csv", "weights.csv"), CsvExport.bundle(file).keys)
    }

    @Test
    fun weeklyDueAndPrune() {
        assertTrue(WeeklyBackup.isDue(null, 0L))
        assertFalse(WeeklyBackup.isDue(0L, WeeklyBackup.INTERVAL_MS - 1))
        assertTrue(WeeklyBackup.isDue(0L, WeeklyBackup.INTERVAL_MS))
        assertEquals("sport-backup-2026-12-18.json", WeeklyBackup.fileName(LocalDate.of(2026, 12, 18)))
        val names = (1..6).map { "sport-backup-2026-12-0$it.json" } + "other.json"
        assertEquals(
            listOf("sport-backup-2026-12-02.json", "sport-backup-2026-12-01.json"),
            WeeklyBackup.prune(names)
        )
    }
}
