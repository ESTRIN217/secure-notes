package com.example

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TableData
import com.example.data.model.TextSegment
import com.example.data.model.summarySegments
import com.example.data.model.withSummarySegments
import com.example.ui.editor.NoteSearchSlot
import com.example.ui.editor.buildMatchRanges
import com.example.ui.editor.findNoteSearchMatches
import com.example.ui.editor.replaceAllNoteSearchMatches
import com.example.ui.editor.replaceMatchRange
import com.example.ui.editor.replaceMatchRanges
import com.example.ui.editor.replaceNoteSearchMatch
import com.example.ui.table.CellKey
import com.example.util.RichTextConverter.segmentsToPlainText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NoteSearchReplaceTest {

    @Test
    fun `reemplaza una coincidencia y conserva el formato`() {
        val segments = listOf(
            TextSegment("Hola ", bold = true),
            TextSegment("mundo", italic = true)
        )
        val result = replaceMatchRange(segments, 0..4, "Adiós")
        assertEquals("Adiós mundo", segmentsToPlainText(result))
        assertTrue(result.first().bold)
        assertEquals("Adiós ", result.first().text)
        assertEquals("mundo", result.last().text)
        assertTrue(result.last().italic)
    }

    @Test
    fun `reemplazar hola en negrita por hola conserva la negrita y el texto entero`() {
        val result = replaceMatchRange(listOf(TextSegment("hola", bold = true)), 0..4, "hola")
        assertEquals("hola", segmentsToPlainText(result))
        assertEquals("hola", result.single().text)
        assertTrue(result.single().bold)
    }

    @Test
    fun `reemplazar una palabra en negrita no pierde el texto que va detras`() {
        val segments = listOf(
            TextSegment("hola", bold = true),
            TextSegment(" mundo", italic = true)
        )
        val result = replaceMatchRange(segments, 0..4, "hola")
        assertEquals("hola mundo", segmentsToPlainText(result))
        assertEquals("hola", result.first().text)
        assertTrue(result.first().bold)
        assertEquals(" mundo", result.last().text)
        assertTrue(result.last().italic)
    }

    @Test
    fun `reemplazar hola en negrita de una nota legada conserva el formato y el texto completo`() {
        val blocks = listOf(DataBlock(type = BlockType.TEXT, content = "<b>hola</b>"))
        val match = findNoteSearchMatches(blocks, "hola").single()
        val replaced = replaceNoteSearchMatch(blocks, match, "hola").single()
        assertEquals("hola", segmentsToPlainText(replaced.ensureSegments()))
        assertTrue(replaced.ensureSegments().single().bold)
    }

    @Test
    fun `reemplaza todas las coincidencias de una sola pasada`() {
        val segments = listOf(TextSegment("abc abc"))
        val ranges = buildMatchRanges(
            cleanText = "abc abc",
            query = "abc",
            fullWord = false,
            caseSensitive = false,
            toRawIndex = { it }
        )
        val result = replaceMatchRanges(segments, ranges, "x")
        assertEquals("x x", segmentsToPlainText(result))
    }

    @Test
    fun `el reemplazo no vuelve a casar el texto insertado`() {
        val ranges = buildMatchRanges("aa", "a", false, false) { it }
        val result = replaceMatchRanges(listOf(TextSegment("aa")), ranges, "aa")
        assertEquals("aaaa", segmentsToPlainText(result))
    }

    @Test
    fun `reemplazar por vacio borra el texto de la coincidencia`() {
        val result = replaceMatchRange(listOf(TextSegment("hola mundo")), 0..5, "")
        assertEquals("mundo", segmentsToPlainText(result))
    }

    @Test
    fun `un rango vacio devuelve los mismos segmentos`() {
        val segments = listOf(TextSegment("hola"))
        assertSame(segments, replaceMatchRange(segments, 2..1, "x"))
        assertSame(segments, replaceMatchRange(segments, 2..2, "x"))
    }

    @Test
    fun `busca coincidencias en todos los bloques ignorando mayusculas`() {
        val blocks = listOf(
            DataBlock(type = BlockType.TEXT, content = "hola mundo"),
            DataBlock(
                type = BlockType.HEADING1,
                richTextJson = TextSegment.serialize(listOf(TextSegment("di hola", bold = true)))
            )
        )
        val matches = findNoteSearchMatches(blocks, "HOLA")
        assertEquals(2, matches.size)
        assertEquals(0, matches[0].blockIndex)
        assertEquals(NoteSearchSlot.CONTENT, matches[0].slot)
        assertEquals(0..4, matches[0].range)
        assertEquals(1, matches[1].blockIndex)
        assertEquals(3..7, matches[1].range)
    }

    @Test
    fun `reemplazar una coincidencia global solo cambia su bloque y conserva su formato`() {
        val blocks = listOf(
            DataBlock(type = BlockType.TEXT, content = "hola"),
            DataBlock(
                type = BlockType.HEADING1,
                richTextJson = TextSegment.serialize(listOf(TextSegment("hola", bold = true)))
            ),
            DataBlock(type = BlockType.TEXT, content = "otra")
        )
        val match = findNoteSearchMatches(blocks, "hola")[1]
        val replaced = replaceNoteSearchMatch(blocks, match, "adiós")
        assertEquals("hola", segmentsToPlainText(replaced[0].ensureSegments()))
        assertEquals("adiós", segmentsToPlainText(replaced[1].ensureSegments()))
        assertTrue(replaced[1].ensureSegments().single().bold)
        assertEquals("otra", segmentsToPlainText(replaced[2].ensureSegments()))
    }

    @Test
    fun `busca y reemplaza en texto tablas y resumen de toda la nota`() {
        val table = DataBlock(
            type = BlockType.TABLE,
            meta = mapOf("table" to TableData(rows = listOf(listOf("hola", "adios"))).toJson())
        )
        val collapsible = DataBlock(type = BlockType.COLLAPSIBLE, content = "hola dentro")
            .withSummarySegments(listOf(TextSegment("hola resumen", bold = true)))
        val blocks = listOf(
            DataBlock(type = BlockType.TEXT, content = "hola uno"),
            table,
            collapsible,
            DataBlock(type = BlockType.HORIZONTAL_RULE)
        )
        val matches = findNoteSearchMatches(blocks, "hola")
        assertEquals(4, matches.size)
        val cellMatch = matches.single { it.slot == NoteSearchSlot.TABLE_CELL }
        assertEquals(1, cellMatch.blockIndex)
        assertEquals(CellKey(0, 0), cellMatch.cell)
        assertEquals(NoteSearchSlot.SUMMARY, matches[2].slot)
        assertEquals(NoteSearchSlot.CONTENT, matches[3].slot)

        val replaced = replaceAllNoteSearchMatches(blocks, matches, "chau")
        assertEquals("chau uno", segmentsToPlainText(replaced[0].ensureSegments()))
        val newTable = TableData.fromJson(replaced[1].meta["table"])!!
        assertEquals("chau", newTable.cell(0, 0))
        assertEquals("adios", newTable.cell(0, 1))
        assertEquals("chau resumen", segmentsToPlainText(replaced[2].summarySegments()))
        assertTrue(replaced[2].summarySegments().single().bold)
        assertEquals("chau dentro", segmentsToPlainText(replaced[2].ensureSegments()))
    }
}
