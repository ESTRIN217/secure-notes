package com.example

import com.example.data.model.NavigationSection
import com.example.ui.mainViewSwitcherVisible
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Regla de visibilidad de la píldora flotante de Main (spec 104): se oculta en Papelera y con selección
 * múltiple, y sigue visible en el resto de secciones sin selección.
 */
class MainViewSwitcherVisibilityTest {

    @Test
    fun `switcher is hidden in trash without selection`() {
        assertFalse(mainViewSwitcherVisible(selectionActive = false, section = NavigationSection.TRASH))
    }

    @Test
    fun `switcher stays visible in other sections without selection`() {
        for (section in NavigationSection.entries.filter { it != NavigationSection.TRASH }) {
            assertTrue(mainViewSwitcherVisible(selectionActive = false, section = section))
        }
    }

    @Test
    fun `switcher is hidden with active selection in every section`() {
        for (section in NavigationSection.entries) {
            assertFalse(mainViewSwitcherVisible(selectionActive = true, section = section))
        }
    }
}
