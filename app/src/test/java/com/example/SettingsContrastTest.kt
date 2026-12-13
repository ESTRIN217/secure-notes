package com.example

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.estrin217.tema.AppThemes
import com.estrin217.tema.Contrast
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Spec 058, RNF-310: los pares de color del lenguaje de ajustes conservan contraste suficiente en
 * todos los temas fijos, en claro y en oscuro. El tema dinámico lo aporta el sistema y no se
 * puede afirmar nada de sus colores desde una prueba.
 */
class SettingsContrastTest {

    @Test
    fun `settings color pairs keep contrast in every fixed theme`() {
        for (theme in AppThemes.all.filterNot { it.isDynamic }) {
            for ((mode, scheme) in listOf("claro" to theme.light, "oscuro" to theme.dark)) {
                val colors = requireNotNull(scheme) { "${theme.id} no tiene esquema $mode" }
                for ((name, pair) in pairs(colors)) {
                    val ratio = Contrast.ratio(pair.first, pair.second)
                    assertTrue(ratio >= 4.5) {
                        "${theme.id} $mode: $name tiene $ratio, por debajo de 4.5"
                    }
                }
            }
        }
    }

    private fun pairs(c: ColorScheme): List<Pair<String, Pair<Color, Color>>> = listOf(
        "onSurface/surface" to (c.onSurface to c.surface),
        "onSurfaceVariant/surface" to (c.onSurfaceVariant to c.surface),
        "primary/surface" to (c.primary to c.surface),
        "onSurface/surfaceContainer" to (c.onSurface to c.surfaceContainer),
        "onSurfaceVariant/surfaceContainer" to (c.onSurfaceVariant to c.surfaceContainer),
        "onSurface/surfaceContainerHigh" to (c.onSurface to c.surfaceContainerHigh),
        "onSurfaceVariant/surfaceContainerHigh" to (c.onSurfaceVariant to c.surfaceContainerHigh),
        "onSecondaryContainer/secondaryContainer" to (c.onSecondaryContainer to c.secondaryContainer),
        "onPrimaryContainer/primaryContainer" to (c.onPrimaryContainer to c.primaryContainer),
        "primary/secondaryContainer" to (c.primary to c.secondaryContainer),
        "onPrimary/primary" to (c.onPrimary to c.primary),
        "error/surface" to (c.error to c.surface),
        "onBackground/background" to (c.onBackground to c.background)
    )
}
