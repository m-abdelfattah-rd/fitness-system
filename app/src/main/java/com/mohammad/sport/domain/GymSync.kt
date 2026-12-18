package com.mohammad.sport.domain

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** One local change waiting to sync. Local DB is always source of truth. */
data class PendingChange(val id: String, val kind: String, val payloadJson: String, val createdAtMs: Long)

/** In-memory queue; persist by serialising [snapshot] into Room/DataStore by caller. */
class SyncQueue {
    private val items = linkedMapOf<String, PendingChange>()
    @Synchronized fun enqueue(c: PendingChange) { items[c.id] = c }
    @Synchronized fun pending(): List<PendingChange> = items.values.sortedBy { it.createdAtMs }
    @Synchronized fun ack(ids: Collection<String>) { ids.forEach { items.remove(it) } }
    @Synchronized fun size(): Int = items.size
}

/** AES-GCM encryption for the optional sync payload. Key never leaves device. */
object SyncCrypto {
    fun encrypt(key: ByteArray, plain: ByteArray): ByteArray {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        return iv + cipher.doFinal(plain)
    }
    fun decrypt(key: ByteArray, blob: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, blob.copyOfRange(0, 12)))
        return cipher.doFinal(blob.copyOfRange(12, blob.size))
    }
}

/** Transport is injected (e.g. one free single-user endpoint). No account required by design. */
fun interface SyncTransport { fun upload(encrypted: ByteArray): Boolean }

sealed interface SyncResult {
    data class Done(val uploaded: Int) : SyncResult
    data class Skipped(val reason: BlockReason) : SyncResult
    data object Failed : SyncResult
}

/**
 * Optional sync: OFF by default, only outside gym + online, encrypted payload,
 * queue cleared only after transport confirms. Failure keeps everything local.
 */
class OptionalSync(
    private val gate: NetworkGate,
    private val queue: SyncQueue,
    private val transport: SyncTransport,
    private val keyProvider: () -> ByteArray,
    @Volatile var enabled: Boolean = false,
) {
    fun syncNow(): SyncResult {
        if (!enabled) return SyncResult.Skipped(BlockReason.SYNC_DISABLED)
        when (val d = gate.check("sync")) {
            is GateDecision.Blocked -> return SyncResult.Skipped(d.reason)
            GateDecision.Allowed -> Unit
        }
        val pending = queue.pending()
        if (pending.isEmpty()) return SyncResult.Done(0)
        val json = pending.joinToString(",", "[", "]") {
            """{"id":"${it.id}","kind":"${it.kind}","at":${it.createdAtMs},"data":${it.payloadJson}}"""
        }
        gate.recordCall("sync")
        val ok = try { transport.upload(SyncCrypto.encrypt(keyProvider(), json.toByteArray(Charsets.UTF_8))) }
                 catch (e: Exception) { false }
        return if (ok) { gate.recordSuccess("sync"); queue.ack(pending.map { it.id }); SyncResult.Done(pending.size) }
               else { gate.recordFailure("sync"); SyncResult.Failed }
    }
}
