package com.estrin217.editormarkup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.estrin217.editormarkup.R
import com.estrin217.editormarkup.ui.ViewMode
import com.estrin217.tema.components.SettingsSearchBar

/** Ancho mínimo de ventana en dp a partir del cual la barra lleva búsqueda en línea y deshacer/rehacer. */
internal const val TOP_BAR_EXPANDED_MIN_WIDTH_DP = 600

internal enum class TopBarLayout { COMPACT, EXPANDED }

/** Decisión pura compacto/expandido (spec 084, RF-984/RF-985). */
internal fun topBarLayoutFor(screenWidthDp: Int): TopBarLayout =
    if (screenWidthDp < TOP_BAR_EXPANDED_MIN_WIDTH_DP) TopBarLayout.COMPACT else TopBarLayout.EXPANDED

/**
 * Barra superior del editor Markup con el lenguaje de Material 3 Expressive (spec 084).
 *
 * La chrome usa los roles semánticos de `MaterialTheme`; el lienzo de código conserva su paleta de
 * sintaxis. En compacto la búsqueda es un icono y Deshacer/Rehacer viven en el menú; en expandido se
 * muestran en línea junto a la píldora compartida de búsqueda.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarkupEditorTopBar(
    currentFileName: String?,
    isSearchVisible: Boolean,
    searchQuery: String,
    viewMode: ViewMode,
    availableModes: List<ViewMode>,
    canUndo: Boolean,
    canRedo: Boolean,
    isCurrentModified: Boolean,
    onOpenFiles: () -> Unit,
    onToggleSearch: () -> Unit,
    onSelectMode: (ViewMode) -> Unit,
    onToggleEdit: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    showOverflowMenu: Boolean,
    onOverflowMenuChange: (Boolean) -> Unit,
    overflowContent: @Composable ColumnScope.() -> Unit
) {
    val layout = topBarLayoutFor(LocalConfiguration.current.screenWidthDp)
    val isCompact = layout == TopBarLayout.COMPACT
    val searchLabel = when {
        isSearchVisible && searchQuery.isNotBlank() -> stringResource(R.string.topbar_search_query, searchQuery)
        currentFileName != null -> stringResource(R.string.topbar_search_file, currentFileName)
        else -> stringResource(R.string.topbar_search_command)
    }

    TopAppBar(
        windowInsets = WindowInsets(0),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isCompact) {
                    CompactSearchTrigger(isSearchVisible = isSearchVisible, label = searchLabel, onClick = onToggleSearch)
                }
                if (currentFileName != null) {
                    Text(
                        text = currentFileName,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!isCompact) {
                    if (currentFileName != null) Spacer(modifier = Modifier.width(12.dp))
                    SettingsSearchBar(
                        query = "",
                        onQueryChange = {},
                        placeholder = searchLabel,
                        clearContentDescription = stringResource(R.string.cd_clear),
                        onClick = onToggleSearch,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("topbar_command_center")
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(
                onClick = onOpenFiles,
                modifier = Modifier.testTag("appbar_files_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = stringResource(R.string.cd_view_files),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        actions = {
            ModeSelector(
                mode = viewMode,
                availableModes = availableModes,
                onSelect = onSelectMode,
                onToggleEdit = onToggleEdit
            )
            if (!isCompact) {
                Spacer(modifier = Modifier.width(2.dp))
                IconButton(
                    onClick = onUndo,
                    enabled = canUndo,
                    modifier = Modifier.testTag("appbar_undo_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = stringResource(R.string.cd_undo)
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = canRedo,
                    modifier = Modifier.testTag("appbar_redo_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Redo,
                        contentDescription = stringResource(R.string.cd_redo)
                    )
                }
            }
            SaveAction(
                isCurrentModified = isCurrentModified,
                onSave = onSave
            )
            OverflowAction(
                isCompact = isCompact,
                canUndo = canUndo,
                canRedo = canRedo,
                showMenu = showOverflowMenu,
                onShowMenuChange = onOverflowMenuChange,
                onUndo = onUndo,
                onRedo = onRedo,
                overflowContent = overflowContent
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            actionIconContentColor = MaterialTheme.colorScheme.onSurface
        )
    )
}

@Composable
private fun CompactSearchTrigger(
    isSearchVisible: Boolean,
    label: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag("topbar_command_center")
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = label,
            tint = if (isSearchVisible) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun SaveAction(
    isCurrentModified: Boolean,
    onSave: () -> Unit
) {
    val contentColor = if (isCurrentModified) {
        MaterialTheme.colorScheme.primary
    } else {
        LocalContentColor.current
    }
    IconButton(
        onClick = onSave,
        modifier = Modifier.testTag("appbar_save_btn")
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = Icons.Default.Save,
                contentDescription = stringResource(R.string.save),
                tint = contentColor
            )
            if (isCurrentModified) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun OverflowAction(
    isCompact: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    showMenu: Boolean,
    onShowMenuChange: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    overflowContent: @Composable ColumnScope.() -> Unit
) {
    Box {
        IconButton(
            onClick = { onShowMenuChange(true) },
            modifier = Modifier.testTag("appbar_overflow_btn")
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options)
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { onShowMenuChange(false) }
        ) {
            if (isCompact) {
                CompactHistoryItems(
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    closeMenu = { onShowMenuChange(false) }
                )
                HorizontalDivider()
            }
            overflowContent()
        }
    }
}

@Composable
private fun CompactHistoryItems(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    closeMenu: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.cd_undo)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = null
            )
        },
        enabled = canUndo,
        onClick = {
            closeMenu()
            onUndo()
        },
        modifier = Modifier.testTag("menu_undo")
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.cd_redo)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Redo,
                contentDescription = null
            )
        },
        enabled = canRedo,
        onClick = {
            closeMenu()
            onRedo()
        },
        modifier = Modifier.testTag("menu_redo")
    )
}

@Composable
private fun ModeSelector(
    mode: ViewMode,
    availableModes: List<ViewMode>,
    onSelect: (ViewMode) -> Unit,
    onToggleEdit: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilledTonalButton(
            onClick = {
                if (availableModes.size <= 2) {
                    onToggleEdit()
                } else {
                    expanded = true
                }
            },
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.testTag("toggle_mode_chip")
        ) {
            Icon(
                imageVector = mode.icon(),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = mode.label(),
                style = MaterialTheme.typography.labelLargeEmphasized
            )
            if (availableModes.size > 2) {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            availableModes.forEach { candidate ->
                DropdownMenuItem(
                    text = { Text(candidate.label()) },
                    leadingIcon = { Icon(candidate.icon(), contentDescription = null) },
                    onClick = {
                        expanded = false
                        onSelect(candidate)
                    },
                    modifier = Modifier.testTag("mode_item_${candidate.name}")
                )
            }
        }
    }
}

/** El texto del modo sale de `strings.xml`; aquí solo se decide cuál de los cuatro. */
@Composable
private fun ViewMode.label(): String = stringResource(
    when (this) {
        ViewMode.EDIT -> R.string.mode_edit
        ViewMode.VIEW -> R.string.mode_view
        ViewMode.SPLIT -> R.string.mode_split
        ViewMode.PREVIEW -> R.string.mode_preview
    }
)

@Composable
private fun ViewMode.icon(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    ViewMode.EDIT -> Icons.Default.Edit
    ViewMode.VIEW -> Icons.Default.Visibility
    ViewMode.SPLIT -> Icons.Default.VerticalSplit
    ViewMode.PREVIEW -> Icons.Default.Visibility
}
