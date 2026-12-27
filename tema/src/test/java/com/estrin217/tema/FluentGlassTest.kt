package com.estrin217.tema

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FluentGlassTest {
    @Test
    fun `solo Fluent 2 tiene configuracion de cristal`() {
        AppThemes.all.forEach { theme ->
            if (theme.id == "windows_11_fluent") {
                assertNotNull(theme.glass)
            } else {
                assertNull(theme.glass)
            }
        }
    }

    @Test
    fun `Fluent 2 conserva Mica y bordes claros`() {
        val glass = AppThemes.windows11Fluent.glass!!

        assertEquals(0xFFF3F3F3.toInt(), glass.mica.argb())
        assertEquals(0x66FFFFFF, glass.surfaceTint.argb())
        assertEquals(0x4DFFFFFF, glass.border.argb())
        assertEquals(0x1A005FB8, glass.blueHalo.argb())
        assertEquals(0x18038387, glass.tealHalo.argb())
        assertEquals(0x188764B8, glass.purpleHalo.argb())
        assertTrue(glass.blurRadiusDp in 12f..32f)
    }

    @Test
    fun `el compositor conserva texto negro legible sobre Mica`() {
        val glass = AppThemes.windows11Fluent.glass!!
        val composed = compositeOver(glass.surfaceTint, glass.mica)

        assertTrue(Contrast.relativeLuminance(composed) > 0.0)
        assertTrue(Contrast.ratio(Color(0xFF1B1B1B), composed) >= 4.5)
    }
}
