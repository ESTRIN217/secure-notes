package com.example

import com.example.data.model.BlockType
import com.example.ui.BlockGroupPosition
import com.example.ui.blockGroupPositions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Enmienda 061c, RNF-339: qué bloques expresivos consecutivos forman grupo y en qué posición.
 * JVM puro; ninguna prueba de UI podría verlo en este host.
 */
class BlockGroupingTest {

    @Test
    fun `an empty list has no groups`() {
        assertEquals(emptyList<BlockGroupPosition?>(), blockGroupPositions(emptyList()))
    }

    @Test
    fun `a lone expressive block is not a group`() {
        assertEquals(
            listOf(null, null, null),
            blockGroupPositions(listOf(BlockType.TEXT, BlockType.PAGE, BlockType.TEXT))
        )
    }

    @Test
    fun `mixed expressive blocks share one group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.PAGE, BlockType.PAGE_LINK, BlockType.COLLAPSIBLE))
        )
    }

    @Test
    fun `another block type breaks the group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 2),
                BlockGroupPosition(1, 2),
                null,
                null
            ),
            blockGroupPositions(listOf(BlockType.PAGE, BlockType.PAGE, BlockType.TEXT, BlockType.PAGE))
        )
    }

    @Test
    fun `quote and callout join the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 4),
                BlockGroupPosition(1, 4),
                BlockGroupPosition(2, 4),
                BlockGroupPosition(3, 4)
            ),
            blockGroupPositions(
                listOf(BlockType.CALLOUT, BlockType.QUOTE, BlockType.PAGE, BlockType.COLLAPSIBLE)
            )
        )
    }

    @Test
    fun `the table joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.PAGE, BlockType.TABLE, BlockType.CALLOUT))
        )
    }

    @Test
    fun `the drawing joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.COLLAPSIBLE, BlockType.DRAWING, BlockType.QUOTE))
        )
    }

    @Test
    fun `the image joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.IMAGE, BlockType.QUOTE, BlockType.DRAWING))
        )
    }

    @Test
    fun `the video joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.IMAGE, BlockType.VIDEO, BlockType.COLLAPSIBLE))
        )
    }

    @Test
    fun `the audio joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.AUDIO, BlockType.IMAGE, BlockType.COLLAPSIBLE))
        )
    }

    @Test
    fun `the code block joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.CODE_BLOCK, BlockType.QUOTE, BlockType.DRAWING))
        )
    }

    @Test
    fun `the file joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.FILE, BlockType.CODE_BLOCK, BlockType.AUDIO))
        )
    }

    @Test
    fun `the bookmark joins the expressive group`() {
        assertEquals(
            listOf(
                BlockGroupPosition(0, 3),
                BlockGroupPosition(1, 3),
                BlockGroupPosition(2, 3)
            ),
            blockGroupPositions(listOf(BlockType.BOOKMARK, BlockType.FILE, BlockType.QUOTE))
        )
    }

    @Test
    fun `the group position knows its ends`() {
        val middle = BlockGroupPosition(1, 3)
        assertEquals(false, middle.isFirst)
        assertEquals(false, middle.isLast)
        assertEquals(true, BlockGroupPosition(0, 3).isFirst)
        assertEquals(true, BlockGroupPosition(2, 3).isLast)
    }
}
