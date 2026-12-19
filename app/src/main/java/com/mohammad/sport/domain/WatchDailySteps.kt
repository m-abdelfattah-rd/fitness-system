package com.mohammad.sport.domain

import java.time.LocalDate

/** Existing daily-total sink. Muse-1 wires this to AppViewModel/repository. */
fun interface DailyStepTotalSink {
    suspend fun recordDailySteps(date: LocalDate, totalSteps: Long, source: StepSource)
}

/**
 * Converts confirmed watch step readings into the day's total.
 * Watch counters are cumulative for the day; a lower reading means the
 * watch reset at midnight, so it becomes the new total. Unconfirmed
 * candidates (decodedSteps == null) never reach the total.
 */
class WatchDailySteps(private val sink: DailyStepTotalSink) {
    private var lastDate: LocalDate? = null
    private var lastTotal: Long = 0L

    suspend fun onReading(date: LocalDate, decodedSteps: Long?, source: StepSource): Long? {
        val steps = decodedSteps?.takeIf { it in 0..200_000L } ?: return null
        if (source == StepSource.UNKNOWN) return null
        val total = if (date == lastDate) maxOf(lastTotal, steps) else steps
        lastDate = date
        lastTotal = total
        sink.recordDailySteps(date, total, source)
        return total
    }
}

// CI: إعادة تشغيل بعد ما دخلت خريطة الملكية وإصلاح grams على main (instinct)
