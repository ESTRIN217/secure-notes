package com.example

import com.example.data.model.BlockType
import com.example.data.model.TextSegment
import com.example.ui.editor.applyTagToSelection
import com.example.ui.editor.computeToolbarStyle
import com.example.ui.editor.styleApplies
import com.example.ui.editor.toggleTagTransform
import com.example.util.RichTextConverter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Conmutar negrita sobre un rango y el estado del botón (spec 077).
 *
 * Son **puras** y no importan `android`, así que corren donde Robolectric no corre. El defecto que
 * cubren: el botón se pintaba con el primer carácter y la selección se colapsaba tras aplicar,
 * así que una segunda pulsación ya no actuaba sobre el mismo rango.
 */
class FormattingToggleTest {

    private fun toggleBold(segments: List<TextSegment>, start: Int, end: Int): List<TextSegment> {
        val result = applyTagToSelection(
            segments = segments,
            plainLength = segments.sumOf { it.text.length },
            selStart = start,
            selEnd = end,
            currentPending = null,
            isOn = { styleApplies("b", it) },
            isAlreadyApplied = { charSeg, base ->
                (charSeg != null && styleApplies("b", charSeg)) || styleApplies("b", base)
            },
            transform = { seg, yaEstaba -> toggleTagTransform("b", seg, yaEstaba) }
        )
        return result.segments ?: segments
    }

    // ── El rango ─────────────────────────────────────────────────────────────────────

    @Test
    fun `seleccion exacta sobre un tramo en negrita lo limpia`() {
        val out = toggleBold(listOf(TextSegment("hola", bold = true)), 0, 4)
        assertEquals("hola", RichTextConverter.segmentsToPlainText(out))
        assertTrue(out.none { it.bold })
    }

    @Test
    fun `seleccion parcial dentro de un tramo en negrita lo recorta`() {
        val out = toggleBold(listOf(TextSegment("hola mundo", bold = true)), 5, 10)
        assertEquals("hola mundo", RichTextConverter.segmentsToPlainText(out))
        assertEquals(
            listOf("hola " to true, "mundo" to false),
            out.map { it.text to it.bold }
        )
    }

    @Test
    fun `un rango mixto se pone entero y el segundo toggle lo limpia`() {
        val base = listOf(TextSegment("aa"), TextSegment("bb", bold = true), TextSegment("cc"))
        val primero = toggleBold(base, 0, 6)
        assertTrue(primero.all { it.bold }, "si solo parte lo tenía, la pulsación lo pone en todo")
        val segundo = toggleBold(primero, 0, 6)
        assertTrue(segundo.none { it.bold }, "la segunda pulsación limpia todo el rango")
        assertEquals("aabbcc", RichTextConverter.segmentsToPlainText(segundo))
    }

    @Test
    fun `dos tramos en negrita contiguos se limpian los dos en el rango`() {
        val out = toggleBold(
            listOf(TextSegment("ab", bold = true), TextSegment("cd", bold = true)),
            1, 3
        )
        assertEquals("abcd", RichTextConverter.segmentsToPlainText(out))
        assertEquals(listOf("a" to true, "bc" to false, "d" to true), out.map { it.text to it.bold })
    }

    @Test
    fun `quitar negrita conserva la cursiva`() {
        val out = toggleBold(listOf(TextSegment("hola", bold = true, italic = true)), 0, 4)
        assertTrue(out.none { it.bold })
        assertTrue(out.all { it.italic })
    }

    @Test
    fun `la operacion deja los tramos normalizados`() {
        val out = toggleBold(
            listOf(TextSegment("ab", bold = true), TextSegment("cd", bold = true)),
            0, 4
        )
        assertEquals(1, out.size, "los tramos equivalentes contiguos no sobreviven")
        assertEquals("abcd", out[0].text)
        assertFalse(out[0].bold)
    }

    @Test
    fun `lo aplicado sobrevive a la serializacion`() {
        val out = toggleBold(listOf(TextSegment("aa"), TextSegment("bb", bold = true)), 0, 4)
        assertEquals(out, TextSegment.deserialize(TextSegment.serialize(out)))
    }

    // ── El estado del botón ─────────────────────────────────────────────────────────

    @Test
    fun `todo el rango en negrita es activo`() {
        val state = computeToolbarStyle(BlockType.TEXT, listOf(TextSegment("aa", bold = true)), 0..2, null)
        assertTrue(state.isActive("b"))
        assertTrue(state.mixed.isEmpty())
    }

    @Test
    fun `un rango mixto es mixto y no activo`() {
        val tramos = listOf(TextSegment("aa"), TextSegment("bb", bold = true))
        val state = computeToolbarStyle(BlockType.TEXT, tramos, 0..4, null)
        assertTrue(state.isMixed("b"))
        assertFalse(state.isActive("b"), "a medias no puede pintarse como encendido")
    }

    @Test
    fun `un rango sin negrita no enciende nada`() {
        val state = computeToolbarStyle(BlockType.TEXT, listOf(TextSegment("aa")), 0..2, null)
        assertFalse(state.isActive("b"))
        assertFalse(state.isMixed("b"))
    }

    @Test
    fun `el estado mira el rango entero y no el primer caracter`() {
        // Empieza en un tramo normal pero contiene negrita: antes salía inactivo.
        val tramos = listOf(TextSegment("aa"), TextSegment("bb", bold = true))
        val state = computeToolbarStyle(BlockType.TEXT, tramos, 1..4, null)
        assertTrue(state.isMixed("b"))
    }

    @Test
    fun `una ecuacion dentro del rango no lo vuelve mixto`() {
        val tramos = listOf(
            TextSegment("aa", bold = true),
            TextSegment(text = "\$x\$", equationLatex = "x"),
            TextSegment("bb", bold = true)
        )
        val state = computeToolbarStyle(BlockType.TEXT, tramos, 0..6, null)
        assertTrue(state.isActive("b"), "la ecuación no toma estilos inline y no debería contar")
    }
}
