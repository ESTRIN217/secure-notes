package com.example.ui

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.TextRange
import com.example.data.model.DataBlock
import com.example.data.model.TextSegment
import com.example.ui.editor.PendingTextSelection
import com.example.ui.editor.PendingTextSelectionState
import com.example.ui.editor.TextFieldSlot
import com.example.ui.table.CellKey
import com.example.util.RichTextConverter

/** Texto y selección del bloque activo: sombra que alimenta barra, búsqueda y selección. */
data class EditorContentValue(
    val text: String,
    val selection: TextRange = TextRange(0)
)

internal class NoteEditorInteractionState {
    val contentValue = mutableStateOf(EditorContentValue(""))
    val toolbarActiveBlockIndex = mutableIntStateOf(0)
    val toolbarActiveCursorOffset = mutableIntStateOf(0)
    val activeSelection = mutableStateOf(IntRange(0, 0))
    val pendingTypingStyle = mutableStateOf<TextSegment?>(null)
    val pendingFocusBlockIndex = mutableIntStateOf(-1)
    val pendingSelection = mutableStateOf(PendingTextSelectionState())

    /** Hay un arrastre (o asentamiento) de bloques en curso: el debounce no debe pisarlo. */
    val dragging = mutableStateOf(false)
    val toolbarParseResult = mutableStateOf(RichTextConverter.parseResultFor(emptyList()))

    /** Campo del bloque activo que tiene la barra: resumen o contenido (spec 065). */
    val activeField = mutableStateOf(TextFieldSlot.CONTENT)

    /** Celda de la tabla activa que tiene la barra, si el bloque activo es una tabla (spec 067). */
    val activeTableCell = mutableStateOf<CellKey?>(null)

    fun setContentValue(value: EditorContentValue, noteId: Int, blockIndex: Int, blocks: List<DataBlock>) {
        // Mientras hay un arrastre no se publica cursor ni selección: pisarían el
        // reordenamiento y podrían reabrir la barra de selección (spec 073c).
        if (dragging.value) return
        contentValue.value = value
        activeSelection.value = value.selection.start..value.selection.end
        publishPendingSelection(noteId, blockIndex, blocks, value.selection.start..value.selection.end)
    }

    fun publishPendingSelection(
        noteId: Int,
        blockIndex: Int,
        blocks: List<DataBlock>,
        range: IntRange,
        slot: TextFieldSlot = TextFieldSlot.CONTENT,
        cell: CellKey? = null
    ) {
        if (dragging.value) return
        val block = blocks.getOrNull(blockIndex)
        pendingSelection.value = block?.let {
            PendingTextSelectionState(PendingTextSelection(noteId, blockIndex, it, range, slot, cell))
        } ?: PendingTextSelectionState()
    }
}
