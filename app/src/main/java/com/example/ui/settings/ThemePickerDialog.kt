package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.estrin217.tema.AppTheme
import com.estrin217.tema.AppThemes
import com.example.R
import com.example.data.theme.visibleThemes
import com.example.ui.theme.labelRes
import com.estrin217.tema.components.badgeShape

/**
 * El selector de tema de Ajustes (spec 025, RF-169; spec 111).
 *
 * Tiene la misma forma que tenía el selector del editor —una fila por tema, con dos muestras de color, el nombre
 * y la marca de activo—, y está aquí porque el del editor ya no puede estar: el editor no puede cambiar el tema
 * (RF-166), así que un selector suyo habría guardado algo que el resto de la app no sabe.
 *
 * Cada fila se pinta con los colores del propio tema, no con los del tema activo, que es lo que la convierte en
 * una vista previa. El adaptativo usa el lado que corresponde a [previewDark]. El dinámico no tiene colores
 * propios, así que su fila se pinta con el Material de la pantalla —y con un `surfaceContainerHigh` neutro en
 * vez del fondo del tema—; además solo se ofrece si [supportsDynamicColors] es verdadero.
 */
@Composable
fun ThemePickerDialog(
    currentTheme: AppTheme,
    supportsDynamicColors: Boolean,
    previewDark: Boolean,
    onDismiss: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.theme_picker_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleThemes(supportsDynamicColors).forEach { theme ->
                    ThemeRow(
                        theme = theme,
                        selected = theme.id == currentTheme.id,
                        previewDark = previewDark,
                        onClick = {
                            onSelectTheme(theme)
                            onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

/** Una fila del selector: dos muestras de la paleta, el nombre y la marca de activo. */
@Composable
private fun ThemeRow(
    theme: AppTheme,
    selected: Boolean,
    previewDark: Boolean,
    onClick: () -> Unit,
) {
    val name = stringResource(labelRes(theme))
    val description = stringResource(R.string.theme_active_cd)
    val scheme = AppThemes.schemeFor(theme, previewDark)

    Surface(
        shape = badgeShape,
        color = fondoDelTema(scheme),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = if (selected) {
                    Modifier.semantics { contentDescription = "$name, $description" }
                } else {
                    Modifier
                },
            ) {
                Muestra(color = acentoPrimario(scheme))
                Spacer(modifier = Modifier.width(8.dp))
                Muestra(color = acentoSecundario(scheme))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textoDelTema(scheme),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = acentoSecundario(scheme),
                )
            }
        }
    }
}

/** El fondo de la fila: el del tema, o el de la pantalla si el tema no tiene colores. */
@Composable
private fun fondoDelTema(scheme: ColorScheme?): Color = scheme?.surface
    ?: MaterialTheme.colorScheme.surfaceContainerHigh

/** El texto de la fila: el del tema, o el del tema Material si el tema no tiene colores. */
@Composable
private fun textoDelTema(scheme: ColorScheme?): Color = scheme?.onSurface
    ?: MaterialTheme.colorScheme.onSurface

/** La primera muestra: el color primario del tema. */
@Composable
private fun acentoPrimario(scheme: ColorScheme?): Color = scheme?.primary
    ?: MaterialTheme.colorScheme.primary

/** La segunda muestra: el color secundario del tema. */
@Composable
private fun acentoSecundario(scheme: ColorScheme?): Color = scheme?.secondary
    ?: MaterialTheme.colorScheme.secondary

@Composable
private fun Muestra(color: Color) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color),
    )
}