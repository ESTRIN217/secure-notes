package com.example

import com.example.ui.settings.lastCheckLabel
import com.example.ui.settings.installFailureLabel
import com.example.ui.settings.releaseAgeDays
import com.example.ui.settings.releaseNotesTitle
import com.example.ui.settings.releaseSubtitle
import com.example.data.updates.InstallFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate

/** Spec 049, RF-404. Etiquetas de presentación puras: sin Context ni Robolectric. */
class UpdatePresentationTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 9)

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

    @Test
    fun `release age is omitted for today`() {
        assertNull(releaseAgeDays("2026-12-09", today))
    }

    @Test
    fun `release age counts yesterday and older days`() {
        assertEquals(1L, releaseAgeDays("2026-12-08", today))
        assertEquals(8L, releaseAgeDays("2026-12-01", today))
    }

    @Test
    fun `release age ignores invalid or future dates`() {
        assertNull(releaseAgeDays("", today))
        assertNull(releaseAgeDays("no-es-fecha", today))
        assertNull(releaseAgeDays("2027-01-01", today))
    }

    @Test
    fun `release subtitle joins date and age only when there is age`() {
        assertEquals("2026-12-01 · hace 8 días", releaseSubtitle("2026-12-01", "hace 8 días"))
        assertEquals("2026-12-09", releaseSubtitle("2026-12-09", null))
    }

    @Test
    fun `each install failure has its own label`() {
        assertEquals(R.string.update_install_failed_aborted, installFailureLabel(InstallFailure.ABORTED))
        assertEquals(R.string.update_install_failed_blocked, installFailureLabel(InstallFailure.BLOCKED))
        assertEquals(R.string.update_install_failed_conflict, installFailureLabel(InstallFailure.CONFLICT))
        assertEquals(R.string.update_install_failed_incompatible, installFailureLabel(InstallFailure.INCOMPATIBLE))
        assertEquals(R.string.update_install_failed_invalid, installFailureLabel(InstallFailure.INVALID))
        assertEquals(R.string.update_install_failed_storage, installFailureLabel(InstallFailure.STORAGE))
        assertEquals(R.string.update_install_failed_timeout, installFailureLabel(InstallFailure.TIMEOUT))
        assertEquals(R.string.update_install_failed_generic, installFailureLabel(InstallFailure.GENERIC))
    }
}
