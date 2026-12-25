package com.example.ui

import com.example.data.model.BlockType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Reglas de la creación de una nota de lista de tareas (spec 094, RF-94.2…RF-94.5).
 *
 * Son puras: deciden bloques y modo sin `android`, sin `Context` y sin Compose.
 */
class TaskListCreationTest {

    @Test
    fun `task list creation starts a new note with one unchecked task`() {
        val blocks = initialBlocksFor(noteId = 0, mode = NoteCreationMode.TASK_LIST)

        assertEquals(1, blocks.size)
        val block = blocks.single()
        assertEquals(BlockType.CHECKLIST_ITEM, block.type)
        assertEquals("false", block.meta["checked"])
        assertTrue(block.content.isEmpty())
        assertTrue(block.ensureSegments().all { it.text.isEmpty() })
    }

    @Test
    fun `normal creation starts empty`() {
        assertTrue(initialBlocksFor(noteId = 0, mode = NoteCreationMode.NORMAL).isEmpty())
    }

    @Test
    fun `existing note ignores task list mode on creation`() {
        assertTrue(initialBlocksFor(noteId = 5, mode = NoteCreationMode.TASK_LIST).isEmpty())
    }

    @Test
    fun `plus adds a new task in a task list draft`() {
        val block = blockAddedByPlus(noteId = 0, mode = NoteCreationMode.TASK_LIST)

        assertEquals(BlockType.CHECKLIST_ITEM, block.type)
        assertEquals("false", block.meta["checked"])
        assertTrue(block.content.isEmpty())
        assertNotEquals(block.id, blockAddedByPlus(noteId = 0, mode = NoteCreationMode.TASK_LIST).id)
    }

    @Test
    fun `plus keeps adding text in a normal note`() {
        val block = blockAddedByPlus(noteId = 0, mode = NoteCreationMode.NORMAL)

        assertEquals(BlockType.TEXT, block.type)
        assertTrue(block.meta.isEmpty())
    }

    @Test
    fun `plus ignores task list mode for an existing note`() {
        val block = blockAddedByPlus(noteId = 5, mode = NoteCreationMode.TASK_LIST)

        assertEquals(BlockType.TEXT, block.type)
        assertTrue(block.meta.isEmpty())
    }

    @Test
    fun `creation mode name restores known modes and falls back to normal`() {
        assertEquals(NoteCreationMode.TASK_LIST, noteCreationModeFromName("TASK_LIST"))
        assertEquals(NoteCreationMode.NORMAL, noteCreationModeFromName("NORMAL"))
        assertEquals(NoteCreationMode.NORMAL, noteCreationModeFromName(null))
        assertEquals(NoteCreationMode.NORMAL, noteCreationModeFromName("UNKNOWN"))
    }
}
