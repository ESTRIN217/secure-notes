package com.example.data.ai

import com.example.data.ai.agent.AgentInvocation
import org.json.JSONObject

/**
 * Ollama entrega las tool calls a trozos en NDJSON: `arguments` llega partido y el `id` puede venir
 * solo en el primer fragmento (spec 051, RF-428, RF-438). Se acumula por índice y se cierra al
 * terminar el stream. Sin red y sin Android: se prueba con JSON falso.
 */
class OllamaToolCallAccumulator {

    private data class Parcial(
        var id: String = "",
        var name: String = "",
        val args: StringBuilder = StringBuilder()
    )

    private val llamadas = mutableMapOf<Int, Parcial>()

    fun add(message: JSONObject?) {
        val array = message?.optJSONArray("tool_calls") ?: return
        for (i in 0 until array.length()) {
            val tool = array.optJSONObject(i) ?: continue
            val indice = if (tool.has("index")) tool.optInt("index", i) else i
            val parcial = llamadas.getOrPut(indice) { Parcial() }
            tool.optString("id", "").takeIf { it.isNotBlank() }?.let { parcial.id = it }
            tool.optJSONObject("function")?.let { funcion ->
                funcion.optString("name", "").takeIf { it.isNotBlank() }?.let { parcial.name = it }
                parcial.args.append(funcion.optString("arguments", ""))
            }
        }
    }

    fun finish(): List<AgentInvocation> = llamadas.toSortedMap().mapNotNull { (indice, parcial) ->
        if (parcial.name.isBlank()) return@mapNotNull null
        val args = try {
            val json = JSONObject(parcial.args.toString())
            json.keys().asSequence().associateWith { clave -> json.get(clave) }
        } catch (_: Exception) {
            emptyMap()
        }
        AgentInvocation(parcial.id.ifBlank { "tc_$indice" }, parcial.name, args)
    }
}
