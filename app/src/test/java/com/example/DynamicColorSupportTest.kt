package com.example

import com.estrin217.tema.AppThemes
import com.example.data.theme.DYNAMIC_COLOR_MIN_SDK
import com.example.data.theme.supportsDynamicColors
import com.example.data.theme.usableTheme
import com.example.data.theme.visibleThemes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** La disponibilidad de colores dinámicos se decide con una función pura (spec 111). */
class DynamicColorSupportTest {

    @Test
    fun `los colores dinamicos empiezan en Android 12`() {
        assertEquals(31, DYNAMIC_COLOR_MIN_SDK)
        listOf(28, 29, 30).forEach { assertFalse(supportsDynamicColors(it), "API $it no soporta colores dinámicos") }
        listOf(31, 34, 37).forEach { assertTrue(supportsDynamicColors(it), "API $it sí los soporta") }
    }

    @Test
    fun `el tema dinamico solo se ofrece cuando esta disponible`() {
        assertTrue(visibleThemes(dynamicColorSupported = true).any { it.id == AppThemes.dynamic.id })
        assertFalse(visibleThemes(dynamicColorSupported = false).any { it.isDynamic })
        assertEquals(AppThemes.all.size - 1, visibleThemes(dynamicColorSupported = false).size)
    }

    @Test
    fun `el tema dinamico no se puede aplicar donde no esta disponible`() {
        assertSame(AppThemes.default, usableTheme(AppThemes.dynamic, dynamicColorSupported = false))
        assertSame(AppThemes.dynamic, usableTheme(AppThemes.dynamic, dynamicColorSupported = true))
        assertSame(AppThemes.oneDark, usableTheme(AppThemes.oneDark, dynamicColorSupported = false))
    }
}
