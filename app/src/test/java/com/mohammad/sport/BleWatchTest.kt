package com.mohammad.sport

import com.mohammad.sport.domain.BleUuids
import com.mohammad.sport.domain.CharacteristicInfo
import com.mohammad.sport.domain.HeartRateParser
import com.mohammad.sport.domain.HeartRateReading
import com.mohammad.sport.domain.HeartRateSession
import com.mohammad.sport.domain.RscParser
import com.mohammad.sport.domain.StepInspector
import com.mohammad.sport.domain.WatchMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BleWatchTest {

    @Test fun heartRateUint8WithContact() {
        // flags 0x06 = contact supported+detected, bpm 72
        val r = HeartRateParser.parse(byteArrayOf(0x06, 72), 1000L)!!
        assertEquals(72, r.bpm)
        assertEquals(true, r.sensorContact)
    }

    @Test fun heartRateUint16EnergyAndRr() {
        // flags: uint16(1) + contact(6) + energy(8) + rr(16) = 0x1F
        val data = byteArrayOf(
            0x1F, 0x48, 0x00,       // 72 bpm
            0x0A, 0x00,             // 10 kJ
            0x00, 0x04,             // RR 1024 -> 1000 ms
        )
        val r = HeartRateParser.parse(data, 0L)!!
        assertEquals(72, r.bpm)
        assertEquals(10, r.energyExpendedKj)
        assertEquals(listOf(1000.0), r.rrIntervalsMs)
    }

    @Test fun heartRateMalformedRejected() {
        assertNull(HeartRateParser.parse(byteArrayOf(0x00), 0L))
        assertNull(HeartRateParser.parse(byteArrayOf(0x00, 0), 0L)) // bpm 0
        assertNull(HeartRateParser.parse(byteArrayOf(0x01, 0x2C), 0L)) // truncated u16
    }

    @Test fun rscParse() {
        // flags 0x03 stride+distance, speed 2.0 m/s (512), cadence 160,
        // stride 1.00 m (100), distance 1234.5 m (12345)
        val data = byteArrayOf(
            0x03, 0x00, 0x02, 160.toByte(),
            100, 0, 0x39, 0x30, 0x00, 0x00,
        )
        val r = RscParser.parse(data)!!
        assertEquals(2.0, r.speedMps, 0.001)
        assertEquals(160, r.cadenceSpm)
        assertEquals(1234.5, r.totalDistanceM!!, 0.001)
    }

    @Test fun stepCandidatesExcludeHrAndBattery() {
        val chars = listOf(
            CharacteristicInfo(BleUuids.HEART_RATE_SERVICE, BleUuids.HEART_RATE_MEASUREMENT, false, true, false),
            CharacteristicInfo(BleUuids.BATTERY_SERVICE, BleUuids.BATTERY_LEVEL, true, false, false),
            CharacteristicInfo(BleUuids.RSC_SERVICE, BleUuids.RSC_MEASUREMENT, false, true, false),
            CharacteristicInfo(BleUuids.uuid16(0xFE86), BleUuids.uuid16(0xFE87), true, true, false),
        )
        val cands = StepInspector.candidates(chars)
        assertTrue(cands.none { it.info.uuid == BleUuids.HEART_RATE_MEASUREMENT })
        assertEquals(BleUuids.RSC_MEASUREMENT, cands.first().info.uuid)
    }

    @Test fun decodeStepsPlausibleOnly() {
        assertEquals(8432L, StepInspector.decodeSteps(byteArrayOf(0xF0.toByte(), 0x20, 0, 0)))
        assertNull(StepInspector.decodeSteps(byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0x7F)))
        assertNull(StepInspector.decodeSteps(byteArrayOf(1)))
    }

    @Test fun sessionSummarySkipsNoContact() {
        val s = HeartRateSession.summarize(listOf(
            HeartRateReading(70, true, null, emptyList(), 0),
            HeartRateReading(80, true, null, emptyList(), 1),
            HeartRateReading(200, false, null, emptyList(), 2),
        ))
        assertEquals(2, s.samples)
        assertEquals(75, s.avgBpm)
        assertEquals(80, s.maxBpm)
    }

    @Test fun watchNameMatching() {
        assertTrue(WatchMatcher.looksLikeWatch("HUAWEI Watch Fit 4 Pro"))
        assertFalse(WatchMatcher.looksLikeWatch("Galaxy Buds"))
        assertFalse(WatchMatcher.looksLikeWatch(null))
    }
}
