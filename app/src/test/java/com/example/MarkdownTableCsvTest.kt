package com.example

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TableData
import com.example.data.model.TextSegment
import com.example.util.RichTextConverter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * El export Markdown incrusta las tablas como CSV (bloque ```csv) porque la tabla de tuberías
 * no puede con celdas ricas, con `|` ni con saltos de línea.
 */
class MarkdownTableCsvTest {

    private fun table(rows: List<List<String>>) = DataBlock(
        type = BlockType.TABLE,
        meta = mapOf("table" to TableData(rows = rows).toJson())
    )

    @Test
    fun `a table exports as an embedded csv block`() {
        val md = RichTextConverter.blocksToMarkdown(
            listOf(table(listOf(listOf("A", "B"), listOf("1", "2")))),
            tablesAsCsv = true
        )
        assertEquals("```csv\nA,B\n1,2\n```", md)
    }

    @Test
    fun `without the option the pipe table stays`() {
        val md = RichTextConverter.blocksToMarkdown(listOf(table(listOf(listOf("A", "B"), listOf("1", "2")))))
        assertTrue(md.contains("| --- | --- |"))
        assertFalse(md.contains("```csv"))
    }

    @Test
    fun `cells with comma quote or newline are escaped`() {
        val md = RichTextConverter.blocksToMarkdown(
            listOf(table(listOf(listOf("a,b", "say \"hi\"", "l1\nl2")))),
            tablesAsCsv = true
        )
        assertTrue(md.contains("\"a,b\""))
        assertTrue(md.contains("\"say \"\"hi\"\"\""))
        assertTrue(md.contains("\"l1\nl2\""))
    }

    @Test
    fun `rich cells go plain into the csv`() {
        val data = TableData(rows = listOf(listOf("hola")))
            .withCellSegments(0, 0, listOf(TextSegment(text = "hola", bold = true)))
        val block = DataBlock(type = BlockType.TABLE, meta = mapOf("table" to data.toJson()))
        assertEquals("```csv\nhola\n```", RichTextConverter.blocksToMarkdown(listOf(block), tablesAsCsv = true))
    }

    @Test
    fun `a cell with backticks grows the fence so the block does not close early`() {
        val md = RichTextConverter.blocksToMarkdown(
            listOf(table(listOf(listOf("a```b")))),
            tablesAsCsv = true
        )
        assertEquals("````csv\na```b\n````", md)
    }

    @Test
    fun `only the table changes in a mixed note`() {
        val blocks = listOf(
            DataBlock(BlockType.TEXT, "Hola"),
            table(listOf(listOf("A"), listOf("1"))),
            DataBlock(BlockType.TEXT, "Adiós")
        )
        val md = RichTextConverter.blocksToMarkdown(blocks, tablesAsCsv = true)
        assertTrue(md.contains("Hola"))
        assertTrue(md.contains("```csv\nA\n1\n```"))
        assertTrue(md.contains("Adiós"))
    }
}
