package com.example.ui.theme

import com.estrin217.tema.AppTheme
import com.example.DarkModeOption

/**
 * Cuál de los dos lados del tema corresponde a cada ajuste de modo (spec 025, RF-171, D8).
 *
 * Es una decisión **pura**: no mira el sistema, lo recibe. Por eso vive aquí y no dentro de los `@Composable`
 * y el servicio que la tenían copiada —`MainActivity`, `CrashReportActivity`, `MarkupEditorActivity`,
 * `SettingsActivity` y `FloatingBubbleService`—, y por eso se puede probar sin `Context`: el que sabe de
 * `isSystemInDarkTheme()` o de `Configuration.UI_MODE_NIGHT_MASK` se lo pasa.
 */
fun DarkModeOption.isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
    DarkModeOption.SYSTEM -> systemInDarkTheme
    DarkModeOption.ON -> true
    DarkModeOption.OFF -> false
}

/**
 * El lado real que debe pintar un tema (spec 101, RF-4, RF-5; spec 111).
 *
 * Un tema fijo manda con su [AppTheme.isDark] y no se entera del ajuste de modo; el adaptativo (`default`) y el
 * dinámico consultan [DarkModeOption]. Así un tema negro sigue negro con el sistema en claro y uno blanco sigue
 * blanco con el sistema en oscuro.
 */
fun AppTheme.resolvedIsDark(darkModeOption: DarkModeOption, systemInDarkTheme: Boolean): Boolean =
    isDark ?: darkModeOption.isDark(systemInDarkTheme)
