package com.estrin217.tema

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

/**
 * Qué esquema y qué paleta usa cada tema (spec 025, RF-161, RF-166, RF-167, RF-168; spec 101; spec 111).
 *
 * El tema dinámico no tiene paleta propia y sus dos caídas son distintas a propósito: el editor cae a
 * `VSCodeDark` y el bloque de nota a `Standard`. Un tema fijo devuelve su único esquema sin preguntar el modo;
 * `default` elige su lado claro u oscuro; el dinámico no devuelve ninguno.
 */
class ThemeFallbackTest {

    @Test
    fun `el tema dinamico no tiene esquema propio`() {
        assertNull(AppThemes.schemeFor(AppThemes.dynamic, dark = false))
        assertNull(AppThemes.schemeFor(AppThemes.dynamic, dark = true))
    }

    @Test
    fun `un tema fijo devuelve su unico esquema`() {
        AppThemes.all.filter { !it.isDynamic && it.isDark != null }.forEach { tema ->
            assertSame(tema.scheme, AppThemes.schemeFor(tema, dark = false), "${tema.id} debe devolver su único esquema")
            assertSame(tema.scheme, AppThemes.schemeFor(tema, dark = true), "${tema.id} ignora el modo")
        }
    }

    @Test
    fun `el tema predeterminado elige su lado segun el modo`() {
        val tema = AppThemes.default
        assertSame(tema.scheme, AppThemes.schemeFor(tema, dark = false))
        assertSame(tema.darkScheme, AppThemes.schemeFor(tema, dark = true))
    }

    @Test
    fun `el editor usa la paleta del tema`() {
        assertSame(SyntaxThemes.VSCodeDark, AppThemes.editorPalette(AppThemes.byId("vscode_dark")))
        assertSame(SyntaxThemes.OneDark, AppThemes.editorPalette(AppThemes.byId("one_dark")))
        assertSame(SyntaxThemes.Monokai, AppThemes.editorPalette(AppThemes.byId("monokai")))
        assertSame(SyntaxThemes.GitHubLight, AppThemes.editorPalette(AppThemes.byId("github_light")))
        assertSame(SyntaxThemes.Light, AppThemes.editorPalette(AppThemes.byId("light")))
        assertSame(SyntaxThemes.TokyoNight, AppThemes.editorPalette(AppThemes.byId("tokyo_night")))
        assertSame(SyntaxThemes.Dracula, AppThemes.editorPalette(AppThemes.byId("dracula")))
        assertSame(SyntaxThemes.Nord, AppThemes.editorPalette(AppThemes.byId("nord")))
        assertSame(SyntaxThemes.SolarizedDark, AppThemes.editorPalette(AppThemes.byId("solarized_dark")))
        assertSame(SyntaxThemes.GitHubDark, AppThemes.editorPalette(AppThemes.byId("github_dark")))
        assertSame(SyntaxThemes.BlackAmoled, AppThemes.editorPalette(AppThemes.byId("black_amoled")))
        assertSame(SyntaxThemes.Fluent2, AppThemes.editorPalette(AppThemes.byId("windows_11_fluent")))
    }

    @Test
    fun `el editor del tema dinamico usa la paleta del editor de siempre`() {
        assertSame(SyntaxThemes.VSCodeDark, AppThemes.editorPalette(AppThemes.dynamic))
    }

    @Test
    fun `el bloque de nota usa la paleta del tema sin su superficie`() {
        val bloque = AppThemes.notePalette(AppThemes.byId("monokai"))
        val monokai = SyntaxThemes.Monokai

        assertEquals(monokai.keyword, bloque.keyword, "el keyword del bloque es el del tema")
        assertEquals(Color.Unspecified, bloque.background, "el fondo lo pone el tema Material, no la paleta")
        assertEquals(Color.Unspecified, bloque.text, "el texto base lo pone el tema Material")
    }

    @Test
    fun `el bloque de nota del tema dinamico usa los acentos de siempre`() {
        val bloque = AppThemes.notePalette(AppThemes.dynamic)
        val estandar = SyntaxThemes.Standard

        assertEquals(estandar.keyword, bloque.keyword)
        assertEquals(estandar.string, bloque.string)
        assertEquals(estandar.comment, bloque.comment)
        assertEquals(Color.Unspecified, bloque.background)
    }

    @Test
    fun `el editor y el bloque del tema dinamico caen a paletas distintas`() {
        assertSame(false, AppThemes.editorPalette(AppThemes.dynamic) == AppThemes.notePalette(AppThemes.dynamic), "el editor y el bloque no pueden caer a la misma paleta")
    }
}
