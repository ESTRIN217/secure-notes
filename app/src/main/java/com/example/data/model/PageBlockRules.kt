package com.example.data.model

object PageBlockRules {
    fun rewriteCloneReferences(
        blocks: List<DataBlock>,
        oldToNewIds: Map<Int, Int>
    ): List<DataBlock> = blocks.map { block ->
        if (block.type != BlockType.PAGE) return@map block
        val oldId = block.meta["noteId"]?.toIntOrNull() ?: return@map block
        val newId = oldToNewIds[oldId] ?: return@map block
        block.copy(meta = block.meta + ("noteId" to newId.toString()))
    }

    fun pageLinkParentId(): Int? = null
}
