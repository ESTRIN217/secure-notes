package com.example.data.ai.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Reglas del bucle agente (spec 051, RF-425, RF-426, RF-431, RF-440, RNF-245). Deciden sin
 * Android ni reloj, como `toggledDisabledTools` (spec 042): el ViewModel y los adaptadores solo
 * las consultan. JUnit 5 puro, sin Robolectric.
 */
class AgentPolicyTest {

    @Test
    fun `el paso cinco es el ultimo permitido`() {
        assertFalse(limitReached(5))
        assertTrue(limitReached(6))
        assertFalse(limitReached(2, maxSteps = 3))
        assertTrue(limitReached(4, maxSteps = 3))
    }

    @Test
    fun `el tope de invocaciones es tres y nunca negativo`() {
        assertEquals(3, maxCallsPerStep())
        assertEquals(2, maxCallsPerStep(maxCalls = 2))
        assertEquals(0, maxCallsPerStep(maxCalls = -1))
    }

    @Test
    fun `solo escribir notas exige confirmacion`() {
        assertTrue(requiresConfirmation("create_note"))
        assertTrue(requiresConfirmation("edit_note"))
        assertFalse(requiresConfirmation("search_notes"))
        assertFalse(requiresConfirmation("get_note"))
        assertFalse(requiresConfirmation("get_datetime"))
        assertFalse(requiresConfirmation("get_info"))
        assertFalse(requiresConfirmation("herramienta_inexistente"))
    }

    @Test
    fun `una observacion corta se deja intacta`() {
        val texto = "Notas encontradas: 2"
        assertEquals(texto, capObservation(texto, maxChars = 100))
    }

    @Test
    fun `una observacion larga se recorta y avisa sin pasar del tope`() {
        val resultado = capObservation("x".repeat(200), maxChars = 20)
        assertEquals(20, resultado.length)
        assertTrue(resultado.endsWith(TRUNCATION_SUFFIX))
        assertTrue(resultado.startsWith("x"))
    }

    @Test
    fun `un tope mas corto que el aviso tampoco se pasa`() {
        val resultado = capObservation("x".repeat(200), maxChars = 4)
        assertEquals(4, resultado.length)
        assertNotEquals(TRUNCATION_SUFFIX, resultado)
    }

    @Test
    fun `un saludo no anuncia herramientas`() {
        assertFalse(needsToolAnnouncement("hola"))
        assertFalse(needsToolAnnouncement("¿Cómo estás?"))
        assertFalse(needsToolAnnouncement("Cuéntame un chiste"))
        assertTrue(needsToolAnnouncement("busca mis notas de compras"))
        assertTrue(needsToolAnnouncement("crea una nota con esto"))
        assertTrue(needsToolAnnouncement("qué hora es"))
        assertTrue(needsToolAnnouncement("search my notes"))
    }

    @Test
    fun `se distingue pregunta de hora de pregunta de fecha`() {
        assertTrue(asksForTime("¿qué hora es?"))
        assertTrue(asksForTime("dame la hora"))
        assertFalse(asksForDate("¿qué hora es?"))
        assertTrue(asksForDate("dame la fecha y la hora"))
        assertTrue(asksForTime("dame la fecha y la hora"))
        assertTrue(asksForDate("¿qué fecha es hoy?"))
        assertFalse(asksForTime("¿qué fecha es hoy?"))
    }

    @Test
    fun `la intencion limita las herramientas anunciadas`() {
        val registradas = listOf("search_notes", "get_note", "create_note", "get_datetime", "get_info", "edit_note")
        assertEquals(listOf("get_datetime"), toolsForIntent("¿qué hora es?", registradas))
        assertEquals(listOf("create_note"), toolsForIntent("crea una nota", registradas))
        assertEquals(listOf("search_notes"), toolsForIntent("busca la nota de bienvenida", registradas))
        assertEquals(listOf("get_note"), toolsForIntent("lee la nota de bienvenida", registradas))
        assertEquals(listOf("get_note"), toolsForIntent("leela la nota 1", registradas))
        assertEquals(listOf("get_note"), toolsForIntent("1", registradas))
        assertEquals(
            listOf("search_notes", "get_note", "edit_note"),
            toolsForIntent("edita la nota de bienvenida", registradas)
        )
        assertEquals(
            listOf("search_notes", "get_note", "edit_note"),
            toolsForIntent("añade un resumen al final de la nota", registradas)
        )
        assertTrue(toolsForIntent("hola", registradas).isEmpty())
    }

    @Test
    fun `el resumen de confirmacion acota titulo y contenido`() {
        val resumen = confirmationSummary(
            mapOf("title" to "Compras", "content" to "x".repeat(300))
        )
        assertTrue(resumen.startsWith("Compras - "))
        assertTrue(resumen.length <= 290)
        assertEquals("", confirmationSummary(emptyMap()))
    }

    @Test
    fun `el resumen de edicion empieza por la nota afectada`() {
        val resumen = confirmationSummary(mapOf("note_id" to "12", "title" to "Mercado"))
        assertTrue(resumen.startsWith("12 - Mercado"))
    }

    @Test
    fun `las observaciones llevan la identidad de su invocacion`() {
        val invocacion = AgentInvocation("tc_7", "search_notes", mapOf("query" to "compras"))
        val observacion = AgentObservation(invocacion.id, invocacion.name, "dos notas")
        assertEquals("tc_7", observacion.id)
        assertEquals("search_notes", observacion.name)
        assertFalse(observacion.isError)
    }
}
