package com.example.ui.editor

import com.example.data.model.BlockType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Decisiones del salto de cursor entre bloques (spec 074).
 *
 * Es **puro** y no importa `android`, así que corre donde Robolectric no corre. Cubre las tres
 * decisiones: a qué bloque saltar, si la flecha sale del campo y si la flecha sale de la tabla.
 */
class BlockJumpTest {

    private val media = BlockType.IMAGE

    // ── acceptsTextCursor ────────────────────────────────────────────────────────────

    @Test
    fun `los bloques con texto y la tabla aceptan cursor`() {
        listOf(
            BlockType.TEXT, BlockType.HEADING1, BlockType.BULLET_LIST, BlockType.CHECKLIST_ITEM,
            BlockType.QUOTE, BlockType.CALLOUT, BlockType.CODE_BLOCK, BlockType.COLLAPSIBLE,
            BlockType.TABLE
        ).forEach { assertTrue(acceptsTextCursor(it), "$it debería aceptar cursor") }
    }

    @Test
    fun `los medios y las páginas no aceptan cursor`() {
        listOf(
            BlockType.IMAGE, BlockType.VIDEO, BlockType.AUDIO, BlockType.DRAWING, BlockType.VOICE,
            BlockType.FILE, BlockType.BOOKMARK, BlockType.PAGE, BlockType.PAGE_LINK,
            BlockType.HORIZONTAL_RULE
        ).forEach { assertFalse(acceptsTextCursor(it), "$it no debería aceptar cursor") }
    }

    // ── nearestTextBlock ─────────────────────────────────────────────────────────────

    @Test
    fun `bajando el destino es el bloque de texto inmediato`() {
        val types = listOf(BlockType.TEXT, BlockType.TEXT, BlockType.TEXT)
        assertEquals(2, nearestTextBlock(types, from = 1, direction = JumpDirection.NEXT))
    }

    @Test
    fun `bajando se saltan los medios y las páginas`() {
        val types = listOf(
            BlockType.TEXT, BlockType.IMAGE, BlockType.DRAWING, BlockType.PAGE,
            BlockType.FILE, BlockType.TEXT
        )
        assertEquals(5, nearestTextBlock(types, from = 0, direction = JumpDirection.NEXT))
    }

    @Test
    fun `subiendo se saltan los medios`() {
        val types = listOf(BlockType.TEXT, BlockType.VIDEO, BlockType.AUDIO, BlockType.TEXT)
        assertEquals(0, nearestTextBlock(types, from = 3, direction = JumpDirection.PREVIOUS))
    }

    @Test
    fun `la tabla y el desplegable son destinos`() {
        val types = listOf(BlockType.TEXT, BlockType.TABLE, BlockType.COLLAPSIBLE, BlockType.TEXT)
        assertEquals(1, nearestTextBlock(types, from = 0, direction = JumpDirection.NEXT))
        assertEquals(2, nearestTextBlock(types, from = 3, direction = JumpDirection.PREVIOUS))
    }

    @Test
    fun `sin bloque de texto en la direccion no hay destino`() {
        val types = listOf(BlockType.TEXT, BlockType.IMAGE, BlockType.DRAWING)
        assertNull(nearestTextBlock(types, from = 0, direction = JumpDirection.NEXT))
        assertNull(nearestTextBlock(listOf(BlockType.IMAGE, BlockType.TEXT), from = 1, direction = JumpDirection.PREVIOUS))
    }

    @Test
    fun `un origen fuera de rango no inventa destino`() {
        assertNull(nearestTextBlock(listOf(BlockType.TEXT), from = -1, direction = JumpDirection.NEXT))
        assertNull(nearestTextBlock(listOf(BlockType.TEXT), from = 3, direction = JumpDirection.PREVIOUS))
    }

    // ── arrowLeavesBlock ─────────────────────────────────────────────────────────────

    @Test
    fun `subir en la primera linea sale y en la segunda no`() {
        assertTrue(arrowLeavesBlock(up = true, wasCollapsed = true, lineBefore = 0, lineCount = 3, offsetBefore = 4, textLength = 20, shiftPressed = false))
        assertFalse(arrowLeavesBlock(up = true, wasCollapsed = true, lineBefore = 1, lineCount = 3, offsetBefore = 9, textLength = 20, shiftPressed = false))
    }

    @Test
    fun `bajar en la ultima linea sale y antes no`() {
        assertTrue(arrowLeavesBlock(up = false, wasCollapsed = true, lineBefore = 2, lineCount = 3, offsetBefore = 18, textLength = 20, shiftPressed = false))
        assertFalse(arrowLeavesBlock(up = false, wasCollapsed = true, lineBefore = 1, lineCount = 3, offsetBefore = 9, textLength = 20, shiftPressed = false))
    }

    @Test
    fun `un bloque de una sola linea sale por los dos lados`() {
        assertTrue(arrowLeavesBlock(up = true, wasCollapsed = true, lineBefore = 0, lineCount = 1, offsetBefore = 3, textLength = 6, shiftPressed = false))
        assertTrue(arrowLeavesBlock(up = false, wasCollapsed = true, lineBefore = 0, lineCount = 1, offsetBefore = 3, textLength = 6, shiftPressed = false))
    }

    @Test
    fun `con seleccion o shift la flecha no sale del campo`() {
        assertFalse(arrowLeavesBlock(up = true, wasCollapsed = false, lineBefore = 0, lineCount = 2, offsetBefore = 0, textLength = 9, shiftPressed = false))
        assertFalse(arrowLeavesBlock(up = true, wasCollapsed = true, lineBefore = 0, lineCount = 2, offsetBefore = 0, textLength = 9, shiftPressed = true))
    }

    @Test
    fun `sin layout decide por el extremo logico`() {
        assertTrue(arrowLeavesBlock(up = true, wasCollapsed = true, lineBefore = null, lineCount = null, offsetBefore = 0, textLength = 9, shiftPressed = false))
        assertFalse(arrowLeavesBlock(up = true, wasCollapsed = true, lineBefore = null, lineCount = null, offsetBefore = 4, textLength = 9, shiftPressed = false))
        assertTrue(arrowLeavesBlock(up = false, wasCollapsed = true, lineBefore = null, lineCount = null, offsetBefore = 9, textLength = 9, shiftPressed = false))
        assertFalse(arrowLeavesBlock(up = false, wasCollapsed = true, lineBefore = null, lineCount = null, offsetBefore = 4, textLength = 9, shiftPressed = false))
    }

    @Test
    fun `un bloque vacio sale hacia arriba y hacia abajo`() {
        assertTrue(arrowLeavesBlock(up = true, wasCollapsed = true, lineBefore = 0, lineCount = 1, offsetBefore = 0, textLength = 0, shiftPressed = false))
        assertTrue(arrowLeavesBlock(up = false, wasCollapsed = true, lineBefore = 0, lineCount = 1, offsetBefore = 0, textLength = 0, shiftPressed = false))
    }

    // ── tableMove ────────────────────────────────────────────────────────────────────

    @Test
    fun `subir desde la primera fila sale hacia arriba`() {
        assertEquals(TableMove.ExitPrevious, tableMove(row = 0, col = 1, dRow = -1, dCol = 0, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `bajar desde la ultima fila sale hacia abajo`() {
        assertEquals(TableMove.ExitNext, tableMove(row = 3, col = 1, dRow = 1, dCol = 0, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `en vertical se mantiene la columna y se cambia de fila`() {
        assertEquals(TableMove.ToCell(2, 1), tableMove(row = 1, col = 1, dRow = 1, dCol = 0, rowCount = 4, columnCount = 3))
        assertEquals(TableMove.ToCell(0, 1), tableMove(row = 1, col = 1, dRow = -1, dCol = 0, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `derecha dentro de la fila pasa a la celda siguiente`() {
        assertEquals(TableMove.ToCell(1, 2), tableMove(row = 1, col = 1, dRow = 0, dCol = 1, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `derecha al final de la fila envuelve a la primera celda de la siguiente`() {
        assertEquals(TableMove.ToCell(2, 0), tableMove(row = 1, col = 2, dRow = 0, dCol = 1, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `derecha al final de la ultima fila sale al bloque siguiente`() {
        assertEquals(TableMove.ExitNext, tableMove(row = 3, col = 2, dRow = 0, dCol = 1, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `izquierda dentro de la fila pasa a la celda anterior`() {
        assertEquals(TableMove.ToCell(1, 0), tableMove(row = 1, col = 1, dRow = 0, dCol = -1, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `izquierda al principio de la fila envuelve a la ultima celda de la anterior`() {
        assertEquals(TableMove.ToCell(0, 2), tableMove(row = 1, col = 0, dRow = 0, dCol = -1, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `izquierda al principio de la tabla sale al bloque anterior`() {
        assertEquals(TableMove.ExitPrevious, tableMove(row = 0, col = 0, dRow = 0, dCol = -1, rowCount = 4, columnCount = 3))
    }

    @Test
    fun `sin desplazamiento o sin celdas no hay movimiento`() {
        assertEquals(TableMove.Stay, tableMove(row = 1, col = 1, dRow = 0, dCol = 0, rowCount = 4, columnCount = 3))
        assertEquals(TableMove.Stay, tableMove(row = 0, col = 0, dRow = -1, dCol = 0, rowCount = 0, columnCount = 0))
    }
}
