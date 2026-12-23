package com.estrin217.tema.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Radio de una esquina exterior de un grupo (spec 048). */
val groupedOuterRadius = 22.dp

/** Radio de la unión entre dos tarjetas del mismo grupo (spec 048). */
val groupedInnerRadius = 6.dp

/** Forma de insignia o chip compacto de valor (spec 058). */
val badgeShape = RoundedCornerShape(10.dp)

/**
 * Forma de tarjeta agrupada para listas M3 Expressive.
 * Los elementos en los extremos reciben esquinas más redondeadas (22.dp)
 * mientras que las uniones intermedias son sutiles (6.dp).
 *
 * Vive en `:tema` (spec 083) para que `:app` y `:editor-markup` compartan una sola
 * implementación: la dependencia entre ellos va en un solo sentido y el editor ya
 * depende del catálogo.
 */
fun groupedCardShape(index: Int, count: Int): RoundedCornerShape {
    val outer = groupedOuterRadius
    val inner = groupedInnerRadius
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

/**
 * Igual que [groupedCardShape] pero para tarjetas lado a lado: el borde exterior conserva
 * 22.dp y la unión interior se queda en 6.dp.
 */
fun groupedRowShape(index: Int, count: Int): RoundedCornerShape {
    val outer = groupedOuterRadius
    val inner = groupedInnerRadius
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, bottomStart = outer, topEnd = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}
