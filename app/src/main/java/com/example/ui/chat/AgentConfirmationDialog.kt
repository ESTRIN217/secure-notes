package com.example.ui.chat

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.agent.AGENT_EDIT_TOOL
import com.example.data.ai.agent.AgentConfirmation

/**
 * Aprobación de una escritura del agente (spec 051, RF-431, RNF-249). Es un diálogo modal: la
 * escritura no ocurre hasta que el usuario pulsa «Aprobar»; cerrar por fuera o pulsar «Rechazar»
 * equivale a rechazar. Solo muestra el resumen calculado por la pieza pura.
 */
@Composable
fun AgentConfirmationDialog(
    confirmation: AgentConfirmation,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onReject,
        confirmButton = {
            TextButton(onClick = onApprove, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.agent_confirm_approve))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onReject, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.agent_confirm_reject))
            }
        },
        title = {
            Text(
                stringResource(
                    if (confirmation.name == AGENT_EDIT_TOOL) {
                        R.string.agent_confirm_title_edit
                    } else {
                        R.string.agent_confirm_title
                    }
                ),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(confirmation.summary, style = MaterialTheme.typography.bodyMedium)
        }
    )
}
