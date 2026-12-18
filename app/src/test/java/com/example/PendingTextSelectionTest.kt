package com.example

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.ui.editor.PendingSelectionDecision
import com.example.ui.editor.PendingTextSelection
import com.example.ui.editor.PendingTextSelectionState
import com.example.ui.editor.TextFieldSlot
import com.example.ui.editor.consumePendingTextSelection
import com.example.ui.table.CellKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PendingTextSelectionTest {

    @Test
    fun `selection is applied to its originating note and block`() {
        val origin = textBlock("source")
        val state = pending(noteId = 4, blockIndex = 2, block = origin, range = 3..7)

        val result = consumePendingTextSelection(state, 4, 2, origin)

        assertEquals(PendingSelectionDecision.Apply(3..7), result.decision)
        assertEquals(PendingTextSelectionState(), result.state)
    }

    @Test
    fun `selection from another note is discarded`() {
        val origin = textBlock("same block")
        val state = pending(noteId = 4, blockIndex = 2, block = origin)

        val result = consumePendingTextSelection(state, 5, 2, origin)

        assertEquals(PendingSelectionDecision.Discard, result.decision)
        assertEquals(PendingTextSelectionState(), result.state)
    }

    @Test
    fun `selection from another block index is discarded`() {
        val origin = textBlock("same block")
        val state = pending(noteId = 4, blockIndex = 2, block = origin)

        val result = consumePendingTextSelection(state, 4, 3, origin)

        assertEquals(PendingSelectionDecision.Discard, result.decision)
        assertEquals(PendingTextSelectionState(), result.state)
    }

    @Test
    fun `selection for a changed block snapshot is discarded`() {
        val origin = textBlock("before edit")
        val changed = textBlock("after edit")
        val state = pending(noteId = 4, blockIndex = 2, block = origin)

        val result = consumePendingTextSelection(state, 4, 2, changed)

        assertEquals(PendingSelectionDecision.Discard, result.decision)
        assertEquals(PendingTextSelectionState(), result.state)
    }

    @Test
    fun `empty state has no selection to consume`() {
        val result = consumePendingTextSelection(
            PendingTextSelectionState(),
            4,
            2,
            textBlock("current")
        )

        assertEquals(PendingSelectionDecision.None, result.decision)
        assertEquals(PendingTextSelectionState(), result.state)
    }

    @Test
    fun `consumed selection cannot be applied a second time`() {
        val block = textBlock("source")
        val first = consumePendingTextSelection(
            pending(noteId = 4, blockIndex = 2, block = block, range = 1..4),
            4,
            2,
            block
        )

        val second = consumePendingTextSelection(first.state, 4, 2, block)

        assertEquals(PendingSelectionDecision.Apply(1..4), first.decision)
        assertEquals(PendingSelectionDecision.None, second.decision)
    }

    @Test
    fun `selection for another field is not consumed`() {
        val block = textBlock("source")
        val state = pending(noteId = 4, blockIndex = 2, block = block, range = 1..4, slot = TextFieldSlot.SUMMARY)

        val result = consumePendingTextSelection(state, 4, 2, block, TextFieldSlot.CONTENT)

        assertEquals(PendingSelectionDecision.None, result.decision)
        assertEquals(state, result.state, "el campo ajeno no debe consumirla")
    }

    @Test
    fun `selection is applied to its own field`() {
        val block = textBlock("source")
        val state = pending(noteId = 4, blockIndex = 2, block = block, range = 1..4, slot = TextFieldSlot.SUMMARY)

        val result = consumePendingTextSelection(state, 4, 2, block, TextFieldSlot.SUMMARY)

        assertEquals(PendingSelectionDecision.Apply(1..4), result.decision)
        assertEquals(PendingTextSelectionState(), result.state)
    }

    @Test
    fun `selection for another table cell is not consumed`() {
        val block = textBlock("source")
        val state = pending(noteId = 4, blockIndex = 2, block = block, range = 1..4, cell = CellKey(0, 1))

        val result = consumePendingTextSelection(state, 4, 2, block, cell = CellKey(0, 0))

        assertEquals(PendingSelectionDecision.None, result.decision)
        assertEquals(state, result.state, "la celda ajena no debe consumirla")
    }

    @Test
    fun `selection is applied to its own table cell`() {
        val block = textBlock("source")
        val state = pending(noteId = 4, blockIndex = 2, block = block, range = 1..4, cell = CellKey(0, 1))

        val result = consumePendingTextSelection(state, 4, 2, block, cell = CellKey(0, 1))

        assertEquals(PendingSelectionDecision.Apply(1..4), result.decision)
        assertEquals(PendingTextSelectionState(), result.state)
    }

    private fun pending(
        noteId: Int,
        blockIndex: Int,
        block: DataBlock,
        range: IntRange = 0..0,
        slot: TextFieldSlot = TextFieldSlot.CONTENT,
        cell: CellKey? = null
    ) = PendingTextSelectionState(
        PendingTextSelection(noteId, blockIndex, block, range, slot, cell)
    )

    private fun textBlock(content: String) = DataBlock(BlockType.TEXT, content)
}
