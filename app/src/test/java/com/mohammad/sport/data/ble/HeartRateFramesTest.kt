package com.mohammad.sport.data.ble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** حزم Heart Rate Measurement 0x2A37 بالبايت، من ترتيب GATT Specification Supplement. */
class HeartRateFramesTest {

    private fun frame(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test
    fun oneByteValueIsTheCommonCase() {
        // flags 0x00: بايت واحد، 72 نبضة
        val s = HeartRateFrames.parse(frame(0x00, 72))
        assertEquals(72, s!!.bpm)
        assertNull(s.energyExpendedKj)
        assertTrue(s.rrIntervalsMs.isEmpty())
    }

    @Test
    fun twoByteValueIsUsedWhenBitZeroIsSet() {
        // flags 0x01: uint16، 300 نبضة (0x012C)
        val s = HeartRateFrames.parse(frame(0x01, 0x2C, 0x01))
        assertEquals(300, s!!.bpm)
    }

    @Test
    fun sensorContactIsOnlyReportedWhenTheSensorSupportsIt() {
        // flags 0x06: الحساس بيدعم التلامس ومكتشفه. flags 0x04 لوحده: بيدعمه ومش مكتشفه.
        assertEquals(true, HeartRateFrames.parse(frame(0x06, 70))!!.sensorContactDetected)
        assertEquals(false, HeartRateFrames.parse(frame(0x04, 70))!!.sensorContactDetected)
        assertNull(HeartRateFrames.parse(frame(0x00, 70))!!.sensorContactDetected)
    }

    @Test
    fun energyExpendedIsKilojoules() {
        // flags 0x08 + 1200 كيلوجول (0x04B0)
        val s = HeartRateFrames.parse(frame(0x08, 70, 0xB0, 0x04))
        assertEquals(1200, s!!.energyExpendedKj)
    }

    @Test
    fun rrIntervalsAreTicksOfOneOver1024Second() {
        // flags 0x10 + فترتين: 1024 (ثانية) و512 (نص ثانية)
        val s = HeartRateFrames.parse(frame(0x10, 60, 0x00, 0x04, 0x00, 0x02))
        assertEquals(listOf(1000.0, 500.0), s!!.rrIntervalsMs)
    }

    @Test
    fun everythingTogetherFollowsFlagOrder() {
        // flags 0x1F = uint16 + تلامس مدعوم ومكتشف + energy + RR
        val s = HeartRateFrames.parse(frame(0x1F, 0x2C, 0x01, 0xB0, 0x04, 0x00, 0x04))
        assertEquals(300, s!!.bpm)
        assertEquals(true, s.sensorContactDetected)
        assertEquals(1200, s.energyExpendedKj)
        assertEquals(listOf(1000.0), s.rrIntervalsMs)
    }

    @Test
    fun aReadingTheSensorCouldNotTakeIsRefused() {
        assertNull(HeartRateFrames.parse(frame(0x00, 0)))
        assertNull(HeartRateFrames.parse(frame(0x01, 0xFF, 0xFF)))
        assertNull(HeartRateFrames.parse(frame(0x00)))
        assertNull(HeartRateFrames.parse(frame(0x01, 0x2C)))
        assertNull(HeartRateFrames.parse(frame(0x08, 70, 0xB0)))
        assertNull(HeartRateFrames.parse(frame(0x10, 60)))
    }
}
