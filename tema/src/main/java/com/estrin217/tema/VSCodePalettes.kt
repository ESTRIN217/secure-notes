package com.estrin217.tema

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * El esquema de VS Code Dark Modern con los colores de Microsoft (spec 106).
 *
 * Los valores salen de `dark_modern.json` y de sus inclusiones `dark_plus.json` y `dark_vs.json` en
 * `microsoft/vscode`; los roles que el tema no sobrescribe salen de los valores por defecto del editor
 * (`editorColors.ts`, `editorColorRegistry.ts`, `baseColors.ts`, `listColors.ts`).
 *
 * La única desviación de accesibilidad es `primary`: Microsoft usa `#0078D4` de foco/botón, que sobre
 * `#1F1F1F` solo llega a 3.64:1 y no pasa el 4.5:1 de la app. Se usa el azul de enlace oficial
 * `#4DAAFC` (6.65:1) y `#0078D4` se conserva en `inversePrimary`.
 */
internal object VSCodePalettes {

    fun darkModern(): ColorScheme {
        val background = Color(0xFF1F1F1F)
        val foreground = Color(0xFFCCCCCC)
        val primary = Color(0xFF4DAAFC)
        val secondary = Color(0xFF4EC9B0)
        val tertiary = Color(0xFFC586C0)
        val error = Color(0xFFF85149)
        val fallback = TonalScheme.scheme(ThemeSeeds(primary, secondary, tertiary), dark = true)
        return ColorScheme(
            primary = primary,
            onPrimary = background,
            primaryContainer = Color(0xFF264F78),
            onPrimaryContainer = Color(0xFFFFFFFF),
            inversePrimary = Color(0xFF0078D4),
            secondary = secondary,
            onSecondary = background,
            secondaryContainer = Color(0xFF37373D),
            onSecondaryContainer = foreground,
            tertiary = tertiary,
            onTertiary = background,
            tertiaryContainer = TerminalPalettes.mix(tertiary, background, 0.78f),
            onTertiaryContainer = Color(0xFFFFFFFF),
            background = background,
            onBackground = foreground,
            surface = background,
            onSurface = foreground,
            surfaceVariant = Color(0xFF2B2B2B),
            onSurfaceVariant = Color(0xFF9D9D9D),
            surfaceTint = primary,
            inverseSurface = foreground,
            inverseOnSurface = background,
            error = error,
            onError = background,
            errorContainer = TerminalPalettes.mix(error, background, 0.78f),
            onErrorContainer = Color(0xFFFFFFFF),
            outline = Color(0xFF3C3C3C),
            outlineVariant = Color(0xFF2B2B2B),
            scrim = Color(0xFF000000),
            surfaceBright = Color(0xFF3C3C3C),
            surfaceDim = Color(0xFF181818),
            surfaceContainer = Color(0xFF202020),
            surfaceContainerHigh = Color(0xFF2B2B2B),
            surfaceContainerHighest = Color(0xFF313131),
            surfaceContainerLow = background,
            surfaceContainerLowest = Color(0xFF181818),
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
