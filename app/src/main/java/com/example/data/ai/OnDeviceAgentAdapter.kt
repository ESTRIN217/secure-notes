package com.example.data.ai

import com.example.data.ai.agent.AgentOutput
import com.example.data.ai.agent.AgentStepInput
import com.example.data.ai.agent.JsonStringStreamDecoder
import com.example.data.ai.agent.answerWithoutProtocol
import com.example.data.ai.agent.buildAgentGrammar
import com.example.data.ai.agent.parseAgentText
import com.example.data.ai.agent.parseStructuredJson
import kotlinx.coroutines.flow.Flow

/**
 * Adaptador on-device al bucle agente (spec 051, RF-435…439, RF-444). La gramática se activa por
 * paso y se retira con `cleanup`; el primer prompt lleva el catálogo y los siguientes solo la
 * observación, porque el motor ya acumula el resto en su caché de contexto.
 */
class OnDeviceAgentAdapter(
    private val generate: suspend (String, Int) -> Flow<String>,
    private val setGrammar: suspend (String) -> Unit,
    private val clearGrammar: () -> Unit,
    private val activeNames: List<String>,
    private val onToken: (String) -> Unit = {}
) {
    private var intentosInvalidos = 0

    suspend fun step(input: AgentStepInput): AgentOutput {
        setGrammar(buildAgentGrammar(if (input.onlyFinal) emptyList() else activeNames))
        val decodificador = JsonStringStreamDecoder()
        val crudo = StringBuilder()
        generate(prompt(input), input.maxTokens).collect { trozo ->
            crudo.append(trozo)
            val legible = decodificador.accept(trozo)
            if (legible.isNotEmpty()) onToken(legible)
        }
        decodificador.finish()
        return interpretar(crudo.toString().trim())
    }

    fun cleanup() = clearGrammar()

    private fun prompt(input: AgentStepInput): String {
        val observacion = input.observation
        return if (input.onlyFinal) {
            "${input.userText}\n\nAnswer the user with JSON only: {\"final\":\"...\"}. Do not use tools."
        } else if (observacion == null) {
            "${input.catalog}\n\n${input.userText}\n\nAnswer with JSON: {\"tool\":...} or {\"final\":\"...\"}"
        } else {
            "$observacion\n\nContinue until you answer with a final JSON."
        }
    }

    private fun interpretar(texto: String): AgentOutput {
        val estructurado = if (texto.isEmpty()) null else parseStructuredJson(texto)
        if (estructurado != null) {
            intentosInvalidos = 0
            return estructurado
        }
        intentosInvalidos++
        val tolerante = parseAgentText(texto)
        return if (intentosInvalidos > 1 && tolerante !is AgentOutput.Calls) {
            AgentOutput.Final(answerWithoutProtocol(texto))
        } else tolerante
    }
}
