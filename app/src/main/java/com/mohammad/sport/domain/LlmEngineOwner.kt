package com.mohammad.sport.domain

import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pure-Kotlin LiteRT-LM owner + Glance widget logic. No Android, no model file,
 * no LiteRT dependency here: the app layer adapts Engine/Conversation to these
 * interfaces. Rules enforced (skills.sh litert-lm + glance):
 * - model by absolute path outside the APK, never assets/
 * - initialize off the calling (main) thread, on one single-thread executor
 * - that executor is the single owner: create, stream, cancel, close
 * - engine stored only after initialize() returns; close exactly once,
 *   conversation before engine, cancelProcess before close while streaming
 * - widget images downsampled to widget dp size in RGB_565 under the
 *   6*width*height memory cap; state mutation always followed by updateAll;
 *   image replacement uses full update, never partial
 */

interface LlmConversationHandle {
    /** Blocking stream; [onChunk] called per chunk on the owner thread. */
    fun sendStreaming(text: String, onChunk: (String) -> Unit)
    fun cancelProcess()
    fun close()
}

interface LlmEngineHandle {
    fun initialize()
    fun createConversation(systemInstruction: String?): LlmConversationHandle
    fun close()
}

fun interface LlmEngineFactory {
    fun create(modelPath: String, cacheDir: String?): LlmEngineHandle
}

enum class LlmState { EMPTY, LOADING, READY, BUSY, CLOSED, ERROR }

class LlmEngineOwner(private val factory: LlmEngineFactory) {
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "litert-owner").apply { isDaemon = true }
    }
    @Volatile var state: LlmState = LlmState.EMPTY; private set
    @Volatile var error: String? = null; private set
    @Volatile private var loadedPath: String? = null
    private var engine: LlmEngineHandle? = null
    private var conversation: LlmConversationHandle? = null
    private val streaming = AtomicBoolean(false)
    private val closed = AtomicBoolean(false)

    companion object {
        /** Absolute path outside APK/assets, existing .litertlm file. */
        fun validateModelPath(path: String): String {
            require(path.startsWith("/")) { "model path must be absolute, got: $path" }
            require(!path.contains("/assets/") && !path.endsWith("assets")) {
                "model must never live in assets/ or inside the APK"
            }
            require(path.endsWith(".litertlm")) { "model file must end .litertlm" }
            require(File(path).isFile) { "model file not found: $path" }
            return path
        }
    }

    /** Async: initialize runs on the owner executor, never the caller thread. */
    fun load(modelPath: String, cacheDir: String? = null, systemInstruction: String? = null): Future<Boolean> {
        val path = validateModelPath(modelPath)
        check(!closed.get()) { "owner closed" }
        return executor.submit(Callable {
            if (loadedPath == path && engine != null) return@Callable true
            releaseLocked()
            state = LlmState.LOADING
            val candidate = factory.create(path, cacheDir)
            try {
                candidate.initialize()
            } catch (e: Exception) {
                // Never close an engine whose initialize threw; never store it.
                state = LlmState.ERROR; error = e.message
                return@Callable false
            }
            engine = candidate // stored only after initialize returns
            conversation = candidate.createConversation(systemInstruction)
            loadedPath = path
            error = null
            state = LlmState.READY
            true
        })
    }

    /** Async streaming on the owner thread; chunks delivered in order. */
    fun send(text: String, onChunk: (String) -> Unit): Future<Boolean> {
        check(!closed.get()) { "owner closed" }
        return executor.submit(Callable {
            val conv = conversation
            if (state != LlmState.READY || conv == null || streaming.get()) return@Callable false
            state = LlmState.BUSY
            streaming.set(true)
            try {
                conv.sendStreaming(text, onChunk)
                true
            } catch (e: Exception) {
                error = e.message
                false
            } finally {
                streaming.set(false)
                if (state == LlmState.BUSY) state = LlmState.READY
            }
        })
    }

    /**
     * Cancel streaming. cancelProcess is the one thread-safe call: it must
     * not queue behind the stream on the owner executor or it never runs.
     */
    fun cancel() {
        if (streaming.get()) conversation?.cancelProcess()
    }

    /**
     * Close exactly once: cancelProcess first if streaming, wait for the
     * stream to end, then conversation, then engine. Idempotent; a second
     * call is a no-op instead of IllegalStateException. Runs on the owner
     * executor (never viewModelScope/onCleared), then shuts it down.
     */
    fun close(): Future<Unit> {
        if (!closed.compareAndSet(false, true)) {
            return java.util.concurrent.CompletableFuture.completedFuture(Unit)
        }
        if (streaming.get()) conversation?.cancelProcess() // before queueing close
        val f = executor.submit(Callable {
            releaseLocked()
            state = LlmState.CLOSED
        })
        executor.shutdown()
        return f
    }

    private fun releaseLocked() {
        val conv = conversation
        if (conv != null && streaming.get()) {
            conv.cancelProcess()
            val deadline = System.currentTimeMillis() + 5_000
            while (streaming.get() && System.currentTimeMillis() < deadline) Thread.sleep(10)
        }
        conversation = null
        conv?.close()
        val eng = engine
        engine = null
        loadedPath = null
        eng?.close()
        if (state != LlmState.CLOSED) state = LlmState.EMPTY
    }
}

