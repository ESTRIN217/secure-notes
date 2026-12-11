package com.example

import com.example.ui.groupByDivider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 053, RF-475: los grupos de la hoja de bloques se deciden por divisores. JVM puro: la regla
 * no toca Compose y ninguna prueba de UI podría verla en este host.
 */
class BlockSheetGroupingTest {

    @Test
    fun `an empty list has no groups`() {
        assertEquals(emptyList<List<String>>(), groupByDivider(emptyList<String>()) { it == "|" })
    }

    @Test
    fun `without dividers everything is one group`() {
        assertEquals(
            listOf(listOf("a", "b", "c")),
            groupByDivider(listOf("a", "b", "c")) { it == "|" }
        )
    }

    @Test
    fun `a leading divider does not create an empty group`() {
        assertEquals(
            listOf(listOf("|", "a", "b")),
            groupByDivider(listOf("|", "a", "b")) { it == "|" }
        )
    }

    @Test
    fun `each divider opens a group and belongs to it`() {
        assertEquals(
            listOf(listOf("a", "b"), listOf("|", "c"), listOf("|", "d", "e")),
            groupByDivider(listOf("a", "b", "|", "c", "|", "d", "e")) { it == "|" }
        )
    }

    @Test
    fun `consecutive dividers produce single item groups`() {
        assertEquals(
            listOf(listOf("a"), listOf("|"), listOf("|", "b")),
            groupByDivider(listOf("a", "|", "|", "b")) { it == "|" }
        )
    }

    @Test
    fun `a trailing divider is its own group`() {
        assertEquals(
            listOf(listOf("a"), listOf("|")),
            groupByDivider(listOf("a", "|")) { it == "|" }
        )
    }
}
