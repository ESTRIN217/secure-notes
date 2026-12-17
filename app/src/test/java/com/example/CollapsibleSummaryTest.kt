package com.example

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TextSegment
import com.example.data.model.SUMMARY_RICH_META
import com.example.data.model.summaryPlainText
import com.example.data.model.summarySegments
import com.example.data.model.withSummarySegments
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 065. El resumen del desplegable guarda el enriquecido y su proyección plana: quien solo
 * lee texto (búsqueda, exportaciones, TTS, notas antiguas) no puede quedarse sin él.
 */
class CollapsibleSummaryTest {

    @Test
    fun `a note without rich summary falls back to the plain text`() {
        val block = DataBlock(type = BlockType.COLLAPSIBLE, meta = mapOf("summary" to "Título"))

        assertEquals(listOf(TextSegment("Título")), block.summarySegments())
    }

    @Test
    fun `the rich summary wins over the plain projection`() {
        val enriquecido = listOf(TextSegment("Nuevo", bold = true))
        val block = DataBlock(
            type = BlockType.COLLAPSIBLE,
            meta = mapOf(
                "summary" to "proyección vieja",
                SUMMARY_RICH_META to TextSegment.serialize(enriquecido)
            )
        )

        assertEquals(enriquecido, block.summarySegments())
    }

    @Test
    fun `writing segments keeps the plain projection in sync`() {
        val enriquecido = listOf(TextSegment("Comprar "), TextSegment("leche", italic = true))
        val block = DataBlock(type = BlockType.COLLAPSIBLE, meta = mapOf("summary" to "viejo"))
            .withSummarySegments(enriquecido)

        assertEquals("Comprar leche", block.meta["summary"])
        assertEquals(enriquecido, block.summarySegments())
        assertEquals("Comprar leche", summaryPlainText(block.summarySegments()))
    }

    @Test
    fun `clearing the summary removes the rich data`() {
        val block = DataBlock(type = BlockType.COLLAPSIBLE)
            .withSummarySegments(listOf(TextSegment("algo", bold = true)))
            .withSummarySegments(emptyList())

        assertEquals(null, block.meta[SUMMARY_RICH_META])
        assertEquals("", block.meta["summary"])
        assertEquals(emptyList<TextSegment>(), block.summarySegments())
    }
}
