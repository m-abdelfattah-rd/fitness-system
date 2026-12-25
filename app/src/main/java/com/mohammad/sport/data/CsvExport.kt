package com.mohammad.sport.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/**
 * Pure CSV export from a [BackupFile]; no Android, no network. Macros and kcal are scaled from
 * the per-100 g values stored with the food, so a row always matches what the diary shows.
 *
 * Lifted from feat/all-slices (PR #33). The wellness sheet was dropped: main's [BackupFile] has
 * no dailyWellness list, so meals and weights are the two sheets this app can export today.
 */
object CsvExport {
    private const val BOM = "\uFEFF"

    fun bundle(file: BackupFile): Map<String, String> = linkedMapOf(
        "meals.csv" to meals(file),
        "weights.csv" to weights(file),
        "gym_sets.csv" to gymSets(file),
        "fasting.csv" to fasting(file),
        "water.csv" to water(file)
    )

    fun meals(file: BackupFile): String {
        val foods = file.foods.associateBy { it.id }
        val rows = file.meals.sortedWith(compareBy({ it.dateEpochDay }, { it.loggedAt })).map { m ->
            val f = foods[m.nutritionFoodId ?: m.foodId]
            fun scaled(per100: Double?) = per100?.let { num(it * m.grams / 100.0) } ?: ""
            listOf(
                LocalDate.ofEpochDay(m.dateEpochDay).toString(), m.meal,
                f?.nameAr ?: "", m.foodId, num(m.grams),
                scaled(f?.kcal100), scaled(f?.protein100), scaled(f?.carbs100), scaled(f?.fat100),
                if (f == null) "سعرات غير معروفة" else f.sourceLabel
            )
        }
        return csv(
            listOf("date", "meal", "food_ar", "food_id", "grams", "kcal", "protein_g", "carbs_g", "fat_g", "source"),
            rows
        )
    }

    fun weights(file: BackupFile): String = csv(
        listOf("date", "weight_kg", "body_fat_pct", "muscle_pct", "water_pct", "bone_kg", "bmr_kcal", "source"),
        file.weights.sortedBy { it.dateEpochDay }.map {
            listOf(
                LocalDate.ofEpochDay(it.dateEpochDay).toString(), num(it.weightKg),
                num(it.bodyFatPct), num(it.musclePct), num(it.waterPct), num(it.boneKg),
                it.bmrKcal?.toString() ?: "", it.source
            )
        }
    )

    /** مجموعات الجيم: صف لكل مجموعة، مرتبة بوقت التسجيل. التاريخ والوقت بـUTC. */
    fun gymSets(file: BackupFile): String {
        val header = listOf("date", "session_id", "exercise", "set_number", "reps", "weight_kg", "logged_at_utc")
        val table = raw(file, "gym_session_sets") ?: return csv(header, emptyList())
        val rows = table.rows.sortedBy { cell(it, table, "loggedAt")?.toLongOrNull() ?: 0L }.map { row ->
            val loggedAt = cell(row, table, "loggedAt")
            listOf(
                utcDate(loggedAt),
                cell(row, table, "sessionId") ?: "",
                cell(row, table, "exerciseName") ?: "",
                cell(row, table, "setNumber") ?: "",
                cell(row, table, "reps") ?: "",
                num(cell(row, table, "weightKg")?.toDoubleOrNull()),
                utcInstant(loggedAt)
            )
        }
        return csv(header, rows)
    }

    /** الصيام: صف لكل جلسة صيام، مرتبة بوقت البداية. */
    fun fasting(file: BackupFile): String {
        val header = listOf(
            "date", "protocol_id", "started_at_utc", "ended_at_utc", "planned_minutes", "status", "notes"
        )
        val table = raw(file, "fasting_logs") ?: return csv(header, emptyList())
        val rows = table.rows.sortedBy { cell(it, table, "startedAt")?.toLongOrNull() ?: 0L }.map { row ->
            val startedAt = cell(row, table, "startedAt")
            listOf(
                utcDate(startedAt),
                cell(row, table, "protocolId") ?: "",
                utcInstant(startedAt),
                utcInstant(cell(row, table, "endedAt")),
                cell(row, table, "plannedMinutes") ?: "",
                cell(row, table, "status") ?: "",
                cell(row, table, "notes") ?: ""
            )
        }
        return csv(header, rows)
    }

    /** الماء: صف لكل تسجيل، والتاريخ هو يوم المستخدم المحفوظ مش يوم UTC. */
    fun water(file: BackupFile): String {
        val header = listOf("date", "amount_ml", "logged_at_utc")
        val table = raw(file, "water_intake") ?: return csv(header, emptyList())
        val rows = table.rows.sortedBy { cell(it, table, "loggedAt")?.toLongOrNull() ?: 0L }.map { row ->
            listOf(
                cell(row, table, "localDate") ?: "",
                cell(row, table, "amountMl") ?: "",
                utcInstant(cell(row, table, "loggedAt"))
            )
        }
        return csv(header, rows)
    }

    private fun raw(file: BackupFile, name: String): RawTableDto? =
        file.tables.firstOrNull { it.name == name }

    /** قيمة عمود في صف خام، أو null لو العمود مش في الجدول أو القيمة فاضية. */
    private fun cell(row: List<RawCellDto>, table: RawTableDto, column: String): String? {
        val index = table.columns.indexOf(column)
        if (index < 0) return null
        return row.getOrNull(index)?.value
    }

    /** يوم UTC من مللي ثانية، عشان الملف يبقى واحد مهما كانت منطقة الجهاز. */
    private fun utcDate(millis: String?): String =
        millis?.toLongOrNull()?.let {
            Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
        } ?: ""

    private fun utcInstant(millis: String?): String =
        millis?.toLongOrNull()?.let { Instant.ofEpochMilli(it).toString() } ?: ""

    private fun csv(header: List<String>, rows: List<List<String>>): String =
        BOM + (listOf(header) + rows).joinToString("\r\n") { r -> r.joinToString(",") { escape(it) } } + "\r\n"

    private fun escape(v: String): String =
        if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v

    /** Output formatting for the file, not user input: always a dot decimal separator. */
    private fun num(v: Double?): String =
        v?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') } ?: ""
}

/**
 * Weekly local backup scheduling and pruning; the caller writes [Backup.encode] output to
 * app-private storage. Pure so the schedule and the prune list are unit-testable.
 */
object WeeklyBackup {
    const val INTERVAL_MS = 7L * 24 * 60 * 60 * 1000
    const val KEEP = 4
    private const val PREFIX = "sport-backup-"
    private val nameRe = Regex("""sport-backup-\d{4}-\d{2}-\d{2}\.json""")

    fun isDue(lastBackupAtMs: Long?, nowMs: Long): Boolean =
        lastBackupAtMs == null || nowMs - lastBackupAtMs >= INTERVAL_MS

    fun fileName(date: LocalDate): String = "$PREFIX$date.json"

    /** Names safe to delete: only our dated backups beyond the newest [KEEP]. */
    fun prune(existing: List<String>, keep: Int = KEEP): List<String> =
        existing.filter { nameRe.matches(it) }.sortedDescending().drop(keep.coerceAtLeast(1))
}
