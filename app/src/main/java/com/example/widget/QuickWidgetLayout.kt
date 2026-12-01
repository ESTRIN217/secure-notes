package com.example.widget

/** Diseños del widget rápido según el espacio disponible (decisión pura, sin Glance ni Context). */
enum class QuickWidgetLayout { COMPACT, RADIAL, ROW }

/**
 * 1x1 mantiene solo el botón `+`. Un widget cuadrado mediano reparte las acciones alrededor del
 * `+`; uno ancho las pone en fila, aunque sea bajo (widget de 4x1).
 */
fun quickWidgetLayout(widthDp: Float, heightDp: Float): QuickWidgetLayout = when {
    widthDp < 140f && heightDp < 140f -> QuickWidgetLayout.COMPACT
    widthDp >= 260f -> QuickWidgetLayout.ROW
    else -> QuickWidgetLayout.RADIAL
}
