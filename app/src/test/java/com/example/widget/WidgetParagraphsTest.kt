package com.example.widget

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Decide sin `Context`: cómo partir el texto plano de una nota para el widget de una nota. */
class WidgetParagraphsTest {

    @Test
    fun `keeps every non blank line in order`() {
        assertEquals(
            listOf("uno", "dos", "tres"),
            widgetParagraphs("uno\n\n dos \n\ntres\n")
        )
    }

    @Test
    fun `blank text has no paragraphs`() {
        assertEquals(emptyList<String>(), widgetParagraphs(" \n \n"))
    }

    @Test
    fun `preserves long paragraphs for scrolling`() {
        val first = "a".repeat(200)
        val second = "b".repeat(200)

        assertEquals(listOf(first, second), widgetParagraphs("$first\n\n$second"))
    }
}
