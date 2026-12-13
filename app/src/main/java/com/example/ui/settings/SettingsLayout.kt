package com.example.ui.settings

/**
 * Spec 059, RF-596/RF-597. Clase de tamaño propia para que la decisión de layout se pruebe sin
 * Android: el composable traduce la clase de la plataforma a estos tres valores.
 */
enum class SettingsWidth { COMPACT, MEDIUM, EXPANDED }

/** Una columna en ventana compacta; lista-detalle en media y expandida. */
enum class SettingsLayoutMode { SINGLE_PANE, LIST_DETAIL }

fun settingsLayoutFor(width: SettingsWidth): SettingsLayoutMode =
    if (width == SettingsWidth.COMPACT) SettingsLayoutMode.SINGLE_PANE
    else SettingsLayoutMode.LIST_DETAIL

/** Ancho máximo del conjunto lista-detalle en expandida; `0` significa sin límite. */
fun settingsContentMaxWidthDp(width: SettingsWidth): Int =
    if (width == SettingsWidth.EXPANDED) 1200 else 0
