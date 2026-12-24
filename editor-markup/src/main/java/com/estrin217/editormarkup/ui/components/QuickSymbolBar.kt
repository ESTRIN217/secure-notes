package com.estrin217.editormarkup.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardTab
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.estrin217.editormarkup.R
import com.estrin217.editormarkup.ui.theme.JetBrainsMono

/**
 * Barra de símbolos rápidos del editor Markup con el lenguaje de Material 3 Expressive (spec 085).
 *
 * Ya no recibe ni usa la paleta de sintaxis: es chrome y sigue los roles semánticos del tema. Las
 * acciones son chips tonales y los símbolos son teclas compactas dentro de una fila desplazable.
 */
@Composable
fun QuickSymbolBar(
    onInsertSymbol: (String) -> Unit,
    onInsertIndent: () -> Unit,
    onToggleComment: () -> Unit,
    onDuplicateLine: () -> Unit,
    onDeleteLine: () -> Unit,
    modifier: Modifier = Modifier
) {
    val symbols = listOf(
        "{", "}", "[", "]", "(", ")",
        "\"", "'", ":", "=", ";", "$",
        "/", "\\", "_", "-", "#", "!",
        "&", "|", "<", ">", "%", "*",
        "@", "~", "`", "^", "?"
    )

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SymbolActionChip(
                label = stringResource(R.string.qsb_tab),
                icon = Icons.AutoMirrored.Filled.KeyboardTab,
                onClick = onInsertIndent,
                testTag = "symbol_tab"
            )
            SymbolActionChip(
                label = stringResource(R.string.qsb_comment),
                icon = Icons.Default.Comment,
                onClick = onToggleComment,
                testTag = "action_toggle_comment"
            )
            SymbolActionChip(
                label = stringResource(R.string.qsb_duplicate),
                icon = Icons.Default.ContentCopy,
                onClick = onDuplicateLine,
                testTag = "action_duplicate_line"
            )
            SymbolActionChip(
                label = stringResource(R.string.qsb_delete_line),
                icon = Icons.Default.Delete,
                onClick = onDeleteLine,
                testTag = "action_delete_line"
            )
            symbols.forEach { symbol ->
                SymbolKeyChip(
                    symbol = symbol,
                    onClick = { onInsertSymbol(symbol) }
                )
            }
        }
    }
}

@Composable
private fun SymbolActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        shape = MaterialTheme.shapes.small,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        border = null,
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun SymbolKeyChip(
    symbol: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag("symbol_key_$symbol")
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = symbol,
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMono,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
