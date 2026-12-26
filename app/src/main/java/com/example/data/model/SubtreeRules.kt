package com.example.data.model

object SubtreeRules {
    fun ancestors(noteId: Int, notes: List<Note>): List<Note> {
        val byId = notes.associateBy { it.id }
        val reversed = mutableListOf<Note>()
        val seen = mutableSetOf<Int>()
        var current = byId[noteId]
        while (current != null && seen.add(current.id)) {
            reversed += current
            current = current.parentId?.let { byId[it] }
        }
        return reversed.asReversed()
    }

    fun descendants(noteId: Int, notes: List<Note>): List<Note> {
        val root = notes.firstOrNull { it.id == noteId } ?: return emptyList()
        val result = mutableListOf<Note>()
        val stack = ArrayDeque<Note>()
        stack.addLast(root)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            result += current
            children(current.id, notes).asReversed().forEach { stack.addLast(it) }
        }
        return result
    }

    fun children(parentId: Int?, notes: List<Note>): List<Note> =
        notes.filter { it.parentId == parentId }
            .sortedWith(compareBy<Note> { it.sortOrder }.thenBy { it.id })

    fun canMove(noteId: Int, newParentId: Int?, notes: List<Note>): Boolean {
        if (newParentId == noteId) return false
        if (newParentId == null) return true
        val blocked = descendants(noteId, notes).map { it.id }.toSet()
        return newParentId !in blocked
    }

    fun restoreParentId(parentId: Int?, parentIsDeleted: Boolean): Int? =
        if (parentId != null && parentIsDeleted) null else parentId
}
