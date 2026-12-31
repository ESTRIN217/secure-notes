package com.estrin217.tema

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Todos los esquemas fijos del catálogo tienen que verse bien, y «verse bien» se mide (spec 025, RF-161,
 * RNF-101; spec 101).
 *
 * Los umbrales son los de AA y **no bajan**: 4.5 para texto normal y 3 para el acento, que a veces va en grande.
 * Si un par falla, lo que se toca es el color de ese tema, no el número de aquí.
 */
class TonalSchemeContrastTest {

    @Test
    fun `el texto se lee sobre su superficie`() {
        porCadaEsquema { tema, esquema ->
            exigir(4.5, esquema.onSurface, esquema.surface, "$tema: onSurface/surface")
            exigir(4.5, esquema.onBackground, esquema.background, "$tema: onBackground/background")
            exigir(4.5, esquema.onSurfaceVariant, esquema.surfaceVariant, "$tema: onSurfaceVariant/surfaceVariant")
            exigir(4.5, esquema.onSurfaceVariant, esquema.surface, "$tema: onSurfaceVariant/surface")
        }
    }

    @Test
    fun `el acento se ve sobre su superficie`() {
        porCadaEsquema { tema, esquema ->
            exigir(3.0, esquema.primary, esquema.surface, "$tema: primary/surface")
            exigir(3.0, esquema.secondary, esquema.surface, "$tema: secondary/surface")
            exigir(3.0, esquema.tertiary, esquema.surface, "$tema: tertiary/surface")
            exigir(3.0, esquema.primary, esquema.background, "$tema: primary/background")
        }
    }

    @Test
    fun `el color de acento se lee sobre su propio color`() {
        porCadaEsquema { tema, esquema ->
            exigir(4.5, esquema.onPrimary, esquema.primary, "$tema: onPrimary/primary")
            exigir(4.5, esquema.onSecondary, esquema.secondary, "$tema: onSecondary/secondary")
            exigir(4.5, esquema.onTertiary, esquema.tertiary, "$tema: onTertiary/tertiary")
            exigir(4.5, esquema.onPrimaryContainer, esquema.primaryContainer, "$tema: onPrimaryContainer")
            exigir(4.5, esquema.onSecondaryContainer, esquema.secondaryContainer, "$tema: onSecondaryContainer")
            exigir(4.5, esquema.onTertiaryContainer, esquema.tertiaryContainer, "$tema: onTertiaryContainer")
        }
    }

    @Test
    fun `el error se lee en todos los temas`() {
        porCadaEsquema { tema, esquema ->
            exigir(4.5, esquema.onError, esquema.error, "$tema: onError/error")
            exigir(4.5, esquema.onErrorContainer, esquema.errorContainer, "$tema: onErrorContainer")
            exigir(3.0, esquema.error, esquema.surface, "$tema: error/surface")
        }
    }

    @Test
    fun `los contenedores de superficie se distinguen entre si`() {
        porCadaEsquema { tema, esquema ->
            val distintos = listOf(
                esquema.surfaceContainerLowest,
                esquema.surfaceContainerLow,
                esquema.surfaceContainer,
                esquema.surfaceContainerHigh,
                esquema.surfaceContainerHighest,
            ).toSet().size

            assertTrue(distintos >= 4, "$tema: solo hay $distintos contenedores distintos")
        }
    }

    @Test
    fun `el velo es negro en todos los temas`() {
        porCadaEsquema { tema, esquema ->
            val velo = Contrast.relativeLuminance(esquema.scrim)
            assertTrue(velo < 0.01, "$tema: el velo debería ser negro (luminancia $velo)")
        }
    }

    @Test
    fun `cada tema tiene el lado que declara`() {
        AppThemes.all.filter { !it.isDynamic }.forEach { tema ->
            ladosDe(tema).forEach { (oscuro, esquema) ->
                val superficie = esquema.surface
                if (oscuro) {
                    assertTrue(Contrast.relativeLuminance(superficie) < 0.2, "${tema.id}: un tema oscuro debería tener superficie oscura")
                } else {
                    assertTrue(Contrast.relativeLuminance(superficie) > 0.8, "${tema.id}: un tema claro debería tener superficie clara")
                }
            }
        }
    }

    @Test
    fun `ningun acento se ha quedado sin color al ajustar el tono`() {
        // El ajuste de tono mueve el acento para cumplir el contraste; si se pasara de un extremo, el acento
        // acabaría en negro en claro o en blanco en oscuro, que es un color pero no un tema. El cian puro de
        // Black (AMOLED) se queda en 0.81 por ser un color de Terminal, no por un ajuste desbocado.
        porCadaEsquema { tema, esquema ->
            val luminancia = Contrast.relativeLuminance(esquema.primary)
            assertTrue(luminancia in 0.02..0.9, "$tema: el acento se ha ido al extremo (luminancia $luminancia)")
        }
    }

    /** Recorre los esquemas de todos los temas con colores propios, incluidos los dos de `default`. */
    private fun porCadaEsquema(comprobacion: (tema: String, esquema: ColorScheme) -> Unit) {
        AppThemes.all.filter { !it.isDynamic }.forEach { theme ->
            ladosDe(theme).forEach { (oscuro, esquema) ->
                val sufijo = if (theme.isDark == null) if (oscuro) "_dark" else "_light" else ""
                comprobacion("${theme.id}$sufijo", esquema)
            }
        }
    }

    private fun ladosDe(tema: AppTheme): List<Pair<Boolean, ColorScheme>> =
        if (tema.isDark == null) {
            listOf(false to tema.scheme!!, true to tema.darkScheme!!)
        } else {
            listOf(tema.isDark to tema.scheme!!)
        }

    private fun exigir(minimo: Double, a: Color, b: Color, etiqueta: String) {
        val ratio = Contrast.ratio(a, b)
        assertTrue(ratio >= minimo, "$etiqueta = ${"%.2f".format(ratio)}:1, y hace falta $minimo:1")
    }
}
