package com.mohammad.sport

import com.mohammad.sport.data.BackupFile
import com.mohammad.sport.data.CsvExport
import com.mohammad.sport.data.FoodDto
import com.mohammad.sport.data.MealDto
import com.mohammad.sport.data.RawCellDto
import com.mohammad.sport.data.RawTableDto
import com.mohammad.sport.data.WeightDto
import com.mohammad.sport.data.WeeklyBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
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
        assertEquals(
            setOf("meals.csv", "weights.csv", "gym_sets.csv", "fasting.csv", "water.csv"),
            CsvExport.bundle(file).keys
        )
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

    // ---- #243: CSV يغطي نفس بيانات المستخدم اللي في JSON ----

    private fun rawTable(name: String, columns: List<String>, rows: List<List<String>>) =
        RawTableDto(
            name = name,
            columns = columns,
            rows = rows.map { r -> r.map { RawCellDto(type = "TEXT", value = it) } }
        )

    private val gymSets = rawTable(
        "gym_session_sets",
        listOf("id", "sessionId", "exerciseName", "setNumber", "reps", "weightKg", "loggedAt"),
        listOf(
            listOf("s1", "ses1", "بنش, ضيق", "2", "8", "60.0", Instant.parse("2026-12-18T18:05:00Z").toEpochMilli().toString()),
            listOf("s2", "ses1", "بنش, ضيق", "1", "10", "55.5", Instant.parse("2026-12-18T18:00:00Z").toEpochMilli().toString())
        )
    )

    private val fasting = rawTable(
        "fasting_logs",
        listOf("id", "profileId", "protocolId", "startedAt", "endedAt", "plannedMinutes", "status", "notes"),
        listOf(
            listOf(
                "fa1", "p1", "16:8",
                Instant.parse("2026-12-18T20:00:00Z").toEpochMilli().toString(),
                Instant.parse("2026-12-19T12:00:00Z").toEpochMilli().toString(),
                "960", "COMPLETED", "يوم \"سهل\", الحمد لله"
            )
        )
    )

    private val water = rawTable(
        "water_intake",
        listOf("id", "profileId", "localDate", "amountMl", "loggedAt"),
        listOf(
            listOf("wa1", "p1", "2026-12-18", "250", Instant.parse("2026-12-18T09:00:00Z").toEpochMilli().toString())
        )
    )

    @Test
    fun bundleHasAFileForEveryDataSet() {
        val keys = CsvExport.bundle(file).keys
        assertTrue(
            "المفاتيح الناقصة: ${setOf("meals.csv", "weights.csv", "gym_sets.csv", "fasting.csv", "water.csv") - keys}",
            keys.containsAll(listOf("meals.csv", "weights.csv", "gym_sets.csv", "fasting.csv", "water.csv"))
        )
    }

    @Test
    fun gymSetRowCarriesSessionExerciseAndNumbers() {
        val csv = CsvExport.bundle(file.copy(tables = listOf(gymSets)))["gym_sets.csv"]!!
        assertTrue(csv.startsWith("\uFEFFdate,session_id,exercise,set_number,reps,weight_kg,logged_at_utc\r\n"))
        val rows = csv.trim().split("\r\n")
        assertEquals(3, rows.size)
        // الترتيب بـloggedAt: المجموعة الأولى (18:00) قبل التانية (18:05).
        assertTrue(rows[1].contains("2026-12-18,ses1,\"بنش, ضيق\",1,10,55.5,2026-12-18T18:00:00Z"))
        assertTrue(rows[2].contains("2026-12-18,ses1,\"بنش, ضيق\",2,8,60,2026-12-18T18:05:00Z"))
    }

    @Test
    fun fastingAndWaterRowsCarryTheirValues() {
        val bundle = CsvExport.bundle(file.copy(tables = listOf(fasting, water)))
        val fastingCsv = bundle["fasting.csv"]!!
        assertTrue(fastingCsv.startsWith("\uFEFFdate,protocol_id,started_at_utc,ended_at_utc,planned_minutes,status,notes\r\n"))
        assertTrue(
            fastingCsv.contains(
                "2026-12-18,16:8,2026-12-18T20:00:00Z,2026-12-19T12:00:00Z,960,COMPLETED,\"يوم \"\"سهل\"\", الحمد لله\""
            )
        )
        val waterCsv = bundle["water.csv"]!!
        assertTrue(waterCsv.startsWith("\uFEFFdate,amount_ml,logged_at_utc\r\n"))
        assertTrue(waterCsv.contains("2026-12-18,250,2026-12-18T09:00:00Z"))
    }

    @Test
    fun emptyTablesProduceHeaderOnly() {
        val bundle = CsvExport.bundle(file)
        for (name in listOf("gym_sets.csv", "fasting.csv", "water.csv")) {
            val csv = bundle[name]!!
            assertTrue("$name لازم يبدأ بالـBOM", csv.startsWith("\uFEFF"))
            val lines = csv.removePrefix("\uFEFF").trim().split("\r\n")
            assertEquals("$name لازم يبقى هيدر بس: $csv", 1, lines.size)
        }
    }

    @Test
    fun rawValuesAreEscapedLikeTheRest() {
        val tricky = rawTable(
            "gym_session_sets",
            listOf("id", "sessionId", "exerciseName", "setNumber", "reps", "weightKg", "loggedAt"),
            listOf(listOf("s9", "ses9", "سكوات \"ثقيل\", كتف", "1", "5", "100", "0"))
        )
        val csv = CsvExport.bundle(file.copy(tables = listOf(tricky)))["gym_sets.csv"]!!
        assertTrue(csv.contains("\"سكوات \"\"ثقيل\"\", كتف\""))
    }
}
