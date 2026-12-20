package com.mohammad.sport

import com.mohammad.sport.domain.NetworkBlockReason
import com.mohammad.sport.domain.NetworkDecision
import com.mohammad.sport.domain.NetworkGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** سلوك البوابة الوحيدة للشبكة (قرار #125): متى تتصل، ومتى تتمنع، وبأي رسالة. */
class NetworkGateTest {

    @Test
    fun offlineBlocksEverything() {
        val gate = NetworkGate(clockMs = { 0L })
        gate.online = false
        assertEquals(NetworkDecision.Blocked(NetworkBlockReason.OFFLINE), gate.check(NetworkGate.KEY_OFF_SEARCH))
        var called = false
        assertNull(gate.run(NetworkGate.KEY_OFF_SEARCH) { called = true })
        assertFalse("البوابة قافلة، فالمكالمة مش المفروض تتنفذ", called)
    }

    @Test
    fun aSecondSearchInsideTheIntervalIsRateLimited() {
        var now = 0L
        val gate = NetworkGate(clockMs = { now })
        assertEquals(NetworkDecision.Allowed, gate.check(NetworkGate.KEY_OFF_SEARCH))
        gate.recordCall(NetworkGate.KEY_OFF_SEARCH)
        now = 1_000
        assertEquals(NetworkDecision.Blocked(NetworkBlockReason.RATE_LIMITED), gate.check(NetworkGate.KEY_OFF_SEARCH))
        now = 6_000
        assertEquals(NetworkDecision.Allowed, gate.check(NetworkGate.KEY_OFF_SEARCH))
    }

    @Test
    fun failuresBackOffAndSuccessClearsThem() {
        var now = 0L
        val gate = NetworkGate(clockMs = { now })
        gate.recordFailure(NetworkGate.KEY_OFF_SEARCH)
        assertEquals(NetworkDecision.Blocked(NetworkBlockReason.BACKOFF), gate.check(NetworkGate.KEY_OFF_SEARCH))
        now = 30_000
        assertEquals(NetworkDecision.Allowed, gate.check(NetworkGate.KEY_OFF_SEARCH))
        gate.recordFailure(NetworkGate.KEY_OFF_SEARCH)
        gate.recordSuccess(NetworkGate.KEY_OFF_SEARCH)
        assertEquals(NetworkDecision.Allowed, gate.check(NetworkGate.KEY_OFF_SEARCH))
    }

    @Test
    fun theGateDoesNotDecideForOtherKeys() {
        // البحث مقيّد بمعدل، لكن مفتاح تاني مش ليه حد أدنى في الفاصل
        var now = 0L
        val gate = NetworkGate(clockMs = { now })
        gate.recordCall("other")
        now = 10
        assertEquals(NetworkDecision.Allowed, gate.check("other"))
    }

    @Test
    fun everyBlockReasonHasArabicText() {
        val gate = NetworkGate()
        NetworkBlockReason.values().forEach { reason ->
            assertTrue("سبب من غير رسالة: $reason", gate.messageAr(reason).isNotBlank())
        }
    }
}
