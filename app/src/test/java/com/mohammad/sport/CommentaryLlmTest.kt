package com.mohammad.sport

import com.mohammad.sport.domain.CommentaryGuard
import com.mohammad.sport.domain.CommentaryService
import com.mohammad.sport.domain.LlmConversationHandle
import com.mohammad.sport.domain.LlmEngineFactory
import com.mohammad.sport.domain.LlmEngineHandle
import com.mohammad.sport.domain.LlmEngineOwner
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class CommentaryLlmTest {
    @Test fun promptCarriesNoNutritionNumbers() {
        val p = CommentaryGuard.prompt(CommentaryGuard.DayFlags(true, true, false, 5))
        assertFalse(p.contains("سعر")); assertFalse(p.contains("بروتين"))
        assertTrue(p.contains("5"))
    }

    @Test fun filterRejectsCalorieAndMacroClaims() {
        assertNull(CommentaryGuard.filter("أكلت 500 سعرة النهاردة"))
        assertNull(CommentaryGuard.filter("زود البروتين 30 جم"))
        assertNull(CommentaryGuard.filter("عملت 3 تمارين النهاردة")) // any digit rejects
        assertNull(CommentaryGuard.filter(""))
        assertEquals("برافو، كمل كده!", CommentaryGuard.filter(" برافو، كمل كده! "))
    }

    @Test fun modelPathMustBeExternalAbsoluteLitertlm() {
        assertThrows(IllegalArgumentException::class.java) {
            LlmEngineOwner.validateModelPath("assets/model.litertlm") }
        assertThrows(IllegalArgumentException::class.java) {
            LlmEngineOwner.validateModelPath("/data/app/assets/model.litertlm") }
        val f = File.createTempFile("model", ".litertlm")
        assertEquals(f.absolutePath, LlmEngineOwner.validateModelPath(f.absolutePath))
    }

    @Test fun commentaryStreamsOnOwnerThreadAndFilters() {
        var initThread: String? = null
        val factory = LlmEngineFactory { _, _ ->
            object : LlmEngineHandle {
                override fun initialize() { initThread = Thread.currentThread().name }
                override fun createConversation(s: String?) = object : LlmConversationHandle {
                    override fun sendStreaming(text: String, onChunk: (String) -> Unit) {
                        onChunk("يوم قوي، "); onChunk("كمل بنفس الروح!")
                    }
                    override fun cancelProcess() {}
                    override fun close() {}
                }
                override fun close() {}
            }
        }
        val svc = CommentaryService(LlmEngineOwner(factory))
        val f = File.createTempFile("model", ".litertlm")
        assertTrue(svc.load(f.absolutePath, null).get(5, TimeUnit.SECONDS))
        assertEquals("litert-owner", initThread)
        val latch = CountDownLatch(1); var result: String? = "unset"
        svc.comment(CommentaryGuard.DayFlags(true, false, true, 3)) { result = it; latch.countDown() }
        assertTrue(latch.await(5, TimeUnit.SECONDS))
        assertEquals("يوم قوي، كمل بنفس الروح!", result)
        svc.close().get(5, TimeUnit.SECONDS)
        svc.close().get(5, TimeUnit.SECONDS) // close once, second is no-op
    }
}
