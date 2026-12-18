package com.mohammad.sport.domain

/** Manual Huawei Health import: user picks a file/image, reviews, confirms.
 *  No accessibility, no OCR, no automation, no silent save. */
data class HuaweiDraft(
    val dateIso: String,
    val weightKg: Double? = null,
    val steps: Int? = null,
    val sleepMinutes: Int? = null,
    val restingHeartRate: Int? = null,
    val sourceName: String,
    val confirmed: Boolean = false,
) {
    fun validate(): String? = when {
        !Regex("""\d{4}-\d{2}-\d{2}""").matches(dateIso) -> "التاريخ لازم YYYY-MM-DD"
        weightKg != null && weightKg !in 30.0..300.0 -> "الوزن خارج مدى معقول"
        steps != null && steps !in 0..100_000 -> "الخطوات خارج مدى معقول"
        sleepMinutes != null && sleepMinutes !in 0..1440 -> "النوم خارج مدى معقول"
        restingHeartRate != null && restingHeartRate !in 30..220 -> "النبض خارج مدى معقول"
        weightKg == null && steps == null && sleepMinutes == null && restingHeartRate == null ->
            "مفيش قيمة واحدة على الأقل"
        else -> null
    }
    /** Only a confirmed, valid draft may be saved. */
    fun confirm(): HuaweiDraft? = if (validate() == null) copy(confirmed = true) else null
}

/** Split one CSV record, honouring double quotes, so a quoted thousands value
 *  like "1,234" stays one field. A doubled quote inside quotes is a literal quote. */
internal fun splitCsvLine(line: String): List<String> {
    val fields = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < line.length) {
        val ch = line[i]
        when {
            ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { field.append('"'); i++ }
            ch == '"' -> inQuotes = !inQuotes
            ch == ',' && !inQuotes -> { fields.add(field.toString()); field.setLength(0) }
            else -> field.append(ch)
        }
        i++
    }
    fields.add(field.toString())
    return fields
}

/** Parse a user-picked CSV export (date,weight_kg,steps,sleep_min,resting_hr).
 *  Unknown columns ignored; bad rows reported, never guessed. */
fun parseHuaweiCsv(text: String, sourceName: String): Pair<List<HuaweiDraft>, List<String>> {
    val lines = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    if (lines.isEmpty()) return emptyList<HuaweiDraft>() to listOf("الملف فاضي")
    val header = splitCsvLine(lines.first()).map { it.trim().lowercase() }
    fun idx(vararg names: String) = names.firstNotNullOfOrNull { n -> header.indexOf(n).takeIf { it >= 0 } }
    val dI = idx("date", "day") ?: return emptyList<HuaweiDraft>() to listOf("مفيش عمود date")
    val wI = idx("weight_kg", "weight"); val sI = idx("steps", "step_count")
    val slI = idx("sleep_min", "sleep_minutes"); val hrI = idx("resting_hr", "heart_rate")
    val drafts = mutableListOf<HuaweiDraft>(); val errors = mutableListOf<String>()
    lines.drop(1).forEachIndexed { n, line ->
        val c = splitCsvLine(line).map { it.trim() }
        fun num(i: Int?) = i?.let { c.getOrNull(it)?.takeIf(String::isNotEmpty)?.let(::parseLocalizedDecimal) }
        val draft = HuaweiDraft(
            dateIso = c.getOrNull(dI).orEmpty().take(10),
            weightKg = num(wI), steps = num(sI)?.toInt(),
            sleepMinutes = num(slI)?.toInt(), restingHeartRate = num(hrI)?.toInt(),
            sourceName = sourceName,
        )
        draft.validate()?.let { errors += "سطر ${n + 2}: $it" } ?: drafts.add(draft)
    }
    return drafts to errors
}
