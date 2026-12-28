package com.example.widget

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Decide el layout del widget rápido sin depender de Android ni de Glance. */
class QuickWidgetLayoutTest {

    @Test
    fun `one by one keeps only the plus button`() {
        assertEquals(QuickWidgetLayout.COMPACT, quickWidgetLayout(110f, 110f))
    }

    @Test
    fun `medium square shows the radial actions`() {
        assertEquals(QuickWidgetLayout.RADIAL, quickWidgetLayout(200f, 200f))
    }

    @Test
    fun `two by one widget shows the pill`() {
        assertEquals(QuickWidgetLayout.PILL, quickWidgetLayout(142f, 110f))
    }

    @Test
    fun `wide widget shows the action row even if it is short`() {
        assertEquals(QuickWidgetLayout.ROW, quickWidgetLayout(320f, 110f))
    }

    @Test
    fun `narrow and short widget is compact`() {
        assertEquals(QuickWidgetLayout.COMPACT, quickWidgetLayout(120f, 110f))
    }

    @Test
    fun `portrait widget keeps the radial layout`() {
        assertEquals(QuickWidgetLayout.RADIAL, quickWidgetLayout(120f, 200f))
    }
}
