package com.example

import com.example.data.backup.RawBackup
import com.example.data.model.Note
import com.example.data.model.noteFromJson
import com.example.data.model.toJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Export JSON crudo v3: la fila completa de la nota, sin campos derivados. JVM puro. */
class RawBackupTest {

    private fun fullNote() = Note(
        id = 7,
        title = "Título cifrado",
        content = "abc:def:ghi",
        isEncrypted = true,
        salt = "sal",
        iv = "vector",
        lastModified = 1234L,
        tagsJson = "[\"uno\",\"dos\"]",
        backgroundColor = -16,
        backgroundImagePath = "/data/fondo.png",
        isArchived = true,
        isFavorite = true,
        categoryId = "cat",
        isPinned = true,
        isDeleted = true,
        deletedAt = 99L
    )

    @Test
    fun `the raw export is version 3 and keeps the format marker`() {
        val root = RawBackup.root(emptyList(), exportedAt = 42L)
        assertEquals("secure-notes-export", root.getString("format"))
        assertEquals(3, root.getInt("version"))
        assertEquals(42L, root.getLong("exportedAt"))
        assertEquals(0, root.getJSONArray("notes").length())
    }

    @Test
    fun `every field of the note survives the round trip`() {
        val note = fullNote()
        assertEquals(note, noteFromJson(note.toJson()))
    }

    @Test
    fun `an encrypted row keeps its ciphertext and salt`() {
        val restored = noteFromJson(
            RawBackup.root(listOf(fullNote()), 1L).getJSONArray("notes").getJSONObject(0)
        )
        assertTrue(restored.isEncrypted)
        assertEquals("abc:def:ghi", restored.content)
        assertEquals("sal", restored.salt)
        assertEquals("vector", restored.iv)
    }

    @Test
    fun `the export carries no derived fields`() {
        val entry = RawBackup.root(listOf(fullNote()), 1L).getJSONArray("notes").getJSONObject(0)
        assertFalse(entry.has("summary"))
        assertFalse(entry.has("contentBlocks"))
        assertFalse(entry.has("rawContent"))
    }

    @Test
    fun `null columns come back as null`() {
        val restored = noteFromJson(Note(id = 1, title = "n", content = "c").toJson())
        assertNull(restored.backgroundColor)
        assertNull(restored.backgroundImagePath)
        assertNull(restored.categoryId)
    }
}
