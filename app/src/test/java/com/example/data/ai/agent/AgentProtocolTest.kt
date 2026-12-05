package com.example.data.ai.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Locale

/**
 * Formato del agente on-device (spec 051, RF-427, RF-436, RF-437, RF-439, RF-445, RNF-246).
 * La gramática es determinista y el parser tolerante queda como respaldo: ninguna de las dos piezas
 * lee Android, reloj ni recursos. JUnit 5 puro, sin Robolectric.
 */
class AgentProtocolTest {

    @Test
    fun `la gramática alterna invocación y respuesta final`() {
        val gramatica = buildAgentGrammar(listOf("search_notes", "create_note"))
        assertTrue(gramatica.startsWith("root ::= ws decision"))
        assertTrue(gramatica.contains("decision ::= toolcall | finalanswer"))
        assertTrue(gramatica.contains("toolname ::= \"search_notes\" | \"create_note\""))
        assertTrue(gramatica.contains("finalanswer ::="))
    }

    @Test
    fun `sin herramientas la gramática solo permite responder`() {
        val gramatica = buildAgentGrammar(emptyList())
        assertTrue(gramatica.startsWith("root ::= ws decision"))
        assertTrue(gramatica.contains("decision ::= finalanswer"))
        assertFalse(gramatica.contains("toolcall"))
        assertFalse(gramatica.contains("toolname"))
    }

    @Test
    fun `un nombre con caracteres raros no entra en la gramática`() {
        val gramatica = buildAgentGrammar(listOf("get_note", "nombre raro"))
        assertTrue(gramatica.contains("\"get_note\""))
        assertFalse(gramatica.contains("nombre raro"))
    }

    @Test
    fun `la gramática es determinista para el mismo conjunto`() {
        assertEquals(
            buildAgentGrammar(listOf("get_note", "get_info")),
            buildAgentGrammar(listOf("get_note", "get_info"))
        )
    }

    @Test
    fun `el catalogo on-device describe nombres y argumentos`() {
        val specs = listOf(
            mapOf(
                "type" to "function",
                "function" to mapOf(
                    "name" to "search_notes",
                    "description" to "Search notes",
                    "parameters" to mapOf(
                        "properties" to mapOf("query" to "string", "max_results" to "integer")
                    )
                )
            )
        )
        val catalogo = agentToolCatalog(specs)
        assertTrue(catalogo.contains("search_notes"))
        assertTrue(catalogo.contains("Search notes"))
        assertTrue(catalogo.contains("query"))
        assertTrue(catalogo.contains("max_results"))
    }

    @Test
    fun `el filtro de specs deja solo las herramientas permitidas`() {
        val specs = listOf(
            mapOf("function" to mapOf("name" to "get_datetime")),
            mapOf("function" to mapOf("name" to "create_note"))
        )
        val filtradas = filterSpecsByName(specs, listOf("get_datetime"))
        assertEquals(1, filtradas.size)
        assertEquals("get_datetime", (filtradas.single()["function"] as Map<*, *>)["name"])
    }

    @Test
    fun `fecha y hora juntas llevan el formato pedido`() {
        assertEquals(
            "Viernes, 4 de diciembre de 2026 — 4:38 PM.",
            formatDateTimeAnswer(
                "2026-12-04T16:38:00-04:00",
                "EEEE, d 'de' MMMM 'de' yyyy",
                "%1\$s — %2\$s.",
                Locale("es", "VE")
            )
        )
    }

    @Test
    fun `la hora se formatea como son las con meridiano en mayusculas`() {
        assertEquals(
            "son las 4:24 P.M",
            formatTimeAnswer("2026-12-04T16:24:00-04:00", "son las %1\$s", Locale("es", "VE"))
        )
        assertEquals(
            "son las 9:05 A.M",
            formatTimeAnswer("2026-12-04T09:05:00-04:00", "son las %1\$s", Locale("es", "VE"))
        )
    }

    @Test
    fun `una pregunta de hora usa la plantilla de hora`() {
        assertEquals(
            "son las 4:24 P.M",
            answerFromObservation(
                "get_datetime",
                "{\"result\":\"2026-12-04T16:24:00-04:00\",\"timezone\":\"America/Caracas\"}",
                timeTemplate = "son las %1\$s",
                timeOnly = true,
                locale = Locale("es", "VE")
            )
        )
    }

    @Test
    fun `la fecha se formatea en espanol con dia y mes largos`() {
        val texto = formatDateAnswer(
            "2026-12-04T10:00:57-04:00",
            "EEEE, d 'de' MMMM 'de' yyyy",
            Locale("es", "VE")
        )
        assertEquals("viernes, 4 de diciembre de 2026", texto)
    }

    @Test
    fun `la observacion de hora se convierte en texto legible`() {
        val texto = answerFromObservation(
            "get_datetime",
            "{\"result\":\"2026-12-04T10:00:57-04:00\",\"timezone\":\"America/Caracas\"}"
        )
        assertTrue(texto.contains("2026-12-04T10:00:57-04:00"))
        assertTrue(texto.contains("America/Caracas"))
    }

    @Test
    fun `parsea una invocación estructurada con su identidad`() {
        val salida = parseStructuredJson(
            "{\"tool\":{\"name\":\"search_notes\",\"args\":{\"query\":\"compras\"}}}"
        )
        assertTrue(salida is AgentOutput.Calls)
        val llamadas = (salida as AgentOutput.Calls).invocations
        assertEquals(1, llamadas.size)
        assertEquals("tc_0", llamadas[0].id)
        assertEquals("search_notes", llamadas[0].name)
        assertEquals("compras", llamadas[0].args["query"])
    }

    @Test
    fun `parsea una respuesta final estructurada`() {
        val salida = parseStructuredJson("{\"final\":\"Ya est\\u00e1\"}")
        assertTrue(salida is AgentOutput.Final)
        assertEquals("Ya está", (salida as AgentOutput.Final).text)
    }

    @Test
    fun `un json estructurado roto no se admite`() {
        assertEquals(null, parseStructuredJson("{esto no es json"))
        assertEquals(null, parseStructuredJson("{\"otro\":1}"))
        assertEquals(null, parseStructuredJson("texto libre"))
    }

    @Test
    fun `el respaldo tolerante lee una etiqueta con argumentos`() {
        val salida = parseAgentText(
            "Antes <tool_call>{\"name\":\"get_note\",\"args\":{\"note_id\":3}}</tool_call> Después"
        )
        assertTrue(salida is AgentOutput.Calls)
        val llamada = (salida as AgentOutput.Calls).invocations.single()
        assertEquals("get_note", llamada.name)
        assertEquals(3, llamada.args["note_id"])
    }

    @Test
    fun `el respaldo distingue dos invocaciones del mismo paso`() {
        val texto = "<tool_call>{\"name\":\"get_note\",\"args\":{\"note_id\":1}}</tool_call>" +
            "<tool_call>{\"name\":\"get_note\",\"args\":{\"note_id\":2}}</tool_call>"
        val llamadas = (parseAgentText(texto) as AgentOutput.Calls).invocations
        assertEquals(2, llamadas.size)
        assertEquals("tc_0", llamadas[0].id)
        assertEquals("tc_1", llamadas[1].id)
    }

    @Test
    fun `la respuesta final no conserva marcas de protocolo`() {
        val salida = parseAgentText("Hola <tool_call>no es json</tool_call> mundo")
        assertTrue(salida is AgentOutput.Final)
        assertEquals("Hola mundo", (salida as AgentOutput.Final).text)
        assertEquals("Texto", answerWithoutProtocol("TOOL_CALLS:Texto"))
    }
}
