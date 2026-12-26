package com.example.data

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.PageBlockRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PageBlockRulesTest {
    @Test
    fun ownerPageRewritesInternalReferenceOnly() {
        val map = mapOf(10 to 100, 11 to 101)
        val page = DataBlock(type = BlockType.PAGE, meta = mapOf("noteId" to "10"))
        val link = DataBlock(type = BlockType.PAGE_LINK, meta = mapOf("noteId" to "11"))

        val clone = PageBlockRules.rewriteCloneReferences(listOf(page, link), map)

        assertEquals("100", clone[0].meta["noteId"])
        assertEquals("11", clone[1].meta["noteId"])
    }

    @Test
    fun ownerPageKeepsInvalidReferenceOutOfCloneMap() {
        val page = DataBlock(type = BlockType.PAGE, meta = mapOf("noteId" to "999"))

        val clone = PageBlockRules.rewriteCloneReferences(listOf(page), mapOf(10 to 100))

        assertEquals("999", clone[0].meta["noteId"])
    }

    @Test
    fun pageLinkNeverChangesParentIdIsPureRule() {
        assertNull(PageBlockRules.pageLinkParentId())
    }
}
