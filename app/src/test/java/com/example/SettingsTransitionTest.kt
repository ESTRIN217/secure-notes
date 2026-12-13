package com.example

import com.example.ui.settings.SettingsDestination
import com.example.ui.settings.paneDirection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 058, RF-591: la dirección de la transición del panel de detalle sale del orden del
 * catálogo. JVM puro; ninguna prueba de comportamiento puede ver el sentido del deslizamiento.
 */
class SettingsTransitionTest {

    @Test
    fun `moving forward in the catalogue returns one`() {
        assertEquals(1, paneDirection(SettingsDestination.APPEARANCE, SettingsDestination.LANGUAGE))
    }

    @Test
    fun `moving backward returns minus one`() {
        assertEquals(-1, paneDirection(SettingsDestination.LANGUAGE, SettingsDestination.APPEARANCE))
    }

    @Test
    fun `the same destination has no direction`() {
        assertEquals(0, paneDirection(SettingsDestination.AI, SettingsDestination.AI))
    }

    @Test
    fun `the hub has no direction`() {
        assertEquals(0, paneDirection(SettingsDestination.HUB, SettingsDestination.APPEARANCE))
        assertEquals(0, paneDirection(SettingsDestination.APPEARANCE, SettingsDestination.HUB))
    }

    @Test
    fun `a sub screen outside the catalogue has no direction`() {
        assertEquals(0, paneDirection(SettingsDestination.APPEARANCE, SettingsDestination.UPDATE_DETAIL))
    }
}
