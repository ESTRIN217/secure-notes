package com.example.ui.editor

/** Alto con el que se cuenta cuando un bloque todavía no se ha medido. */
const val UNMEASURED_BLOCK_HEIGHT = 56f

/**
 * Altos en el orden actual de la lista, resolviendo cada bloque por su identidad estable
 * (spec 073a). Un bloque sin medir cae al alto por defecto, nunca al alto de quien ocupaba
 * antes esa posición.
 */
fun blockHeightsInOrder(ids: List<Long>, heights: Map<Long, Float>): List<Float> =
    List(ids.size) { heights[ids[it]] ?: UNMEASURED_BLOCK_HEIGHT }

/**
 * Posición vertical donde empieza el bloque [index] en coordenadas del contenido,
 * sumando los altos reales de los bloques anteriores (spec 073).
 */
fun blockTop(index: Int, heights: List<Float>): Float {
    var top = 0f
    val end = index.coerceAtMost(heights.size)
    for (i in 0 until end) top += heights[i]
    return top
}

/**
 * Desplazamiento mínimo para dejar visible el bloque en [top] con [height].
 *
 * Si ya está dentro de la ventana no mueve la lista; si queda por encima o por debajo, lo
 * lleva al borde con [margin] píxeles de aire. El resultado se acota al desplazamiento
 * máximo válido por quien conoce el contenido.
 */
fun blockScrollTarget(
    top: Float,
    height: Float,
    viewportHeight: Float,
    currentScroll: Int,
    margin: Float
): Int {
    if (viewportHeight <= 0f) return currentScroll
    val visibleTop = currentScroll + margin
    val visibleBottom = currentScroll + viewportHeight - margin
    val target = when {
        top < visibleTop -> top - margin
        top + height > visibleBottom -> top + height - viewportHeight + margin
        else -> currentScroll.toFloat()
    }
    return target.coerceAtLeast(0f).toInt()
}

/**
 * Índice final del bloque arrastrado [from] si se suelta con [offset] píxeles de
 * desplazamiento (positivo hacia abajo), usando el alto real de cada bloque.
 *
 * Un bloque se cruza cuando el centro del sujetado pasa el centro del otro: es el
 * mismo criterio para subir y para bajar, y el resultado es el índice que espera
 * `commitBlockDrop` (la lista sin el bloque arrastrado).
 */
fun dragTargetIndex(from: Int, offset: Float, heights: List<Float>): Int {
    if (from !in heights.indices) return from
    val center = blockTop(from, heights) + heights[from] / 2f + offset
    var target = from
    for (j in from + 1 until heights.size) {
        if (center <= blockTop(j, heights) + heights[j] / 2f) break
        target++
    }
    for (j in from - 1 downTo 0) {
        if (center >= blockTop(j, heights) + heights[j] / 2f) break
        target--
    }
    return target.coerceIn(0, heights.size - 1)
}

/**
 * Borde donde pintar el indicador de destino, en coordenadas del contenido, o `null`
 * si soltar no cambiaría nada.
 *
 * Al bajar, el bloque acabará debajo del bloque [target] de la lista actual; al subir,
 * encima. Así el indicador y la posición final de [movedHeights] coinciden en ambos
 * sentidos (el defecto que tenía el `HorizontalDivider` de antes).
 */
fun dropIndicatorOffset(from: Int, target: Int, heights: List<Float>): Float? {
    if (target == from) return null
    return if (target > from) blockTop(target + 1, heights) else blockTop(target, heights)
}

/** La lista de altos con el bloque [from] movido a [to], para prever el layout nuevo. */
fun movedHeights(heights: List<Float>, from: Int, to: Int): List<Float> {
    if (from == to || from !in heights.indices || to !in heights.indices) return heights
    val moved = heights.toMutableList()
    val item = moved.removeAt(from)
    moved.add(to, item)
    return moved
}

/**
 * Desplazamiento visual del bloque [index] para abrirle hueco al bloque arrastrado
 * (spec 073b), en píxeles y continuo con el movimiento del dedo.
 *
 * [dragPosition] es la posición del arrastrado en unidades de índice (índice de origen más
 * el desplazamiento partido por su alto), así que en reposo vale exactamente su índice y
 * ningún vecino queda desplazado.
 */
fun gapShift(index: Int, draggedIndex: Int, dragPosition: Float, draggedHeight: Float): Float {
    if (index == draggedIndex) return 0f
    val down = index > draggedIndex
    val progress = if (down) {
        (dragPosition - index + 1).coerceIn(0f, 1f)
    } else {
        (index - dragPosition + 1).coerceIn(0f, 1f)
    }
    if (progress == 0f) return 0f
    return if (down) -draggedHeight * progress else draggedHeight * progress
}

/**
 * Píxeles a desplazar la lista en un frame cuando el dedo está en [fingerY], cerca del
 * borde superior o inferior de una ventana de [viewportHeight]. Negativo arriba,
 * positivo abajo, 0 fuera de la zona de [edge] píxeles y como mucho [maxStep].
 */
fun autoScrollStep(fingerY: Float, viewportHeight: Float, edge: Float, maxStep: Float): Float {
    if (edge <= 0f || maxStep <= 0f) return 0f
    if (fingerY < edge) {
        val depth = ((edge - fingerY) / edge).coerceIn(0f, 1f)
        return -maxStep * depth
    }
    val bottomZone = viewportHeight - edge
    if (fingerY > bottomZone) {
        val depth = ((fingerY - bottomZone) / edge).coerceIn(0f, 1f)
        return maxStep * depth
    }
    return 0f
}
