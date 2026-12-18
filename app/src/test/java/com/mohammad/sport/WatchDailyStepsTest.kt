package com.mohammad.sport

import com.mohammad.sport.domain.DailyStepTotalSink
import com.mohammad.sport.domain.StepSource
import com.mohammad.sport.domain.WatchDailySteps
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WatchDailyStepsTest {
    @Test fun watchStepsReachDailyTotalAndNeverGoBackwards() = runBlocking {
        val recorded = mutableListOf<Pair<LocalDate, Long>>()
        val steps = WatchDailySteps(DailyStepTotalSink { d, total, _ -> recorded += d to total })
        val today = LocalDate.of(2026, 12, 19)
        assertEquals(5000L, steps.onReading(today, 5000, StepSource.PROPRIETARY_CANDIDATE))
        assertEquals(5000L, steps.onReading(today, 4800, StepSource.PROPRIETARY_CANDIDATE))
        assertEquals(6200L, steps.onReading(today, 6200, StepSource.PROPRIETARY_CANDIDATE))
        assertNull(steps.onReading(today, null, StepSource.PROPRIETARY_CANDIDATE))
        assertNull(steps.onReading(today, 7000, StepSource.UNKNOWN))
        assertEquals(120L, steps.onReading(today.plusDays(1), 120, StepSource.PROPRIETARY_CANDIDATE))
        assertEquals(listOf(today to 5000L, today to 5000L, today to 6200L, today.plusDays(1) to 120L), recorded)
    }
}
