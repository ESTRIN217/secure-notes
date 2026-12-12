package com.example.data.ai.tools

import com.example.data.ai.ToolParam
import com.example.data.ai.ToolSpec

object EditNoteTool {
    val spec = ToolSpec(
        name = "edit_note",
        description = "Edit ONE existing note. Pass only what changes; content is Markdown and replaces the body unless append is true. Use search_notes first to get its ID.",
        parameters = listOf(
            ToolParam("note_id", "string or integer", "Note ID or exact/partial title", true),
            ToolParam("title", "string", "New title; omit to keep the current one", false),
            ToolParam("content", "string", "Markdown content; omit to keep the current one", false),
            ToolParam("append", "boolean", "true adds content at the end instead of replacing it", false)
        )
    )
}
