package com.example

import com.example.data.meeting.contentWithoutDuplicateTitle
import com.example.data.meeting.formatInstruction
import com.example.data.model.Attachment
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.createRawContent
import com.example.data.model.parseNoteContentAndAttachments
import com.example.util.RichTextConverter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Spec 080: lo que de una nota de formato viaja al modelo y su reparación. JVM puro, sin Robolectric. */
class MeetingFormatContentTest {

    private val template = """
        <callout>
        **Consejo de Secure Notes:** Edita esta página.
        </callout>

        ## **📖** Contexto

        Reunión de equipo.
    """.trimIndent()

    @Test
    fun `the callout that holds an aside is not sent to the model`() {
        val instruction = formatInstruction(template, "Standup")
        assertFalse(instruction.contains("Consejo"))
        assertTrue(instruction.contains("Contexto"))
        assertTrue(instruction.contains("Reunión de equipo"))
    }

    @Test
    fun `the heading that repeats the title is not sent`() {
        val instruction = formatInstruction("# Standup\n\n## Contexto\n\nCuerpo", "Standup")
        assertFalse(instruction.contains("Standup"))
        assertTrue(instruction.contains("Contexto"))
        assertTrue(instruction.contains("Cuerpo"))
    }

    @Test
    fun `a heading that is not the title stays`() {
        val instruction = formatInstruction("# Otra cosa\n\nCuerpo", "Standup")
        assertTrue(instruction.contains("Otra cosa"))
    }

    @Test
    fun `callouts already stored as blocks are not sent either`() {
        val content = DataBlock.serialize(
            listOf(
                DataBlock(BlockType.HEADING1, "Standup"),
                DataBlock(BlockType.CALLOUT, "Consejo para mí"),
                DataBlock(BlockType.TEXT, "Cuerpo")
            )
        )
        val instruction = formatInstruction(content, "Standup")
        assertFalse(instruction.contains("Consejo para mí"))
        assertFalse(instruction.contains("Standup"))
        assertTrue(instruction.contains("Cuerpo"))
    }

    @Test
    fun `repair removes only the duplicated heading`() {
        val repaired = contentWithoutDuplicateTitle("# Standup\n\n## Contexto", "Standup")
        assertNotNull(repaired)
        val blocks = RichTextConverter.contentToBlocks(repaired!!)
        assertEquals(listOf(BlockType.HEADING2), blocks?.map { it.type })
    }

    @Test
    fun `repair does nothing when there is no duplicated title`() {
        assertNull(contentWithoutDuplicateTitle("# Otra cosa\n\nCuerpo", "Standup"))
        assertNull(contentWithoutDuplicateTitle("Cuerpo", "Standup"))
        assertNull(contentWithoutDuplicateTitle("", "Standup"))
    }

    @Test
    fun `repair keeps the attachments`() {
        val original = createRawContent(
            "# Standup\n\nCuerpo",
            listOf(Attachment(type = "image", path = "a.png", name = "a"))
        )
        val repaired = contentWithoutDuplicateTitle(original, "Standup")
        assertNotNull(repaired)
        val (text, attachments) = parseNoteContentAndAttachments(repaired!!)
        assertEquals(1, attachments.size)
        assertFalse(text.contains("Standup"))
        assertTrue(text.contains("Cuerpo"))
    }
}
