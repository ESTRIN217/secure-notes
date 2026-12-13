package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.settings.groupedCardShape
import com.example.util.RichTextParser
import kotlinx.coroutines.flow.drop

/**
 * Bloque desplegable editable. Los dos campos usan [TextFieldState]; el contenido enriquecido
 * oculta sus etiquetas con una [OutputTransformation] que aplica las ediciones del parser
 * (enmienda 061a).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun EditableCollapsibleBlock(
    summary: String,
    content: String,
    onChange: (summary: String, content: String) -> Unit,
    onSplitSummary: ((before: String, after: String) -> Unit)? = null,
    onFocusChange: (Boolean) -> Unit = {},
    onCursorChange: (Int) -> Unit = {},
    onMoveToPreviousBlock: () -> Unit = {},
    onMoveToNextBlock: () -> Unit = {},
    onConvertToText: () -> Unit = {},
    modifier: Modifier = Modifier,
    requestFocus: Boolean = false,
    onFocusRequested: () -> Unit = {},
    textUndoController: TextFieldUndoController? = null,
    shape: RoundedCornerShape = groupedCardShape(0, 1)
) {
    var expanded by remember { mutableStateOf(false) }
    val summaryState = rememberTextFieldState(summary, TextRange(summary.length))
    val contentState = rememberTextFieldState(content, TextRange(content.length))
    var isSummaryFocused by remember { mutableStateOf(false) }
    var isContentFocused by remember { mutableStateOf(false) }
    val summaryFocusRequester = remember { FocusRequester() }
    val latestSummary by rememberUpdatedState(summary)
    val latestContent by rememberUpdatedState(content)

    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            summaryFocusRequester.requestFocus()
            onFocusRequested()
        }
    }

    LaunchedEffect(summary) {
        if (!isSummaryFocused && summary != summaryState.text.toString()) {
            summaryState.setTextAndPlaceCursorAtEnd(summary)
        }
    }
    LaunchedEffect(content) {
        if (!isContentFocused && content != contentState.text.toString()) {
            contentState.setTextAndPlaceCursorAtEnd(content)
        }
    }

    // Puente de cambios: solo avisa cuando el texto no viene de las props (sincronización externa).
    LaunchedEffect(summaryState, contentState) {
        snapshotFlow { summaryState.text.toString() to contentState.text.toString() }
            .collect { (newSummary, newContent) ->
                if (newSummary != latestSummary || newContent != latestContent) {
                    onChange(newSummary, newContent)
                }
            }
    }
    LaunchedEffect(summaryState) {
        snapshotFlow { summaryState.selection.start }.drop(1).collect { onCursorChange(it) }
    }
    LaunchedEffect(contentState) {
        snapshotFlow { contentState.selection.start }.drop(1).collect { onCursorChange(it) }
    }

    // Corte del resumen al pegar texto con salto de línea (antes vivía en onValueChange).
    LaunchedEffect(summaryState) {
        var previous = summaryState.text.toString()
        snapshotFlow { summaryState.text.toString() }.collect { newText ->
            val split = onSplitSummary
            val diffStart = previous.commonPrefixWith(newText).length
            val cuts = isSummaryFocused && split != null && newText.length > previous.length &&
                diffStart < newText.length && newText[diffStart] == '\n'
            if (cuts) {
                val before = newText.substring(0, diffStart)
                val after = newText.substring(diffStart + 1)
                summaryState.edit {
                    replace(0, length, before)
                    selection = TextRange(before.length)
                }
                onCursorChange(before.length)
                onFocusChange(true)
                split(before, after)
                previous = before
            } else {
                previous = newText
            }
        }
    }

    val contentOutputTransformation = remember {
        OutputTransformation {
            val parsed = RichTextParser.parseWithMapping(asCharSequence().toString(), hideTags = true)
            // En orden inverso, cada edición conserva las coordenadas de las anteriores.
            parsed.edits.asReversed().forEach { edit ->
                replace(edit.range.first, edit.range.last + 1, edit.replacement)
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 18.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = stringResource(if (expanded) R.string.cd_collapse else R.string.cd_expand),
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(if (expanded) 180f else 0f),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    state = summaryState,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(summaryFocusRequester)
                        .undoRedoKeys(summaryState)
                        .onFocusChanged { focusState ->
                            isSummaryFocused = focusState.isFocused
                            onFocusChange(isSummaryFocused || isContentFocused)
                            if (focusState.isFocused) {
                                textUndoController?.attach(summaryState.undoState)
                                onCursorChange(summaryState.selection.start)
                            } else {
                                textUndoController?.detach(summaryState.undoState)
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                            val text = summaryState.text
                            val cursor = summaryState.selection
                            when (event.key) {
                                Key.Backspace, Key.Delete -> {
                                    if (text.isEmpty()) {
                                        onConvertToText()
                                        true
                                    } else false
                                }
                                Key.Enter -> {
                                    if (onSplitSummary != null) {
                                        val before = text.substring(0, cursor.start)
                                        val after = text.substring(cursor.start)
                                        summaryState.edit {
                                            replace(0, length, before)
                                            selection = TextRange(before.length)
                                        }
                                        onSplitSummary(before, after)
                                        true
                                    } else false
                                }
                                Key.DirectionUp -> {
                                    if (cursor.start == 0 && cursor.end == 0) {
                                        onMoveToPreviousBlock()
                                        true
                                    } else false
                                }
                                Key.DirectionDown -> {
                                    val len = text.length
                                    if (cursor.start == len && cursor.end == len) {
                                        onMoveToNextBlock()
                                        true
                                    } else false
                                }
                                else -> false
                            }
                        },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                BasicTextField(
                    state = contentState,
                    outputTransformation = contentOutputTransformation,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 56.dp, end = 18.dp, top = 2.dp, bottom = 14.dp)
                        .undoRedoKeys(contentState)
                        .onFocusChanged { focusState ->
                            isContentFocused = focusState.isFocused
                            onFocusChange(isSummaryFocused || isContentFocused)
                            if (focusState.isFocused) {
                                textUndoController?.attach(contentState.undoState)
                                onCursorChange(contentState.selection.start)
                            } else {
                                textUndoController?.detach(contentState.undoState)
                            }
                        }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                            val sel = contentState.selection
                            if (!sel.collapsed) return@onPreviewKeyEvent false
                            val p = sel.start
                            val text = contentState.text.toString()
                            val len = text.length
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    if (p > 0) {
                                        val target = RichTextParser.parseWithMapping(text, hideTags = true).previousVisibleOffset(p)
                                        if (target != p - 1) {
                                            contentState.edit { selection = TextRange(target) }
                                            onCursorChange(target)
                                            true
                                        } else false
                                    } else false
                                }
                                Key.DirectionRight -> {
                                    if (p < len) {
                                        val target = RichTextParser.parseWithMapping(text, hideTags = true).nextVisibleOffset(p)
                                        if (target != p + 1) {
                                            contentState.edit { selection = TextRange(target) }
                                            onCursorChange(target)
                                            true
                                        } else false
                                    } else false
                                }
                                Key.Backspace -> {
                                    if (p > 0) {
                                        val target = RichTextParser.parseWithMapping(text, hideTags = true).previousVisibleOffset(p)
                                        if (target != p - 1) {
                                            contentState.edit { selection = TextRange(target) }
                                            onCursorChange(target)
                                            true
                                        } else false
                                    } else false
                                }
                                Key.Delete -> {
                                    if (p < len) {
                                        val target = RichTextParser.parseWithMapping(text, hideTags = true).nextVisibleOffset(p)
                                        if (target != p + 1) {
                                            contentState.edit { selection = TextRange(target) }
                                            onCursorChange(target)
                                            true
                                        } else false
                                    } else false
                                }
                                else -> false
                            }
                        },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }
    }
}

/**
 * Deshacer y rehacer con teclado físico: el mapeo de teclas de Android no trae estos atajos y el
 * campo con estado no los cablea por sí solo (RF-628).
 */
private fun Modifier.undoRedoKeys(state: TextFieldState): Modifier = onPreviewKeyEvent { event ->
    if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) return@onPreviewKeyEvent false
    when (event.key) {
        Key.Z -> {
            if (event.isShiftPressed) state.undoState.redo() else state.undoState.undo()
            true
        }
        Key.Y -> {
            state.undoState.redo()
            true
        }
        else -> false
    }
}
