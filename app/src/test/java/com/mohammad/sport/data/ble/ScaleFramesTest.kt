package com.mohammad.sport.data.ble

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * حزم حقيقية بالبايت من ترتيب GATT Specification Supplement: Weight Measurement 0x2A9D
 * وBody Composition Measurement 0x2A9C. كل اختبار بيقول الـflags اللي بيغطيها.
 */
class ScaleFramesTest {

    private fun frame(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun siWeightIsTheRawValueTimesFiveGrams() {
        // flags 0x00: SI، مفيش وقت ولا مستخدم ولا BMI. 14000 * 0.005 = 70 kg
        val m = ScaleFrames.parseWeight(frame(0x00, 0xB0, 0x36))
        assertNotNull(m)
        assertEquals(70.0, m!!.weightKg, 1e-9)
        assertEquals(WeightUnit.KILOGRAM, m.unit)
        assertNull(m.timestamp)
        assertNull(m.userId)
        assertNull(m.bmi)
        assertNull(m.heightM)
    }

    @Test
    fun imperialWeightIsHundredthsOfAPound() {
        // flags 0x01: وحدة imperial. 15432 * 0.01 lb = 154.32 lb = 69.9983 kg
        val m = ScaleFrames.parseWeight(frame(0x01, 0x48, 0x3C))
        assertEquals(154.32 * 0.45359237, m!!.weightKg, 1e-9)
        assertEquals(WeightUnit.POUND, m.unit)
    }

    @Test
    fun timestampFlagCarriesSevenOctetsAfterTheWeight() {
        // flags 0x02 + وزن + 2026-12-20 01:02:03
        val m = ScaleFrames.parseWeight(
            frame(0x02, 0xB0, 0x36, 0xEA, 0x07, 0x0C, 0x14, 0x01, 0x02, 0x03)
        )
        assertEquals(70.0, m!!.weightKg, 1e-9)
        assertEquals(Instant.parse("2026-12-20T01:02:03Z"), m.timestamp)
    }

    @Test
    fun userIdFlagIsOneOctet() {
        // flags 0x04 + وزن + رقم المستخدم 7
        val m = ScaleFrames.parseWeight(frame(0x04, 0xB0, 0x36, 0x07))
        assertEquals(7, m!!.userId)
        assertEquals(70.0, m.weightKg, 1e-9)
    }

    @Test
    fun bmiAndHeightComeAsTenthsOfAPercentAndMillimetres() {
        // flags 0x08 + وزن + BMI 234 (23.4) + طول 1750 (1.750 م)
        val m = ScaleFrames.parseWeight(frame(0x08, 0xB0, 0x36, 0xEA, 0x00, 0xD6, 0x06))
        assertEquals(23.4, m!!.bmi!!, 1e-9)
        assertEquals(1.750, m.heightM!!, 1e-9)
    }

    @Test
    fun aWeightFrameThatStopsBeforeItsFlagsSaySoIsRefused() {
        assertNull(ScaleFrames.parseWeight(frame(0x02, 0xB0, 0x36)))
        assertNull(ScaleFrames.parseWeight(frame(0x00)))
        assertNull(ScaleFrames.parseWeight(frame(0x08, 0xB0, 0x36, 0xEA, 0x00)))
    }

    @Test
    fun bodyCompositionAlwaysCarriesBodyFatEvenWithNoFlags() {
        // flags 0x0000 + دهون 234 = 23.4%
        val m = ScaleFrames.parseBodyComposition(frame(0x00, 0x00, 0xEA, 0x00))
        assertEquals(23.4, m!!.bodyFatPercent, 1e-9)
        assertNull(m.timestamp)
        assertNull(m.userId)
        assertNull(m.musclePercent)
        assertNull(m.weightKg)
    }

    @Test
    fun bodyCompositionReadsTimestampUserMusclePercentAndMuscleMassInFlagOrder() {
        // flags 0x0036 = وقت + مستخدم + عضلات% + كتلة عضلات
        val m = ScaleFrames.parseBodyComposition(
            frame(
                0x36, 0x00,
                0xEA, 0x00,
                0xEA, 0x07, 0x0C, 0x14, 0x01, 0x02, 0x03,
                0x07,
                0x9C, 0x01,
                0xD8, 0x17,
            )
        )
        assertNotNull(m)
        assertEquals(23.4, m!!.bodyFatPercent, 1e-9)
        assertEquals(Instant.parse("2026-12-20T01:02:03Z"), m.timestamp)
        assertEquals(7, m.userId)
        assertEquals(41.2, m.musclePercent!!, 1e-9)
        // 0x17D8 = 6104 * 0.005 = 30.52 كجم
        assertEquals(30.52, m.muscleMassKg!!, 1e-9)
        assertNull(m.impedanceOhm)
    }

    @Test
    fun bodyCompositionWeightAndHeightAreInTheLastTwoFields() {
        // flags 0x0C00 = وزن + طول. الوزن 0.005 كجم، والطول 0.001 م
        val m = ScaleFrames.parseBodyComposition(
            frame(0x00, 0x0C, 0xEA, 0x00, 0xB0, 0x36, 0xD6, 0x06)
        )
        assertEquals(70.0, m!!.weightKg!!, 1e-9)
        assertEquals(1.750, m.heightM!!, 1e-9)
    }

    @Test
    fun basalMetabolismIsKilojoulesNotKilocalories() {
        // flags 0x0008 + metabolism 6500 = 6500 كيلوجول
        val m = ScaleFrames.parseBodyComposition(frame(0x08, 0x00, 0xEA, 0x00, 0x64, 0x19))
        assertEquals(6500, m!!.basalMetabolismKj)
        assertNull(m.weightKg)
    }

    @Test
    fun imperialBodyCompositionMassesAreHundredthsOfAPoundAndHeightIsTenthsOfAnInch() {
        // flags 0x0C01 = imperial + وزن + طول. 15432 = 154.32 رطل، 690 = 69 بوصة
        val m = ScaleFrames.parseBodyComposition(
            frame(0x01, 0x0C, 0xEA, 0x00, 0x48, 0x3C, 0xB2, 0x02)
        )
        assertEquals(154.32 * 0.45359237, m!!.weightKg!!, 1e-9)
        assertEquals(69 * 0.0254, m.heightM!!, 1e-9)
    }

    @Test
    fun aMultiplePacketMeasurementIsRefusedInsteadOfReportedHalfRead() {
        // flags 0x1000: القياس على أكتر من حزمة
        assertNull(ScaleFrames.parseBodyComposition(frame(0x00, 0x10, 0xEA, 0x00)))
    }

    @Test
    fun aBodyCompositionFrameMissingAFieldItPromisedIsRefused() {
        // flags 0x0200 = مقاومة، والحزمة خلصت قبلها
        assertNull(ScaleFrames.parseBodyComposition(frame(0x00, 0x02, 0xEA, 0x00)))
    }
}
