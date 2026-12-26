package com.estrin217.editormarkup.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.estrin217.editormarkup.R
import com.estrin217.tema.components.SettingsBadge
import com.estrin217.tema.components.SettingsSearchBar
import com.estrin217.tema.components.SettingsTextField

/** Texto del contador de coincidencias de la búsqueda (spec 089, RF-1027). */
internal fun searchMatchLabel(currentMatchIndex: Int, matchCount: Int): String =
    if (matchCount > 0) "${currentMatchIndex + 1}/$matchCount" else "0/0"

/**
 * Barra de buscar y reemplazar del editor Markup (spec 089).
 *
 * Usa las piezas compartidas de `:tema/components` y roles semánticos de `MaterialTheme`; el
 * lienzo de código conserva su paleta de sintaxis. Conserva la apertura animada, el contador de
 * coincidencias y el plegado de la fila de reemplazo.
 */
@Composable
fun SearchReplaceBar(
    isVisible: Boolean,
    searchQuery: String,
    replaceQuery: String,
    matchCount: Int,
    currentMatchIndex: Int,
    onSearchChange: (String) -> Unit,
    onReplaceChange: (String) -> Unit,
    onNextMatch: () -> Unit,
    onPrevMatch: () -> Unit,
    onReplaceSingle: () -> Unit,
    onReplaceAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    searchPlaceholder: String? = null
) {
    var showReplaceRow by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SearchRow(
                    searchQuery = searchQuery,
                    matchCount = matchCount,
                    currentMatchIndex = currentMatchIndex,
                    showReplaceRow = showReplaceRow,
                    searchPlaceholder = searchPlaceholder,
                    onSearchChange = onSearchChange,
                    onNextMatch = onNextMatch,
                    onPrevMatch = onPrevMatch,
                    onToggleReplace = { showReplaceRow = !showReplaceRow },
                    onClose = onClose
                )
                AnimatedVisibility(visible = showReplaceRow) {
                    ReplaceRow(
                        replaceQuery = replaceQuery,
                        matchCount = matchCount,
                        onReplaceChange = onReplaceChange,
                        onReplaceSingle = onReplaceSingle,
                        onReplaceAll = onReplaceAll
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchRow(
    searchQuery: String,
    matchCount: Int,
    currentMatchIndex: Int,
    showReplaceRow: Boolean,
    searchPlaceholder: String?,
    onSearchChange: (String) -> Unit,
    onNextMatch: () -> Unit,
    onPrevMatch: () -> Unit,
    onToggleReplace: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsSearchBar(
            query = searchQuery,
            onQueryChange = onSearchChange,
            placeholder = searchPlaceholder ?: stringResource(R.string.search_hint),
            clearContentDescription = stringResource(R.string.cd_clear),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = KeyboardActionHandler { onNextMatch() },
            modifier = Modifier
                .weight(1f)
                .testTag("search_text_input")
        )
        if (searchQuery.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            SettingsBadge(text = searchMatchLabel(currentMatchIndex, matchCount))
        }
        IconButton(
            onClick = onPrevMatch,
            enabled = matchCount > 0,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.testTag("search_prev_btn")
        ) {
            Icon(
                imageVector = Icons.Default.ArrowUpward,
                contentDescription = stringResource(R.string.cd_match_prev)
            )
        }
        IconButton(
            onClick = onNextMatch,
            enabled = matchCount > 0,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            modifier = Modifier.testTag("search_next_btn")
        ) {
            Icon(
                imageVector = Icons.Default.ArrowDownward,
                contentDescription = stringResource(R.string.cd_match_next)
            )
        }
        IconButton(
            onClick = onToggleReplace,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = if (showReplaceRow) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ),
            modifier = Modifier.testTag("toggle_replace_btn")
        ) {
            Icon(
                imageVector = Icons.Default.FindReplace,
                contentDescription = stringResource(R.string.cd_toggle_replace)
            )
        }
        IconButton(
            onClick = onClose,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.testTag("close_search_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.cd_close_search)
            )
        }
    }
}

@Composable
private fun ReplaceRow(
    replaceQuery: String,
    matchCount: Int,
    onReplaceChange: (String) -> Unit,
    onReplaceSingle: () -> Unit,
    onReplaceAll: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SettingsTextField(
            value = replaceQuery,
            onValueChange = onReplaceChange,
            label = stringResource(R.string.replace_hint),
            modifier = Modifier
                .weight(1f)
                .testTag("replace_text_input")
        )
        OutlinedButton(
            onClick = onReplaceSingle,
            enabled = matchCount > 0,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("replace_single_btn")
        ) {
            Text(stringResource(R.string.replace_one))
        }
        OutlinedButton(
            onClick = onReplaceAll,
            enabled = matchCount > 0,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("replace_all_btn")
        ) {
            Text(stringResource(R.string.replace_all))
        }
    }
}
