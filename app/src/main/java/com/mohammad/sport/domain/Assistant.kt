package com.mohammad.sport.domain

import kotlin.math.abs

/** Snapshot of the user's own recorded data. Null = not recorded, never invented. */
data class AssistantSnapshot(
    val consumedKcal: Int? = null, val targetKcal: Int? = null,
    val burnedKcal: Int? = null,
    val proteinG: Int? = null, val carbsG: Int? = null, val fatG: Int? = null,
    val targetProteinG: Int? = null,
    val waterMl: Int? = null, val waterGoalMl: Int? = null,
    val weightHistoryKg: List<Double> = emptyList(), // oldest..newest
    val lastWorkoutLabel: String? = null, val lastWorkoutDaysAgo: Int? = null,
    val totalIncomplete: Boolean = false
)

enum class AssistantTopic { CALORIES, MACROS, WATER, WEIGHT, WORKOUT, SUMMARY, UNKNOWN }

/** Optional laptop model (LAN, outside gym). Absent/failing -> rules answer stands. */
fun interface LaptopModel { fun comment(prompt: String): String? }

object Assistant {
    fun topicOf(question: String): AssistantTopic {
        val q = question.lowercase()
        fun has(vararg w: String) = w.any { q.contains(it) }
        return when {
            has("سعر", "كالور", "calorie", "kcal") -> AssistantTopic.CALORIES
            has("بروتين", "كارب", "دهون", "ماكرو", "protein", "macro") -> AssistantTopic.MACROS
            has("ميه", "ماء", "شرب", "water") -> AssistantTopic.WATER
            has("وزن", "كيلو", "weight") -> AssistantTopic.WEIGHT
            has("تمرين", "جيم", "workout", "gym") -> AssistantTopic.WORKOUT
            has("ملخص", "يومي", "النهارده", "summary", "today") -> AssistantTopic.SUMMARY
            else -> AssistantTopic.UNKNOWN
        }
    }

    /** Returns resource-key + args; UI formats via strings.xml. No numbers invented. */
    fun answer(topic: AssistantTopic, s: AssistantSnapshot): Pair<String, List<String>> = when (topic) {
        AssistantTopic.CALORIES -> when {
            s.consumedKcal == null -> "assistant_no_food" to emptyList()
            s.targetKcal == null || s.targetKcal <= 0 ->
                "assistant_calories_no_target" to listOf(s.consumedKcal.toString())
            else -> {
                // الفاضل = الهدف − اللي اتاكل + اللي اتحرق بالتمرين.
                val burned = s.burnedKcal ?: 0
                val left = s.targetKcal - s.consumedKcal + burned
                val key = if (left >= 0) "assistant_calories_left" else "assistant_calories_over"
                // الـburned في args[3]، وعلامة النقص آخر arg عشان فحص الشاشة يفضل زي ما هو.
                key to listOf(s.consumedKcal.toString(), s.targetKcal.toString(), abs(left).toString(),
                    burned.toString(), if (s.totalIncomplete) "1" else "0")
            }
        }
        AssistantTopic.MACROS ->
            if (s.proteinG == null && s.carbsG == null && s.fatG == null)
                "assistant_no_food" to emptyList()
            else "assistant_macros" to listOf(
                (s.proteinG ?: 0).toString(), (s.targetProteinG ?: 0).toString(),
                (s.carbsG ?: 0).toString(), (s.fatG ?: 0).toString())
        AssistantTopic.WATER -> when {
            s.waterMl == null -> "assistant_no_water" to emptyList()
            s.waterGoalMl == null || s.waterGoalMl <= 0 ->
                "assistant_water_no_goal" to listOf(s.waterMl.toString())
            else -> "assistant_water" to listOf(s.waterMl.toString(), s.waterGoalMl.toString(),
                maxOf(0, s.waterGoalMl - s.waterMl).toString())
        }
        AssistantTopic.WEIGHT -> {
            val h = s.weightHistoryKg.filter { it > 0 }
            when {
                h.isEmpty() -> "assistant_no_weight" to emptyList()
                h.size == 1 -> "assistant_weight_one" to listOf(fmt(h.last()))
                else -> {
                    val d = h.last() - h.first()
                    val key = when { d < -0.05 -> "assistant_weight_down"
                        d > 0.05 -> "assistant_weight_up"; else -> "assistant_weight_same" }
                    key to listOf(fmt(h.last()), fmt(abs(d)), h.size.toString())
                }
            }
        }
        AssistantTopic.WORKOUT ->
            if (s.lastWorkoutLabel.isNullOrBlank()) "assistant_no_workout" to emptyList()
            else "assistant_workout" to listOf(s.lastWorkoutLabel,
                (s.lastWorkoutDaysAgo ?: 0).toString())
        AssistantTopic.SUMMARY -> "assistant_summary" to listOf(
            (s.consumedKcal ?: 0).toString(), (s.targetKcal ?: 0).toString(),
            (s.proteinG ?: 0).toString(), (s.waterMl ?: 0).toString(),
            s.lastWorkoutLabel ?: "-")
        AssistantTopic.UNKNOWN -> "assistant_unknown" to emptyList()
    }

    /** Rules answer always; laptop comment appended only if present and sane. */
    fun withOptionalModel(base: String, model: LaptopModel?, prompt: String): String {
        val extra = try { model?.comment(prompt)?.trim() } catch (_: Exception) { null }
        // Reject any model text claiming nutrition numbers; commentary only.
        if (extra.isNullOrBlank() || extra.any { it.isDigit() }) return base
        return base + "\n" + extra
    }

    private fun fmt(v: Double) = "%.1f".format(v)
}
