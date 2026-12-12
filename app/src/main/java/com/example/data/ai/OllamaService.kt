package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.ai.agent.AgentStreamEvent
import com.example.util.OpaqueTrace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONArray
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLHandshakeException

class OllamaService(
    private val context: Context,
    private var endpointUrl: String = "http://localhost:11434",
    private var modelName: String = "llama3.2"
) : AIService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    override val isAvailable: Boolean = true

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    /** Ocupación exacta del contexto de la última respuesta (spec 034, RF-250); `null` si no hay dato. */
    private val _lastContextUsage = MutableStateFlow<OllamaContextUsage?>(null)
    val lastContextUsage: StateFlow<OllamaContextUsage?> = _lastContextUsage.asStateFlow()

    /** Versión del servidor Ollama local, o `null` si no responde. Solo `localhost` (RF-454). */
    suspend fun fetchVersion(): String? = withContext(Dispatchers.IO) {
        try {
            val peticion = Request.Builder().url("$endpointUrl/api/version").get().build()
            client.newCall(peticion).execute().use { respuesta ->
                if (!respuesta.isSuccessful) return@withContext null
                parseOllamaVersion(respuesta.body.string())
            }
        } catch (_: Exception) {
            Log.w(TAG, "Ollama version unavailable")
            null
        }
    }

    fun updateConfig(url: String, model: String) {
        endpointUrl = url.trimEnd('/')
        modelName = model
    }

    suspend fun testConnection(): Result<OllamaConnectionInfo> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$endpointUrl/api/tags")
                .get()
                .build()

            val response = client.newCall(request).execute()
            val body = response.body.string()

            if (!response.isSuccessful) {
                return@withContext Result.failure(IOException(context.getString(R.string.ai_err_http_status, response.code, response.message)))
            }

            val json = JSONObject(body)
            val models = json.optJSONArray("models") ?: JSONArray()
            val modelNames = mutableListOf<String>()
            for (i in 0 until models.length()) {
                val m = models.optJSONObject(i)
                m?.let { modelNames.add(it.optString("name", "unknown")) }
            }
            // Contexto y capacidades se leen de /api/show; un fallo en uno no tumba el test.
            val details = modelNames.mapNotNull { name ->
                withTimeoutOrNull(5_000) { fetchModelDetails(name) }?.let { name to it }
            }
            Result.success(
                OllamaConnectionInfo(
                    models = modelNames,
                    contextLengths = details.mapNotNull { (name, detail) ->
                        detail.contextLength?.let { name to it }
                    }.toMap(),
                    capabilities = details.filter { it.second.capabilities.isNotEmpty() }
                        .associate { it.first to it.second.capabilities }
                )
            )
        } catch (e: SSLHandshakeException) {
            Result.failure(SSLHandshakeException(context.getString(R.string.ai_err_ollama_ssl)))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Lee del modelo vía `/api/show` su `context_length` (spec 033) y sus `capabilities`
     * (spec 054): lo que la respuesta no traiga queda vacío, no se inventa.
     */
    private suspend fun fetchModelDetails(name: String): OllamaModelDetails {
        val body = JSONObject().put("model", name)
        val request = Request.Builder()
            .url("$endpointUrl/api/show")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) return OllamaModelDetails()
        val root = JSONObject(response.body.string())
        val modelInfo = root.optJSONObject("model_info")
        val contextLength = modelInfo?.keys()?.asSequence()?.mapNotNull { key ->
            if (key.endsWith(".context_length")) modelInfo.optLong(key, -1).takeIf { it > 0 } else null
        }?.firstOrNull()
        val capabilities = root.optJSONArray("capabilities")?.let { array ->
            (0 until array.length()).mapNotNull { i -> array.optString(i).takeIf { it.isNotBlank() } }
        }.orEmpty()
        return OllamaModelDetails(contextLength, ollamaCapabilities(capabilities))
    }

    override suspend fun execute(request: AiRequest): Result<String> = withContext(Dispatchers.IO) {
        _lastContextUsage.value = null
        try {
            val httpRequest = buildChatRequest(request, stream = false)
            val response = client.newCall(httpRequest).execute()
            val responseBody = response.body.string()

            if (!response.isSuccessful) {
                // El cuerpo de la respuesta no se registra (RF-5): el servicio de inferencia
                // acaba de recibir el prompt de la persona y lo devuelve dentro del error. El
                // código HTTP sí es dato no sensible y es lo único que permite diagnosticar,
                // así que va en la acción; `responseBody` sigue leyéndose abajo para extraer
                // `errorDetail`, que es lo que se le muestra a la persona.
                Log.e(TAG, OpaqueTrace.failureMessage("ollama API error: http=${response.code}", "ollamaResponse", OpaqueTrace.isolatedNext(), null))
                val errorDetail = try {
                    JSONObject(responseBody).optString("error", response.message)
                } catch (_: Exception) {
                    response.message
                }
                return@withContext Result.failure(IOException(errorDetail))
            }

            val jsonResponse = JSONObject(responseBody)
            _lastContextUsage.value = parseOllamaContextUsage(responseBody)
            val message = jsonResponse.optJSONObject("message")
            val text = message?.optString("content", "") ?: ""
            val toolCalls = parseToolCalls(message)
            if (text.isBlank() && toolCalls.isEmpty()) {
                return@withContext Result.failure(IOException(context.getString(R.string.ai_err_ollama_empty)))
            }

            val resultText = if (toolCalls.isNotEmpty()) {
                "TOOL_CALLS:" + toolCalls.joinToString("|||") { (tcId, tcName, tcArgs) ->
                    "$tcId:::$tcName:::${org.json.JSONObject(tcArgs)}"
                }
            } else text.trim()

            Result.success(resultText)
        } catch (e: SSLHandshakeException) {
            Log.e(TAG, "SSL handshake failed", e)
            Result.failure(SSLHandshakeException(context.getString(R.string.ai_err_ollama_ssl)))
        } catch (e: ConnectException) {
            Log.e(TAG, "Connection refused", e)
            Result.failure(ConnectException(
                context.getString(R.string.ai_err_ollama_connect, endpointUrl)
            ))
        } catch (e: SocketTimeoutException) {
            Log.e(TAG, "Connection timed out", e)
            Result.failure(SocketTimeoutException(
                context.getString(R.string.ai_err_ollama_timeout)
            ))
        } catch (e: UnknownHostException) {
            Log.e(TAG, "Unknown host", e)
            Result.failure(UnknownHostException(
                context.getString(R.string.ai_err_ollama_host)
            ))
        } catch (e: Exception) {
            Log.e(TAG, "Ollama request failed", e)
            Result.failure(e)
        }
    }

    override suspend fun executeStreaming(request: AiRequest): Flow<String> = flow {
        _lastContextUsage.value = null
        val httpRequest = buildChatRequest(request, stream = true)
        val response = client.newCall(httpRequest).execute()

        if (!response.isSuccessful) {
            val errorBody = try {
                response.body.string().let { JSONObject(it).optString("error", response.message) }
            } catch (_: Exception) { response.message }
            response.close()
            throw IOException(errorBody)
        }

        val body = response.body
        val source = body.source()
        try {
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (line.isBlank()) continue
                val json = JSONObject(line)
                val message = json.optJSONObject("message")
                val token = message?.optString("content", "") ?: ""
                if (token.isNotEmpty()) {
                    emit(token)
                }
                if (json.optBoolean("done", false)) {
                    _lastContextUsage.value = parseOllamaContextUsage(line)
                    break
                }
            }
        } finally {
            response.close()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Paso del bucle agente (spec 051, RF-428, RF-438): el mismo NDJSON del streaming, pero con
     * tool calls nativas acumuladas por índice y ids del modelo, no sintéticos.
     */
    fun streamAgentStep(request: AiRequest): Flow<AgentStreamEvent> = flow {
        _lastContextUsage.value = null
        val httpRequest = buildChatRequest(request, stream = true)
        val response = client.newCall(httpRequest).execute()
        if (!response.isSuccessful) throw agentStreamError(response)
        val acumulador = OllamaToolCallAccumulator()
        val source = response.body.source()
        try {
            while (!source.exhausted()) {
                val linea = source.readUtf8Line() ?: break
                if (linea.isBlank()) continue
                val json = JSONObject(linea)
                val done = json.optBoolean("done", false)
                if (done) _lastContextUsage.value = parseOllamaContextUsage(linea)
                agentStreamEvents(json, acumulador).forEach { emit(it) }
                if (done) break
            }
        } finally {
            response.close()
        }
    }.flowOn(Dispatchers.IO)

    private fun agentStreamError(response: okhttp3.Response): IOException {
        val detalle = try {
            response.body.string().let { JSONObject(it).optString("error", response.message) }
        } catch (_: Exception) {
            response.message
        }
        response.close()
        return IOException(detalle)
    }

    private fun agentStreamEvents(
        json: JSONObject,
        acumulador: OllamaToolCallAccumulator
    ): List<AgentStreamEvent> {
        val mensaje = json.optJSONObject("message")
        val texto = mensaje?.optString("content", "") ?: ""
        val eventos = mutableListOf<AgentStreamEvent>()
        if (texto.isNotEmpty()) eventos.add(AgentStreamEvent.Text(texto))
        acumulador.add(mensaje)
        if (json.optBoolean("done", false)) {
            val llamadas = acumulador.finish()
            if (llamadas.isNotEmpty()) eventos.add(AgentStreamEvent.Calls(llamadas))
            eventos.add(AgentStreamEvent.Done)
        }
        return eventos
    }

    private fun buildChatRequest(request: AiRequest, stream: Boolean): okhttp3.Request =
        Request.Builder()
            .url("$endpointUrl/api/chat")
            .post(buildOllamaChatBody(request, stream, modelName).toRequestBody(JSON_MEDIA_TYPE))
            .build()

    private fun parseToolCalls(message: JSONObject?) = parseOllamaToolCalls(message)

    companion object {
        private const val TAG = "OllamaService"
    }
}

/** Lo que `/api/show` revela de un modelo: contexto (spec 033) y capacidades declaradas (spec 054). */
data class OllamaModelDetails(
    val contextLength: Long? = null,
    val capabilities: Set<ModelCapability> = emptySet()
)

/** Resultado de [OllamaService.testConnection]: modelos y, si `/api/show` lo revela, su contexto. */
data class OllamaConnectionInfo(
    val models: List<String>,
    /** `context_length` por modelo (solo el que el servidor reporta; los demás ausentes). */
    val contextLengths: Map<String, Long> = emptyMap(),
    /** Capacidades declaradas por modelo (spec 054); ausente si `/api/show` no las trae. */
    val capabilities: Map<String, Set<ModelCapability>> = emptyMap()
)
