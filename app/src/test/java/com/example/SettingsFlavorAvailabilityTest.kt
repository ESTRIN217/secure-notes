package com.example

import com.example.ui.settings.CATEGORIES
import com.example.ui.settings.SettingsDestination
import com.example.ui.settings.SettingsGroup
import com.example.ui.settings.isUpdaterDestination
import com.example.ui.settings.resolveSettingsDestination
import com.example.ui.settings.settingsCategories
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Spec 113, RF-2 y RNF-1. Visibilidad del updater por flavor, sin Context ni Robolectric. */
class SettingsFlavorAvailabilityTest {

    @Test
    fun `full keeps the whole catalog with updates`() {
        assertEquals(CATEGORIES, settingsCategories(true))
        assertTrue(settingsCategories(true).any { it.destination == SettingsDestination.UPDATE })
    }

    @Test
    fun `independent hides only updates and keeps about`() {
        val categories = settingsCategories(false)
        assertEquals(10, categories.size)
        assertFalse(categories.any { it.destination == SettingsDestination.UPDATE })
        assertEquals(
            listOf(SettingsDestination.ABOUT),
            categories.filter { it.group == SettingsGroup.APP_INFO }.map { it.destination }
        )
        assertEquals(
            CATEGORIES.filterNot { it.destination == SettingsDestination.UPDATE },
            categories
        )
    }

    @Test
    fun `updater destinations fall back to hub without updater`() {
        val updaterDestinations = listOf(
            SettingsDestination.UPDATE,
            SettingsDestination.UPDATE_DETAIL,
            SettingsDestination.CHANGELOG
        )
        updaterDestinations.forEach { destination ->
            assertTrue(isUpdaterDestination(destination))
            assertEquals(
                SettingsDestination.HUB,
                resolveSettingsDestination(destination, hasUpdater = false)
            )
            assertEquals(destination, resolveSettingsDestination(destination, hasUpdater = true))
        }
    }

    @Test
    fun `non updater destinations stay available without updater`() {
        assertFalse(isUpdaterDestination(SettingsDestination.ABOUT))
        assertEquals(
            SettingsDestination.ABOUT,
            resolveSettingsDestination(SettingsDestination.ABOUT, hasUpdater = false)
        )
        assertEquals(
            SettingsDestination.HUB,
            resolveSettingsDestination(SettingsDestination.HUB, hasUpdater = false)
        )
    }
}
