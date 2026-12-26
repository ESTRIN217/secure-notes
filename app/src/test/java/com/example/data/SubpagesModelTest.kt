package com.example.data

import com.example.data.model.Note
import com.example.data.model.DataBlock
import com.example.data.model.BlockType
import com.example.data.model.toJson
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class SubpagesModelTest {
    @Test
    fun noteJsonPreservesSubpageFields() {
        val note = Note(id = 7, title = "Child", content = "encrypted", parentId = 3, sortOrder = 4)
        val restored = com.example.data.model.noteFromJson(note.toJson())

        assertEquals(3, restored.parentId)
        assertEquals(4, restored.sortOrder)
    }

    @Test
    fun noteJsonDefaultsMissingSubpageFields() {
        val json = org.json.JSONObject().apply {
            put("id", 8)
            put("title", "Legacy")
            put("content", "encrypted")
        }

        val restored = com.example.data.model.noteFromJson(json)

        assertEquals(null, restored.parentId)
        assertEquals(0, restored.sortOrder)
    }

    @Test
    fun blockStableIdSurvivesJsonRoundTrip() {
        val block = DataBlock(type = BlockType.PAGE, meta = mapOf("noteId" to "9"), id = 123L)
        val restored = DataBlock.fromJson(block.toJson())

        assertNotNull(restored.stableId)
        assertEquals(block.stableId, restored.stableId)
    }
}
