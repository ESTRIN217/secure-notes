package com.estrin217.editormarkup.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estrin217.editormarkup.R
import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.editormarkup.ui.theme.JetBrainsMono
import com.estrin217.tema.components.badgeShape

/** Ancho mínimo de ventana en dp a partir del cual la barra de estado muestra las lecturas secundarias. */
internal const val STATUS_BAR_EXPANDED_MIN_WIDTH_DP = 600

internal enum class StatusBarLayout { COMPACT, EXPANDED }

/** Decisión pura compacto/expandido de la barra de estado (spec 085, RF-998). */
internal fun statusBarLayoutFor(screenWidthDp: Int): StatusBarLayout =
    if (screenWidthDp < STATUS_BAR_EXPANDED_MIN_WIDTH_DP) StatusBarLayout.COMPACT else StatusBarLayout.EXPANDED

/**
 * Barra de estado del editor Markup con el lenguaje de Material 3 Expressive (spec 085).
 *
 * Usa solo roles semánticos de `MaterialTheme`; el lienzo de código conserva su paleta de sintaxis.
 * En compacto muestra cursor, lenguaje y zoom; en expandido añade el número de líneas y el valor del
 * tamaño de fuente.
 */
@Composable
fun MarkupEditorStatusBar(
    cursorLine: Int,
    cursorCol: Int,
    totalLines: Int,
    language: SupportedLanguage,
    fontSizeSp: Float,
    onLanguageClick: () -> Unit,
    onDecreaseFontSize: () -> Unit,
    onIncreaseFontSize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expanded = statusBarLayoutFor(LocalConfiguration.current.screenWidthDp) == StatusBarLayout.EXPANDED
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = stringResource(R.string.status_cursor, cursorLine, cursorCol),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMono,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (expanded) {
                    Text(
                        text = stringResource(R.string.status_lines, totalLines),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AssistChip(
                    onClick = onLanguageClick,
                    label = {
                        Text(
                            text = language.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    shape = badgeShape,
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    border = null,
                    modifier = Modifier.testTag("status_lang_badge")
                )
                IconButton(
                    onClick = onDecreaseFontSize,
                    modifier = Modifier.testTag("zoom_out_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomOut,
                        contentDescription = stringResource(R.string.zoom_out),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (expanded) {
                    Text(
                        text = stringResource(R.string.status_font_size, fontSizeSp.toInt()),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMono,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onIncreaseFontSize,
                    modifier = Modifier.testTag("zoom_in_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = stringResource(R.string.zoom_in),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
