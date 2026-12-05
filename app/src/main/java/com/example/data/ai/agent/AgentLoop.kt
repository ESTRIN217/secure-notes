package com.example.data.ai.agent

import kotlinx.coroutines.CancellationException
import java.util.Locale

/**
 * Bucle percibir → decidir → actuar → observar (spec 051, RF-425…429, RF-432…434, RF-444). No
 * conoce Android, ViewModel, red ni reloj: el ViewModel le inyecta cómo consultar al modelo, cómo
 * ejecutar herramientas y cómo pedir aprobación. Por eso se prueba con dobles, sin Robolectric.
 */
class AgentLoop {

    private val eventos = mutableListOf<AgentEvent>()
    private val rechazadas = mutableSetOf<String>()
    private val ejecutadas = mutableSetOf<String>()
    private var ultimoError = ""
    private var ultimaRespuesta = ""
    private var forzarFinal = false
    private var datePattern = ""
    private var timeTemplate = ""
    private var timeOnly = false
    private var dateTimeTemplate = ""
    private var combined = false
    private var locale = Locale.ROOT

    suspend fun run(
        input: AgentStepInput,
        step: suspend (AgentStepInput) -> AgentOutput,
        execute: suspend (AgentInvocation) -> String,
        confirm: suspend (AgentInvocation) -> Boolean = { true },
        onEvent: (AgentEvent) -> Unit = {},
        isCancelled: () -> Boolean = { false },
        maxSteps: Int = AGENT_MAX_STEPS,
        maxCalls: Int = maxCallsPerStep(),
        datePattern: String = "",
        timeTemplate: String = "",
        timeOnly: Boolean = false,
        dateTimeTemplate: String = "",
        combined: Boolean = false,
        locale: Locale = Locale.ROOT
    ): AgentTurn {
        this.datePattern = datePattern
        this.timeTemplate = timeTemplate
        this.timeOnly = timeOnly
        this.dateTimeTemplate = dateTimeTemplate
        this.combined = combined
        this.locale = locale
        eventos.clear()
        rechazadas.clear()
        ejecutadas.clear()
        ultimoError = ""
        ultimaRespuesta = ""
        forzarFinal = false
        emitir(onEvent, AgentEvent(AgentEventKind.THINKING))
        var observacion: String? = null
        var ultimaObservacion = ""
        var mejor = ""
        for (paso in 1..maxSteps) {
            if (isCancelled()) return turno(AgentOutcome.CANCELLED, mejor)
            val entrada = input.copy(observation = observacion, onlyFinal = input.onlyFinal || forzarFinal)
            val salida = consultar(entrada, paso, step, onEvent)
                ?: return turno(AgentOutcome.ERROR, mejor.ifBlank { ultimoError })
            when (salida) {
                is AgentOutput.Final -> return final(salida.text, onEvent)
                is AgentOutput.Calls -> {
                    if (entrada.onlyFinal) {
                        val respuesta = salida.text.ifBlank {
                            ultimaRespuesta.ifBlank { ultimaObservacion }
                        }
                        return final(respuesta, onEvent)
                    }
                    if (salida.text.isNotBlank()) mejor = salida.text
                    val ejecutadas = salida.invocations.take(maxCalls)
                    if (ejecutadas.isEmpty()) return final(mejor, onEvent)
                    observacion = observaciones(ejecutadas, execute, confirm, onEvent, isCancelled)
                        ?: return turno(AgentOutcome.CANCELLED, mejor)
                    ultimaObservacion = observacion.orEmpty()
                }
            }
        }
        emitir(onEvent, AgentEvent(AgentEventKind.LIMIT_REACHED))
        return turno(AgentOutcome.LIMITED, mejor)
    }

    private fun turno(outcome: AgentOutcome, texto: String) =
        AgentTurn(outcome, texto, eventos.toList())

    private fun emitir(onEvent: (AgentEvent) -> Unit, evento: AgentEvent) {
        eventos.add(evento)
        onEvent(evento)
    }

    private fun final(texto: String, onEvent: (AgentEvent) -> Unit): AgentTurn {
        emitir(onEvent, AgentEvent(AgentEventKind.ANSWER, detail = texto))
        return turno(AgentOutcome.DONE, texto)
    }

    private suspend fun consultar(
        entrada: AgentStepInput,
        paso: Int,
        step: suspend (AgentStepInput) -> AgentOutput,
        onEvent: (AgentEvent) -> Unit
    ): AgentOutput? = try {
        emitir(onEvent, AgentEvent(AgentEventKind.STEP, detail = paso.toString()))
        step(entrada)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ultimoError = "Inference failed: ${e.message}"
        emitir(onEvent, AgentEvent(AgentEventKind.OBSERVATION, detail = ultimoError, isError = true))
        null
    }

    private suspend fun observaciones(
        invocaciones: List<AgentInvocation>,
        execute: suspend (AgentInvocation) -> String,
        confirm: suspend (AgentInvocation) -> Boolean,
        onEvent: (AgentEvent) -> Unit,
        isCancelled: () -> Boolean
    ): String? {
        val resultado = mutableListOf<AgentObservation>()
        val usadasAhora = mutableSetOf<String>()
        for (invocacion in invocaciones) {
            if (isCancelled()) return null
            val repetida = invocacion.name in ejecutadas && invocacion.name !in usadasAhora
            if (invocacion.name in rechazadas || repetida) {
                forzarFinal = true
                val aviso = if (invocacion.name in rechazadas) "Action already rejected" else "Action already used"
                emitir(onEvent, AgentEvent(AgentEventKind.OBSERVATION, detail = aviso, isError = true))
                resultado.add(AgentObservation(invocacion.id, invocacion.name, aviso, isError = true))
                continue
            }
            usadasAhora.add(invocacion.name)
            resultado.add(ejecutar(invocacion, execute, confirm, onEvent))
        }
        ultimaRespuesta = resultado.firstOrNull()?.let {
            answerFromObservation(
                it.name, it.result, datePattern, locale, timeTemplate, timeOnly,
                dateTimeTemplate, combined
            )
        }.orEmpty()
        val texto = resultado.joinToString("\n") { "[${it.id}] ${it.name}: ${it.result}" }
        return capObservation(texto)
    }

    private suspend fun ejecutar(
        invocacion: AgentInvocation,
        execute: suspend (AgentInvocation) -> String,
        confirm: suspend (AgentInvocation) -> Boolean,
        onEvent: (AgentEvent) -> Unit
    ): AgentObservation {
        emitir(onEvent, AgentEvent(AgentEventKind.TOOL, name = invocacion.name, detail = invocacion.id))
        if (requiresConfirmation(invocacion.name) && !confirm(invocacion)) {
            rechazadas.add(invocacion.name)
            forzarFinal = true
            val aviso = "User rejected the action"
            emitir(onEvent, AgentEvent(AgentEventKind.REJECTED, name = invocacion.name))
            emitir(onEvent, AgentEvent(AgentEventKind.OBSERVATION, detail = aviso, isError = true))
            return AgentObservation(invocacion.id, invocacion.name, aviso, isError = true)
        }
        val texto = try {
            execute(invocacion)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            "Error executing '${invocacion.name}': ${e.message}"
        }
        ejecutadas.add(invocacion.name)
        // Un modelo pequeño no sabe cerrar tras la observación: el siguiente paso solo responde.
        forzarFinal = true
        val fallo = texto.startsWith("Error")
        emitir(onEvent, AgentEvent(AgentEventKind.OBSERVATION, name = invocacion.name, detail = texto, isError = fallo))
        return AgentObservation(invocacion.id, invocacion.name, texto, isError = fallo)
    }
}
