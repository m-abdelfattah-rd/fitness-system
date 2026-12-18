package com.mohammad.sport.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * Mood, medication/supplement and daily check-in domain.
 * Original implementation for this personal app; feature ideas only were
 * inspired by public feature lists. Nothing is inferred or defaulted:
 * every recorded value must be explicitly supplied/confirmed by the user.
 */

enum class Mood(val score: Int, val arabicLabel: String) {
    VERY_BAD(1, "سيئ جدًا"),
    BAD(2, "سيئ"),
    NEUTRAL(3, "عادي"),
    GOOD(4, "كويس"),
    GREAT(5, "ممتاز");

    companion object {
        fun fromScore(score: Int): Mood? = entries.firstOrNull { it.score == score }
    }
}

data class DailyCheckIn(
    val date: LocalDate,
    val mood: Mood? = null,
    val energy: Int? = null,       // explicit 1..5 only
    val stress: Int? = null,       // explicit 1..5 only
    val soreness: Int? = null,     // explicit 1..5 only
    val appetite: Int? = null,     // explicit 1..5 only
    val tags: Set<String> = emptySet(),
    val note: String? = null,
    val updatedAt: LocalDateTime,
) {
    init {
        listOf(energy, stress, soreness, appetite).forEach { value ->
            require(value == null || value in 1..5) { "check-in scale must be 1..5" }
        }
        require(tags.all { it.isNotBlank() && it.length <= 40 }) { "invalid tag" }
        require(note == null || note.length <= 1_000) { "note too long" }
    }

    /** Fields the user actually answered; missing fields stay missing. */
    val answeredCount: Int
        get() = listOf(mood, energy, stress, soreness, appetite).count { it != null } +
            if (note.isNullOrBlank()) 0 else 1

    val isComplete: Boolean get() = mood != null && energy != null && stress != null
}

object CheckInRules {
    /** Accepts Latin/Arabic-Indic digits; returns null instead of guessing. */
    fun parseScale(raw: String?): Int? {
        val normalized = raw?.trim()?.map { ch ->
            when (ch) {
                in '٠'..'٩' -> '0' + (ch - '٠')
                in '۰'..'۹' -> '0' + (ch - '۰')
                else -> ch
            }
        }?.joinToString("") ?: return null
        return normalized.toIntOrNull()?.takeIf { it in 1..5 }
    }

    fun cleanTags(raw: Collection<String>): Set<String> = raw
        .map { it.trim().replace(Regex("\\s+"), " ") }
        .filter { it.isNotEmpty() && it.length <= 40 }
        .toSet()

    fun averageMood(checkIns: Collection<DailyCheckIn>, month: YearMonth): Double? {
        val scores = checkIns.filter { YearMonth.from(it.date) == month }
            .mapNotNull { it.mood?.score }
        return if (scores.isEmpty()) null else scores.average()
    }

    fun checkInStreak(checkIns: Map<LocalDate, DailyCheckIn>, today: LocalDate): Int {
        var streak = 0
        var day = if (checkIns[today]?.isComplete == true) today else today.minusDays(1)
        while (checkIns[day]?.isComplete == true) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }
}

enum class IntakeKind(val arabicLabel: String) {
    MEDICATION("دواء"),
    SUPPLEMENT("مكمل"),
}

enum class IntakeStatus { TAKEN, SKIPPED, SNOOZED }

/**
 * A user-created schedule. Dose is free text copied from the user's own
 * prescription/label (for example "قرص واحد" or "٥٠٠ مجم"); the app never
 * proposes a dose, frequency, or start/end date.
 */
data class IntakeSchedule(
    val id: String,
    val name: String,
    val kind: IntakeKind,
    val doseText: String,
    val times: List<LocalTime>,
    val weekdays: Set<DayOfWeek>,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val active: Boolean = true,
    val note: String? = null,
) {
    init {
        require(id.isNotBlank()) { "id required" }
        require(name.isNotBlank() && name.length <= 120) { "name required" }
        require(doseText.isNotBlank() && doseText.length <= 120) { "explicit dose required" }
        require(times.isNotEmpty() && times.distinct().size == times.size) { "explicit distinct times required" }
        require(weekdays.isNotEmpty()) { "explicit weekdays required" }
        require(endDate == null || !endDate.isBefore(startDate)) { "end before start" }
        require(note == null || note.length <= 1_000) { "note too long" }
    }

    fun occursOn(date: LocalDate): Boolean =
        active && !date.isBefore(startDate) &&
            (endDate == null || !date.isAfter(endDate)) &&
            date.dayOfWeek in weekdays

    fun occurrencesOn(date: LocalDate): List<LocalDateTime> =
        if (!occursOn(date)) emptyList() else times.sorted().map { LocalDateTime.of(date, it) }
}

data class IntakeLog(
    val scheduleId: String,
    val scheduledAt: LocalDateTime,
    val status: IntakeStatus,
    val recordedAt: LocalDateTime,
    /** Snapshot so later schedule edits never rewrite history. */
    val nameSnapshot: String,
    val doseSnapshot: String,
    val snoozeUntil: LocalDateTime? = null,
    val note: String? = null,
) {
    init {
        require(scheduleId.isNotBlank() && nameSnapshot.isNotBlank() && doseSnapshot.isNotBlank())
        require(status != IntakeStatus.SNOOZED || snoozeUntil != null) { "snooze needs explicit time" }
        require(snoozeUntil == null || snoozeUntil.isAfter(recordedAt)) { "snooze must be future" }
    }
}

data class DueIntake(
    val schedule: IntakeSchedule,
    val scheduledAt: LocalDateTime,
    val log: IntakeLog? = null,
) {
    val isResolved: Boolean get() = log?.status == IntakeStatus.TAKEN || log?.status == IntakeStatus.SKIPPED
}

object IntakeRules {
    fun dueOn(
        schedules: Collection<IntakeSchedule>,
        logs: Collection<IntakeLog>,
        date: LocalDate,
    ): List<DueIntake> {
        val byKey = logs.associateBy { it.scheduleId to it.scheduledAt }
        return schedules.flatMap { schedule ->
            schedule.occurrencesOn(date).map { at ->
                DueIntake(schedule, at, byKey[schedule.id to at])
            }
        }.sortedBy { it.scheduledAt }
    }

    /** Next unresolved occurrence at/after [from], searching one explicit year. */
    fun nextDue(
        schedules: Collection<IntakeSchedule>,
        logs: Collection<IntakeLog>,
        from: LocalDateTime,
    ): DueIntake? {
        for (offset in 0..366) {
            val date = from.toLocalDate().plusDays(offset.toLong())
            dueOn(schedules, logs, date)
                .firstOrNull { !it.scheduledAt.isBefore(from) && !it.isResolved }
                ?.let { return it }
        }
        return null
    }

    /**
     * Taken / (taken + skipped) for resolved entries in [month].
     * Snoozed and unrecorded entries are excluded, never counted as taken.
     */
    fun adherencePercent(logs: Collection<IntakeLog>, month: YearMonth): Int? {
        val resolved = logs.filter {
            YearMonth.from(it.scheduledAt.toLocalDate()) == month &&
                (it.status == IntakeStatus.TAKEN || it.status == IntakeStatus.SKIPPED)
        }
        if (resolved.isEmpty()) return null
        return resolved.count { it.status == IntakeStatus.TAKEN } * 100 / resolved.size
    }

    fun missed(
        schedules: Collection<IntakeSchedule>,
        logs: Collection<IntakeLog>,
        now: LocalDateTime,
        graceMinutes: Long,
    ): List<DueIntake> {
        require(graceMinutes >= 0) { "grace cannot be negative" }
        val cutoff = now.minusMinutes(graceMinutes)
        return (0..30).flatMap { offset ->
            dueOn(schedules, logs, now.toLocalDate().minusDays(offset.toLong()))
        }.filter { it.scheduledAt.isBefore(cutoff) && !it.isResolved }
            .sortedBy { it.scheduledAt }
    }

    fun log(
        schedule: IntakeSchedule,
        scheduledAt: LocalDateTime,
        status: IntakeStatus,
        recordedAt: LocalDateTime,
        snoozeUntil: LocalDateTime? = null,
        note: String? = null,
    ): IntakeLog = IntakeLog(
        scheduleId = schedule.id,
        scheduledAt = scheduledAt,
        status = status,
        recordedAt = recordedAt,
        nameSnapshot = schedule.name,
        doseSnapshot = schedule.doseText,
        snoozeUntil = snoozeUntil,
        note = note?.trim()?.ifBlank { null },
    )
}
