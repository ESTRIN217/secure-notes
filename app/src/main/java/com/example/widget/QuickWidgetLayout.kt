package com.example.widget

/** Diseños del widget rápido según el espacio disponible (decisión pura, sin Glance ni Context). */
enum class QuickWidgetLayout { COMPACT, RADIAL, PILL, ROW }

/**
 * 1x1 mantiene solo el botón `+`. Un widget de 2x1 usa la cápsula horizontal; un cuadrado mediano
 * reparte las acciones alrededor del `+`; uno ancho las pone en fila, aunque sea bajo (4x1).
 */
fun quickWidgetLayout(widthDp: Float, heightDp: Float): QuickWidgetLayout = when {
    widthDp < 140f && heightDp < 140f -> QuickWidgetLayout.COMPACT
    widthDp >= 260f -> QuickWidgetLayout.ROW
    widthDp >= 140f && heightDp < 140f -> QuickWidgetLayout.PILL
    else -> QuickWidgetLayout.RADIAL
}
