package com.example

import com.example.ui.settings.SettingsLayoutMode
import com.example.ui.settings.SettingsWidth
import com.example.ui.settings.settingsContentMaxWidthDp
import com.example.ui.settings.settingsLayoutFor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 059, RF-596/RF-597: el modo de ventana y el ancho de lectura salen de la clase de tamaño,
 * no de un ancho fijo. JVM puro; la parte que ninguna prueba de comportamiento puede ver.
 */
class SettingsLayoutTest {

    @Test
    fun `compact windows use a single pane`() {
        assertEquals(SettingsLayoutMode.SINGLE_PANE, settingsLayoutFor(SettingsWidth.COMPACT))
    }

    @Test
    fun `medium and expanded windows use list detail`() {
        assertEquals(SettingsLayoutMode.LIST_DETAIL, settingsLayoutFor(SettingsWidth.MEDIUM))
        assertEquals(SettingsLayoutMode.LIST_DETAIL, settingsLayoutFor(SettingsWidth.EXPANDED))
    }

    @Test
    fun `only expanded windows cap the reading width`() {
        assertEquals(0, settingsContentMaxWidthDp(SettingsWidth.COMPACT))
        assertEquals(0, settingsContentMaxWidthDp(SettingsWidth.MEDIUM))
        assertEquals(1200, settingsContentMaxWidthDp(SettingsWidth.EXPANDED))
    }
}
