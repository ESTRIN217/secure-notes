package com.estrin217.tema
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
/**
 * El esquema claro de Windows 11 Fluent 2 (spec 107).
 *
 * Los valores salen del tema claro de Windows 11 / Fluent 2: fondo Mica `#F3F3F3`, tarjeta
 * `#FFFFFF`, texto principal `#1B1B1B`, texto secundario `#5D5D5D` y acento azul `#005FB8`. Los
 * contenedores y variantes de superficie se derivan de la misma familia neutra.
 *
 * El acento azul de Windows 11 (`#005FB8`) pasa AA sobre blanco (6.31:1) y sobre Mica (5.68:1). El
 * teal `#038387` y el morado `#8764B8` de la paleta de acentos de Windows 11 se usan como secundario
 * y terciario, con contenedores aclarados para conservar los contrastes que exige la app.
 */
internal object Fluent2Palettes {
    fun light(): ColorScheme {
        val background = Color(0xFFF3F3F3)
        val foreground = Color(0xFF1B1B1B)
        val primary = Color(0xFF005FB8)
        val secondary = Color(0xFF038387)
        val tertiary = Color(0xFF8764B8)
        val error = Color(0xFFC42B1C)
        val fallback = TonalScheme.scheme(ThemeSeeds(primary, secondary, tertiary), dark = false)
        return ColorScheme(
            primary = primary,
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFD6E8F8),
            onPrimaryContainer = Color(0xFF003A6D),
            inversePrimary = Color(0xFF4CC2FF),
            secondary = secondary,
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCCE8E8),
            onSecondaryContainer = Color(0xFF003B3C),
            tertiary = tertiary,
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFE8DDF4),
            onTertiaryContainer = Color(0xFF3A1D63),
            background = background,
            onBackground = foreground,
            surface = Color(0xFFFFFFFF),
            onSurface = foreground,
            surfaceVariant = Color(0xFFF0F0F0),
            onSurfaceVariant = Color(0xFF5D5D5D),
            surfaceTint = primary,
            inverseSurface = foreground,
            inverseOnSurface = background,
            error = error,
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DFDC),
            onErrorContainer = Color(0xFF6E1A12),
            outline = Color(0xFF8A8A8A),
            outlineVariant = Color(0xFFE0E0E0),
            scrim = Color(0xFF000000),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFE5E5E5),
            surfaceContainer = background,
            surfaceContainerHigh = Color(0xFFEBEBEB),
            surfaceContainerHighest = Color(0xFFE5E5E5),
            surfaceContainerLow = Color(0xFFFAFAFA),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            primaryFixed = fallback.primaryFixed,
            primaryFixedDim = fallback.primaryFixedDim,
            onPrimaryFixed = fallback.onPrimaryFixed,
            onPrimaryFixedVariant = fallback.onPrimaryFixedVariant,
            secondaryFixed = fallback.secondaryFixed,
            secondaryFixedDim = fallback.secondaryFixedDim,
            onSecondaryFixed = fallback.onSecondaryFixed,
            onSecondaryFixedVariant = fallback.onSecondaryFixedVariant,
            tertiaryFixed = fallback.tertiaryFixed,
            tertiaryFixedDim = fallback.tertiaryFixedDim,
            onTertiaryFixed = fallback.onTertiaryFixed,
            onTertiaryFixedVariant = fallback.onTertiaryFixedVariant,
        )
    }
}
