package com.example

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TableData
import com.example.data.model.TextSegment
import com.example.ui.editor.tableActiveSegments
import com.example.ui.editor.tableBlockWithCellSegments
import com.example.ui.table.CellKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * Pruebas puras del puente entre la barra de formato y la celda activa (spec 067).
 *
 * La barra pide «los tramos del bloque»; en una tabla tienen que ser los de la celda, y la
 * escritura tiene que devolver un bloque nuevo solo cuando algo cambió.
 */
class TableEditorBridgeTest {

    private val bold = TextSegment(text = "negrita", bold = true)

    private fun tableBlock(data: TableData): DataBlock = DataBlock(
        type = BlockType.TABLE,
        content = "",
        meta = mapOf("table" to data.toJson())
    )

    private fun richTable(): DataBlock = tableBlock(
        TableData(rows = listOf(listOf("negrita", "plana"))).withCellSegments(0, 0, listOf(bold))
    )

    @Test
    fun `the active cell is read from the table`() {
        assertEquals(listOf(bold), tableActiveSegments(richTable(), CellKey(0, 0)))
    }

    @Test
    fun `a plain cell reads as one plain segment`() {
        assertEquals(
            listOf(TextSegment(text = "plana")),
            tableActiveSegments(richTable(), CellKey(0, 1))
        )
    }

    @Test
    fun `no active cell means no segments`() {
        assertEquals(emptyList<TextSegment>(), tableActiveSegments(richTable(), null))
    }

    @Test
    fun `an unreadable table has no segments`() {
        assertEquals(
            emptyList<TextSegment>(),
            tableActiveSegments(DataBlock(type = BlockType.TABLE), CellKey(0, 0))
        )
    }

    @Test
    fun `writing a cell returns the updated block`() {
        val block = tableBlock(TableData(rows = listOf(listOf("hola"))))

        val updated = tableBlockWithCellSegments(block, CellKey(0, 0), listOf(bold))

        assertEquals(listOf(bold), tableActiveSegments(updated!!, CellKey(0, 0)))
        assertEquals("negrita", TableData.fromJson(updated.meta["table"])!!.cell(0, 0))
    }

    @Test
    fun `writing the same content is not an edit`() {
        val block = richTable()

        assertNull(tableBlockWithCellSegments(block, CellKey(0, 0), listOf(bold)))
    }

    @Test
    fun `an unreadable table is not written`() {
        assertNull(tableBlockWithCellSegments(DataBlock(type = BlockType.TABLE), CellKey(0, 0), listOf(bold)))
    }
}
