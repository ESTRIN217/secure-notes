package com.example.data.ai.tools

import com.example.data.ai.ToolSpec
import com.example.data.ai.ToolParam

object GetNoteTool {
    val spec = ToolSpec(
        name = "get_note",
        description = "Get full content of ONE note already found. Use only after search_notes, with an ID or exact title it returned. For finding notes, use search_notes.",
        parameters = listOf(
            ToolParam(
                "note_id",
                "string or integer",
                "Note ID or exact/partial title (a title also works)",
                true
            )
        )
    )
}
