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
    // أرقام عربية مشرقية (٠-٩) وفارسية (۰-۹) تتحول للاتينية قبل البحث.
    val normalized = text.map { c -> when (c) { in '٠'..'٩' -> '0' + (c - '٠'); in '۰'..'۹' -> '0' + (c - '۰'); '٫' -> '.'; '٬' -> ','; else -> c } }.joinToString("")
    val lines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val numberRegex = Regex("""\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d+(?:[.,]\d+)?""")
    fun numbersAfter(labels: List<String>): List<Double> {
        for ((i, line) in lines.withIndex()) {
            val lower = line.lowercase()
            val label = labels.firstOrNull { lower.contains(it) } ?: continue
            val after = line.substring(lower.indexOf(label) + label.length)
            // في التقرير العربي RTL القيمة ممكن تظهر قبل اللابل في سطر OCR.
            val before = line.substring(0, lower.indexOf(label))
            for (candidate in listOf(after, before, lines.getOrNull(i + 1).orEmpty())) {
                val values = numberRegex.findAll(candidate)
                    .mapNotNull { parseLocalizedDecimal(it.value) }.toList()
                if (values.isNotEmpty()) return values
            }
        }
        return emptyList()
    }
    fun find(labels: List<String>, range: ClosedFloatingPointRange<Double>, index: Int = 0): Double? =
        numbersAfter(labels).getOrNull(index)?.takeIf { it in range }

    val bodyFat = listOf("body fat", "fat rate", "دهون الجسم", "نسبة الدهون")
    return WeightReportValues(
        weightKg = find(listOf("weight", "الوزن"), 30.0..300.0),
        bmi = find(listOf("bmi", "مؤشر كتلة الجسم", "كتلة الجسم"), 10.0..80.0),
        bodyFatPct = find(bodyFat, 1.0..80.0),
        bodyFatKg = find(bodyFat, 1.0..200.0, index = 1),
        musclePct = find(listOf("muscle rate", "muscle %", "muscle percentage", "نسبة العضلات"), 1.0..90.0),
        skeletalMuscleKg = find(listOf("skeletal muscle", "العضلات الهيكلية", "عضلات هيكلية"), 5.0..100.0),
        visceralFat = find(listOf("visceral fat", "الدهون الحشوية", "دهون حشوية"), 1.0..60.0),
        limbSkeletalKgM2 = find(listOf("limb skeletal", "العضلات الطرفية", "عضلات الأطراف", "الهيكلية الطرفية"), 3.0..25.0),
        waterPct = find(listOf("body water", "water rate", "water %", "ماء الجسم", "نسبة الماء"), 10.0..90.0),
        boneKg = find(listOf("bone mineral", "bone mass", "bone", "معادن العظام", "كتلة العظام", "العظام"), 0.5..10.0),
        proteinPct = find(listOf("protein", "البروتين", "بروتين"), 3.0..40.0),
        fatFreeMassKg = find(listOf("fat-free mass", "fat free mass", "الكتلة الخالية من الدهون", "كتلة خالية من الدهون"), 20.0..200.0),
        bmrKcal = find(listOf("bmr", "basal metabolic", "معدل الأيض الأساسي", "الأيض الأساسي", "التمثيل الغذائي الأساسي"), 500.0..5000.0)?.toInt(),
        heartRateBpm = find(listOf("heart rate", "معدل ضربات القلب", "نبض القلب", "النبض"), 30.0..220.0)?.toInt(),
    )
}
