package com.example.ui.editor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * Geometría de la barra de desplazamiento del editor (spec 076).
 *
 * Es **pura** y no importa `android`, así que corre donde Robolectric no corre.
 */
class EditorScrollbarGeometryTest {

    private val track = 200f
    private val minThumb = 20f

    @Test
    fun `sin desbordamiento no hay thumb`() {
        assertNull(scrollbarThumb(viewport = 100f, maxValue = 0, value = 0, track = track, minThumb = minThumb))
    }

    @Test
    fun `sin viewport o sin pista tampoco`() {
        assertNull(scrollbarThumb(viewport = 0f, maxValue = 100, value = 0, track = track, minThumb = minThumb))
        assertNull(scrollbarThumb(viewport = 100f, maxValue = 100, value = 0, track = 0f, minThumb = minThumb))
    }

    @Test
    fun `el thumb es proporcional al contenido`() {
        // viewport 100 + contenido 100 → la mitad visible → thumb de la mitad de la pista.
        val thumb = scrollbarThumb(viewport = 100f, maxValue = 100, value = 0, track = track, minThumb = minThumb)
        assertEquals(100f, thumb?.size)
        assertEquals(0f, thumb?.offset)
    }

    @Test
    fun `el thumb recorre la pista que le queda`() {
        val start = scrollbarThumb(viewport = 100f, maxValue = 100, value = 0, track = track, minThumb = minThumb)
        val middle = scrollbarThumb(viewport = 100f, maxValue = 100, value = 50, track = track, minThumb = minThumb)
        val end = scrollbarThumb(viewport = 100f, maxValue = 100, value = 100, track = track, minThumb = minThumb)
        assertEquals(0f, start?.offset)
        assertEquals(50f, middle?.offset)
        assertEquals(100f, end?.offset)
    }

    @Test
    fun `con una nota larga el thumb no baja del minimo`() {
        val thumb = scrollbarThumb(viewport = 10f, maxValue = 1000, value = 0, track = track, minThumb = minThumb)
        assertEquals(minThumb, thumb?.size)
    }

    @Test
    fun `el valor fuera de rango se recorta`() {
        assertEquals(100f, scrollbarThumb(viewport = 100f, maxValue = 100, value = 500, track = track, minThumb = minThumb)?.offset)
        assertEquals(0f, scrollbarThumb(viewport = 100f, maxValue = 100, value = -5, track = track, minThumb = minThumb)?.offset)
    }

    @Test
    fun `arrastrar el thumb a un extremo lleva el scroll a su extremo`() {
        assertEquals(0, scrollForThumbOffset(offset = 0f, track = track, thumbSize = 100f, maxValue = 100))
        assertEquals(100, scrollForThumbOffset(offset = 100f, track = track, thumbSize = 100f, maxValue = 100))
    }

    @Test
    fun `el arrastre y la geometria son inversos`() {
        val thumb = scrollbarThumb(viewport = 100f, maxValue = 100, value = 37, track = track, minThumb = minThumb)
        val offset = thumb?.offset ?: 0f
        val size = thumb?.size ?: 0f
        assertEquals(37, scrollForThumbOffset(offset, track, size, maxValue = 100))
    }

    @Test
    fun `sin recorrido el arrastre no desplaza`() {
        assertEquals(0, scrollForThumbOffset(offset = 50f, track = 100f, thumbSize = 100f, maxValue = 100))
        assertEquals(0, scrollForThumbOffset(offset = 50f, track = track, thumbSize = 100f, maxValue = 0))
    }
}
