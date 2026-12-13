package com.example.ui.settings

/**
 * Spec 058, RF-591. Dirección del eje compartido al cambiar de categoría en el panel de detalle:
 * `1` si el destino está después en el catálogo, `-1` si está antes y `0` si no hay dirección
 * (mismo destino, hub o subpantalla). No importa `android`: se prueba sin Robolectric.
 */
fun paneDirection(initial: SettingsDestination, target: SettingsDestination): Int {
    val from = SettingsDestination.CATEGORIES.indexOf(initial)
    val to = SettingsDestination.CATEGORIES.indexOf(target)
    return when {
        from < 0 || to < 0 || from == to -> 0
        to > from -> 1
        else -> -1
    }
}
