package com.mohammad.sport.domain

import java.io.ByteArrayInputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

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

/**
 * أسماء الحقول اللي بنقراها من JSON بتاع Huawei Health. الجدول صريح عشان يتوسّع بسطر واحد
 * لما يوصلنا تصدير حقيقي؛ الشكل مش متأكد منه من ملف محمد نفسه.
 */
object HuaweiJsonFields {
    val date = listOf("date", "day", "startTime", "start_time", "startDate", "timestamp", "time", "recordDay")
    val steps = listOf("step", "steps", "stepCount", "step_count", "totalSteps", "total_steps")
    val sleepMinutes = listOf("sleepMinutes", "sleep_minutes", "sleepDuration", "totalSleepTime", "sleepTime", "sleep_duration")
    val restingHeartRate = listOf("restingHeartRate", "resting_heart_rate", "restHr", "rest_hr", "heartRate", "heart_rate")
    val weightKg = listOf("weight", "weightKg", "weight_kg", "bodyWeight", "body_weight")
}

/**
 * قراءة ملف JSON من تصدير Huawei. بندور على أي object فيه واحد من حقول الخطوات/النوم/النبض/الوزن
 * ومعاه تاريخ، وبنحوّله HuaweiDraft. اللي ميتقريش بيتسجل كخطأ بسطر، ومش بنخمّن قيمة.
 */
fun parseHuaweiJson(text: String, sourceName: String): Pair<List<HuaweiDraft>, List<String>> {
    val root = runCatching { Json.parseToJsonElement(text) }.getOrNull()
        ?: return emptyList<HuaweiDraft>() to listOf("$sourceName: الملف مش JSON صالح")
    val drafts = mutableListOf<HuaweiDraft>()
    val errors = mutableListOf<String>()

    fun walk(node: JsonElement) {
        when (node) {
            is JsonObject -> {
                val draft = draftFrom(node, sourceName)
                if (draft != null) {
                    val problem = draft.validate()
                    if (problem != null) errors += "$sourceName: $problem" else drafts += draft
                }
                node.values.forEach { walk(it) }
            }
            is JsonArray -> node.forEach { walk(it) }
            else -> Unit
        }
    }

    walk(root)
    if (drafts.isEmpty() && errors.isEmpty()) {
        errors += "$sourceName: مفيش صفوف خطوات/نوم/نبض/وزن في الملف"
    }
    return drafts to errors
}

private fun draftFrom(obj: JsonObject, sourceName: String): HuaweiDraft? {
    fun field(keys: List<String>): JsonElement? = keys.firstNotNullOfOrNull { wanted ->
        obj.entries.firstOrNull { it.key.equals(wanted, ignoreCase = true) }?.value
    }
    fun text(value: JsonElement?): String? = (value as? JsonPrimitive)?.contentOrNull?.trim()

    val dateIso = isoDate(text(field(HuaweiJsonFields.date))) ?: return null
    val steps = parseLocalizedDecimal(text(field(HuaweiJsonFields.steps)).orEmpty())?.toInt()
    val sleep = parseLocalizedDecimal(text(field(HuaweiJsonFields.sleepMinutes)).orEmpty())?.toInt()
    val heart = parseLocalizedDecimal(text(field(HuaweiJsonFields.restingHeartRate)).orEmpty())?.toInt()
    val weight = parseLocalizedDecimal(text(field(HuaweiJsonFields.weightKg)).orEmpty())
    if (steps == null && sleep == null && heart == null && weight == null) return null
    return HuaweiDraft(
        dateIso = dateIso,
        weightKg = weight,
        steps = steps,
        // النوم ممكن يجي بالدقايق أو بالمللي ثانية؛ فوق 1440 يعني مللي.
        sleepMinutes = sleep?.let { if (it > 1440) it / 60_000 else it },
        restingHeartRate = heart,
        sourceName = sourceName,
    )
}

private fun isoDate(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    if (value.length >= 10 && value[4] == '-' && value[7] == '-') return value.take(10)
    val digits = value.filter { it in '0'..'9' }
    return when {
        digits.length == 8 -> digits.take(4) + "-" + digits.substring(4, 6) + "-" + digits.substring(6, 8)
        digits.length >= 11 -> runCatching {
            Instant.ofEpochMilli(digits.toLong()).atZone(ZoneOffset.UTC).toLocalDate().toString()
        }.getOrNull()
        else -> null
    }
}

/**
 * قراءة ملفات JSON اللي جوه أرشيف التصدير. الأرشيف المقفول بكلمة سر بيرجع رسالة واضحة،
 * لأن فك التشفير محتاج مكتبة زيادة أو فك الضغط على اللابتوب الأول.
 */
fun readHuaweiZip(bytes: ByteArray): Pair<List<String>, List<String>> {
    val documents = mutableListOf<String>()
    val errors = mutableListOf<String>()
    try {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".json", ignoreCase = true)) {
                    val text = zip.readBytes().toString(Charsets.UTF_8)
                    if (text.isBlank()) errors += "${entry.name}: فاضي" else documents += text
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
    } catch (e: ZipException) {
        return emptyList<String>() to listOf(
            "الأرشيف مقفول بكلمة سر أو تالف. فك الضغط على اللابتوب الأول واستورد ملف JSON اللي جوه."
        )
    }
    if (documents.isEmpty() && errors.isEmpty()) errors += "مفيش ملف JSON جوه الأرشيف"
    return documents to errors
}
