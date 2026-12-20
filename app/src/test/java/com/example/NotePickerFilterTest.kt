package com.example

import com.example.data.model.DecryptedNote
import com.example.data.model.Note
import com.example.ui.filterPickerNotes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NotePickerFilterTest {

    @Test
    fun `excludes the current note and the deleted ones`() {
        val notes = listOf(noteOf(1, "uno"), noteOf(2, "dos"), noteOf(3, "tres", deleted = true))
        assertEquals(listOf(2), filterPickerNotes(notes, query = "", currentNoteId = 1).map { it.note.id })
    }

    @Test
    fun `matches title or content ignoring case`() {
        val notes = listOf(
            noteOf(1, "Informe", content = "resumen"),
            noteOf(2, "otros", content = "INFORME mensual")
        )
        assertEquals(listOf(1, 2), filterPickerNotes(notes, query = "informe", currentNoteId = 0).map { it.note.id })
    }

    @Test
    fun `returns nothing when no note matches`() {
        assertEquals(
            emptyList<DecryptedNote>(),
            filterPickerNotes(listOf(noteOf(1, "uno")), query = "zzz", currentNoteId = 0)
        )
    }

    private fun noteOf(
        id: Int,
        title: String,
        content: String = "",
        deleted: Boolean = false
    ) = DecryptedNote(
        note = Note(id = id, title = title, content = content, isDeleted = deleted),
        title = title,
        content = content,
        isDecryptionSuccessful = true
    )
}
