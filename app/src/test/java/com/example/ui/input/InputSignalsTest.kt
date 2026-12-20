package com.example.ui.input

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Decisión de mostrar la barra de desplazamiento según la entrada (spec 076).
 *
 * Es **puro** y no importa `android`, así que corre donde Robolectric no corre.
 */
class InputSignalsTest {

    @Test
    fun `sin señales no hay entrada de precisión`() {
        assertFalse(hasPreciseInput(InputSignals()))
    }

    @Test
    fun `cualquier dispositivo de precisión basta`() {
        assertTrue(hasPreciseInput(InputSignals(mouse = true)))
        assertTrue(hasPreciseInput(InputSignals(touchpad = true)))
        assertTrue(hasPreciseInput(InputSignals(alphabeticKeyboard = true)))
    }

    @Test
    fun `un evento real de ratón o de tecla también basta`() {
        assertTrue(hasPreciseInput(InputSignals(sawMouseEvent = true)))
        assertTrue(hasPreciseInput(InputSignals(sawKeyEvent = true)))
    }
}
