package com.example

import com.example.ui.settings.lastCheckLabel
import com.example.ui.settings.releaseNotesTitle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Spec 049, RF-404. Etiquetas de presentación puras: sin Context ni Robolectric. */
class UpdatePresentationTest {

    @Test
    fun `last check label falls back when there is no check`() {
        assertEquals("nunca", lastCheckLabel(0L, "nunca") { "no debería llamarse" })
    }

    @Test
    fun `last check label uses the injected formatter`() {
        assertEquals("7:10 p. m.", lastCheckLabel(1_000L, "nunca") { "7:10 p. m." })
    }

    @Test
    fun `release notes title interpolates app and version`() {
        assertEquals(
            "Novedades de Secure Notes 14.0.1",
            releaseNotesTitle("Novedades de %s %s", "Secure Notes", "14.0.1")
        )
    }
}
