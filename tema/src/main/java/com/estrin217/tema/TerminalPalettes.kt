package com.estrin217.tema

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Los temas Material de Terminal convertidos a esquemas completos de Secure Notes (spec 101).
 *
 * Terminal guarda 19 roles y deja que Material complete el resto. Aquí se copian esos roles, se derivan las
 * superficies con las mismas mezclas de Terminal y se ajustan **solo los colores que no llegan a WCAG AA** en
 * los pares que vigilan las pruebas. Los fondos de familia no se tocan: `black_amoled` es `#000000` y `light`
 * es `#FFFFFF`. Las paletas de terminal de 16 colores no se copian: esta app no tiene terminal.
 */
internal object TerminalPalettes {

    fun light(): ColorScheme = accessible(LIGHT)
    fun tokyoNight(): ColorScheme = accessible(dark(bg = 0xFF1A1B26, fg = 0xFFC0CAF5, p = 0xFF7AA2F7, s = 0xFFBB9AF7, t = 0xFF7DCFFF))
    fun dracula(): ColorScheme = accessible(dark(bg = 0xFF282A36, fg = 0xFFF8F8F2, p = 0xFFBD93F9, s = 0xFFFF79C6, t = 0xFF8BE9FD))
    fun nord(): ColorScheme = accessible(dark(bg = 0xFF2E3440, fg = 0xFFD8DEE9, p = 0xFF88C0D0, s = 0xFFB48EAD, t = 0xFFA3BE8C))
    fun solarizedDark(): ColorScheme = accessible(dark(bg = 0xFF002B36, fg = 0xFF839496, p = 0xFF268BD2, s = 0xFFD33682, t = 0xFF2AA198))
    fun githubDark(): ColorScheme = accessible(dark(bg = 0xFF0D1117, fg = 0xFFC9D1D9, p = 0xFF58A6FF, s = 0xFFBC8CFF, t = 0xFF3FB950))
    fun blackAmoled(): ColorScheme = accessible(dark(bg = 0xFF000000, fg = 0xFFE0E0E0, p = 0xFF55FFFF, s = 0xFFFF55FF, t = 0xFF5555FF))

    /** Los roles que Terminal declara por tema, más los contenedores de texto que Material necesita. */
    private data class Source(
        val isDark: Boolean,
        val primary: Color,
        val onPrimary: Color,
        val primaryContainer: Color,
        val onPrimaryContainer: Color,
        val secondary: Color,
        val onSecondary: Color,
        val secondaryContainer: Color,
        val onSecondaryContainer: Color,
        val tertiary: Color,
        val onTertiary: Color,
        val tertiaryContainer: Color,
        val onTertiaryContainer: Color,
        val background: Color,
        val onBackground: Color,
        val surface: Color,
        val onSurface: Color,
        val surfaceVariant: Color,
        val onSurfaceVariant: Color,
        val outline: Color,
        val error: Color,
        val onError: Color,
        val errorContainer: Color,
        val onErrorContainer: Color,
    )

    /** Reproduce `ThemeCatalog.darkColors()` de Terminal, incluidos sus contenedores y mezclas. */
    private fun dark(bg: Long, fg: Long, p: Long, s: Long, t: Long, error: Long = 0xFFFF5555): Source {
        val background = Color(bg)
        val foreground = Color(fg)
        val primary = Color(p)
        val secondary = Color(s)
        val tertiary = Color(t)
        val errorColor = Color(error)
        return Source(
            isDark = true,
            primary = primary,
            onPrimary = background,
            primaryContainer = mix(primary, background, 0.78f),
            onPrimaryContainer = foreground,
            secondary = secondary,
            onSecondary = background,
            secondaryContainer = mix(secondary, background, 0.78f),
            onSecondaryContainer = foreground,
            tertiary = tertiary,
            onTertiary = background,
            tertiaryContainer = mix(tertiary, background, 0.78f),
            onTertiaryContainer = foreground,
            background = background,
            onBackground = foreground,
            surface = background,
            onSurface = foreground,
            surfaceVariant = mix(background, foreground, 0.10f),
            onSurfaceVariant = mix(foreground, background, 0.28f),
            outline = mix(foreground, background, 0.45f),
            error = errorColor,
            onError = background,
            errorContainer = mix(errorColor, background, 0.78f),
            onErrorContainer = foreground,
        )
    }

    /** `lightThemeColors` de Terminal, con las superficies llevadas a blanco puro (spec 101, RF-7). */
    private val LIGHT = Source(
        isDark = false,
        primary = Color(0xFF6750A4),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEADDFF),
        onPrimaryContainer = Color(0xFF21005D),
        secondary = Color(0xFF625B71),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8DEF8),
        onSecondaryContainer = Color(0xFF21005D),
        tertiary = Color(0xFF7D5260),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD8E4),
        onTertiaryContainer = Color(0xFF31111D),
        background = Color(0xFFFFFFFF),
        onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF1D1B20),
        surfaceVariant = Color(0xFFE7E0EC),
        onSurfaceVariant = Color(0xFF49454F),
        outline = Color(0xFF79747E),
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
    )

    /** Mezcla lineal de dos colores opacos, la misma cuenta que `ThemeCatalog.mix` de Terminal. */
    internal fun mix(a: Color, b: Color, fractionB: Float): Color {
        val f = fractionB.coerceIn(0f, 1f)
        fun channel(av: Float, bv: Float): Float = av + (bv - av) * f
        return Color(
            channel(a.red, b.red),
            channel(a.green, b.green),
            channel(a.blue, b.blue),
            1f,
        )
    }

    /**
     * Completa los 48 roles y mueve hacia blanco (oscuro) o negro (claro) solo lo que no llega a 4.5:1.
     *
     * El movimiento es siempre en la dirección que aumenta el contraste con la superficie de su lado, nunca el
     * que lo reduce: por eso un acento oscuro se aclara en un tema oscuro y uno claro se oscurece en uno claro.
     */
    private fun accessible(s: Source): ColorScheme {
        val target = if (s.isDark) Color.White else Color.Black
        val background = s.background
        val surface = s.surface
        val low = mix(background, s.onSurface, if (s.isDark) 0.03f else 0.02f)
        val container = mix(background, s.onSurface, if (s.isDark) 0.08f else 0.05f)
        val high = mix(background, s.onSurface, if (s.isDark) 0.12f else 0.08f)
        val highest = mix(background, s.onSurface, if (s.isDark) 0.18f else 0.12f)
        val onSurface = ensureContrast(s.onSurface, listOf(surface, background, container, high), 4.5, target)
        val onSurfaceVariant = ensureContrast(
            s.onSurfaceVariant,
            listOf(surface, background, s.surfaceVariant, container, high),
            4.5,
            target,
        )
        val primary = ensureContrast(
            s.primary,
            listOf(surface, background, s.secondaryContainer, s.onPrimary),
            4.5,
            target,
        )
        val secondary = ensureContrast(s.secondary, listOf(surface, background, s.onSecondary), 4.5, target)
        val tertiary = ensureContrast(s.tertiary, listOf(surface, background, s.onTertiary), 4.5, target)
        val error = ensureContrast(s.error, listOf(surface, background, s.onError), 4.5, target)
        val onPrimaryContainer = ensureContrast(s.onPrimaryContainer, listOf(s.primaryContainer), 4.5, target)
        val onSecondaryContainer = ensureContrast(s.onSecondaryContainer, listOf(s.secondaryContainer), 4.5, target)
        val onTertiaryContainer = ensureContrast(s.onTertiaryContainer, listOf(s.tertiaryContainer), 4.5, target)
        val onErrorContainer = ensureContrast(s.onErrorContainer, listOf(s.errorContainer), 4.5, target)
        val fallback = TonalScheme.scheme(ThemeSeeds(primary, secondary, tertiary), s.isDark)
        return ColorScheme(
            primary = primary,
            onPrimary = s.onPrimary,
            primaryContainer = s.primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = fallback.inversePrimary,
            secondary = secondary,
            onSecondary = s.onSecondary,
            secondaryContainer = s.secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = s.onTertiary,
            tertiaryContainer = s.tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = s.surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = onSurface,
            inverseOnSurface = background,
            error = error,
            onError = s.onError,
            errorContainer = s.errorContainer,
            onErrorContainer = onErrorContainer,
            outline = s.outline,
            outlineVariant = mix(background, s.outline, if (s.isDark) 0.35f else 0.5f),
            scrim = Color.Black,
            surfaceBright = if (s.isDark) mix(background, onSurface, 0.24f) else surface,
            surfaceDim = if (s.isDark) background else mix(background, onSurface, 0.12f),
            surfaceContainer = container,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            surfaceContainerLow = low,
            surfaceContainerLowest = background,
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

    private fun ensureContrast(color: Color, backgrounds: List<Color>, minimum: Double, toward: Color): Color {
        if (backgrounds.all { Contrast.ratio(color, it) >= minimum }) return color
        for (step in 1..100) {
            val candidate = mix(color, toward, step / 100f)
            if (backgrounds.all { Contrast.ratio(candidate, it) >= minimum }) return candidate
        }
        return toward
    }
}
