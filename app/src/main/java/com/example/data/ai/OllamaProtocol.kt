package com.example.data.ai

import com.example.data.ai.agent.AgentInvocation
import org.json.JSONArray
import org.json.JSONObject

/**
 * Protocolo `/api/chat` de Ollama para el bucle agente (spec 051, RF-428, RF-438, RF-445). Funciones
 * de nivel superior, sin Android ni red: el ViewModel y los tests usan exactamente la misma regla.
 */

/** Versión que reporta `/api/version`; `null` si el cuerpo no la trae (RF-454). */
internal fun parseOllamaVersion(body: String): String? = try {
    JSONObject(body).optString("version").takeIf { it.isNotBlank() }
} catch (_: Exception) {
    null
}

internal fun parseOllamaToolCalls(message: JSONObject?): List<Triple<String, String, Map<String, Any>>> {
    val resultado = mutableListOf<Triple<String, String, Map<String, Any>>>()
    val herramientas = message?.optJSONArray("tool_calls") ?: return resultado
    for (i in 0 until herramientas.length()) {
        val tool = herramientas.optJSONObject(i) ?: continue
        val funcion = tool.optJSONObject("function") ?: continue
        val nombre = funcion.optString("name", "")
        val id = tool.optString("id", "").ifBlank { "tc_$i" }
        val args = try {
            val json = JSONObject(funcion.optString("arguments", "{}"))
            json.keys().asSequence().associateWith { clave -> json.get(clave) }
        } catch (_: Exception) {
            emptyMap()
        }
        resultado.add(Triple(id, nombre, args))
    }
    return resultado
}

internal fun buildOllamaChatBody(request: AiRequest, stream: Boolean, modelName: String): String =
    JSONObject().apply {
        put("model", modelName)
        put("messages", buildOllamaMessages(request))
        put("stream", stream)
        put("options", JSONObject().apply {
            put("temperature", request.temperature)
            put("top_k", request.topK)
            put("top_p", request.topP)
            put("repeat_penalty", request.repetitionPenalty)
            put("num_predict", request.maxTokens)
        })
        if (request.think != null) put("think", request.think)
        if (request.tools.isNotEmpty()) {
            put("tools", JSONArray().apply { request.tools.forEach { put(JSONObject(it)) } })
        }
    }.toString()

private fun buildOllamaMessages(request: AiRequest): JSONArray {
    val systemPrompt = AiPromptBuilder.resolveSystemPrompt(request.action, request.customSystemPrompt, request.noSystemPrompt)
    val userPrompt = AiPromptBuilder.buildUserPrompt(request)
    val mensajes = JSONArray()
    if (systemPrompt.isNotBlank()) {
        mensajes.put(JSONObject().apply {
            put("role", "system")
            put("content", systemPrompt)
        })
    }
    request.messages.forEach { mensajes.put(ollamaMessageJson(it)) }
    mensajes.put(JSONObject().apply {
        put("role", "user")
        put("content", userPrompt)
    })
    request.toolResults.forEach { resultado ->
        mensajes.put(JSONObject().apply {
            put("role", "tool")
            put("tool_call_id", resultado.toolCallId)
            put("content", resultado.result)
        })
    }
    return mensajes
}

private fun ollamaMessageJson(mensaje: ChatMessage) = JSONObject().apply {
    put("role", mensaje.role)
    put("content", mensaje.content)
    mensaje.toolCallId?.let { put("tool_call_id", it) }
    if (!mensaje.toolCalls.isNullOrEmpty()) {
        put("tool_calls", JSONArray().apply {
            mensaje.toolCalls.forEach { put(ollamaToolCallJson(it)) }
        })
    }
}

private fun ollamaToolCallJson(llamada: AgentInvocation) = JSONObject().apply {
    put("id", llamada.id)
    put("type", "function")
    put("function", JSONObject().apply {
        put("name", llamada.name)
        put("arguments", JSONObject(llamada.args).toString())
    })
}
