package com.example.data.ai.agent

import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistencia de la traza (spec 051, RF-442 enmendada). Se guarda como JSON en la fila del turno
 * del asistente: ninguna tabla nueva y ningún dato del usuario fuera del dispositivo. Función pura,
 * con ida y vuelta verificada sin Robolectric.
 */
fun encodeAgentEvents(events: List<AgentEvent>): String {
    val array = JSONArray()
    events.forEach { evento ->
        array.put(JSONObject().apply {
            put("kind", evento.kind.name)
            if (evento.name != null) put("name", evento.name)
            if (evento.detail != null) put("detail", evento.detail)
            if (evento.isError) put("isError", true)
        })
    }
    return array.toString()
}

fun decodeAgentEvents(json: String?): List<AgentEvent> {
    if (json.isNullOrBlank()) return emptyList()
    val array = try {
        JSONArray(json)
    } catch (_: Exception) {
        return emptyList()
    }
    return (0 until array.length()).mapNotNull { i ->
        val objeto = array.optJSONObject(i) ?: return@mapNotNull null
        val kind = try {
            AgentEventKind.valueOf(objeto.optString("kind", ""))
        } catch (_: Exception) {
            return@mapNotNull null
        }
        AgentEvent(
            kind = kind,
            name = objeto.optString("name").takeIf { it.isNotBlank() },
            detail = objeto.optString("detail").takeIf { it.isNotBlank() },
            isError = objeto.optBoolean("isError", false)
        )
    }
}
