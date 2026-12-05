package com.example.data.ai.agent

/**
 * Tipos del bucle agente (spec 051). Son datos puros: viajan entre el bucle, los adaptadores y la
 * interfaz, pero no conocen Android, red ni base de datos. Cada invocación lleva su propia identidad
 * para que dos herramientas del mismo paso no mezclen sus observaciones (RF-428).
 */

/** Una herramienta pedida por el modelo. [id] identifica la invocación, no la herramienta. */
data class AgentInvocation(
    val id: String,
    val name: String,
    val args: Map<String, Any> = emptyMap()
)

/** Resultado devuelto al modelo, asociado a la invocación que lo produjo (RF-428, RF-429). */
data class AgentObservation(
    val id: String,
    val name: String,
    val result: String,
    val isError: Boolean = false
)

/** Lo que el modelo decide en un paso: responder o invocar herramientas (RF-425, RF-427). */
sealed interface AgentOutput {
    data class Final(val text: String) : AgentOutput

    data class Calls(
        val invocations: List<AgentInvocation>,
        val text: String = ""
    ) : AgentOutput
}

/** Entrada de cada consulta al modelo. El catálogo y la gramática cambian con las herramientas activas. */
data class AgentStepInput(
    val userText: String,
    val catalog: String = "",
    val grammar: String? = null,
    val observation: String? = null,
    val maxTokens: Int = 256,
    /** RF-446: sin herramientas (saludo o rechazo previo): el modelo solo puede responder. */
    val onlyFinal: Boolean = false
)

/** Paso visible de la traza del turno (RF-430, RF-434). */
enum class AgentEventKind {
    THINKING,
    STEP,
    TOOL,
    OBSERVATION,
    ANSWER,
    LIMIT_REACHED,
    REJECTED
}

data class AgentEvent(
    val kind: AgentEventKind,
    val name: String? = null,
    val detail: String? = null,
    /** Solo las observaciones de error o rechazo se muestran en la traza (RF-434 enmendada). */
    val isError: Boolean = false
)

/** Cómo terminó el turno: respuesta, tope, cancelación o error (RF-426, RF-444). */
enum class AgentOutcome {
    DONE,
    LIMITED,
    CANCELLED,
    ERROR
}

data class AgentTurn(
    val outcome: AgentOutcome,
    val answer: String,
    val events: List<AgentEvent> = emptyList()
)

/** Datos que ve el usuario antes de autorizar una escritura (RF-431). */
data class AgentConfirmation(
    val id: String,
    val name: String,
    val summary: String
)

/** Eventos del paso de un backend al bucle: texto progresivo, invocaciones y fin. */
sealed interface AgentStreamEvent {
    data class Text(val delta: String) : AgentStreamEvent
    data class Calls(val invocations: List<AgentInvocation>) : AgentStreamEvent
    object Done : AgentStreamEvent
}
