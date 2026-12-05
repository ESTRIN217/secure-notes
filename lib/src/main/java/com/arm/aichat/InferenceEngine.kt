package com.arm.aichat

import com.arm.aichat.InferenceEngine.State
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface defining the core LLM inference operations.
 */
interface InferenceEngine {
    /**
     * Current state of the inference engine
     */
    val state: StateFlow<State>

    /**
     * Load a model from the given path.
     *
     * @throws UnsupportedArchitectureException if model architecture not supported
     */
    suspend fun loadModel(pathToModel: String)

    /**
     * Sends a system prompt to the loaded model
     */
    suspend fun setSystemPrompt(systemPrompt: String)

    /**
     * Spec 051: activates a GBNF grammar for the next generation. Requires a ready model; the
     * grammar is per step and must be cleared afterwards.
     */
    suspend fun setGrammar(gbnf: String)

    /** Spec 051: removes the active grammar, restoring unconstrained generation. */
    fun clearGrammar()

    /**
     * Sends a user prompt to the loaded model and returns a Flow of generated tokens.
     */
    fun sendUserPrompt(message: String, predictLength: Int = DEFAULT_PREDICT_LENGTH): Flow<String>

    /**
     * Spec 039: tokens ocupando el KV cache en este instante exacto, o `-1` si no hay modelo cargado.
     */
    fun nkvPosition(): Int

    /**
     * Spec 039: métricas de la última petición completada como CSV
     * `"promptTokens,promptEvalNs,generatedTokens,generationNs"`, o `""` si no hay todavía.
     */
    fun lastRequestMetrics(): String

    /**
     * Spec 039: limpia el CSV de métricas para que una cancelación nunca herede las métricas de una petición anterior.
     */
    fun clearRequestMetrics()

    /**
     * Spec 041: posición de entrada en la KV-cache al comenzar el último turno de usuario, o `-1` sin modelo cargado o sin posición.
     */
    fun lastPromptEntryPosition(): Int

    /** Spec 051: versión de llama.cpp, disponible sin modelo cargado. */
    fun llamaVersion(): String

    /**
     * Runs a benchmark with the specified parameters.
     */
    suspend fun bench(pp: Int, tg: Int, pl: Int, nr: Int = 1): String

    /**
     * Unloads the currently loaded model.
     */
    fun cleanUp()

    /**
     * Cleans up resources when the engine is no longer needed.
     */
    fun destroy()

    /**
     * States of the inference engine
     */
    sealed class State {
        object Uninitialized : State()
        object Initializing : State()
        object Initialized : State()

        object LoadingModel : State()
        object UnloadingModel : State()
        object ModelReady : State()

        object Benchmarking : State()
        object ProcessingSystemPrompt : State()
        object ProcessingUserPrompt : State()

        object Generating : State()

        data class Error(val exception: Exception) : State()
    }

    companion object {
        const val DEFAULT_PREDICT_LENGTH = 1024
    }
}

val State.isUninterruptible
    get() = this is State.Initializing ||
        this is State.LoadingModel ||
        this is State.UnloadingModel ||
        this is State.Benchmarking ||
        this is State.ProcessingSystemPrompt ||
        this is State.ProcessingUserPrompt

val State.isModelLoaded: Boolean
    get() = this is State.ModelReady ||
        this is State.Benchmarking ||
        this is State.ProcessingSystemPrompt ||
        this is State.ProcessingUserPrompt ||
        this is State.Generating

class UnsupportedArchitectureException : Exception()
