package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.ReasoningEffort
import com.estrin217.tema.components.SettingsSelectionRow
import com.estrin217.tema.components.groupedCardShape

/**
 * Hoja «Reasoning effort» del chat (spec 033, RF-215/RF-217): seis opciones en orden
 * Default → Max; la seleccionada lleva una marca y su subtítulo lleva el tope.
 *
 * Es **dueña de su hoja** (patrón `AttachmentAiSheet`): la monta el campo de entrada con
 * todo por parámetros —esfuerzo actual, pref de tokens y callbacks—, sin ViewModel.
 * El modo compacto de presentación se decide fuera (pantalla/menú por ancho), no aquí.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReasoningEffortSheet(
    current: ReasoningEffort,
    maxTokensPref: Int,
    onSelect: (ReasoningEffort) -> Unit,
    onDismiss: () -> Unit
) {
    val options = ReasoningEffort.entries
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.chat_effort_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { index, option ->
                    SettingsSelectionRow(
                        title = stringResource(effortLabelKey(option)),
                        subtitle = effortSubtitle(option, maxTokensPref),
                        selected = option == current,
                        onClick = {
                            onSelect(option)
                            onDismiss()
                        },
                        shape = groupedCardShape(index, options.size)
                    )
                }
            }
        }
    }
}

/** Etiqueta corta del esfuerzo (también usada por el botón): clave localizada, no literal. */
internal fun effortLabelKey(effort: ReasoningEffort): Int = when (effort) {
    ReasoningEffort.DEFAULT -> R.string.chat_effort_default
    ReasoningEffort.OFF -> R.string.chat_effort_off
    ReasoningEffort.LOW -> R.string.chat_effort_low
    ReasoningEffort.MEDIUM -> R.string.chat_effort_medium
    ReasoningEffort.HIGH -> R.string.chat_effort_high
    ReasoningEffort.MAX -> R.string.chat_effort_max
}

@Composable
private fun effortSubtitle(option: ReasoningEffort, maxTokensPref: Int): String = when (option) {
    ReasoningEffort.DEFAULT -> stringResource(R.string.chat_effort_app_setting, maxTokensPref)
    ReasoningEffort.OFF -> stringResource(R.string.chat_effort_off_desc, maxTokensPref)
    ReasoningEffort.LOW -> stringResource(R.string.chat_effort_tokens, 512)
    ReasoningEffort.MEDIUM -> stringResource(R.string.chat_effort_tokens, 2048)
    ReasoningEffort.HIGH -> stringResource(R.string.chat_effort_tokens, 8192)
    ReasoningEffort.MAX -> stringResource(R.string.chat_effort_unlimited)
}
