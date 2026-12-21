package com.mohammad.sport.domain

/** قيم تقرير وزن مستخرجة من نص OCR. أي قيمة مش واضحة بتفضل null والمستخدم يكتبها.
 *  الحقول الإضافية بتتلقط للتأكيد حتى لو التخزين الحالي بيحفظ جزء منها بس. */
data class WeightReportValues(
    val weightKg: Double? = null,
    val bmi: Double? = null,
    val bodyFatPct: Double? = null,
    val bodyFatKg: Double? = null,
    val musclePct: Double? = null,
    val skeletalMuscleKg: Double? = null,
    val visceralFat: Double? = null,
    val limbSkeletalKgM2: Double? = null,
    val waterPct: Double? = null,
    val boneKg: Double? = null,
    val proteinPct: Double? = null,
    val fatFreeMassKg: Double? = null,
    val bmrKcal: Int? = null,
    val heartRateBpm: Int? = null,
) {
    val isEmpty get() = listOf(
        weightKg, bmi, bodyFatPct, bodyFatKg, musclePct, skeletalMuscleKg,
        visceralFat, limbSkeletalKgM2, waterPct, boneKg, proteinPct,
        fatFreeMassKg, bmrKcal, heartRateBpm,
    ).all { it == null }
}

fun parseWeightReportText(text: String): WeightReportValues {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val numberRegex = Regex("""\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:[.,]\d+)?""")
    fun numbersAfter(labels: List<String>): List<Double> {
        for ((i, line) in lines.withIndex()) {
            val lower = line.lowercase()
            val label = labels.firstOrNull { lower.contains(it) } ?: continue
            val after = line.substring(lower.indexOf(label) + label.length)
            for (candidate in listOf(after, lines.getOrNull(i + 1).orEmpty())) {
                val values = numberRegex.findAll(candidate)
                    .mapNotNull { parseLocalizedDecimal(it.value) }.toList()
                if (values.isNotEmpty()) return values
            }
        }
        return emptyList()
    }
    fun find(labels: List<String>, range: ClosedFloatingPointRange<Double>, index: Int = 0): Double? =
        numbersAfter(labels).getOrNull(index)?.takeIf { it in range }

    val bodyFat = listOf("body fat", "fat rate")
    return WeightReportValues(
        weightKg = find(listOf("weight"), 30.0..300.0),
        bmi = find(listOf("bmi"), 10.0..80.0),
        bodyFatPct = find(bodyFat, 1.0..80.0),
        bodyFatKg = find(bodyFat, 1.0..200.0, index = 1),
        musclePct = find(listOf("muscle rate", "muscle %", "muscle percentage"), 1.0..90.0),
        skeletalMuscleKg = find(listOf("skeletal muscle"), 5.0..100.0),
        visceralFat = find(listOf("visceral fat"), 1.0..60.0),
        limbSkeletalKgM2 = find(listOf("limb skeletal"), 3.0..25.0),
        waterPct = find(listOf("body water", "water rate", "water %"), 10.0..90.0),
        boneKg = find(listOf("bone mineral", "bone mass", "bone"), 0.5..10.0),
        proteinPct = find(listOf("protein"), 3.0..40.0),
        fatFreeMassKg = find(listOf("fat-free mass", "fat free mass"), 20.0..200.0),
        bmrKcal = find(listOf("bmr", "basal metabolic"), 500.0..5000.0)?.toInt(),
        heartRateBpm = find(listOf("heart rate"), 30.0..220.0)?.toInt(),
    )
}
