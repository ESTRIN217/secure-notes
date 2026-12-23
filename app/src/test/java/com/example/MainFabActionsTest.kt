package com.example

import com.example.ui.MainContentView
import com.example.ui.mainFabActions
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Reglas del FAB contextual de la spec 081 (RF-941…RF-944): en la vista Archivos se ocultan texto, audio,
 * dibujo e imagen, y aparecen Abrir y Nuevo; en Notas ocurre lo contrario.
 */
class MainFabActionsTest {

    @Test
    fun `notes view keeps the note actions and hides open and new file`() {
        val actions = mainFabActions(MainContentView.NOTES, aiEnabled = true)
        assertTrue(actions.image)
        assertTrue(actions.drawing)
        assertTrue(actions.audio)
        assertTrue(actions.text)
        assertTrue(actions.markupEditor)
        assertTrue(actions.importFile)
        assertTrue(actions.floatingMode)
        assertTrue(actions.aiAssistant)
        assertFalse(actions.open)
        assertFalse(actions.newFile)
    }

    @Test
    fun `files view hides note media actions and shows open and new file`() {
        val actions = mainFabActions(MainContentView.FILES, aiEnabled = true)
        assertFalse(actions.image)
        assertFalse(actions.drawing)
        assertFalse(actions.audio)
        assertFalse(actions.text)
        assertTrue(actions.open)
        assertTrue(actions.newFile)
        assertTrue(actions.markupEditor)
        assertTrue(actions.importFile)
        assertTrue(actions.floatingMode)
        assertTrue(actions.aiAssistant)
    }

    @Test
    fun `ai assistant follows aiEnabled in both views`() {
        for (view in MainContentView.entries) {
            assertEquals(false, mainFabActions(view, aiEnabled = false).aiAssistant)
            assertEquals(true, mainFabActions(view, aiEnabled = true).aiAssistant)
        }
    }
}
