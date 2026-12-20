package com.example.ui

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Qué cambios de pantalla usan la transición propia (spec 075).
 *
 * Es **puro** y no importa `android`, así que corre donde Robolectric no corre.
 */
class ScreenTransitionTest {

    @Test
    fun `la lista y el editor son el par con transicion propia en las dos direcciones`() {
        assertTrue(isMainEditorPair(Screen.MainList, Screen.NoteEditor(1)))
        assertTrue(isMainEditorPair(Screen.NoteEditor(1), Screen.MainList))
    }

    @Test
    fun `el editor consigo mismo no es el par`() {
        assertFalse(isMainEditorPair(Screen.NoteEditor(1), Screen.NoteEditor(2)))
    }

    @Test
    fun `otros destinos conservan la transicion generica`() {
        assertFalse(isMainEditorPair(Screen.MainList, Screen.Search))
        assertFalse(isMainEditorPair(Screen.Search, Screen.NoteEditor(1)))
    }

    @Test
    fun `la direccion depende de si se vuelve atras`() {
        assertEquals(1, slideDirection(isBackNavigation = false))
        assertEquals(-1, slideDirection(isBackNavigation = true))
    }
}
