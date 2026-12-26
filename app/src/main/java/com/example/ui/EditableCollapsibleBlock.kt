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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TextSegment
import com.example.ui.editor.PendingTextSelectionState
import com.example.ui.editor.TextFieldSlot
import com.estrin217.tema.components.groupedCardShape
import com.example.util.RichTextParser

/**
 * Bloque desplegable editable.
 *
 * Los **dos campos** son [EditableTextBlock], el mismo campo de texto enriquecido que el resto de
 * bloques. El resumen usa tipografía de título y se enruta a la barra con [TextFieldSlot.SUMMARY];
 * el contenido, con el slot por defecto. El corte del resumen con Enter y la navegación entre
 * bloques se delegan al campo compartido (spec 065).
 *
 * El resumen enriquecido viaja en `meta["summaryRich"]` y su proyección plana en
 * `meta["summary"]`; quien lee texto plano no cambia.
 */
@Composable
fun EditableCollapsibleBlock(
    summary: List<TextSegment>,
    content: List<TextSegment>,
    onChange: (summary: List<TextSegment>, content: List<TextSegment>) -> Unit,
    onSplitSummary: ((before: List<TextSegment>, after: List<TextSegment>) -> Unit)? = null,
    onFocusChange: (Boolean) -> Unit = {},
    onCursorChange: (Int) -> Unit = {},
    onSelectionChange: (IntRange) -> Unit = {},
    onMoveToPreviousBlock: () -> Unit = {},
    onMoveToNextBlock: () -> Unit = {},
    onConvertToText: () -> Unit = {},
    modifier: Modifier = Modifier,
    requestFocus: Boolean = false,
    /** La petición de foco llega subiendo: se entra por el último campo (spec 074). */
    fromBelow: Boolean = false,
    isDragging: Boolean = false,
    onFocusRequested: () -> Unit = {},
    textUndoController: TextFieldUndoController? = null,
    pendingInsert: MutableState<String?> = remember { mutableStateOf(null) },
    pendingSelection: MutableState<PendingTextSelectionState> = remember {
        mutableStateOf(PendingTextSelectionState())
    },
    selectionNoteId: Int? = null,
    selectionBlockIndex: Int? = null,
    selectionBlock: DataBlock? = null,
    pendingTypingStyle: TextSegment? = null,
    onUrlClicked: (String, Int) -> Unit = { _, _ -> },
    onEquationClicked: (latex: String, range: IntRange) -> Unit = { _, _ -> },
    onParseResult: ((RichTextParser.ParseResult) -> Unit)? = null,
    onActiveFieldChange: (TextFieldSlot) -> Unit = {},
    shape: RoundedCornerShape = groupedCardShape(0, 1)
) {
    var expanded by remember { mutableStateOf(false) }
    // La búsqueda global puede caer en el contenido de un desplegable cerrado: al pedir la
    // selección en su campo CONTENT se abre para que el campo exista y consuma el rango.
    LaunchedEffect(pendingSelection.value, selectionNoteId, selectionBlockIndex) {
        val pending = pendingSelection.value.pending ?: return@LaunchedEffect
        if (pending.noteId == selectionNoteId &&
            pending.blockIndex == selectionBlockIndex &&
            pending.slot == TextFieldSlot.CONTENT
        ) {
            expanded = true
        }
    }
    var isSummaryFocused by remember { mutableStateOf(false) }
    var isContentFocused by remember { mutableStateOf(false) }
    // Campo que debe recibir el foco y posición del cursor dentro de él (spec 074).
    var focusField by remember { mutableStateOf<TextFieldSlot?>(null) }
    var focusOffset by remember { mutableStateOf(0) }
    // Distingue la petición externa (salto entre bloques) del enrutado interno resumen ↔
    // contenido: solo la primera debe consumirse en `BlockEditor`.
    var externalPending by remember { mutableStateOf(false) }

    fun summaryLength(): Int = summary.joinToString("") { it.text }.length
    fun contentLength(): Int = content.joinToString("") { it.text }.length

    // Al llegar subiendo se entra por el contenido si está abierto; si no, por el resumen.
    // Si el campo pedido ya tiene el foco, no hay nada que mover: solo se consume la petición.
    LaunchedEffect(requestFocus) {
        if (!requestFocus) return@LaunchedEffect
        val wantContent = fromBelow && expanded
        val alreadyFocused = if (wantContent) isContentFocused else isSummaryFocused
        if (alreadyFocused) {
            onFocusRequested()
            return@LaunchedEffect
        }
        externalPending = true
        focusField = if (wantContent) TextFieldSlot.CONTENT else TextFieldSlot.SUMMARY
        focusOffset = when {
            !fromBelow -> 0
            wantContent -> contentLength()
            else -> summaryLength()
        }
    }

    fun consumeFocusRequest() {
        focusField = null
        if (externalPending) {
            externalPending = false
            onFocusRequested()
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
                EditableTextBlock(
                    segments = summary,
                    onChange = { newSummary -> onChange(newSummary, content) },
                    onFocusChange = { focused ->
                        isSummaryFocused = focused
                        onFocusChange(isSummaryFocused || isContentFocused)
                        if (focused) onActiveFieldChange(TextFieldSlot.SUMMARY)
                    },
                    onCursorChange = onCursorChange,
                    onSelectionChange = onSelectionChange,
                    onSplit = onSplitSummary,
                    onMoveToPreviousBlock = onMoveToPreviousBlock,
                    // Dentro del desplegable, bajar del resumen pasa al contenido antes que al
                    // bloque siguiente; si está cerrado, sale del bloque (spec 074, RF-815).
                    onMoveToNextBlock = {
                        if (expanded) {
                            focusField = TextFieldSlot.CONTENT
                            focusOffset = 0
                        } else {
                            onMoveToNextBlock()
                        }
                    },
                    onEmptyBackspace = onConvertToText,
                    pendingInsert = pendingInsert,
                    pendingSelection = pendingSelection,
                    selectionSlot = TextFieldSlot.SUMMARY,
                    selectionNoteId = selectionNoteId,
                    selectionBlockIndex = selectionBlockIndex,
                    selectionBlock = selectionBlock,
                    pendingTypingStyle = pendingTypingStyle,
                    textUndoController = textUndoController,
                    requestFocus = focusField == TextFieldSlot.SUMMARY,
                    initialSelection = focusOffset.takeIf { focusField == TextFieldSlot.SUMMARY },
                    isDragging = isDragging,
                    onFocusRequested = {
                        consumeFocusRequest()
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                EditableTextBlock(
                    segments = content,
                    blockType = BlockType.TEXT,
                    onChange = { newContent -> onChange(summary, newContent) },
                    onFocusChange = { focused ->
                        isContentFocused = focused
                        onFocusChange(isSummaryFocused || focused)
                        if (focused) onActiveFieldChange(TextFieldSlot.CONTENT)
                    },
                    onCursorChange = onCursorChange,
                    onSelectionChange = onSelectionChange,
                    // Subir desde el contenido vuelve al resumen antes que al bloque anterior.
                    onMoveToPreviousBlock = {
                        focusField = TextFieldSlot.SUMMARY
                        focusOffset = summaryLength()
                    },
                    onMoveToNextBlock = onMoveToNextBlock,
                    onUrlClicked = onUrlClicked,
                    onEquationClicked = onEquationClicked,
                    onParseResult = onParseResult,
                    pendingInsert = pendingInsert,
                    pendingSelection = pendingSelection,
                    selectionNoteId = selectionNoteId,
                    selectionBlockIndex = selectionBlockIndex,
                    selectionBlock = selectionBlock,
                    pendingTypingStyle = pendingTypingStyle,
                    textUndoController = textUndoController,
                    requestFocus = focusField == TextFieldSlot.CONTENT,
                    initialSelection = focusOffset.takeIf { focusField == TextFieldSlot.CONTENT },
                    onFocusRequested = {
                        consumeFocusRequest()
                    },
                    isDragging = isDragging,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 56.dp, end = 18.dp, top = 2.dp, bottom = 14.dp)
                )
            }
        }
    }
}
