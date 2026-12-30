package com.estrin217.editormarkup

import com.estrin217.editormarkup.ui.components.gutterRows
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GutterLinesTest {

    @Test
    fun `sin ajuste de linea cada linea logica ocupa una fila`() {
        assertEquals(listOf(1, 2, 3), gutterRows(listOf(1, 1, 1)))
    }

    @Test
    fun `una linea ajustada deja filas vacias para sus continuaciones`() {
        assertEquals(
            listOf(1, null, null, 2, 3, null),
            gutterRows(listOf(3, 1, 2))
        )
    }

    @Test
    fun `un conteo invalido se trata como una linea visual`() {
        assertEquals(listOf(1, 2), gutterRows(listOf(0, -2)))
    }

    @Test
    fun `sin lineas no hay filas`() {
        assertEquals(emptyList<Int?>(), gutterRows(emptyList()))
    }
}
