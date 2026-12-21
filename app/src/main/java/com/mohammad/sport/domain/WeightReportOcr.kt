package com.mohammad.sport.domain

/** قيم تقرير وزن مستخرجة من نص OCR. الحقول هي اللي WeightEntryEntity بيخزنها بس؛
 *  BMI وغيره مش بيتخزن فمش بيتلقط. أي قيمة مش واضحة بتفضل null والمستخدم يكتبها. */
data class WeightReportValues(
    val weightKg: Double? = null,
    val bodyFatPct: Double? = null,
    val musclePct: Double? = null,
    val waterPct: Double? = null,
    val boneKg: Double? = null,
    val bmrKcal: Int? = null,
) {
    val isEmpty get() = listOf(weightKg, bodyFatPct, musclePct, waterPct, boneKg, bmrKcal).all { it == null }
}

/**
 * بارسر نص تقرير Huawei Health (أسماء وأرقام لاتينية). بيدور على كل label
 * وبياخد أول رقم بعده في نفس السطر أو السطر اللي بعده. مفيش تخمين:
 * رقم بره مدى معقول بيترفض ويفضل فاضي للتأكيد اليدوي.
 */
fun parseWeightReportText(text: String): WeightReportValues {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    fun find(labels: List<String>, range: ClosedFloatingPointRange<Double>): Double? {
        for ((i, line) in lines.withIndex()) {
            val lower = line.lowercase()
            val label = labels.firstOrNull { lower.contains(it) } ?: continue
            val after = line.substring(lower.indexOf(label) + label.length)
            val candidates = listOf(after, lines.getOrNull(i + 1).orEmpty())
            for (candidate in candidates) {
                val number = Regex("""\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:[.,]\d+)?""").find(candidate)?.value ?: continue
                val value = parseLocalizedDecimal(number) ?: continue
                if (value in range) return value
            }
        }
        return null
    }
    return WeightReportValues(
        weightKg = find(listOf("weight"), 30.0..300.0),
        bodyFatPct = find(listOf("body fat", "fat rate", "fat %", "fat"), 1.0..80.0),
        musclePct = find(listOf("muscle rate", "muscle %", "muscle percentage"), 1.0..90.0),
        waterPct = find(listOf("body water", "water rate", "water %", "water"), 10.0..90.0),
        boneKg = find(listOf("bone mass", "bone"), 0.5..10.0),
        bmrKcal = find(listOf("bmr", "basal metabolic"), 500.0..5000.0)?.toInt(),
    )
}
