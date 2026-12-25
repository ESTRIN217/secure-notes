package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.groupedCardShape

/**
 * Hoja modal de «Usar con la IA» del diálogo More del editor (spec 095).
 *
 * Solo ofrece las dos opciones aprobadas: instrucciones para el agente (System Prompt) o
 * instrucción de la IA para reuniones (nota de formato). La confirmación de reemplazo se pinta
 * en la pantalla, no aquí.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UseWithAiSheet(
    onUseAsAgentInstructions: () -> Unit,
    onUseAsMeetingInstructions: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.use_with_ai_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close)
                    )
                }
            }

            SettingsActionRow(
                title = stringResource(R.string.use_with_ai_agent),
                subtitle = stringResource(R.string.use_with_ai_agent_desc),
                icon = Icons.Default.AutoAwesome,
                shape = groupedCardShape(0, 2),
                modifier = Modifier.testTag("use_with_ai_agent_btn"),
                onClick = onUseAsAgentInstructions
            )
            SettingsActionRow(
                title = stringResource(R.string.use_with_ai_meeting),
                subtitle = stringResource(R.string.use_with_ai_meeting_desc),
                icon = Icons.Default.Groups,
                shape = groupedCardShape(1, 2),
                modifier = Modifier.testTag("use_with_ai_meeting_btn"),
                onClick = onUseAsMeetingInstructions
            )
        }
    }
}
