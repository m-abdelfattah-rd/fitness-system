package com.mohammad.sport

import com.mohammad.sport.domain.GymSetPoint
import com.mohammad.sport.domain.StrengthTrends
import com.mohammad.sport.domain.TrendDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthTrendsTest {
    private val day = 86_400_000L
    @Test fun oneRmEpleyAndLimits() {
        assertEquals(100.0, StrengthTrends.estimatedOneRmKg(100.0, 1)!!, 0.001)
        assertEquals(116.666, StrengthTrends.estimatedOneRmKg(100.0, 5)!!, 0.01)
        assertNull(StrengthTrends.estimatedOneRmKg(100.0, 13))
        assertNull(StrengthTrends.estimatedOneRmKg(0.0, 10))
    }
    @Test fun risingTrendPrsAndVolume() {
        val sets = (0..3).map { GymSetPoint("بنش", 5, 60.0 + it * 5, it * 7 * day) }
        val t = StrengthTrends.analyze(sets).single()
        assertEquals(TrendDirection.UP, t.direction)
        assertEquals(4, t.personalRecordCount)
        assertEquals(5.0 * (60 + 65 + 70 + 75), t.totalVolumeKg, 0.001)
        assertTrue(t.slopeKgPerWeek!! > 0.25)
    }
    @Test fun plateauAndNotEnoughData() {
        val flat = (0..2).map { GymSetPoint("سكوات", 3, 100.0, it * 7 * day) }
        assertTrue(StrengthTrends.analyze(flat).single().plateau)
        val one = StrengthTrends.analyze(listOf(GymSetPoint("ديدليفت", 1, 140.0, 0L))).single()
        assertEquals(TrendDirection.NOT_ENOUGH_DATA, one.direction)
        assertEquals(140.0, one.bestEstimatedOneRmKg!!, 0.001)
    }
    @Test fun invalidSetsDropped() {
        assertTrue(StrengthTrends.analyze(listOf(GymSetPoint("", 5, 50.0, 0L), GymSetPoint("بنش", 0, 50.0, 0L))).isEmpty())
    }
}
