package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.R
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine as ArmInferenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext

class LlamaCppEngine(
    private val context: Context
) : InferenceEngine {

    private val engine: ArmInferenceEngine by lazy {
        AiChat.getInferenceEngine(context.applicationContext)
    }

    private var _loadedInfo: LoadedModelInfo? = null
    private var _loadedPath: String? = null
    private var _activeSystemPrompt: String = ""
    private var _systemPromptPending = false

    override val isAvailable: Boolean
        get() = _loadedInfo != null

    override val isLoaded: Boolean
        get() = _loadedInfo != null

    override val loadedInfo: LoadedModelInfo?
        get() = _loadedInfo

    /** Spec 039: tokens residentes en el KV cache; `-1` si el modelo no está cargado. */
    override fun nkvPosition(): Int = if (_loadedInfo == null) -1 else engine.nkvPosition()

    /** Spec 041: posición de entrada en la KV-cache al comenzar el último turno de usuario; `-1` sin modelo cargado o sin posición. */
    override fun lastPromptEntryPosition(): Int = if (_loadedInfo == null) -1 else engine.lastPromptEntryPosition()

    /** Spec 039: CSV `"promptTokens,promptEvalNs,generatedTokens,generationNs"` de la última petición. */
    override fun lastRequestMetrics(): String = if (_loadedInfo == null) "" else engine.lastRequestMetrics()

    /** Spec 039: limpia el CSV antes de cada petición (una cancelación nunca heredaría métricas). */
    override fun clearRequestMetrics() = engine.clearRequestMetrics()

    /** Spec 051: gramática GBNF por paso; el motor ya expone el sampler de gramática. */
    override suspend fun setGrammar(gbnf: String) {
        if (_loadedInfo == null) return
        withContext(Dispatchers.IO) { engine.setGrammar(gbnf) }
    }

    override fun clearGrammar() {
        if (_loadedInfo != null) engine.clearGrammar()
    }

    override fun llamaVersion(): String = engine.llamaVersion()

    override suspend fun load(filePath: String, model: OnDeviceModel): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                unload()
                engine.loadModel(filePath)
                _loadedInfo = LoadedModelInfo(model, filePath)
                _loadedPath = filePath
                _activeSystemPrompt = ""
                _systemPromptPending = true
                Log.i(TAG, "Model loaded: $filePath")
                Result.success(Unit)
            } catch (e: OutOfMemoryError) {
                Log.e(TAG, "OOM loading model", e)
                Result.failure(Exception(context.getString(R.string.ai_err_insufficient_memory, e.message ?: "")))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load engine", e)
                Result.failure(e)
            }
        }

    override fun unload() {
        try {
            engine.cleanUp()
        } catch (e: Exception) {
            Log.e(TAG, "cleanUp failed", e)
        }
        _loadedInfo = null
        _loadedPath = null
        _activeSystemPrompt = ""
        _systemPromptPending = false
    }

    override suspend fun execute(request: AiRequest): Result<String> = withContext(Dispatchers.IO) {
        try {
            val (system, user) = resolvePrompts(request)
            ensureReady(system)
            engine.clearRequestMetrics()
            // `-1` (ilimitado de Ollama) no cabe en el int32 de stop_generation_position:
            // se aplica el tope grande documentado (spec 033, RNF-143).
            val predict = request.maxTokens.takeIf { it > 0 } ?: 1_000_000
            val response = engine.sendUserPrompt(user, predict)
                .toList()
                .joinToString("")
            Result.success(response)
        } catch (e: Exception) {
            Log.e(TAG, "Inference failed", e)
            Result.failure(e)
        }
    }

    override suspend fun executeStreaming(request: AiRequest): Flow<String> {
        val (system, user) = resolvePrompts(request)
        ensureReady(system)
        engine.clearRequestMetrics()
        val predict = request.maxTokens.takeIf { it > 0 } ?: 1_000_000
        return engine.sendUserPrompt(user, predict)
    }

    private fun resolvePrompts(request: AiRequest): Pair<String, String> {
        val system = request.messages.firstOrNull { it.role == ROLE_SYSTEM }?.content
            ?.takeIf { it.isNotBlank() }
            ?: request.customSystemPrompt.takeIf { it.isNotBlank() }
            ?: ""
        val user = request.messages.lastOrNull { it.role == ROLE_USER }?.content
            ?.takeIf { it.isNotBlank() }
            ?: request.prompt
        return system to user
    }

    private suspend fun ensureReady(systemPrompt: String) {
        if (_loadedPath == null) {
            throw IllegalStateException(context.getString(R.string.ai_err_no_model))
        }
        if (_systemPromptPending) {
            applySystemPrompt(systemPrompt)
            return
        }
        val isReady = engine.state.value is ArmInferenceEngine.State.ModelReady
        if (!isReady || systemPrompt != _activeSystemPrompt) {
            resetWith(systemPrompt)
        }
    }

    private suspend fun applySystemPrompt(systemPrompt: String) {
        if (systemPrompt.isNotBlank()) {
            engine.setSystemPrompt(systemPrompt)
        }
        _activeSystemPrompt = systemPrompt
        _systemPromptPending = false
    }

    private suspend fun resetWith(systemPrompt: String) {
        Log.i(TAG, "Resetting engine (state changed or system prompt changed)")
        val path = requireNotNull(_loadedPath)
        engine.cleanUp()
        engine.loadModel(path)
        _systemPromptPending = true
        applySystemPrompt(systemPrompt)
    }

    companion object {
        private const val TAG = "LlamaCppEngine"
        private const val ROLE_SYSTEM = "system"
        private const val ROLE_USER = "user"
    }
}
