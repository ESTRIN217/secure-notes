package com.example.ui.editor

import kotlin.math.roundToInt

/**
 * Geometría de la barra de desplazamiento del editor (spec 076).
 *
 * Puro y sin Android: se decide aquí el tamaño y la posición del thumb a partir del estado de
 * scroll, para poder probarlo en JVM donde Robolectric no corre.
 */
data class ScrollbarThumb(val offset: Float, val size: Float)

/**
 * Thumb de la barra, o `null` si no hay nada que desplazar.
 *
 * [viewport] y [track] van en píxeles; [maxValue] y [value] son los del scroll. El thumb nunca
 * baja de [minThumb] (para que siga siendo arrastrable con notas largas) ni supera la pista.
 */
fun scrollbarThumb(
    viewport: Float,
    maxValue: Int,
    value: Int,
    track: Float,
    minThumb: Float
): ScrollbarThumb? {
    if (viewport <= 0f || track <= 0f || maxValue <= 0) return null
    val content = viewport + maxValue
    val proportion = (viewport / content).coerceIn(0f, 1f)
    val size = (track * proportion).coerceAtLeast(minThumb).coerceAtMost(track)
    val travel = track - size
    val fraction = (value.toFloat() / maxValue).coerceIn(0f, 1f)
    return ScrollbarThumb(offset = travel * fraction, size = size)
}

/**
 * Desplazamiento del contenido para llevar el thumb de [offset] a [track] con [thumbSize].
 *
 * Es la inversa de [scrollbarThumb]: arrastrar el thumb hasta un extremo deja el scroll en su
 * extremo correspondiente.
 */
fun scrollForThumbOffset(offset: Float, track: Float, thumbSize: Float, maxValue: Int): Int {
    val travel = track - thumbSize
    if (maxValue <= 0 || travel <= 0f) return 0
    val fraction = (offset / travel).coerceIn(0f, 1f)
    return (fraction * maxValue).roundToInt().coerceIn(0, maxValue)
}
