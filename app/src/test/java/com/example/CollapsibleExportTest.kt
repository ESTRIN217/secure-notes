package com.example

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TextSegment
import com.example.data.model.withSummarySegments
import com.example.util.RichTextConverter
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Enmienda 065a. Los exportadores con formato ven el resumen enriquecido del desplegable:
 * Markdown y HTML lo convierten; TXT y TTS siguen leyendo la proyección plana.
 */
class CollapsibleExportTest {

    private fun collapsible(): DataBlock = DataBlock(
        type = BlockType.COLLAPSIBLE,
        content = "",
        richTextJson = TextSegment.serialize(listOf(TextSegment("cuerpo", italic = true)))
    ).withSummarySegments(listOf(TextSegment("Título ", bold = true), TextSegment("rico")))

    @Test
    fun `markdown export keeps the summary formatting`() {
        val md = RichTextConverter.blocksToMarkdown(listOf(collapsible()))

        assertTrue(md.contains("<summary>"), md)
        assertTrue(md.contains("**Título **"), "el resumen perdió la negrita: $md")
    }

    @Test
    fun `html export keeps the summary formatting`() {
        val html = RichTextConverter.blocksToHtml(listOf(collapsible()))

        assertTrue(html.contains("<summary>"), html)
        assertTrue(html.contains("font-weight:bold"), "el resumen perdió la negrita: $html")
        assertTrue(html.contains("Título "), html)
    }
}
