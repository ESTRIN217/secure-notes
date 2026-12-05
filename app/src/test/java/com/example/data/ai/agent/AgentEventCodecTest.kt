package com.example.data.ai.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Ida y vuelta de la traza persistida (spec 051, RF-442 enmendada). JUnit 5 puro. */
class AgentEventCodecTest {

    @Test
    fun `la traza sobrevive al json`() {
        val eventos = listOf(
            AgentEvent(AgentEventKind.THINKING),
            AgentEvent(AgentEventKind.TOOL, name = "get_datetime", detail = "tc_0"),
            AgentEvent(AgentEventKind.OBSERVATION, detail = "son las 4:24 P.M"),
            AgentEvent(AgentEventKind.OBSERVATION, detail = "Error: nota no encontrada", isError = true),
            AgentEvent(AgentEventKind.ANSWER, detail = "son las 4:24 P.M")
        )
        assertEquals(eventos, decodeAgentEvents(encodeAgentEvents(eventos)))
    }

    @Test
    fun `un json ausente o roto no produce pasos`() {
        assertTrue(decodeAgentEvents(null).isEmpty())
        assertTrue(decodeAgentEvents("").isEmpty())
        assertTrue(decodeAgentEvents("{roto").isEmpty())
    }
}
