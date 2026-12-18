package com.example

import com.example.data.model.TextSegment
import com.example.ui.BLOCK_COMMANDS
import com.example.ui.BlockAction
import com.example.ui.editor.textToTable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pruebas puras de la conversión de texto en tabla (spec 070).
 *
 * El contrato: se detecta el separador más consistente, la cabecera solo existe si el texto la
 * marca con la fila de guiones, las filas irregulares se rellenan y un texto sin separador no
 * ofrece tabla.
 */
class TextToTableTest {

    private fun plain(text: String) = listOf(TextSegment(text = text))

    @Test
    fun `comma separated lines become rows and columns`() {
        val table = textToTable(plain("nombre, edad\nana, 30"))!!

        assertEquals(listOf(listOf("nombre", "edad"), listOf("ana", "30")), table.rows)
        assertFalse(table.showHeader)
    }

    @Test
    fun `tabs are detected`() {
        val table = textToTable(plain("a\tb\nc\td"))!!

        assertEquals(listOf(listOf("a", "b"), listOf("c", "d")), table.rows)
    }

    @Test
    fun `dashes between spaces split but dates do not`() {
        val table = textToTable(plain("nombre - edad\nana - 30"))!!

        assertEquals(listOf(listOf("nombre", "edad"), listOf("ana", "30")), table.rows)
        assertNull(textToTable(plain("2026-12-18\n2026-12-19")), "una fecha no es una tabla")
    }

    @Test
    fun `markdown separator makes the first row the header`() {
        val table = textToTable(plain("| a | b |\n|---|---|\n| 1 | 2 |"))!!

        assertTrue(table.showHeader)
        assertEquals(listOf(listOf("a", "b"), listOf("1", "2")), table.rows)
    }

    @Test
    fun `without a separator there is no header`() {
        assertFalse(textToTable(plain("a, b\nc, d"))!!.showHeader)
    }

    @Test
    fun `ragged rows are padded`() {
        val table = textToTable(plain("a, b, c\nd, e"))!!

        assertEquals(listOf(listOf("a", "b", "c"), listOf("d", "e", "")), table.rows)
    }

    @Test
    fun `crlf and blank lines are tolerated`() {
        val table = textToTable(plain("a;b\r\n\r\nc;d\r\n"))!!

        assertEquals(listOf(listOf("a", "b"), listOf("c", "d")), table.rows)
    }

    @Test
    fun `a single line needs at least three cells`() {
        assertNull(textToTable(plain("hola, mundo")), "una frase con una coma no es una tabla")
        assertEquals(listOf(listOf("a", "b", "c")), textToTable(plain("a, b, c"))!!.rows)
    }

    @Test
    fun `the most consistent separator wins`() {
        val table = textToTable(plain("a, b\t1\nc, d\t2"))!!

        assertEquals(listOf(listOf("a, b", "1"), listOf("c, d", "2")), table.rows)
    }

    @Test
    fun `empty text is not a table`() {
        assertNull(textToTable(emptyList()))
        assertNull(textToTable(plain("   \n  ")))
    }

    @Test
    fun `the command is not offered in the slash catalog`() {
        // En el menú `/` el bloque todavía contiene la barra que se escribe: solo vive en
        // «Convertir en» (RNF-405).
        assertTrue(BLOCK_COMMANDS.none { it.action == BlockAction.TEXT_TO_TABLE })
    }

    @Test
    fun `cell styles travel with the text`() {
        val segments = listOf(
            TextSegment(text = "a, b\n", bold = true),
            TextSegment(text = "c, d", italic = true)
        )

        val table = textToTable(segments)!!

        assertEquals("a", table.cell(0, 0))
        assertTrue(table.cellSegments(0, 0).all { it.bold })
        assertTrue(table.cellSegments(1, 0).all { it.italic })
    }
}
