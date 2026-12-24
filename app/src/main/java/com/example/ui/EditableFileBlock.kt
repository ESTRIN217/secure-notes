package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.settings.controlShape
import com.estrin217.tema.components.groupedCardShape
import com.example.util.JsonColorizer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.estrin217.tema.components.rememberSyncedTextFieldState

@Composable
fun EditableFileBlock(
    name: String,
    path: String,
    caption: String,
    color: String?,
    isActive: Boolean,
    onActivate: () -> Unit,
    onOpen: () -> Unit,
    onCaptionChange: (String) -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit,
    onRename: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onInsertBelow: () -> Unit = {},
    onDuplicate: () -> Unit = {},
    onMoveTo: () -> Unit = {},
    showCaption: Boolean = false,
    onShowCaptionChange: (Boolean) -> Unit = {},
    shape: RoundedCornerShape = groupedCardShape(0, 1),
    modifier: Modifier = Modifier
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    var showColorDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    val cardColor = JsonColorizer.parseColor(color)
    val iconContainer by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primaryContainer
                      else Color.Transparent,
        label = "fileIconContainer"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = cardColor ?: MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (path.isBlank()) onReplace() else onOpen() }
                    .padding(horizontal = 18.dp, vertical = 6.dp)
            ) {
                if (path.isBlank()) {
                    FilePlaceholder()
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(controlShape)
                                .background(iconContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = fileIconForName(name),
                                contentDescription = stringResource(R.string.block_file_open),
                                tint = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer
                                       else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = name.substringAfterLast('.', "").uppercase()
                                    .ifBlank { stringResource(R.string.block_file_open) },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                onActivate()
                                showMoreMenu = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.cd_block_more),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (showCaption) {
                EditableFileCaption(
                    caption = caption,
                    isActive = isActive,
                    onActivate = onActivate,
                    onCaptionChange = onCaptionChange,
                    onDelete = onDelete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 14.dp)
                )
            }
        }
    }

    if (showMoreMenu) {
        BlockOptionsSheet(
            title = stringResource(R.string.block_file),
            onDismiss = { showMoreMenu = false },
            actions = listOf(
                BlockSheetAction(
                    label = stringResource(R.string.block_file_color),
                    icon = Icons.Default.Palette,
                    onClick = {
                        showMoreMenu = false
                        showColorDialog = true
                    }
                ),
                BlockSheetAction(
                    label = stringResource(R.string.block_insert_below),
                    icon = Icons.Default.ArrowDownward,
                    onClick = {
                        showMoreMenu = false
                        onInsertBelow()
                    }
                ),
                BlockSheetAction(
                    label = stringResource(R.string.block_file_replace),
                    icon = Icons.Default.Edit,
                    onClick = {
                        showMoreMenu = false
                        onReplace()
                    }
                ),
                BlockSheetAction(
                    label = stringResource(R.string.block_file_description),
                    icon = Icons.Default.Description,
                    toggle = showCaption,
                    onClick = {
                        showMoreMenu = false
                        onShowCaptionChange(!showCaption)
                    }
                ),
                BlockSheetAction(
                    label = stringResource(R.string.block_file_rename),
                    icon = Icons.Default.DriveFileRenameOutline,
                    onClick = {
                        showMoreMenu = false
                        showRenameDialog = true
                    }
                ),
                BlockSheetAction(
                    label = stringResource(R.string.block_duplicate),
                    icon = Icons.Default.ContentCopy,
                    onClick = {
                        showMoreMenu = false
                        onDuplicate()
                    }
                ),
                BlockSheetAction(
                    label = stringResource(R.string.block_move_to),
                    icon = Icons.AutoMirrored.Filled.DriveFileMove,
                    onClick = {
                        showMoreMenu = false
                        onMoveTo()
                    }
                ),
                BlockSheetAction(
                    label = stringResource(R.string.btn_delete),
                    icon = Icons.Default.Delete,
                    danger = true,
                    onClick = {
                        showMoreMenu = false
                        onDelete()
                    }
                )
            )
        )
    }

    if (showColorDialog) {
        ColorSelectionDialog(
            title = stringResource(R.string.block_file_color),
            onDismiss = { showColorDialog = false },
            onColorSelected = { hex ->
                showColorDialog = false
                onColorChange(hex)
            }
        )
    }

    if (showRenameDialog) {
        var nameInput by remember { mutableStateOf(name) }
        val nameState = rememberSyncedTextFieldState(nameInput) { nameInput = it }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text(stringResource(R.string.block_file_rename_title)) },
            text = {
                OutlinedTextField(
                    state = nameState,
                    lineLimits = TextFieldLineLimits.SingleLine
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRenameDialog = false
                        val currentName = nameState.text.toString()
                        onRename(currentName.trim().ifEmpty { name })
                    }
                ) {
                    Text(stringResource(R.string.block_file_rename))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.color_cancel))
                }
            }
        )
    }
}

@Composable
private fun FilePlaceholder() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Default.AttachFile,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = stringResource(R.string.block_file_choose),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EditableFileCaption(
    caption: String,
    isActive: Boolean,
    onActivate: () -> Unit,
    onCaptionChange: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val captionState = rememberTextFieldState(caption)
    var isFocused by remember { mutableStateOf(false) }
    val latestCaption by rememberUpdatedState(caption)

    LaunchedEffect(isActive) {
        if (!isActive) isFocused = false
    }

    LaunchedEffect(caption) {
        if (!isFocused && caption != captionState.text.toString()) {
            captionState.setTextAndPlaceCursorAtEnd(caption)
        }
    }

    // Puente de cambios: solo avisa cuando el texto no viene de la sincronización externa.
    LaunchedEffect(captionState) {
        snapshotFlow { captionState.text.toString() }.collect { newText ->
            if (newText != latestCaption) onCaptionChange(newText)
        }
    }

    val hintColor = if (isActive) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0f)
    }

    Box(modifier = modifier) {
        BasicTextField(
            state = captionState,
            cursorBrush = textCursorBrush(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) onActivate()
                }
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyUp && event.key == Key.Backspace) {
                        if (captionState.text.isEmpty()) {
                            onDelete()
                            true
                        } else false
                    } else false
                },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = if (isActive) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        )
        if (captionState.text.isEmpty()) {
            Text(
                text = stringResource(R.string.block_file_caption_hint),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = hintColor,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }
}
