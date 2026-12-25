package com.example

import com.example.data.ai.noteAsInstructions
import com.example.data.meeting.meetingFormatEntryForNote
import com.example.data.model.Attachment
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.MeetingFormatEntry
import com.example.data.model.createRawContent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Spec 095: lógica pura de «Usar con la IA» desde el editor. JVM puro, sin Robolectric. */
class UseWithAiTest {

    private fun blocks(vararg pairs: Pair<BlockType, String>): String =
        DataBlock.serialize(pairs.map { (type, text) -> DataBlock(type = type, content = text) })

    @Test
    fun `instructions combine the title and the plain text body`() {
        val content = blocks(
            BlockType.HEADING2 to "Reglas",
            BlockType.TEXT to "Responde breve."
        )

        assertEquals("Mi agente\n\nReglas\nResponde breve.", noteAsInstructions("Mi agente", content))
    }

    @Test
    fun `instructions keep a callout as part of the body`() {
        val content = blocks(BlockType.CALLOUT to "Sé directo.")

        assertEquals("Sé directo.", noteAsInstructions("", content))
    }

    @Test
    fun `instructions use only the body when the title is blank`() {
        val content = blocks(BlockType.TEXT to "Cuerpo")

        assertEquals("Cuerpo", noteAsInstructions("   ", content))
    }

    @Test
    fun `a note with only a title is valid instructions`() {
        assertEquals("Eres un asistente conciso.", noteAsInstructions("  Eres un asistente conciso.  ", "[]"))
    }

    @Test
    fun `a blank note produces no instructions`() {
        assertEquals("", noteAsInstructions("   ", DataBlock.serialize(listOf(DataBlock(type = BlockType.TEXT, content = "  ")))))
    }

    @Test
    fun `attachments do not travel as instructions`() {
        val content = createRawContent(
            blocks(BlockType.TEXT to "Cuerpo"),
            listOf(Attachment(type = "image", path = "foto.png", name = "foto.png"))
        )

        assertEquals("Cuerpo", noteAsInstructions("", content))
    }

    @Test
    fun `a new note becomes a custom format with its title`() {
        val entry = meetingFormatEntryForNote(
            entries = emptyList(),
            noteId = 7,
            title = "  Mis reglas  ",
            fallbackName = "Formato personalizado",
            now = 1000L
        )

        assertEquals(MeetingFormatEntry(id = "custom_1000", noteId = 7, name = "Mis reglas"), entry)
    }

    @Test
    fun `a note without a title takes the fallback name`() {
        val entry = meetingFormatEntryForNote(
            entries = emptyList(),
            noteId = 7,
            title = "   ",
            fallbackName = "Formato personalizado",
            now = 1000L
        )

        assertEquals("Formato personalizado", entry?.name)
    }

    @Test
    fun `an unsaved note cannot become a format`() {
        assertNull(meetingFormatEntryForNote(emptyList(), 0, "Reglas", "Formato personalizado", 1000L))
    }

    @Test
    fun `a note already registered as a format reuses its entry`() {
        val existing = MeetingFormatEntry(id = "interview", noteId = 7, name = "Entrevistas")
        val other = MeetingFormatEntry(id = "custom_1", noteId = 8, name = "Otra")

        val entry = meetingFormatEntryForNote(
            entries = listOf(existing, other),
            noteId = 7,
            title = "Otro nombre",
            fallbackName = "Formato personalizado",
            now = 2000L
        )

        assertEquals(existing, entry)
    }

    @Test
    fun `a new format id never collides with an existing one`() {
        val existing = MeetingFormatEntry(id = "custom_1000", noteId = 8, name = "Otra")

        val entry = meetingFormatEntryForNote(
            entries = listOf(existing),
            noteId = 7,
            title = "Reglas",
            fallbackName = "Formato personalizado",
            now = 1000L
        )

        assertEquals("custom_1000_1", entry?.id)
        assertEquals(7, entry?.noteId)
    }
}
