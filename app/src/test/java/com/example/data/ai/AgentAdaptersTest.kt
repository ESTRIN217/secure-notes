package com.example.data.ai

import com.example.data.ai.agent.AgentInvocation
import com.example.data.ai.agent.AgentOutput
import com.example.data.ai.agent.AgentStepInput
import com.example.data.ai.agent.AgentStreamEvent
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Adaptadores de los dos backends al bucle agente (spec 051, RF-435…439, RF-444, RF-445). Se
 * prueban con funciones falsas: ni Ollama, ni motor nativo, ni Robolectric.
 */
class AgentAdaptersTest {

    @Test
    fun `ollama convierte eventos en salida y entrega el texto progresivo`() = runBlocking {
        val tokens = mutableListOf<String>()
        val peticiones = mutableListOf<AiRequest>()
        val adaptador = OllamaAgentAdapter(
            streamStep = { request ->
                peticiones.add(request)
                flowOf(
                    AgentStreamEvent.Text("Pensando "),
                    AgentStreamEvent.Calls(listOf(AgentInvocation("call_1", "get_note"))),
                    AgentStreamEvent.Done
                )
            },
            toolSpecs = listOf(mapOf("type" to "function")),
            onToken = { tokens.add(it) }
        )
        val salida = adaptador.step(AgentStepInput("busca", maxTokens = 128))
        assertTrue(salida is AgentOutput.Calls)
        assertEquals("call_1", (salida as AgentOutput.Calls).invocations.single().id)
        assertEquals(listOf("Pensando "), tokens)
        assertEquals(128, peticiones.single().maxTokens)
        assertEquals(1, peticiones.single().tools.size)
    }

    @Test
    fun `ollama reenvia la observacion como mensaje tool con su id`() = runBlocking {
        var peticion: AiRequest? = null
        val adaptador = OllamaAgentAdapter(
            streamStep = { request -> peticion = request; flowOf(AgentStreamEvent.Text("fin"), AgentStreamEvent.Done) },
            toolSpecs = emptyList()
        )
        adaptador.step(AgentStepInput("inicio"))
        adaptador.step(AgentStepInput("inicio", observation = "[call_9] get_note: nota 9"))
        val mensaje = peticion!!.messages.last { it.role == "tool" }
        assertEquals("call_9", mensaje.toolCallId)
        assertEquals("nota 9", mensaje.content)
    }

    @Test
    fun `on-device activa una gramática con los nombres activos`() = runBlocking {
        var gramatica = ""
        var prompt = ""
        val adaptador = OnDeviceAgentAdapter(
            generate = { texto, _ -> prompt = texto; flowOf("""{"final":"listo"}""") },
            setGrammar = { gramatica = it },
            clearGrammar = {},
            activeNames = listOf("get_note", "get_info")
        )
        val salida = adaptador.step(AgentStepInput("hola", catalog = "get_note, get_info"))
        assertEquals("listo", (salida as AgentOutput.Final).text)
        assertTrue(gramatica.contains("get_note"))
        assertTrue(gramatica.contains("finalanswer"))
        assertTrue(prompt.contains("get_note"))
        assertTrue(prompt.contains("hola"))
    }

    @Test
    fun `on-device convierte la forma estructurada en invocaciones`() = runBlocking {
        val adaptador = OnDeviceAgentAdapter(
            generate = { _, _ -> flowOf("""{"tool":{"name":"get_note","args":{"note_id":3}}}""") },
            setGrammar = {},
            clearGrammar = {},
            activeNames = listOf("get_note")
        )
        val salida = adaptador.step(AgentStepInput("lee la nota 3"))
        val llamada = (salida as AgentOutput.Calls).invocations.single()
        assertEquals("get_note", llamada.name)
        assertEquals(3, llamada.args["note_id"])
    }

    @Test
    fun `on-device publica el final decodificado mientras llega`() = runBlocking {
        val tokens = mutableListOf<String>()
        val adaptador = OnDeviceAgentAdapter(
            generate = { _, _ ->
                flowOf("{\"final\":\"hola \\\"", "mundo\"}")
            },
            setGrammar = {},
            clearGrammar = {},
            activeNames = emptyList(),
            onToken = { tokens.add(it) }
        )
        val salida = adaptador.step(AgentStepInput("di hola"))
        assertEquals("hola \"mundo", (salida as AgentOutput.Final).text)
        assertEquals(listOf("hola \"", "mundo"), tokens)
    }

    @Test
    fun `on-device en el segundo paso envia solo la observacion`() = runBlocking {
        var primerPrompt = ""
        var segundoPrompt = ""
        var contador = 0
        val adaptador = OnDeviceAgentAdapter(
            generate = { texto, _ ->
                if (contador++ == 0) {
                    primerPrompt = texto
                    flowOf("""{"tool":{"name":"get_note","args":{"note_id":1}}}""")
                } else {
                    segundoPrompt = texto
                    flowOf("""{"final":"fin"}""")
                }
            },
            setGrammar = {},
            clearGrammar = {},
            activeNames = listOf("get_note")
        )
        adaptador.step(AgentStepInput("lee", catalog = "catálogo"))
        adaptador.step(AgentStepInput("lee", catalog = "catálogo", observation = "[tc_0] get_note: nota 1"))
        assertTrue(primerPrompt.contains("lee"))
        assertTrue(primerPrompt.contains("catálogo"))
        assertTrue(segundoPrompt.contains("nota 1"))
        assertFalse(segundoPrompt.contains("catálogo"))
        assertFalse(segundoPrompt.contains("lee"))
    }

    @Test
    fun `onlyFinal quita herramientas en ambos backends`() = runBlocking {
        var peticion: AiRequest? = null
        var gramatica = ""
        OllamaAgentAdapter(
            streamStep = { peticion = it; flowOf(AgentStreamEvent.Text("hola"), AgentStreamEvent.Done) },
            toolSpecs = listOf(mapOf("type" to "function"))
        ).step(AgentStepInput("hola", onlyFinal = true))
        OnDeviceAgentAdapter(
            generate = { _, _ -> flowOf("""{"final":"hola"}""") },
            setGrammar = { gramatica = it },
            clearGrammar = {},
            activeNames = listOf("create_note")
        ).step(AgentStepInput("hola", onlyFinal = true))
        assertTrue(peticion!!.tools.isEmpty())
        assertFalse(gramatica.contains("toolcall"))
    }

    @Test
    fun `limpiar retira la gramática del motor`() {
        var limpiado = 0
        val adaptador = OnDeviceAgentAdapter(
            generate = { _, _ -> flowOf("") },
            setGrammar = {},
            clearGrammar = { limpiado++ },
            activeNames = emptyList()
        )
        adaptador.cleanup()
        assertEquals(1, limpiado)
    }
}
