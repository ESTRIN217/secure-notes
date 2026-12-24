package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.SettingsSelectionRow
import com.example.ui.settings.SettingsSwitchRow
import com.estrin217.tema.components.groupedCardShape

data class BlockSheetAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    val danger: Boolean = false,
    val toggle: Boolean? = null,
    /** Opción exclusiva (p. ej. velocidad de audio): se pinta como fila de selección. */
    val selected: Boolean? = null,
    // Agrupa visualmente las acciones de una hoja larga (p. ej. tabla: tamaño /
    // cabecera / filas / columnas / bloque) sin partir la lista en varias hojas.
    val dividerBefore: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockOptionsSheet(
    title: String,
    actions: List<BlockSheetAction>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    contentAfterActions: @Composable ColumnScope.() -> Unit = {}
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )

            groupByDivider(actions) { it.dividerBefore }.forEachIndexed { groupIndex, group ->
                if (groupIndex > 0) Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    group.forEachIndexed { index, action ->
                        BlockSheetRow(action, groupedCardShape(index, group.size))
                    }
                }
            }

            contentAfterActions()
        }
    }
}

/**
 * Una acción con el lenguaje de ajustes: selección exclusiva, interruptor o acción.
 *
 * Las tres filas son las compartidas de `ui/settings`: la semántica (radio, interruptor,
 * pulsación) y el aspecto salen de un solo sitio (spec 069).
 */
@Composable
private fun BlockSheetRow(action: BlockSheetAction, shape: RoundedCornerShape) {
    when {
        action.selected != null -> SettingsSelectionRow(
            title = action.label,
            selected = action.selected,
            onClick = action.onClick,
            shape = shape,
            icon = action.icon
        )
        action.toggle != null -> SettingsSwitchRow(
            title = action.label,
            checked = action.toggle,
            onCheckedChange = { action.onClick() },
            shape = shape,
            icon = action.icon,
            enabled = action.enabled
        )
        else -> SettingsActionRow(
            title = action.label,
            onClick = action.onClick,
            shape = shape,
            icon = action.icon,
            iconTint = if (action.danger) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
            titleColor = if (action.danger) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
            enabled = action.enabled,
            // Ninguna acción de la hoja navega a otra pantalla: la flecha prometería algo que no pasa.
            trailingArrow = false
        )
    }
}
