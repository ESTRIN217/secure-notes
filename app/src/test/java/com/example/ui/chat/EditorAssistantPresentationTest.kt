package com.example.ui.chat

import com.example.data.ai.FileAttachment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Spec 050 (RF-405…RF-415, RNF-240) y su enmienda 050a: decisión pura de presentación del
 * asistente en el editor y de los adjuntos de contexto. JVM puro, sin Robolectric.
 */
class EditorAssistantPresentationTest {

    @Test
    fun mobile_isFullscreenNav() {
        assertEquals(
            EditorAssistantPresentation.FULLSCREEN_NAV,
            editorAssistantPresentation(isLargeScreen = false)
        )
    }

    @Test
    fun tabletOrPc_isDockedPanel() {
        assertEquals(
            EditorAssistantPresentation.DOCKED_PANEL,
            editorAssistantPresentation(isLargeScreen = true)
        )
    }

    @Test
    fun largeScreenThreshold_is600dp() {
        assertEquals(false, isLargeScreenWidth(599))
        assertEquals(true, isLargeScreenWidth(600))
        assertEquals(
            EditorAssistantPresentation.FULLSCREEN_NAV,
            editorAssistantPresentation(isLargeScreenWidth(599))
        )
        assertEquals(
            EditorAssistantPresentation.DOCKED_PANEL,
            editorAssistantPresentation(isLargeScreenWidth(600))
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

    @Test
    fun contextAttachments_keepTheNote() {
        val result = editorContextAttachments(emptyList(), 4, "Mi nota", "cuerpo", "", "Selección")

        assertEquals(1, result.size)
        assertEquals("Mi nota", result[0].name)
        assertEquals("note:4", result[0].source)
    }

    @Test
    fun contextAttachments_addTheSelection() {
        val result = editorContextAttachments(emptyList(), 4, "Mi nota", "cuerpo", "texto elegido", "Selección")

        assertEquals(2, result.size)
        assertEquals("Selección", result[1].name)
        assertEquals("texto elegido", result[1].content)
        assertEquals("note:4:selection", result[1].source)
    }

    @Test
    fun contextAttachments_replaceThePreviousOnes() {
        val first = editorContextAttachments(emptyList(), 4, "Mi nota", "cuerpo", "vieja", "Selección")

        val second = editorContextAttachments(first, 4, "Mi nota", "cuerpo", "", "Selección")

        assertEquals(1, second.size, "la selección vieja no debe quedarse pegada")
        assertEquals("note:4", second[0].source)
    }

    @Test
    fun contextAttachments_keepManualOnes() {
        val manual = FileAttachment(name = "foto.png", content = "x", source = "external")

        val result = editorContextAttachments(listOf(manual), 4, "Mi nota", "cuerpo", "sel", "Selección")

        assertEquals(3, result.size)
        assertTrue(result.contains(manual))
    }
}
