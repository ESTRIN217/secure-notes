package com.example.widget

const val WIDGET_SURFACE_GAP_DP = 8
const val WIDGET_MIN_TARGET_DP = 48

/** Espacio entre este elemento y el siguiente, sin dejar margen tras el último. */
fun widgetGapAfter(index: Int, itemCount: Int): Int {
    if (index < 0 || index >= itemCount - 1) return 0
    return WIDGET_SURFACE_GAP_DP
}
