package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TextSegment
import com.example.ui.editor.PendingTextSelectionState
import com.estrin217.tema.components.groupedCardShape
import com.example.util.RichTextParser

/**
 * Ítem de lista de tareas. La casilla es propia del bloque y el texto es el campo compartido
 * ([EditableTextBlock]) con todo el cableado de edición enriquecida: selección, estilo pendiente,
 * selección pendiente, inserción de la barra y navegación entre bloques.
 */
@Composable
fun EditableChecklistBlock(
    segments: List<TextSegment>,
    isChecked: Boolean,
    globalIndex: Int,
    onChange: (List<TextSegment>) -> Unit,
    onToggle: (Int) -> Unit,
    onFocusChange: (Boolean) -> Unit = {},
    onCursorChange: (Int) -> Unit = {},
    onSelectionChange: (IntRange) -> Unit = {},
    onSplit: ((before: List<TextSegment>, after: List<TextSegment>) -> Unit)? = null,
    onConvertToText: () -> Unit = {},
    onEquationClicked: (latex: String, range: IntRange) -> Unit = { _, _ -> },
    onUrlClicked: (String, Int) -> Unit = { _, _ -> },
    onParseResult: ((RichTextParser.ParseResult) -> Unit)? = null,
    modifier: Modifier = Modifier,
    requestFocus: Boolean = false,
    onFocusRequested: () -> Unit = {},
    pendingInsert: MutableState<String?> = remember { mutableStateOf(null) },
    initialSelection: Int? = null,
    pendingSelection: MutableState<PendingTextSelectionState> = remember {
        mutableStateOf(PendingTextSelectionState())
    },
    selectionNoteId: Int? = null,
    selectionBlockIndex: Int? = null,
    selectionBlock: DataBlock? = null,
    pendingTypingStyle: TextSegment? = null,
    shape: RoundedCornerShape = groupedCardShape(0, 1),
    onMoveToPreviousBlock: () -> Unit = {},
    onMoveToNextBlock: () -> Unit = {},
    onDeleteBlock: () -> Unit = {}
) {
    Row(
        // La casilla acompaña a la primera línea del texto, no al centro del bloque (spec 079).
        verticalAlignment = Alignment.Top,
        modifier = modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (isChecked) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
            contentDescription = null,
            tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(end = 8.dp)
                .size(24.dp)
                .clickable { onToggle(globalIndex) }
        )
        EditableTextBlock(
            segments = segments,
            blockType = BlockType.TEXT,
            onChange = onChange,
            onFocusChange = onFocusChange,
            onCursorChange = onCursorChange,
            onSelectionChange = onSelectionChange,
            onSplit = onSplit,
            onMoveToPreviousBlock = onMoveToPreviousBlock,
            onMoveToNextBlock = onMoveToNextBlock,
            onDeleteBlock = onDeleteBlock,
            onConvertToText = onConvertToText,
            onUrlClicked = onUrlClicked,
            onEquationClicked = onEquationClicked,
            onParseResult = onParseResult,
            pendingInsert = pendingInsert,
            initialSelection = initialSelection,
            pendingSelection = pendingSelection,
            selectionNoteId = selectionNoteId,
            selectionBlockIndex = selectionBlockIndex,
            selectionBlock = selectionBlock,
            pendingTypingStyle = pendingTypingStyle,
            onEmptyBackspace = onConvertToText,
            showPrefix = false,
            requestFocus = requestFocus,
            onFocusRequested = onFocusRequested,
            textStyle = if (isChecked) {
                MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    textDecoration = TextDecoration.LineThrough
                )
            } else {
                null
            },
            shape = shape,
            modifier = Modifier.weight(1f)
        )
    }
}
