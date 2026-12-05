package com.example.data.ai.agent

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Bucle agente (spec 051, RF-425…429, RF-432…434, RF-444, RNF-245). Se prueba con modelos y
 * herramientas falsos, sin Android, red ni reloj: las reglas viven en la pieza, no en el ViewModel.
 */
class AgentLoopTest {

    private val entrada = AgentStepInput("busca compras", catalog = "catálogo", grammar = "gbnf")

    @Test
    fun `un paso final termina sin ejecutar herramientas`() = runBlocking {
        var pasos = 0
        val eventos = mutableListOf<AgentEvent>()
        val resultado = AgentLoop().run(
            entrada,
            step = { pasos++; AgentOutput.Final("Ya está") },
            execute = { error("no debe ejecutarse") },
            onEvent = { eventos.add(it) }
        )
        assertEquals(AgentOutcome.DONE, resultado.outcome)
        assertEquals("Ya está", resultado.answer)
        assertEquals(1, pasos)
        assertTrue(eventos.any { it.kind == AgentEventKind.ANSWER })
    }

    @Test
    fun `la observacion vuelve al modelo con la identidad de la invocacion`() = runBlocking {
        var pasos = 0
        var observacionRecibida = ""
        val resultado = AgentLoop().run(
            entrada,
            step = {
                pasos++
                if (pasos == 1) {
                    AgentOutput.Calls(listOf(AgentInvocation("tc_4", "search_notes", mapOf("query" to "compras"))))
                } else {
                    observacionRecibida = it.observation ?: ""
                    AgentOutput.Final("listo")
                }
            },
            execute = { "dos notas" }
        )
        assertEquals(AgentOutcome.DONE, resultado.outcome)
        assertEquals(2, pasos)
        assertTrue(observacionRecibida.contains("tc_4"))
        assertTrue(observacionRecibida.contains("search_notes"))
        assertTrue(observacionRecibida.contains("dos notas"))
    }

    @Test
    fun `dos invocaciones del mismo paso conservan ids distintos`() = runBlocking {
        val ejecutados = mutableListOf<String>()
        var llamadas = 0
        AgentLoop().run(
            entrada,
            step = {
                llamadas++
                if (llamadas == 1) {
                    AgentOutput.Calls(
                        listOf(
                            AgentInvocation("tc_0", "get_note", mapOf("note_id" to 1)),
                            AgentInvocation("tc_1", "get_note", mapOf("note_id" to 2))
                        )
                    )
                } else AgentOutput.Final("fin")
            },
            execute = { ejecutados.add(it.id); "ok" }
        )
        assertEquals(listOf("tc_0", "tc_1"), ejecutados)
    }

    @Test
    fun `un error de herramienta se inyecta y el modelo se recupera`() = runBlocking {
        var observacion = ""
        var llamadas = 0
        val resultado = AgentLoop().run(
            entrada,
            step = {
                llamadas++
                if (llamadas == 1) AgentOutput.Calls(listOf(AgentInvocation("tc_0", "search_notes")))
                else { observacion = it.observation ?: ""; AgentOutput.Final("recuperado") }
            },
            execute = { throw IllegalStateException("boom") }
        )
        assertEquals(AgentOutcome.DONE, resultado.outcome)
        assertEquals("recuperado", resultado.answer)
        assertTrue(observacion.contains("Error"))
    }

    @Test
    fun `rechazar create_note no ejecuta la herramienta`() = runBlocking {
        var ejecutado = false
        var rechazado = false
        var llamadas = 0
        val resultado = AgentLoop().run(
            entrada,
            step = {
                llamadas++
                if (llamadas == 1) AgentOutput.Calls(listOf(AgentInvocation("tc_0", "create_note")))
                else { rechazado = it.observation?.contains("rejected") == true; AgentOutput.Final("no creado") }
            },
            execute = { ejecutado = true; "creado" },
            confirm = { false }
        )
        assertFalse(ejecutado)
        assertTrue(rechazado)
        assertEquals("no creado", resultado.answer)
    }

    @Test
    fun `un fallo del modelo se propaga como respuesta visible`() = runBlocking {
        val resultado = AgentLoop().run(
            entrada,
            step = { throw IllegalStateException("Invalid agent grammar: 3") },
            execute = { "x" }
        )
        assertEquals(AgentOutcome.ERROR, resultado.outcome)
        assertTrue(resultado.answer.contains("Invalid agent grammar: 3"))
    }

    @Test
    fun `solo las observaciones de error se marcan como error`() = runBlocking {
        val correctos = mutableListOf<AgentEvent>()
        AgentLoop().run(
            entrada,
            step = { if (it.onlyFinal) AgentOutput.Final("hora") else AgentOutput.Calls(listOf(AgentInvocation("tc_0", "get_datetime"))) },
            execute = { "resultado" },
            onEvent = { correctos.add(it) }
        )
        assertTrue(correctos.filter { it.kind == AgentEventKind.OBSERVATION }.none { it.isError })

        val fallidos = mutableListOf<AgentEvent>()
        AgentLoop().run(
            entrada,
            step = { if (it.onlyFinal) AgentOutput.Final("fin") else AgentOutput.Calls(listOf(AgentInvocation("tc_0", "get_datetime"))) },
            execute = { throw IllegalStateException("boom") },
            onEvent = { fallidos.add(it) }
        )
        assertTrue(fallidos.any { it.kind == AgentEventKind.OBSERVATION && it.isError })
    }

    @Test
    fun `una herramienta se ejecuta una vez y luego el modelo solo responde`() = runBlocking {
        var ejecuciones = 0
        var vioSoloFinal = false
        val resultado = AgentLoop().run(
            entrada,
            step = {
                if (it.onlyFinal) {
                    vioSoloFinal = true
                    AgentOutput.Final("son las diez")
                } else AgentOutput.Calls(listOf(AgentInvocation("tc_0", "get_datetime")))
            },
            execute = { ejecuciones++; "hora" }
        )
        assertEquals(1, ejecuciones)
        assertTrue(vioSoloFinal)
        assertEquals(AgentOutcome.DONE, resultado.outcome)
        assertEquals("son las diez", resultado.answer)
    }

    @Test
    fun `con solo respuesta final las tool calls del modelo se ignoran y se usa la observacion`() = runBlocking {
        var ejecuciones = 0
        var vioSoloFinal = false
        val resultado = AgentLoop().run(
            entrada,
            step = {
                if (it.onlyFinal) vioSoloFinal = true
                AgentOutput.Calls(listOf(AgentInvocation("tc_0", "get_datetime")))
            },
            execute = { ejecuciones++; "{\"result\":\"10:00\"}" }
        )
        assertEquals(1, ejecuciones)
        assertTrue(vioSoloFinal)
        assertEquals(AgentOutcome.DONE, resultado.outcome)
        assertTrue(resultado.answer.contains("10:00"))
    }

    @Test
    fun `tras rechazar una herramienta no se vuelve a invocar`() = runBlocking {
        var ejecutado = 0
        var soloFinal = false
        AgentLoop().run(
            entrada,
            step = {
                if (it.onlyFinal) {
                    soloFinal = true
                    AgentOutput.Final("respondido")
                } else AgentOutput.Calls(listOf(AgentInvocation("tc_0", "create_note")))
            },
            execute = { ejecutado++; "creado" },
            confirm = { false }
        )
        assertEquals(0, ejecutado)
        assertTrue(soloFinal)
    }

    @Test
    fun `cancelar antes del primer paso no consulta al modelo`() = runBlocking {
        var consultado = false
        val resultado = AgentLoop().run(
            entrada,
            step = { consultado = true; AgentOutput.Final("x") },
            execute = { "x" },
            isCancelled = { true }
        )
        assertEquals(AgentOutcome.CANCELLED, resultado.outcome)
        assertFalse(consultado)
    }

    @Test
    fun `cancelar entre herramientas no ejecuta la segunda`() = runBlocking {
        val ejecutados = mutableListOf<String>()
        var ejecuciones = 0
        val resultado = AgentLoop().run(
            entrada,
            step = {
                AgentOutput.Calls(
                    listOf(
                        AgentInvocation("tc_0", "search_notes"),
                        AgentInvocation("tc_1", "get_note")
                    )
                )
            },
            execute = { ejecuciones++; ejecutados.add(it.id); "ok" },
            isCancelled = { ejecuciones >= 1 }
        )
        assertEquals(AgentOutcome.CANCELLED, resultado.outcome)
        assertEquals(listOf("tc_0"), ejecutados)
    }

    @Test
    fun `un modelo que siempre pide herramientas se detiene tras ejecutar una`() = runBlocking {
        var pasos = 0
        var ejecuciones = 0
        val resultado = AgentLoop().run(
            entrada,
            step = { pasos++; AgentOutput.Calls(listOf(AgentInvocation("tc_0", "get_datetime"))) },
            execute = { ejecuciones++; "hora" }
        )
        assertEquals(2, pasos)
        assertEquals(1, ejecuciones)
        assertEquals(AgentOutcome.DONE, resultado.outcome)
        assertEquals("hora", resultado.answer)
    }

    @Test
    fun `un tope de pasos cero marca limite sin consultar`() = runBlocking {
        var pasos = 0
        val resultado = AgentLoop().run(
            entrada,
            step = { pasos++; AgentOutput.Final("x") },
            execute = { "x" },
            maxSteps = 0
        )
        assertEquals(0, pasos)
        assertEquals(AgentOutcome.LIMITED, resultado.outcome)
    }

    @Test
    fun `como maximo tres invocaciones por paso`() = runBlocking {
        var ejecutados = 0
        var llamadas = 0
        AgentLoop().run(
            entrada,
            step = {
                llamadas++
                if (llamadas == 1) {
                    AgentOutput.Calls((0..4).map { AgentInvocation("tc_$it", "get_info") })
                } else AgentOutput.Final("fin")
            },
            execute = { ejecutados++; "ok" }
        )
        assertEquals(3, ejecutados)
    }

    @Test
    fun `la observacion larga se recorta al modelo pero no en la traza`() = runBlocking {
        val largo = "x".repeat(3000)
        var observacion = ""
        var llamadas = 0
        val eventos = mutableListOf<AgentEvent>()
        AgentLoop().run(
            entrada,
            step = {
                llamadas++
                if (llamadas == 1) AgentOutput.Calls(listOf(AgentInvocation("tc_0", "get_note")))
                else { observacion = it.observation ?: ""; AgentOutput.Final("fin") }
            },
            execute = { largo },
            onEvent = { eventos.add(it) }
        )
        assertTrue(observacion.length <= AGENT_MAX_OBSERVATION_CHARS)
        assertTrue(eventos.any { it.detail == largo })
    }
}
