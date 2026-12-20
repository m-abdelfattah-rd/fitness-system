package com.mohammad.sport.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Issue #93 item 5 — the weight history line. It used to print the ISO date ("2026-12-17") and the
 * raw enum ("HUAWEI_IMAGE", "MANUAL") next to Arabic words, two taps away from the water history
 * that prints "yyyy/MM/dd" and Arabic. One date format, one percent sign, and the source spelled
 * out in Arabic.
 */
internal fun weightHistoryLine(
    dateEpochDay: Long,
    weightKg: Double,
    bodyFatPct: Double?,
    source: String
): String {
    val date = LocalDate.ofEpochDay(dateEpochDay)
        .format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US))
    val fat = bodyFatPct?.let { foodNumber(it) + "٪" } ?: "-"
    return "$date · ${foodNumber(weightKg)} كجم · دهون $fat · ${weightSourceLabel(source)}"
}

/** The stored source is a machine token; the screen shows Arabic. */
internal fun weightSourceLabel(source: String): String = when (source) {
    "MANUAL" -> "يدوي"
    "HUAWEI_IMAGE" -> "من صورة هواوي"
    "HUAWEI_IMPORT" -> "من استيراد هواوي"
    else -> source
}
