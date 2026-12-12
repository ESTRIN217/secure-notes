package com.estrin217.editordecodigo.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Forma agrupada del lenguaje de ajustes, replicada aquí porque `:editor-de-codigo` no puede
 * depender de `:app` (la dependencia va en un solo sentido). Mismos radios que
 * `SettingsComponents`: exterior 22 dp y unión de 6 dp (enmienda 053b, RNF-270).
 *
 * Los elementos en los extremos del grupo conservan las esquinas exteriores; las uniones
 * intermedias son sutiles.
 */
internal fun groupedCardShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 22.dp
    val inner = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}
