package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.drawing.drawingPalette
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Enmienda 061e, RNF-350: la paleta es única y cada color tiene su etiqueta. */
class DrawingPaletteTest {

    @Test
    fun `the palette has seven distinct colors`() {
        assertEquals(7, drawingPalette.size)
        assertEquals(
            7,
            drawingPalette.map { it.color }.distinct().size,
            "hay colores repetidos en la paleta"
        )
    }

    @Test
    fun `every color has a distinct label`() {
        assertEquals(
            7,
            drawingPalette.map { it.labelRes }.distinct().size,
            "hay etiquetas repetidas en la paleta"
        )
    }

    @Test
    fun `black is the default color`() {
        assertEquals(Color.Black, drawingPalette.first().color)
    }
}
