package com.example.minuvault

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference

/**
 * Runtime-agnostic surface for on-device text generation. Implementations
 * must be fully offline; [completion] blocks and is expected to be called
 * from a background dispatcher.
 */
interface InferenceEngine {
    fun load(context: Context, modelPath: String): Boolean
    fun completion(prompt: String): String
    fun unload()
}

/** llama.cpp over the C++/JNI bridge; runs GGUF models on the CPU. */
class LlamaCppEngine : InferenceEngine {
    private val llama = LlamaEngine()

    override fun load(context: Context, modelPath: String): Boolean = llama.initModel(modelPath)

    override fun completion(prompt: String): String = llama.completion(prompt)

    override fun unload() = llama.freeModel()
}

/**
 * MediaPipe LLM Inference; runs LiteRT `.task` bundles with GPU acceleration
 * on the phone's Adreno GPU. The model stays in app-private storage and no
 * network is involved.
 */
class MediaPipeEngine : InferenceEngine {
    private var llm: LlmInference? = null

    override fun load(context: Context, modelPath: String): Boolean = runCatching {
        val options = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(MAX_TOKENS)
            .setPreferredBackend(LlmInference.Backend.GPU)
            .build()
        llm = LlmInference.createFromOptions(context.applicationContext, options)
        true
    }.getOrDefault(false)

    override fun completion(prompt: String): String =
        llm?.generateResponse(prompt) ?: error("MediaPipe engine not loaded")

    override fun unload() {
        llm?.close()
        llm = null
    }

    private companion object {
        /**
         * Prompt + answer token budget, matching the bundle's KV cache
         * (gemma3-1b-it-int4.task supports 2048). MediaPipe hard-crashes
         * (native SIGSEGV, not an exception) when the prompt exceeds this,
         * so prompts must stay comfortably below it.
         */
        const val MAX_TOKENS = 2048
    }
}
