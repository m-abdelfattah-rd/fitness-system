package com.mohammad.sport.domain

/**
 * أسباب منع أي اتصال شبكة. القائمة مقصودة إنها قصيرة: أي سبب جديد لازم يتضاف هنا
 * ويتكتب في AGENTS.md، عشان «مين مسموح له يستخدم الشبكة» يفضل سؤال واحد بإجابة واحدة.
 */
enum class NetworkBlockReason { OFFLINE, RATE_LIMITED, BACKOFF, SYNC_DISABLED }

sealed interface NetworkDecision {
    data object Allowed : NetworkDecision
    data class Blocked(val reason: NetworkBlockReason) : NetworkDecision
}

/**
 * البوابة الوحيدة للشبكة في التطبيق (قرار #125).
 *
 * التطبيق offline-first: مفيش حاجة أساسية محتاجة شبكة. اللي مسموح له يتصل هو
 * [com.mohammad.sport.data.HttpUrlTransport] بس، وبيتحقق من البوابة دي قبل أي اتصال.
 * البوابة مش بتسمح بمكالمات أكتر، هي بس بتمنع: أوفلاين، أو مكالمات متكررة بسرعة،
 * أو خدمة بتفشل فبنستنى قبل ما نحاول تاني.
 */
class NetworkGate(
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val minIntervalMs: Map<String, Long> = mapOf(KEY_OFF_SEARCH to 6_000L),
) {
    @Volatile var online: Boolean = true
    @Volatile var syncEnabled: Boolean = false

    private val lastCallMs = mutableMapOf<String, Long>()
    private val backoffUntilMs = mutableMapOf<String, Long>()
    private val failures = mutableMapOf<String, Int>()

    @Synchronized
    fun check(key: String): NetworkDecision {
        if (!online) return NetworkDecision.Blocked(NetworkBlockReason.OFFLINE)
        if (!syncEnabled && key == KEY_SYNC) return NetworkDecision.Blocked(NetworkBlockReason.SYNC_DISABLED)
        val now = clockMs()
        if (now < (backoffUntilMs[key] ?: 0L)) return NetworkDecision.Blocked(NetworkBlockReason.BACKOFF)
        val interval = minIntervalMs[key] ?: 0L
        if (interval > 0 && now - (lastCallMs[key] ?: Long.MIN_VALUE / 2) < interval) {
            return NetworkDecision.Blocked(NetworkBlockReason.RATE_LIMITED)
        }
        return NetworkDecision.Allowed
    }

    @Synchronized
    fun recordCall(key: String) {
        lastCallMs[key] = clockMs()
    }

    @Synchronized
    fun recordFailure(key: String) {
        val count = (failures[key] ?: 0) + 1
        failures[key] = count
        val backoff = minOf(30_000L shl minOf(count - 1, 4), 480_000L)
        backoffUntilMs[key] = clockMs() + backoff
    }

    @Synchronized
    fun recordSuccess(key: String) {
        failures.remove(key)
        backoffUntilMs.remove(key)
    }

    /** بينفّذ [block] بس لو مسموح، وبيرجع null لو ممنوع (المستخدم بيشوف رسالة عربية). */
    fun <T> run(key: String, block: () -> T): T? {
        if (check(key) != NetworkDecision.Allowed) return null
        recordCall(key)
        return try {
            block().also { recordSuccess(key) }
        } catch (error: Exception) {
            recordFailure(key)
            throw error
        }
    }

    fun messageAr(reason: NetworkBlockReason): String = when (reason) {
        NetworkBlockReason.OFFLINE -> "مفيش نت: البحث في الأكل محتاج شبكة، والباقي شغال من غيرها"
        NetworkBlockReason.RATE_LIMITED -> "استنى ثواني وحاول تاني"
        NetworkBlockReason.BACKOFF -> "الخدمة مش بترد، هنحاول تاني بعد شوية"
        NetworkBlockReason.SYNC_DISABLED -> "المزامنة مقفولة"
    }

    companion object {
        const val KEY_OFF_SEARCH = "off-search"
        const val KEY_SYNC = "sync"

        /** البوابة اللي التطبيق بيستخدمها. */
        val shared = NetworkGate()
    }
}
