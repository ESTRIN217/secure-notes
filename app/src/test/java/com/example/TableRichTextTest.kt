package com.example

import com.example.data.model.TextSegment
import com.example.data.model.canonicalRichRows
import com.example.data.model.hasRichStyles
import com.example.data.model.richCellPlainText
import com.example.data.model.richCellWritten
import com.example.data.model.richColumnInserted
import com.example.data.model.richColumnMoved
import com.example.data.model.richColumnRemoved
import com.example.data.model.richRowInserted
import com.example.data.model.richRowMoved
import com.example.data.model.richRowRemoved
import com.example.data.model.serializedRichCell
import com.example.data.model.tableCellSegments
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pruebas puras del enriquecido de las celdas de tabla (spec 066).
 *
 * El contrato que se vigila: el texto plano manda cuando el enriquecido no coincide, la matriz
 * rica viaja con la tabla en cada operación estructural y una celda plana no ocupa sitio.
 */
class TableRichTextTest {

    private val hola = TextSegment(text = "hola")
    private val holaNegrita = TextSegment(text = "hola", bold = true)
    private val mundo = TextSegment(text = " mundo", italic = true)

    @Test
    fun `a plain cell is one plain segment`() {
        assertEquals(listOf(hola), tableCellSegments(null, "hola"))
        assertEquals(listOf(TextSegment(text = "")), tableCellSegments(null, ""))
    }

    @Test
    fun `rich data is used when it projects to the stored plain text`() {
        val rich = TextSegment.serialize(listOf(holaNegrita, mundo))

        val segments = tableCellSegments(rich, "hola mundo")

        assertEquals(listOf(holaNegrita, mundo), segments)
    }

    @Test
    fun `plain text wins when rich data does not match it`() {
        // El texto es del usuario y no puede perderse por un estilo desincronizado.
        val rich = TextSegment.serialize(listOf(holaNegrita))

        assertEquals(listOf(TextSegment(text = "hola editado")), tableCellSegments(rich, "hola editado"))
    }

    @Test
    fun `broken rich data falls back to plain text`() {
        assertEquals(listOf(hola), tableCellSegments("no es json", "hola"))
    }

    @Test
    fun `the plain projection is the visible text`() {
        assertEquals("hola mundo", richCellPlainText(listOf(holaNegrita, mundo)))
    }

    @Test
    fun `a plain cell serializes to nothing`() {
        assertEquals("", serializedRichCell(listOf(hola, TextSegment(text = " mundo"))))
        assertFalse(hasRichStyles(listOf(hola)))
    }

    @Test
    fun `a styled or linked cell serializes`() {
        assertTrue(serializedRichCell(listOf(holaNegrita)).isNotEmpty())
        assertTrue(serializedRichCell(listOf(TextSegment(text = "url", linkUrl = "https://x.test"))).isNotEmpty())
        assertTrue(serializedRichCell(listOf(TextSegment(text = "\$x\$", equationLatex = "x"))).isNotEmpty())
    }

    @Test
    fun `the rich matrix is canonical or empty`() {
        assertEquals(emptyList<List<String>>(), canonicalRichRows(listOf(listOf("", "")), 1, 2))
        assertEquals(
            listOf(listOf("", "r"), listOf("", "")),
            canonicalRichRows(listOf(listOf("", "r")), 2, 2)
        )
    }

    @Test
    fun `writing a cell keeps the rest of the matrix`() {
        val matrix = listOf(listOf("a", ""), listOf("", "b"))

        val written = richCellWritten(matrix, 0, 1, "c", 2, 2)

        assertEquals(listOf(listOf("a", "c"), listOf("", "b")), written)
    }

    @Test
    fun `clearing the last rich cell leaves the matrix empty`() {
        val matrix = listOf(listOf("a"))

        assertEquals(emptyList<List<String>>(), richCellWritten(matrix, 0, 0, "", 1, 1))
    }

    @Test
    fun `writing into a plain matrix only materializes when there is something rich`() {
        assertEquals(emptyList<List<String>>(), richCellWritten(emptyList(), 0, 0, "", 1, 1))
        assertEquals(listOf(listOf("a")), richCellWritten(emptyList(), 0, 0, "a", 1, 1))
    }

    @Test
    fun `inserting a row carries the rich cells to their new places`() {
        val matrix = listOf(listOf("a"), listOf("b"))

        assertEquals(listOf(listOf("a"), listOf(""), listOf("b")), richRowInserted(matrix, 1, 1))
    }

    @Test
    fun `an empty rich matrix stays empty through structural changes`() {
        val empty = emptyList<List<String>>()
        assertEquals(empty, richRowInserted(empty, 0, 2))
        assertEquals(empty, richColumnInserted(empty, 0))
        assertEquals(empty, richRowRemoved(empty, 0))
        assertEquals(empty, richColumnRemoved(empty, 0))
        assertEquals(empty, richRowMoved(empty, 0, 0))
        assertEquals(empty, richColumnMoved(empty, 0, 0))
    }

    @Test
    fun `removing the last rich row empties the matrix`() {
        assertEquals(emptyList<List<String>>(), richRowRemoved(listOf(listOf("a")), 0))
    }

    @Test
    fun `moving a row moves its rich text with it`() {
        val matrix = listOf(listOf("a"), listOf("b"), listOf("c"))

        assertEquals(listOf(listOf("c"), listOf("a"), listOf("b")), richRowMoved(matrix, 2, 0))
    }

    @Test
    fun `columns insert, remove and move in every rich row`() {
        val matrix = listOf(listOf("a", "b"), listOf("c", "d"))

        assertEquals(listOf(listOf("a", "", "b"), listOf("c", "", "d")), richColumnInserted(matrix, 1))
        assertEquals(listOf(listOf("b"), listOf("d")), richColumnRemoved(matrix, 0))
        assertEquals(listOf(listOf("b", "a"), listOf("d", "c")), richColumnMoved(matrix, 0, 1))
    }
}
