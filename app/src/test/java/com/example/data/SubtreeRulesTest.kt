package com.example.data

import com.example.data.model.Note
import com.example.data.model.SubtreeRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SubtreeRulesTest {
    private val notes = listOf(
        Note(id = 1, title = "Root", content = "", parentId = null),
        Note(id = 2, title = "A", content = "", parentId = 1),
        Note(id = 3, title = "B", content = "", parentId = 1),
        Note(id = 4, title = "A1", content = "", parentId = 2),
        Note(id = 5, title = "A2", content = "", parentId = 2)
    )

    @Test
    fun ancestorsAreRootToCurrent() {
        assertEquals(listOf(1, 2, 4), SubtreeRules.ancestors(4, notes).map { it.id })
    }

    @Test
    fun descendantsAreCompleteAndIterative() {
        assertEquals(listOf(1, 2, 4, 5, 3), SubtreeRules.descendants(1, notes).map { it.id })
    }

    @Test
    fun moveRejectsSelfAndDescendants() {
        assertTrue(SubtreeRules.canMove(1, null, notes))
        assertTrue(SubtreeRules.canMove(2, 3, notes))
        assertFalse(SubtreeRules.canMove(2, 4, notes))
        assertFalse(SubtreeRules.canMove(2, 2, notes))
    }

    @Test
    fun restorePromotesChildIfParentIsDeleted() {
        assertEquals(null, SubtreeRules.restoreParentId(parentId = 1, parentIsDeleted = true))
        assertEquals(1, SubtreeRules.restoreParentId(parentId = 1, parentIsDeleted = false))
    }

    @Test
    fun childrenUseOrderAndStableIdTieBreak() {
        val siblings = listOf(
            Note(id = 8, title = "Second", content = "", parentId = 1, sortOrder = 2),
            Note(id = 7, title = "First", content = "", parentId = 1, sortOrder = 1),
            Note(id = 6, title = "Tie", content = "", parentId = 1, sortOrder = 1)
        )
        assertEquals(listOf(6, 7, 8), SubtreeRules.children(1, siblings).map { it.id })
    }
}
