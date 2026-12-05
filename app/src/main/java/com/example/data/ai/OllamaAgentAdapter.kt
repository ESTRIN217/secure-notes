package com.example.data.ai

import com.example.data.ai.agent.AgentInvocation
import com.example.data.ai.agent.AgentOutput
import com.example.data.ai.agent.AgentStepInput
import com.example.data.ai.agent.AgentStreamEvent
import kotlinx.coroutines.flow.Flow

/**
 * Adaptador de Ollama al bucle agente (spec 051, RF-435, RF-438, RF-445). Recibe el stream como
 * función inyectada para poder probarse sin red; el ViewModel le pasa `OllamaService::streamAgentStep`.
 */
class OllamaAgentAdapter(
    private val streamStep: (AiRequest) -> Flow<AgentStreamEvent>,
    private val toolSpecs: List<Map<String, Any>> = emptyList(),
    private val onToken: (String) -> Unit = {}
) {
    private val mensajes = mutableListOf<ChatMessage>()

    suspend fun step(input: AgentStepInput): AgentOutput {
        input.observation?.let { mensajes.add(observationMessage(it)) }
        val texto = StringBuilder()
        var llamadas: List<AgentInvocation> = emptyList()
        streamStep(request(input)).collect { evento ->
            when (evento) {
                is AgentStreamEvent.Text -> {
                    texto.append(evento.delta)
                    onToken(evento.delta)
                }
                is AgentStreamEvent.Calls -> llamadas = evento.invocations
                AgentStreamEvent.Done -> Unit
            }
        }
        mensajes.add(ChatMessage("assistant", texto.toString(), toolCalls = llamadas.takeIf { it.isNotEmpty() }))
        return if (llamadas.isEmpty()) AgentOutput.Final(texto.toString().trim())
        else AgentOutput.Calls(llamadas, texto.toString())
    }

    private fun request(input: AgentStepInput) = AiRequest(
        action = AiAction.GENERATE,
        prompt = input.userText,
        messages = mensajes.toList(),
        tools = if (input.onlyFinal) emptyList() else toolSpecs,
        maxTokens = input.maxTokens
    )

    /** El bucle entrega la observación como `[id] herramienta: resultado` (RF-428). */
    private fun observationMessage(texto: String): ChatMessage {
        val id = Regex("^\\[([^]]+)]").find(texto)?.groupValues?.get(1)
        val sinId = if (id == null) texto else texto.substringAfter("]").trimStart()
        val contenido = sinId.substringAfter(": ", sinId)
        return ChatMessage("tool", contenido, toolCallId = id)
    }
}
