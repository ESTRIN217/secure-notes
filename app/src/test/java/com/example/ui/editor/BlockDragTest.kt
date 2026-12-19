package com.example.ui.editor

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.math.abs

/**
 * Cálculo del destino y del indicador del arrastre de bloques (spec 073).
 *
 * Es **puro** y no importa `android`, así que corre en esta plataforma donde Robolectric no corre.
 * El defecto que arregla: el destino se calculaba con un alto fijo de 72 px y el indicador se
 * pintaba encima del bloque `tentativeIndex` de la lista actual, que al mover hacia abajo quedaba
 * un lugar por encima de donde el bloque caía de verdad.
 */
class BlockDragTest {

    private val equal = List(6) { 100f } // centros en 50, 150, 250, 350, 450, 550

    // ── dragTargetIndex ────────────────────────────────────────────────────────────────

    @Test
    fun `sin desplazamiento el destino es el mismo bloque`() {
        assertEquals(2, dragTargetIndex(from = 2, offset = 0f, heights = equal))
    }

    @Test
    fun `hacia abajo cruza justo cuando el centro pasa el centro del siguiente`() {
        assertEquals(2, dragTargetIndex(from = 2, offset = 99f, heights = equal))
        assertEquals(3, dragTargetIndex(from = 2, offset = 101f, heights = equal))
    }

    @Test
    fun `hacia arriba cruza justo cuando el centro pasa el centro del anterior`() {
        assertEquals(3, dragTargetIndex(from = 3, offset = -99f, heights = equal))
        assertEquals(2, dragTargetIndex(from = 3, offset = -101f, heights = equal))
    }

    @Test
    fun `un desplazamiento largo cruza varios bloques`() {
        assertEquals(3, dragTargetIndex(from = 1, offset = 250f, heights = equal))
        assertEquals(2, dragTargetIndex(from = 4, offset = -250f, heights = equal))
    }

    @Test
    fun `el alto real manda sobre un alto fijo`() {
        val heights = listOf(50f, 200f, 80f, 120f) // centros: 25, 150, 290, 390
        assertEquals(1, dragTargetIndex(from = 1, offset = 139f, heights = heights))
        assertEquals(2, dragTargetIndex(from = 1, offset = 141f, heights = heights))
        assertEquals(0, dragTargetIndex(from = 1, offset = -126f, heights = heights))
    }

    @Test
    fun `el destino se queda dentro de la lista`() {
        assertEquals(5, dragTargetIndex(from = 2, offset = 10_000f, heights = equal))
        assertEquals(0, dragTargetIndex(from = 2, offset = -10_000f, heights = equal))
    }

    @Test
    fun `un solo bloque no se mueve`() {
        assertEquals(0, dragTargetIndex(from = 0, offset = 500f, heights = listOf(100f)))
        assertEquals(0, dragTargetIndex(from = 0, offset = -500f, heights = listOf(100f)))
    }

    @Test
    fun `un indice fuera de rango no se mueve`() {
        assertEquals(7, dragTargetIndex(from = 7, offset = 300f, heights = equal))
    }

    // ── dropIndicatorOffset: indica justo donde deja el bloque commitBlockDrop ─────────

    @Test
    fun `sin cambio de destino no hay indicador`() {
        assertNull(dropIndicatorOffset(from = 2, target = 2, heights = equal))
    }

    @Test
    fun `al bajar el indicador es el borde inferior del bloque destino`() {
        val y = dropIndicatorOffset(from = 1, target = 2, heights = equal)
        assertEquals(300f, y) // bottom de 2
    }

    @Test
    fun `al subir el indicador es el borde superior del bloque destino`() {
        val y = dropIndicatorOffset(from = 2, target = 1, heights = equal)
        assertEquals(100f, y) // top de 1
    }

    @Test
    fun `el indicador coincide con la posicion final del bloque en ambos sentidos`() {
        for (from in 0 until equal.size) {
            for (target in 0 until equal.size) {
                if (target == from) continue
                val y = dropIndicatorOffset(from, target, equal)!!
                val finalTop = blockTop(target, movedHeights(equal, from, target))
                if (target > from) {
                    assertEquals(y, finalTop + equal[from])
                } else {
                    assertEquals(y, finalTop)
                }
            }
        }
    }

    // ── blockTop / movedHeights ────────────────────────────────────────────────────────

    @Test
    fun `blockTop acumula los altos anteriores`() {
        val heights = listOf(50f, 200f, 80f)
        assertEquals(0f, blockTop(0, heights))
        assertEquals(50f, blockTop(1, heights))
        assertEquals(250f, blockTop(2, heights))
        assertEquals(330f, blockTop(3, heights))
    }

    @Test
    fun `blockTop de un indice sin medir usa el alto por defecto del resto`() {
        assertEquals(0f, blockTop(0, emptyList()))
    }

    @Test
    fun `movedHeights mueve el alto del bloque arrastrado`() {
        val heights = listOf(10f, 20f, 30f, 40f)
        assertEquals(listOf(10f, 30f, 20f, 40f), movedHeights(heights, from = 1, to = 2))
        assertEquals(listOf(30f, 10f, 20f, 40f), movedHeights(heights, from = 2, to = 0))
        assertEquals(heights, movedHeights(heights, from = 1, to = 1))
    }

    // ── autoScrollStep ────────────────────────────────────────────────────────────────

    @Test
    fun `fuera de la zona de borde no hay auto-scroll`() {
        assertEquals(0f, autoScrollStep(fingerY = 500f, viewportHeight = 1000f, edge = 100f, maxStep = 10f))
    }

    @Test
    fun `arriba desplaza hacia atras y abajo hacia delante`() {
        assertTrue(autoScrollStep(50f, 1000f, 100f, 10f) < 0f)
        assertTrue(autoScrollStep(950f, 1000f, 100f, 10f) > 0f)
    }

    @Test
    fun `la velocidad crece con la profundidad y esta acotada`() {
        val shallow = autoScrollStep(90f, 1000f, 100f, 10f)
        val deep = autoScrollStep(0f, 1000f, 100f, 10f)
        assertEquals(-10f, deep)
        assertTrue(abs(deep) >= abs(shallow))
        assertEquals(-10f, autoScrollStep(-500f, 1000f, 100f, 10f))
    }

    @Test
    fun `sin posicion del dedo no hay auto-scroll`() {
        assertEquals(0f, autoScrollStep(Float.NaN, 1000f, 100f, 10f))
    }

    // ── blockHeightsInOrder ──────────────────────────────────────────────────────────

    @Test
    fun `las alturas se resuelven por identidad y no por posicion`() {
        val heights = mapOf(7L to 100f, 9L to 40f)
        assertEquals(listOf(40f, 100f), blockHeightsInOrder(listOf(9L, 7L), heights))
    }

    @Test
    fun `un bloque sin medir cae al alto por defecto`() {
        assertEquals(listOf(UNMEASURED_BLOCK_HEIGHT), blockHeightsInOrder(listOf(3L), emptyMap()))
    }

    // ── gapShift ─────────────────────────────────────────────────────────────────────

    @Test
    fun `en reposo ningun vecino esta desplazado`() {
        for (index in 0 until 6) {
            assertEquals(0f, gapShift(index, draggedIndex = 2, dragPosition = 2f, draggedHeight = 100f))
        }
    }

    @Test
    fun `el bloque pasado deja el hueco entero abierto`() {
        assertEquals(-100f, gapShift(index = 3, draggedIndex = 2, dragPosition = 3f, draggedHeight = 100f))
        assertEquals(100f, gapShift(index = 1, draggedIndex = 2, dragPosition = 1f, draggedHeight = 100f))
    }

    @Test
    fun `el hueco es continuo a medio camino`() {
        assertEquals(-50f, gapShift(index = 3, draggedIndex = 2, dragPosition = 2.5f, draggedHeight = 100f))
        assertEquals(50f, gapShift(index = 1, draggedIndex = 2, dragPosition = 1.5f, draggedHeight = 100f))
    }

    @Test
    fun `el bloque sujetado no se desplaza por el hueco`() {
        assertEquals(0f, gapShift(index = 2, draggedIndex = 2, dragPosition = 2.4f, draggedHeight = 100f))
    }
}
