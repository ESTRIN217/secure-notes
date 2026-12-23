package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.estrin217.tema.components.SettingsGroupedCard
import com.estrin217.tema.components.SettingsTextField

/** Paleta fija de etiquetas: una sola fuente para crear y editar (enmienda 053b). */
internal val TAG_COLORS = listOf("#42A5F5", "#66BB6A", "#EC407A", "#AB47BC", "#FFA726", "#26A69A")

/** Campo de nombre de etiqueta con la superficie redondeada del lenguaje. */
@Composable
internal fun TagNameField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsTextField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(R.string.tag_name_hint),
        modifier = modifier
    )
}

/** Selector de color en una tarjeta agrupada, con el anillo de la opción activa. */
@Composable
internal fun TagColorPicker(
    selectedColor: String,
    onColorSelected: (String) -> Unit
) {
    SettingsGroupedCard(index = 0, count = 1) {
        Text(
            text = stringResource(R.string.label_select_color),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TAG_COLORS.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(color)))
                        .border(
                            width = if (selectedColor == color) 3.dp else 0.dp,
                            color = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape
                        )
                        .clickable { onColorSelected(color) }
                )
            }
        }
    }
}
