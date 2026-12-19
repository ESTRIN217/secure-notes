package com.example

import com.example.ui.editor.orderedSelection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Pruebas puras del rango de selección que se entrega al editor (spec 071).
 *
 * El campo puede tener la selección invertida; lo que sale hacia la barra y el asistente no.
 */
class SelectionRangeTest {

    @Test
    fun `a forward range is kept`() {
        assertEquals(2..7, orderedSelection(2, 7))
    }

    @Test
    fun `an inverted range is ordered`() {
        assertEquals(2..7, orderedSelection(7, 2))
    }

    @Test
    fun `a collapsed range stays collapsed`() {
        assertEquals(4..4, orderedSelection(4, 4))
    }

    @Test
    fun `negative offsets are ordered too`() {
        assertEquals(-3..5, orderedSelection(5, -3))
    }
}
