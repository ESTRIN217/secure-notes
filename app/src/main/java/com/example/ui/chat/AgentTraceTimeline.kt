package com.example.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.agent.AgentEvent
import com.example.data.ai.agent.AgentEventKind

/**
 * Traza del turno del agente (spec 051, RF-430, RF-434, RNF-249). Pinta eventos que ya decidió el
 * bucle puro: aquí solo se elige el texto del recurso; no hay lógica de herramientas ni de modelo.
 */
@Composable
fun AgentTraceTimeline(
    trace: List<AgentEvent>,
    limited: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (trace.isEmpty() && !limited) return
    val exterior = if (compact) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    Card(modifier = modifier.fillMaxWidth().then(exterior)) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            trace.takeLast(8).forEach { evento ->
                val texto = etiqueta(evento)
                if (texto != null) {
                    Text(texto, style = MaterialTheme.typography.bodySmall)
                }
                val detalle = evento.detail
                if (evento.kind == AgentEventKind.OBSERVATION && evento.isError &&
                    !detalle.isNullOrBlank()
                ) {
                    Text(detalle.take(160), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (limited) {
                Text(stringResource(R.string.agent_limit_reached), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun etiqueta(evento: AgentEvent): String? = when (evento.kind) {
    AgentEventKind.THINKING -> stringResource(R.string.agent_thinking)
    AgentEventKind.TOOL -> stringResource(R.string.agent_tool_call, evento.name.orEmpty())
    // Solo se muestra la observación cuando es un error o un rechazo; el resultado correcto ya es
    // el texto de la burbuja y no necesita etiqueta.
    AgentEventKind.OBSERVATION -> if (evento.isError) stringResource(R.string.agent_observation) else null
    AgentEventKind.REJECTED -> stringResource(R.string.agent_rejected)
    // ANSWER no se etiqueta: la respuesta es el contenido de la burbuja, encima van solo los pasos.
    AgentEventKind.ANSWER, AgentEventKind.STEP, AgentEventKind.LIMIT_REACHED -> null
}
