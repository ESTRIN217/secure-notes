package com.example.data.ai

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Resolución de id por número o por título (spec 051, RF-455). JUnit 5 puro. */
class NoteLookupTest {

    private val notas = listOf(
        NoteRef(1, "Bienvenida"),
        NoteRef(7, "Compras de diciembre"),
        NoteRef(12, "Nota 2024")
    )

    @Test
    fun `un id numerico se respeta`() {
        assertEquals(7, findNoteId("7", notas))
        assertEquals(7, findNoteId(7, notas))
        assertEquals(1, findNoteId("[1]", notas))
    }

    @Test
    fun `un titulo exacto o parcial resuelve`() {
        assertEquals(1, findNoteId("Bienvenida", notas))
        assertEquals(1, findNoteId("la nota de bienvenida", notas))
        assertEquals(7, findNoteId("compras", notas))
    }

    @Test
    fun `un titulo con numero no se confunde con id`() {
        assertEquals(12, findNoteId("Nota 2024", notas))
    }

    @Test
    fun `una referencia desconocida no devuelve id`() {
        assertNull(findNoteId("viaje a Japón", notas))
        assertNull(findNoteId("", notas))
        assertNull(findNoteId(null, notas))
    }
}
