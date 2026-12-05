package com.example.data.ai

import com.example.data.ai.agent.AgentInvocation
import org.json.JSONArray
import org.json.JSONObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Protocolo nativo de Ollama para el bucle agente (spec 051, RF-428, RF-438, RF-445). Se prueba
 * con JSON falso: ni red ni Robolectric. El id del modelo sobrevive al viaje de ida y vuelta.
 */
class OllamaAgentStepTest {

    @Test
    fun `se lee la version de ollama`() {
        assertEquals("0.5.7", parseOllamaVersion("""{"version":"0.5.7"}"""))
        assertEquals(null, parseOllamaVersion("{}"))
        assertEquals(null, parseOllamaVersion("{roto"))
    }

    @Test
    fun `se conserva el id nativo de la tool call`() {
        val mensaje = JSONObject(
            """{"tool_calls":[{"id":"call_abc","type":"function","function":{"name":"get_note","arguments":"{\"note_id\":7}"}}]}"""
        )
        val resultado = parseOllamaToolCalls(mensaje)
        assertEquals("call_abc", resultado.single().first)
        assertEquals("get_note", resultado.single().second)
        assertEquals(7, resultado.single().third["note_id"])
    }

    @Test
    fun `un id ausente recibe un id sintetico`() {
        val mensaje = JSONObject(
            """{"tool_calls":[{"type":"function","function":{"name":"get_info","arguments":"{}"}}]}"""
        )
        assertEquals("tc_0", parseOllamaToolCalls(mensaje).single().first)
    }

    @Test
    fun `el mensaje assistant lleva tool_calls y el de tool su id`() {
        val peticion = AiRequest(
            action = AiAction.GENERATE,
            prompt = "continúa",
            messages = listOf(
                ChatMessage("assistant", "", toolCalls = listOf(AgentInvocation("call_1", "get_note", mapOf("note_id" to 7)))),
                ChatMessage("tool", "nota 7", toolCallId = "call_1")
            )
        )
        val mensajes = JSONObject(buildOllamaChatBody(peticion, stream = false, modelName = "llama3.2"))
            .getJSONArray("messages")
        val assistant = mensajes.getJSONObject(1)
        val herramienta = mensajes.getJSONObject(2)
        val llamada = assistant.getJSONArray("tool_calls").getJSONObject(0)
        assertEquals("call_1", llamada.getString("id"))
        assertEquals("get_note", llamada.getJSONObject("function").getString("name"))
        assertEquals(7, JSONObject(llamada.getJSONObject("function").getString("arguments")).getInt("note_id"))
        assertEquals("tool", herramienta.getString("role"))
        assertEquals("call_1", herramienta.getString("tool_call_id"))
    }

    @Test
    fun `el cuerpo lleva las herramientas en cada paso`() {
        val peticion = AiRequest(
            action = AiAction.GENERATE,
            prompt = "hola",
            tools = listOf(mapOf("type" to "function", "function" to mapOf("name" to "get_note")))
        )
        val cuerpo = JSONObject(buildOllamaChatBody(peticion, stream = true, modelName = "llama3.2"))
        assertEquals("get_note", cuerpo.getJSONArray("tools").getJSONObject(0)
            .getJSONObject("function").getString("name"))
        assertTrue(cuerpo.getBoolean("stream"))
    }

    @Test
    fun `los fragmentos de arguments se unen en una invocacion`() {
        val acumulador = OllamaToolCallAccumulator()
        acumulador.add(JSONObject("""{"tool_calls":[{"index":0,"id":"call_x","function":{"name":"search_notes","arguments":"{\"query\":"}}]}"""))
        acumulador.add(JSONObject("""{"tool_calls":[{"index":0,"function":{"arguments":"\"compras\"}"}}]}"""))
        val resultado = acumulador.finish().single()
        assertEquals("call_x", resultado.id)
        assertEquals("search_notes", resultado.name)
        assertEquals("compras", resultado.args["query"])
    }

    @Test
    fun `dos tool calls en un mismo trozo conservan sus ids`() {
        val acumulador = OllamaToolCallAccumulator()
        val llamadas = JSONArray()
        llamadas.put(JSONObject("""{"index":0,"id":"call_0","function":{"name":"get_info","arguments":"{}"}}"""))
        llamadas.put(JSONObject("""{"index":1,"id":"call_1","function":{"name":"get_datetime","arguments":"{}"}}"""))
        acumulador.add(JSONObject().put("tool_calls", llamadas))
        assertEquals(listOf("call_0", "call_1"), acumulador.finish().map { it.id })
    }

    @Test
    fun `sin tool calls el acumulador esta vacio`() {
        val acumulador = OllamaToolCallAccumulator()
        acumulador.add(JSONObject("""{"content":"hola"}"""))
        assertTrue(acumulador.finish().isEmpty())
    }
}
