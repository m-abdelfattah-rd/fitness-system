package com.mohammad.sport

import com.mohammad.sport.domain.*
import org.junit.Assert.*
import org.junit.Test

class NetworkGateSyncTest {
    @Test fun gymBlocksEverything() {
        val g = NetworkGate(clockMs = { 0L }); g.gymSessionActive = true
        assertEquals(GateDecision.Blocked(BlockReason.GYM_SESSION), g.check("off-read"))
        var called = false; assertNull(g.run("off-read") { called = true }); assertFalse(called)
    }
    @Test fun rateLimitAndBackoff() {
        var now = 0L; val g = NetworkGate(clockMs = { now })
        g.recordCall("off-read"); now = 1_000
        assertEquals(GateDecision.Blocked(BlockReason.RATE_LIMITED), g.check("off-read"))
        now = 5_000; assertEquals(GateDecision.Allowed, g.check("off-read"))
        g.recordFailure("off-read")
        assertEquals(GateDecision.Blocked(BlockReason.BACKOFF), g.check("off-read"))
    }
    @Test fun syncOffByDefaultAndGymSafe() {
        val g = NetworkGate(clockMs = { 0L }); val q = SyncQueue()
        q.enqueue(PendingChange("1", "weight", """{"kg":80}""", 0))
        var uploads = 0
        val s = OptionalSync(g, q, SyncTransport { uploads++; true }, { ByteArray(32) { 1 } })
        assertEquals(SyncResult.Skipped(BlockReason.SYNC_DISABLED), s.syncNow())
        s.enabled = true; g.gymMode = true
        assertEquals(SyncResult.Skipped(BlockReason.GYM_MODE), s.syncNow())
        assertEquals(0, uploads); assertEquals(1, q.size())
    }
    @Test fun syncEncryptsAndAcksOnlyOnSuccess() {
        val g = NetworkGate(clockMs = { 0L }); val q = SyncQueue()
        q.enqueue(PendingChange("1", "set", """{"kg":60,"reps":10}""", 0))
        val key = ByteArray(32) { 7 }; var blob: ByteArray? = null
        val s = OptionalSync(g, q, SyncTransport { blob = it; true }, { key }, enabled = true)
        assertEquals(SyncResult.Done(1), s.syncNow()); assertEquals(0, q.size())
        val plain = String(SyncCrypto.decrypt(key, blob!!), Charsets.UTF_8)
        assertTrue(plain.contains("\"kg\":60")); assertFalse(String(blob!!, Charsets.UTF_8).contains("kg"))
    }
    @Test fun failedSyncKeepsQueue() {
        val g = NetworkGate(clockMs = { 0L }); val q = SyncQueue()
        q.enqueue(PendingChange("1", "meal", "{}", 0))
        val s = OptionalSync(g, q, SyncTransport { false }, { ByteArray(32) }, enabled = true)
        assertEquals(SyncResult.Failed, s.syncNow()); assertEquals(1, q.size())
    }
}
