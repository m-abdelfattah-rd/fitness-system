package com.mohammad.sport.data.ble

import com.mohammad.sport.data.WeightEntryEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

/** قرار التخزين: منع تكرار اللي الميزان بيعيد إرساله، ورفض الأرقام المستحيلة. */
class ScaleWeightIntakeTest {

    private val zone: ZoneId = ZoneId.of("Africa/Cairo")
    private val now: Instant = Instant.parse("2026-12-20T07:00:00Z")

    private fun entry(day: LocalDate, kg: Double) = WeightEntryEntity(
        id = "e-$day-$kg",
        dateEpochDay = day.toEpochDay(),
        weightKg = kg,
        source = "BLE_SCALE",
    )

    private fun decide(kg: Double, at: Instant? = null, recent: List<WeightEntryEntity> = emptyList()) =
        ScaleWeightIntake.decide(kg, at, now, recent, zone)

    private fun decideHistory(
        kg: Double,
        at: Instant?,
        recent: List<WeightEntryEntity> = emptyList(),
    ) = ScaleWeightIntake.decide(kg, at, now, recent, zone, ScaleWeightIntake.HISTORY_WINDOW)

    @Test
    fun aFreshReadingIsStored() {
        assertEquals(ScaleWeightIntake.Decision.STORE, decide(101.2))
    }

    @Test
    fun theSameWeightOnTheSameDayIsADuplicate() {
        // الميزان بيعيد إرسال القياس اللي اتبعت قبل كده كل مرة يتوصل
        val stored = listOf(entry(LocalDate.of(2026, 12, 20), 101.2))
        assertEquals(ScaleWeightIntake.Decision.DUPLICATE, decide(101.2, recent = stored))
        assertEquals(ScaleWeightIntake.Decision.DUPLICATE, decide(101.23, recent = stored))
    }

    @Test
    fun aDifferentWeightOnTheSameDayIsStored() {
        val stored = listOf(entry(LocalDate.of(2026, 12, 20), 101.2))
        assertEquals(ScaleWeightIntake.Decision.STORE, decide(100.4, recent = stored))
    }

    @Test
    fun theSameWeightOnAnotherDayIsStored() {
        val stored = listOf(entry(LocalDate.of(2026, 12, 19), 101.2))
        assertEquals(ScaleWeightIntake.Decision.STORE, decide(101.2, recent = stored))
    }

    @Test
    fun aMeasurementOlderThanAWeekIsNotStoredAsToday() {
        // القياس القديم اللي الميزان شايله مش تاريخ النهارده
        val old = Instant.parse("2026-12-01T07:00:00Z")
        assertEquals(ScaleWeightIntake.Decision.TOO_OLD, decide(101.2, at = old))
    }

    @Test
    fun anImpossibleWeightIsRefused() {
        assertEquals(ScaleWeightIntake.Decision.OUT_OF_RANGE, decide(0.0))
        assertEquals(ScaleWeightIntake.Decision.OUT_OF_RANGE, decide(12.0))
        assertEquals(ScaleWeightIntake.Decision.OUT_OF_RANGE, decide(500.0))
    }

    @Test
    fun aStoredRecordFromTheScaleIsNotThrownAwayForBeingOld() {
        // نفس القياس: القياس الحي بيرفضه بعد أسبوع، وذاكرة الميزان بتقبله
        // بنافذة أوسع، وإلا تاريخه كله كان اترمي.
        val threeWeeksAgo = Instant.parse("2026-11-29T07:00:00Z")
        assertEquals(ScaleWeightIntake.Decision.TOO_OLD, decide(101.2, at = threeWeeksAgo))
        assertEquals(ScaleWeightIntake.Decision.STORE, decideHistory(101.2, at = threeWeeksAgo))
    }

    @Test
    fun theHistoryWindowStillRefusesSomethingAbsurd() {
        val twoYearsAgo = Instant.parse("2024-12-20T07:00:00Z")
        assertEquals(ScaleWeightIntake.Decision.TOO_OLD, decideHistory(101.2, at = twoYearsAgo))
        assertEquals(ScaleWeightIntake.Decision.OUT_OF_RANGE, decideHistory(0.0, at = null))
    }

    @Test
    fun aStoredRecordOnADayAlreadyLoggedIsADuplicate() {
        val stored = listOf(entry(LocalDate.of(2026, 11, 29), 101.2))
        assertEquals(
            ScaleWeightIntake.Decision.DUPLICATE,
            decideHistory(101.2, at = Instant.parse("2026-11-29T07:00:00Z"), recent = stored),
        )
    }

    @Test
    fun aTimestampedMeasurementIsFiledOnItsOwnDay() {
        val stored = listOf(entry(LocalDate.of(2026, 12, 20), 101.2))
        // قياس من أمس بنفس الوزن: مش تكرار، بيتسجل على يومه
        val yesterday = Instant.parse("2026-12-19T05:00:00Z")
        assertEquals(ScaleWeightIntake.Decision.STORE, decide(101.2, at = yesterday, recent = stored))
    }
}
