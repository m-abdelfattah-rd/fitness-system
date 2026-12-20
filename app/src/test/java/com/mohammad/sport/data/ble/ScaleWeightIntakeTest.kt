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
    fun aTimestampedMeasurementIsFiledOnItsOwnDay() {
        val stored = listOf(entry(LocalDate.of(2026, 12, 20), 101.2))
        // قياس من أمس بنفس الوزن: مش تكرار، بيتسجل على يومه
        val yesterday = Instant.parse("2026-12-19T05:00:00Z")
        assertEquals(ScaleWeightIntake.Decision.STORE, decide(101.2, at = yesterday, recent = stored))
    }
}
