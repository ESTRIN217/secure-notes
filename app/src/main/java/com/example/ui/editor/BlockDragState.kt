package com.example.ui.editor

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Estado del arrastre de un bloque (spec 073).
 *
 * [draggedIndex] cambia al empezar y al terminar, así que puede leerse en composición
 * (para el `zIndex`). [offset], [targetIndex] y [fingerY] cambian en cada evento del
 * dedo y solo se leen desde `graphicsLayer`, el `Canvas` del indicador y corrutinas
 * (RNF-411).
 */
@Stable
class BlockDragState {

    var draggedIndex by mutableIntStateOf(NONE)
        private set

    var targetIndex by mutableIntStateOf(NONE)
        private set

    var offset by mutableFloatStateOf(0f)
        private set

    var fingerY by mutableFloatStateOf(0f)
        private set

    var settling by mutableStateOf(false)
        private set

    val isDragging: Boolean get() = draggedIndex != NONE

    fun start(index: Int, initialFingerY: Float? = null) {
        draggedIndex = index
        targetIndex = index
        offset = 0f
        // Sin posición conocida (el tirador de la tabla) no se inventa una: NaN deja el
        // auto-scroll quieto hasta que el dedo se mueva (spec 073a).
        fingerY = initialFingerY ?: Float.NaN
        settling = false
    }

    fun dragBy(deltaY: Float, heights: List<Float>) {
        if (!isDragging || settling) return
        offset += deltaY
        targetIndex = dragTargetIndex(draggedIndex, offset, heights)
    }

    /** La lista se desplazó [delta] píxeles bajo el dedo: se compensa para no perder el bloque. */
    fun scrolledBy(delta: Float, heights: List<Float>) {
        if (!isDragging || settling) return
        offset += delta
        targetIndex = dragTargetIndex(draggedIndex, offset, heights)
    }

    fun moveFingerTo(y: Float) {
        fingerY = y
    }

    /** Destino si se suelta ahora, o `null` si no hay arrastre o no cambiaría nada. */
    fun settleTarget(): Int? =
        if (isDragging && !settling && targetIndex != draggedIndex) targetIndex else null

    fun beginSettle(target: Int, initialOffset: Float) {
        draggedIndex = target
        targetIndex = target
        offset = initialOffset
        settling = true
    }

    fun updateOffset(value: Float) {
        if (settling) offset = value
    }

    fun stop() {
        draggedIndex = NONE
        targetIndex = NONE
        offset = 0f
        fingerY = Float.NaN
        settling = false
    }

    companion object {
        const val NONE = -1
    }
}
