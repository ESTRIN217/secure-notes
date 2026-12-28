package com.example.widget

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WidgetLayoutMetricsTest {

    @Test
    fun `adds eight dp after each item except the last`() {
        assertEquals(8, widgetGapAfter(index = 0, itemCount = 3))
        assertEquals(8, widgetGapAfter(index = 1, itemCount = 3))
        assertEquals(0, widgetGapAfter(index = 2, itemCount = 3))
    }

    @Test
    fun `does not add a gap for an empty or single item list`() {
        assertEquals(0, widgetGapAfter(index = 0, itemCount = 0))
        assertEquals(0, widgetGapAfter(index = 0, itemCount = 1))
    }

    @Test
    fun `does not add a gap for an index outside the list`() {
        assertEquals(0, widgetGapAfter(index = -1, itemCount = 2))
        assertEquals(0, widgetGapAfter(index = 2, itemCount = 2))
    }

    @Test
    fun `radial actions keep the minimum target`() {
        assertTrue(WIDGET_MIN_TARGET_DP >= 48)
    }
}
