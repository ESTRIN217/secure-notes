package com.example.data.theme

import com.estrin217.tema.AppTheme
import com.estrin217.tema.AppThemes

/** Android 12 (API 31) es la primera versión con colores dinámicos del sistema (spec 111). */
const val DYNAMIC_COLOR_MIN_SDK = 31

/**
 * Si el dispositivo puede pedirle colores dinámicos a Android.
 *
 * Es una decisión pura: el SDK entra como parámetro para probarla sin `Build` ni `Context`.
 */
fun supportsDynamicColors(sdkInt: Int): Boolean = sdkInt >= DYNAMIC_COLOR_MIN_SDK

/** Los temas que se pueden elegir: el dinámico solo aparece donde el sistema lo soporta (spec 111). */
fun visibleThemes(dynamicColorSupported: Boolean): List<AppTheme> =
    AppThemes.all.filter { !it.isDynamic || dynamicColorSupported }

/** El tema efectivo: si el dinámico no está disponible, se usa `default` en su lugar (spec 111). */
fun usableTheme(theme: AppTheme, dynamicColorSupported: Boolean): AppTheme =
    if (!dynamicColorSupported && theme.isDynamic) AppThemes.default else theme
