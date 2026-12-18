package com.mohammad.sport.domain

/**
 * Local LLM = commentary/motivation ONLY.
 * Hard rules: never calories/macros, never source data, never a number the
 * app then stores. Input is a pre-computed, non-numeric summary; output is
 * filtered and discarded if it makes a nutrition claim.
 */
object CommentaryGuard {
    const val SYSTEM_INSTRUCTION =
        "انت مدرب تحفيزي. علّق بجملة أو جملتين بالعربي على ملخص اليوم. " +
        "ممنوع تذكر سعرات أو بروتين أو كارب أو دهون أو أي رقم غذائي. " +
        "ممنوع نصيحة طبية. تشجيع وملاحظة سلوكية بس."

    private val banned = listOf(
        "سعرة", "سعرات", "كالوري", "kcal", "calorie", "بروتين", "protein",
        "كارب", "كربوهيدرات", "دهون", "ماكرو", "macro"
    )
    private val digitNearUnit = Regex("""\d+\s*(جم|غرام|g\b|مل|mg)""")

    /** null = reject whole reply (show nothing, never a patched number). */
    fun filter(reply: String): String? {
        val t = reply.trim()
        if (t.isEmpty() || t.length > 400) return null
        val low = t.lowercase()
        if (banned.any { it in low }) return null
        if (digitNearUnit.containsMatchIn(t)) return null
        return t
    }

    /** Prompt carries behaviour flags only — no kcal/macro values ever. */
    fun prompt(day: DayFlags): String = buildString {
        append("ملخص اليوم: ")
        append(if (day.loggedMeals) "سجّل وجباته. " else "لسه ما سجّلش وجبات. ")
        append(if (day.trained) "اتمرن النهاردة. " else "يوم راحة من التمرين. ")
        append(if (day.waterGoalMet) "وصل لهدف المية. " else "لسه ما وصلش لهدف المية. ")
        append("سلسلة الالتزام ${day.streakDays} يوم. علّق تحفيزيًا.")
    }

    data class DayFlags(
        val loggedMeals: Boolean,
        val trained: Boolean,
        val waterGoalMet: Boolean,
        val streakDays: Int
    )
}

/** Wraps LlmEngineOwner: load external model, stream filtered commentary. */
class CommentaryService(private val owner: LlmEngineOwner) {
    fun load(modelPath: String, cacheDir: String?) =
        owner.load(modelPath, cacheDir, CommentaryGuard.SYSTEM_INSTRUCTION)

    /** onResult(null) = unavailable/rejected; UI shows nothing. */
    fun comment(day: CommentaryGuard.DayFlags, onResult: (String?) -> Unit) {
        val sb = StringBuilder()
        val future = owner.send(CommentaryGuard.prompt(day)) { sb.append(it) }
        // Wait off the caller thread; streaming itself runs on litert-owner.
        Thread {
            val ok = runCatching { future.get() }.getOrDefault(false)
            onResult(if (ok) CommentaryGuard.filter(sb.toString()) else null)
        }.apply { isDaemon = true; name = "llm-commentary-wait" }.start()
    }

    fun cancel() = owner.cancel()
    fun close() = owner.close()
}
