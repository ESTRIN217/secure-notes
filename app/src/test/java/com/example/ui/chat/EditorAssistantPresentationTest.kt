package com.example.ui.chat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 050 (RF-405…RF-415, RNF-240): decisión pura de presentación del asistente en el editor.
 * JVM puro, sin Robolectric.
 */
class EditorAssistantPresentationTest {

    @Test
    fun mobileWithoutSelection_isFullscreenNav() {
        assertEquals(
            EditorAssistantPresentation.FULLSCREEN_NAV,
            editorAssistantPresentation(isLargeScreen = false, hasSelection = false)
        )
    }

    @Test
    fun mobileWithSelection_isContextSheet() {
        assertEquals(
            EditorAssistantPresentation.CONTEXT_SHEET,
            editorAssistantPresentation(isLargeScreen = false, hasSelection = true)
        )
    }

    @Test
    fun tabletOrPc_withoutSelection_isDockedPanel() {
        assertEquals(
            EditorAssistantPresentation.DOCKED_PANEL,
            editorAssistantPresentation(isLargeScreen = true, hasSelection = false)
        )
    }

    @Test
    fun tabletOrPc_withSelection_isDockedPanel() {
        assertEquals(
            EditorAssistantPresentation.DOCKED_PANEL,
            editorAssistantPresentation(isLargeScreen = true, hasSelection = true)
        )
    }

    @Test
    fun largeScreenThreshold_is600dp() {
        assertEquals(false, isLargeScreenWidth(599))
        assertEquals(true, isLargeScreenWidth(600))
        assertEquals(
            EditorAssistantPresentation.FULLSCREEN_NAV,
            editorAssistantPresentation(isLargeScreenWidth(599), hasSelection = false)
        )
        assertEquals(
            EditorAssistantPresentation.DOCKED_PANEL,
            editorAssistantPresentation(isLargeScreenWidth(600), hasSelection = false)
        )
    }

    @Test
    fun dockedAssistantWidth_isFixed() {
        assertEquals(380, DOCKED_ASSISTANT_WIDTH_DP)
    }

    @Test
    fun selectedRangeText_extractsRange() {
        assertEquals("ell", selectedRangeText("hello", 1, 4))
    }

    @Test
    fun selectedRangeText_emptyWhenNoSelection() {
        assertEquals("", selectedRangeText("hello", 2, 2))
    }

    @Test
    fun selectedRangeText_clampsOutOfBounds() {
        assertEquals("hello", selectedRangeText("hello", -5, 99))
        assertEquals("o", selectedRangeText("hello", 4, 99))
    }

    @Test
    fun selectedRangeText_invertedRangeIsEmpty() {
        assertEquals("", selectedRangeText("hello", 4, 1))
    }

    @Test
    fun selectedRangeText_emptyText() {
        assertEquals("", selectedRangeText("", 0, 0))
        assertEquals("", selectedRangeText("", 0, 5))
    }
}
