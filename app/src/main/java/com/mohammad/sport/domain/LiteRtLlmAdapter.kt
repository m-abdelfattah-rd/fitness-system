package com.mohammad.sport.domain

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking

/**
 * Actual LiteRT-LM adapter behind [LlmEngineOwner]. CPU backend: GPU/OpenCL on
 * the Huawei target is unverified, so nothing here depends on it; the manifest
 * already declares the native libraries, so enabling GPU later needs no
 * manifest change. Model is an external .litertlm file chosen by the user,
 * never bundled in the APK. No network, no account.
 */
object LiteRtLlmFactory : LlmEngineFactory {
    override fun create(modelPath: String, cacheDir: String?): LlmEngineHandle {
        val engine = Engine(
            EngineConfig(modelPath = modelPath, backend = Backend.CPU(), cacheDir = cacheDir)
        )
        return object : LlmEngineHandle {
            override fun initialize() = engine.initialize()

            override fun createConversation(systemInstruction: String?): LlmConversationHandle {
                val conversation = engine.createConversation(
                    ConversationConfig(
                        systemInstruction = systemInstruction?.let { Contents.of(it) }
                    )
                )
                return object : LlmConversationHandle {
                    /** Blocks the owner thread collecting the chunk Flow, in order. */
                    override fun sendStreaming(text: String, onChunk: (String) -> Unit) {
                        runBlocking {
                            conversation.sendMessageAsync(text).collect { onChunk(it.toString()) }
                        }
                    }

                    override fun cancelProcess() = conversation.cancelProcess()
                    override fun close() = conversation.close()
                }
            }

            override fun close() = engine.close()
        }
    }
}
