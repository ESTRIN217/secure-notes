package com.estrin217.tema

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * El catálogo de temas: catorce entradas, un solo esquema por tema fijo, dos en `default` y ninguna entrada a
 * medias (spec 025, RF-160, RF-161; spec 101; spec 107; spec 111).
 *
 * Si mañana alguien añade un tema con un esquema pero sin su paleta, o intenta volver a darle dos lados a un
 * tema fijo, falla aquí y no en la pantalla de alguien.
 */
class ThemeCatalogTest {

    @Test
    fun `el catalogo tiene los catorce temas con su identificador`() {
        assertEquals(
            listOf(
                "dynamic", "default", "vscode_dark", "one_dark", "monokai", "github_light",
                "light", "tokyo_night", "dracula", "nord", "solarized_dark", "github_dark", "black_amoled",
                "windows_11_fluent",
            ),
            AppThemes.all.map { it.id },
            "los catorce temas del catálogo, en su orden",
        )
    }

    @Test
    fun `ningun identificador se repite`() {
        val repetidos = AppThemes.all.groupBy { it.id }.filterValues { it.size > 1 }.keys

        assertEquals(emptySet<String>(), repetidos, "identificadores repetidos: $repetidos")
    }

    @Test
    fun `un tema dinamico no declara colores propios`() {
        val dinamico = AppThemes.byId("dynamic")

        assertTrue(dinamico.isDynamic, "el tema dinámico es el único que no trae colores")
        assertNull(dinamico.isDark, "un tema dinámico no fija lado")
        assertNull(dinamico.scheme, "un tema dinámico no lleva esquema")
        assertNull(dinamico.syntax, "un tema dinámico no lleva paleta de resaltado")
    }

    @Test
    fun `cada tema fijo trae un solo esquema, su lado y su paleta`() {
        AppThemes.all.filter { !it.isDynamic && it.isDark != null }.forEach { tema ->
            assertTrue(tema.scheme != null, "${tema.id} sin esquema")
            assertNull(tema.darkScheme, "${tema.id} no puede tener un segundo esquema")
            assertTrue(tema.syntax != null, "${tema.id} sin paleta de resaltado")
        }
    }

    @Test
    fun `el tema adaptativo trae sus dos esquemas y su paleta`() {
        val adaptativo = AppThemes.default
        assertNull(adaptativo.isDark, "default ya no fija un solo lado")
        assertTrue(adaptativo.followsSystem, "default sigue al sistema")
        assertTrue(adaptativo.scheme != null && adaptativo.darkScheme != null, "default necesita sus dos lados")
        assertTrue(adaptativo.syntax != null, "default conserva su paleta")
    }

    @Test
    fun `el lado declarado coincide con la superficie del esquema`() {
        AppThemes.all.filter { !it.isDynamic && it.isDark != null }.forEach { tema ->
            val superficie = tema.scheme!!.surface
            val oscuro = tema.isDark!!
            assertEquals(
                oscuro,
                Contrast.relativeLuminance(superficie) < 0.5,
                "${tema.id}: isDark=$oscuro no coincide con la luminancia de su superficie",
            )
        }
        assertTrue(Contrast.relativeLuminance(AppThemes.default.scheme!!.surface) > 0.5, "default claro")
        assertTrue(Contrast.relativeLuminance(AppThemes.default.darkScheme!!.surface) < 0.5, "default oscuro")
    }

    @Test
    fun `los temas historicos conservan el lado que ya tenian`() {
        assertTrue(AppThemes.default.followsSystem)
        assertTrue(AppThemes.vscodeDark.isDark == true)
        assertTrue(AppThemes.oneDark.isDark == true)
        assertTrue(AppThemes.monokai.isDark == true)
        assertTrue(AppThemes.githubLight.isDark == false)
    }

    @Test
    fun `un tema a medio declarar no se puede construir`() {
        assertThrows(IllegalArgumentException::class.java) {
            AppTheme(id = "a_medias", isDynamic = false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppTheme(id = "a_medias", isDynamic = false, syntax = SyntaxThemes.OneDark)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppTheme(id = "a_medias", isDynamic = false, isDark = true, scheme = AppThemes.oneDark.scheme, syntax = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppTheme(id = "a_medias", isDynamic = true, isDark = false, scheme = AppThemes.default.scheme, syntax = SyntaxThemes.Standard)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppThemes.vscodeDark.copy(scheme = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppThemes.vscodeDark.copy(darkScheme = AppThemes.default.darkScheme)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppThemes.default.copy(darkScheme = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppThemes.default.copy(syntax = null)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppThemes.dynamic.copy(isDynamic = false)
        }
    }

    @Test
    fun `un identificador guardado devuelve su tema`() {
        AppThemes.all.forEach { tema ->
            assertSame(tema, AppThemes.byId(tema.id), "el identificador ${tema.id} no devolvió su tema")
        }
    }

    @Test
    fun `un identificador que no existe cae en el tema dinamico`() {
        listOf(null, "", "   ", "no_existe", "VSCODE_DARK", "default_v2").forEach { id ->
            assertSame(AppThemes.dynamic, AppThemes.byId(id), "el identificador '$id' debería caer en el dinámico")
        }
    }

    @Test
    fun `el tema dinamico es el que se usa cuando no se sabe cual es`() {
        assertSame(AppThemes.dynamic, AppThemes.byId(null))
        assertTrue(AppThemes.byId(null).isDynamic, "y es dinámico")
    }

    @Test
    fun `cada tema fijo lleva la paleta de su familia`() {
        assertSame(SyntaxThemes.VSCodeDark, AppThemes.byId("vscode_dark").syntax)
        assertSame(SyntaxThemes.OneDark, AppThemes.byId("one_dark").syntax)
        assertSame(SyntaxThemes.Monokai, AppThemes.byId("monokai").syntax)
        assertSame(SyntaxThemes.GitHubLight, AppThemes.byId("github_light").syntax)
        assertSame(SyntaxThemes.Standard, AppThemes.byId("default").syntax)
        assertSame(SyntaxThemes.Light, AppThemes.byId("light").syntax)
        assertSame(SyntaxThemes.TokyoNight, AppThemes.byId("tokyo_night").syntax)
        assertSame(SyntaxThemes.Dracula, AppThemes.byId("dracula").syntax)
        assertSame(SyntaxThemes.Nord, AppThemes.byId("nord").syntax)
        assertSame(SyntaxThemes.SolarizedDark, AppThemes.byId("solarized_dark").syntax)
        assertSame(SyntaxThemes.GitHubDark, AppThemes.byId("github_dark").syntax)
        assertSame(SyntaxThemes.BlackAmoled, AppThemes.byId("black_amoled").syntax)
        assertSame(SyntaxThemes.Fluent2, AppThemes.byId("windows_11_fluent").syntax)
    }

    @Test
    fun `el tema predeterminado conserva su morado claro`() {
        val claro = AppThemes.byId("default").scheme!!

        assertEquals(0xFF6650A4.toInt(), claro.primary.argb())
        assertEquals(0xFF625B71.toInt(), claro.secondary.argb())
        assertEquals(0xFF7D5260.toInt(), claro.tertiary.argb())
    }

    @Test
    fun `el tema predeterminado tiene su lado oscuro morado`() {
        val oscuro = AppThemes.byId("default").darkScheme!!

        assertEquals(0xFFD0BCFF.toInt(), oscuro.primary.argb())
        assertEquals(0xFFCCC2DC.toInt(), oscuro.secondary.argb())
        assertEquals(0xFFEFB8C8.toInt(), oscuro.tertiary.argb())
    }

    @Test
    fun `un tema generado no se parece a los morados de la linea base`() {
        AppThemes.all.filter { !it.isDynamic && it.id != "default" }.forEach { tema ->
            val esquema = tema.scheme!!
            assertNotEquals(0xFF6650A4, esquema.primary.argb(), "${tema.id} sigue siendo el morado de la línea base")
            assertNotEquals(0xFFFFFBFE, esquema.surface.argb(), "${tema.id} tiene una superficie morada de la línea base")
        }
    }

    @Test
    fun `black amoled es negro puro y light es blanco puro`() {
        val amoled = AppThemes.byId("black_amoled")
        val amoledScheme = amoled.scheme!!
        assertEquals(0xFF000000.toInt(), amoledScheme.background.argb(), "black_amoled.background")
        assertEquals(0xFF000000.toInt(), amoledScheme.surface.argb(), "black_amoled.surface")
        assertEquals(0xFF000000.toInt(), amoled.syntax!!.background.argb(), "black_amoled.syntax.background")
        assertTrue(amoled.isDark == true)

        val light = AppThemes.byId("light")
        val lightScheme = light.scheme!!
        assertEquals(0xFFFFFFFF.toInt(), lightScheme.background.argb(), "light.background")
        assertEquals(0xFFFFFFFF.toInt(), lightScheme.surface.argb(), "light.surface")
        assertEquals(0xFFFFFFFF.toInt(), light.syntax!!.background.argb(), "light.syntax.background")
        assertTrue(light.isDark == false)
    }

    @Test
    fun `los temas de Terminal conservan el fondo de su familia`() {
        val fondos = mapOf(
            "light" to 0xFFFFFFFF,
            "tokyo_night" to 0xFF1A1B26,
            "dracula" to 0xFF282A36,
            "nord" to 0xFF2E3440,
            "solarized_dark" to 0xFF002B36,
            "github_dark" to 0xFF0D1117,
            "black_amoled" to 0xFF000000,
        )
        fondos.forEach { (id, esperado) ->
            val esquema = AppThemes.byId(id).scheme!!
            assertEquals(esperado.toInt(), esquema.background.argb(), "$id background")
            assertEquals(esperado.toInt(), esquema.surface.argb(), "$id surface")
        }
    }

    @Test
    fun `vscode dark modern usa los colores de interfaz de Microsoft`() {
        val esquema = AppThemes.byId("vscode_dark").scheme!!

        assertEquals(0xFF1F1F1F.toInt(), esquema.background.argb(), "background")
        assertEquals(0xFF1F1F1F.toInt(), esquema.surface.argb(), "surface")
        assertEquals(0xFFCCCCCC.toInt(), esquema.onSurface.argb(), "onSurface")
        assertEquals(0xFF2B2B2B.toInt(), esquema.surfaceVariant.argb(), "surfaceVariant")
        assertEquals(0xFF9D9D9D.toInt(), esquema.onSurfaceVariant.argb(), "onSurfaceVariant")
        assertEquals(0xFF181818.toInt(), esquema.surfaceContainerLowest.argb(), "surfaceContainerLowest")
        assertEquals(0xFF1F1F1F.toInt(), esquema.surfaceContainerLow.argb(), "surfaceContainerLow")
        assertEquals(0xFF202020.toInt(), esquema.surfaceContainer.argb(), "surfaceContainer")
        assertEquals(0xFF2B2B2B.toInt(), esquema.surfaceContainerHigh.argb(), "surfaceContainerHigh")
        assertEquals(0xFF313131.toInt(), esquema.surfaceContainerHighest.argb(), "surfaceContainerHighest")
        assertEquals(0xFF181818.toInt(), esquema.surfaceDim.argb(), "surfaceDim")
        assertEquals(0xFF3C3C3C.toInt(), esquema.surfaceBright.argb(), "surfaceBright")
        assertEquals(0xFF3C3C3C.toInt(), esquema.outline.argb(), "outline")
        assertEquals(0xFF2B2B2B.toInt(), esquema.outlineVariant.argb(), "outlineVariant")
        assertEquals(0xFF4DAAFC.toInt(), esquema.primary.argb(), "primary")
        assertEquals(0xFF1F1F1F.toInt(), esquema.onPrimary.argb(), "onPrimary")
        assertEquals(0xFF264F78.toInt(), esquema.primaryContainer.argb(), "primaryContainer")
        assertEquals(0xFFFFFFFF.toInt(), esquema.onPrimaryContainer.argb(), "onPrimaryContainer")
        assertEquals(0xFF0078D4.toInt(), esquema.inversePrimary.argb(), "inversePrimary")
        assertEquals(0xFF4EC9B0.toInt(), esquema.secondary.argb(), "secondary")
        assertEquals(0xFF37373D.toInt(), esquema.secondaryContainer.argb(), "secondaryContainer")
        assertEquals(0xFFC586C0.toInt(), esquema.tertiary.argb(), "tertiary")
        assertEquals(0xFF443642.toInt(), esquema.tertiaryContainer.argb(), "tertiaryContainer")
        assertEquals(0xFFF85149.toInt(), esquema.error.argb(), "error")
        assertEquals(0xFF4F2A28.toInt(), esquema.errorContainer.argb(), "errorContainer")
    }

    @Test
    fun `windows 11 fluent 2 usa los colores claros de Fluent`() {
        val tema = AppThemes.byId("windows_11_fluent")
        assertTrue(tema.isDark == false, "es un tema fijo claro")
        val esquema = tema.scheme!!
        assertEquals(0xFFF3F3F3.toInt(), esquema.background.argb(), "background")
        assertEquals(0xFFFFFFFF.toInt(), esquema.surface.argb(), "surface")
        assertEquals(0xFF1B1B1B.toInt(), esquema.onBackground.argb(), "onBackground")
        assertEquals(0xFF1B1B1B.toInt(), esquema.onSurface.argb(), "onSurface")
        assertEquals(0xFFF0F0F0.toInt(), esquema.surfaceVariant.argb(), "surfaceVariant")
        assertEquals(0xFF5D5D5D.toInt(), esquema.onSurfaceVariant.argb(), "onSurfaceVariant")
        assertEquals(0xFFFFFFFF.toInt(), esquema.surfaceContainerLowest.argb(), "surfaceContainerLowest")
        assertEquals(0xFFFAFAFA.toInt(), esquema.surfaceContainerLow.argb(), "surfaceContainerLow")
        assertEquals(0xFFF3F3F3.toInt(), esquema.surfaceContainer.argb(), "surfaceContainer")
        assertEquals(0xFFEBEBEB.toInt(), esquema.surfaceContainerHigh.argb(), "surfaceContainerHigh")
        assertEquals(0xFFE5E5E5.toInt(), esquema.surfaceContainerHighest.argb(), "surfaceContainerHighest")
        assertEquals(0xFFE5E5E5.toInt(), esquema.surfaceDim.argb(), "surfaceDim")
        assertEquals(0xFFFFFFFF.toInt(), esquema.surfaceBright.argb(), "surfaceBright")
        assertEquals(0xFF8A8A8A.toInt(), esquema.outline.argb(), "outline")
        assertEquals(0xFFE0E0E0.toInt(), esquema.outlineVariant.argb(), "outlineVariant")
        assertEquals(0xFF1B1B1B.toInt(), esquema.inverseSurface.argb(), "inverseSurface")
        assertEquals(0xFFF3F3F3.toInt(), esquema.inverseOnSurface.argb(), "inverseOnSurface")
        assertEquals(0xFF005FB8.toInt(), esquema.primary.argb(), "primary")
        assertEquals(0xFFFFFFFF.toInt(), esquema.onPrimary.argb(), "onPrimary")
        assertEquals(0xFFD6E8F8.toInt(), esquema.primaryContainer.argb(), "primaryContainer")
        assertEquals(0xFF003A6D.toInt(), esquema.onPrimaryContainer.argb(), "onPrimaryContainer")
        assertEquals(0xFF4CC2FF.toInt(), esquema.inversePrimary.argb(), "inversePrimary")
        assertEquals(0xFF038387.toInt(), esquema.secondary.argb(), "secondary")
        assertEquals(0xFFFFFFFF.toInt(), esquema.onSecondary.argb(), "onSecondary")
        assertEquals(0xFFCCE8E8.toInt(), esquema.secondaryContainer.argb(), "secondaryContainer")
        assertEquals(0xFF003B3C.toInt(), esquema.onSecondaryContainer.argb(), "onSecondaryContainer")
        assertEquals(0xFF8764B8.toInt(), esquema.tertiary.argb(), "tertiary")
        assertEquals(0xFFFFFFFF.toInt(), esquema.onTertiary.argb(), "onTertiary")
        assertEquals(0xFFE8DDF4.toInt(), esquema.tertiaryContainer.argb(), "tertiaryContainer")
        assertEquals(0xFF3A1D63.toInt(), esquema.onTertiaryContainer.argb(), "onTertiaryContainer")
        assertEquals(0xFFC42B1C.toInt(), esquema.error.argb(), "error")
        assertEquals(0xFFFFFFFF.toInt(), esquema.onError.argb(), "onError")
        assertEquals(0xFFF9DFDC.toInt(), esquema.errorContainer.argb(), "errorContainer")
        assertEquals(0xFF6E1A12.toInt(), esquema.onErrorContainer.argb(), "onErrorContainer")
    }
    @Test
    fun `ningun tema genera un color fuera de sRGB`() {
        AppThemes.all.flatMap { tema ->
            listOfNotNull(tema.scheme, tema.darkScheme).flatMap { esquema ->
                esquema.roles().mapNotNull { (rol, color) ->
                    if (color.enGamutSrgb()) null else "${tema.id}.$rol"
                }
            }
        }.let { fuera ->
            assertTrue(fuera.isEmpty(), "roles fuera de sRGB: $fuera")
        }
    }

    @Test
    fun `el generador es el mismo para el mismo tema, se llame las veces que se llame`() {
        assertSame(AppThemes.default.scheme, AppThemes.default.scheme, "el catálogo debe guardar el esquema, no recalcularlo")
        assertSame(AppThemes.default.darkScheme, AppThemes.default.darkScheme, "también su lado oscuro")
        assertSame(AppThemes.oneDark.scheme, AppThemes.oneDark.scheme)
        assertSame(AppThemes.tokyoNight.scheme, AppThemes.tokyoNight.scheme)
    }

    @Test
    fun `los acentos de la paleta estandar son los del bloque de nota de siempre`() {
        val estandar = SyntaxThemes.Standard

        assertEquals(0xFF3B82F6.toInt(), estandar.keyword.argb())
        assertEquals(0xFF16A34A.toInt(), estandar.string.argb())
        assertEquals(0xFF8B93A3.toInt(), estandar.comment.argb())
        assertEquals(0xFF0891B2.toInt(), estandar.number.argb())
        assertEquals(0xFFA855F7.toInt(), estandar.function.argb())
        assertEquals(0xFFF59E0B.toInt(), estandar.variable.argb())
        assertEquals(0xFF0D9488.toInt(), estandar.operator.argb())
        assertEquals(0xFF3B82F6.toInt(), estandar.booleanNull.argb())
        assertEquals(0xFF10B981.toInt(), estandar.annotation.argb())
        assertEquals(0xFF9333EA.toInt(), estandar.type.argb())
        assertEquals(0xFF8B93A3.toInt(), estandar.punctuation.argb())
        assertEquals(0xFFF59E0B.toInt(), estandar.propertyKey.argb())
    }

    @Test
    fun `la paleta estandar se puede pintar entera, a diferencia de la del bloque`() {
        val estandar = SyntaxThemes.Standard

        listOf(
            "background" to estandar.background,
            "text" to estandar.text,
            "gutterBackground" to estandar.gutterBackground,
            "lineNumber" to estandar.lineNumber,
            "searchMatchBackground" to estandar.searchMatchBackground,
        ).forEach { (rol, color) ->
            assertNotEquals(Color.Unspecified, color, "la paleta estándar no puede tener $rol sin especificar")
        }
    }
}
