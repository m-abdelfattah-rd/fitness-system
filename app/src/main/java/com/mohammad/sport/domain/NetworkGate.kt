package com.mohammad.sport.domain

enum class BlockReason { GYM_SESSION, GYM_MODE, OFFLINE, RATE_LIMITED, BACKOFF, SYNC_DISABLED }

sealed interface GateDecision {
    data object Allowed : GateDecision
    data class Blocked(val reason: BlockReason) : GateDecision
}

/**
 * Single gate for ALL outbound traffic. Personal app rules:
 * - Gym session/mode: zero network, everything local.
 * - Offline: zero network, work queues for later sync.
 * - Rate limit + exponential backoff per feature key.
 * No HTTP client may be created outside a caller that checked this gate.
 */
class NetworkGate(
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val minIntervalMs: Map<String, Long> = mapOf("off-read" to 4_000L, "off-search" to 6_000L),
) {
    @Volatile var gymMode: Boolean = false
    @Volatile var gymSessionActive: Boolean = false
    @Volatile var online: Boolean = true

    private val lastCallMs = mutableMapOf<String, Long>()
    private val backoffUntilMs = mutableMapOf<String, Long>()
    private val failures = mutableMapOf<String, Int>()

    @Synchronized
    fun check(key: String): GateDecision {
        if (gymSessionActive) return GateDecision.Blocked(BlockReason.GYM_SESSION)
        if (gymMode) return GateDecision.Blocked(BlockReason.GYM_MODE)
        if (!online) return GateDecision.Blocked(BlockReason.OFFLINE)
        val now = clockMs()
        if (now < (backoffUntilMs[key] ?: 0L)) return GateDecision.Blocked(BlockReason.BACKOFF)
        val interval = minIntervalMs[key] ?: 0L
        if (interval > 0 && now - (lastCallMs[key] ?: Long.MIN_VALUE / 2) < interval)
            return GateDecision.Blocked(BlockReason.RATE_LIMITED)
        return GateDecision.Allowed
    }

    @Synchronized fun recordCall(key: String) { lastCallMs[key] = clockMs() }

    @Synchronized
    fun recordFailure(key: String) {
        val n = (failures[key] ?: 0) + 1
        failures[key] = n
        val backoff = minOf(30_000L shl minOf(n - 1, 4), 480_000L) // 30s..8min
        backoffUntilMs[key] = clockMs() + backoff
    }

    @Synchronized fun recordSuccess(key: String) { failures.remove(key); backoffUntilMs.remove(key) }

    /** Run [block] only if allowed; returns null when blocked (caller shows Arabic reason / manual path). */
    fun <T> run(key: String, block: () -> T): T? {
        if (check(key) != GateDecision.Allowed) return null
        recordCall(key)
        return try { block().also { recordSuccess(key) } }
        catch (e: Exception) { recordFailure(key); throw e }
    }

    fun blockedMessageAr(reason: BlockReason): String = when (reason) {
        BlockReason.GYM_SESSION, BlockReason.GYM_MODE -> "وضع الجيم: الشبكة مقفولة، كل حاجة بتتسجل محليًا وتتزامن بعدين"
        BlockReason.OFFLINE -> "مفيش نت: هيتسجل محليًا ويتزامن لما النت يرجع"
        BlockReason.RATE_LIMITED -> "استنى ثواني وحاول تاني"
        BlockReason.BACKOFF -> "الخدمة مش بترد، هنحاول تاني بعد شوية"
        BlockReason.SYNC_DISABLED -> "المزامنة مقفولة من الإعدادات"
    }
}
