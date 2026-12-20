package com.example.ui.editor

import com.example.data.model.BlockType
import com.example.data.model.DataBlock

/**
 * Decisiones puras de la navegación vertical entre bloques (spec 074).
 *
 * No importa `android` ni Compose: corre en JVM, donde Robolectric no corre. Quién pinta y quién
 * pide el foco vive en los composables; aquí solo se decide.
 */
enum class JumpDirection { PREVIOUS, NEXT }

/**
 * Petición de foco para un bloque: la misma para un toque y para un salto de flecha (spec 074).
 *
 * [offset] es la posición exacta del cursor para los bloques de un solo campo; `null` deja que un
 * bloque compuesto (tabla, desplegable) decida su campo o celda. [fromBelow] dice que se llega
 * subiendo, para que el compuesto entre por su último campo.
 */
data class BlockFocusRequest(
    val blockIndex: Int,
    val offset: Int? = null,
    val fromBelow: Boolean = false
)

/** Tipos que aceptan un cursor de texto: los de segments y la tabla, que lo tiene por celda. */
private val textCursorTypes = DataBlock.segmentsBlockTypes + BlockType.TABLE

fun acceptsTextCursor(type: BlockType): Boolean = type in textCursorTypes

/**
 * Índice del bloque de texto más cercano en [direction], saltando los que no aceptan cursor
 * (medios, páginas, separadores). `null` si no hay ninguno o si [from] no existe.
 */
fun nearestTextBlock(types: List<BlockType>, from: Int, direction: JumpDirection): Int? {
    if (from !in types.indices) return null
    val step = if (direction == JumpDirection.NEXT) 1 else -1
    var index = from + step
    while (index in types.indices) {
        if (acceptsTextCursor(types[index])) return index
        index += step
    }
    return null
}

/**
 * ¿La flecha vertical debe salir del campo?
 *
 * Se decide con lo que había **antes** de procesar la tecla: si se mira después, bajar del
 * segundo renglón al primero haría creer que ya se está en el borde. Con Shift o una selección
 * viva la flecha sigue siendo del campo (extender o colapsar). [lineBefore] y [lineCount] salen
 * del layout vigente; sin ellos se cae al extremo lógico del texto.
 */
fun arrowLeavesBlock(
    up: Boolean,
    wasCollapsed: Boolean,
    lineBefore: Int?,
    lineCount: Int?,
    offsetBefore: Int,
    textLength: Int,
    shiftPressed: Boolean
): Boolean {
    if (shiftPressed || !wasCollapsed) return false
    if (lineBefore != null && lineCount != null) {
        return if (up) lineBefore <= 0 else lineBefore >= lineCount - 1
    }
    return if (up) offsetBefore <= 0 else offsetBefore >= textLength
}

/**
 * Resultado de mover el cursor dentro de una tabla: a otra celda, fuera del bloque o nada.
 * Lo decide [tableMove], que es puro.
 */
sealed interface TableMove {
    data class ToCell(val row: Int, val col: Int) : TableMove
    data object ExitPrevious : TableMove
    data object ExitNext : TableMove
    data object Stay : TableMove
}

/**
 * Movimiento de la celda ([row], [col]) con el desplazamiento pedido.
 *
 * En vertical mantiene la columna y sale de la tabla en sus bordes. En horizontal envuelve: al
 * final de una fila pasa a la primera celda de la siguiente, y al principio a la última de la
 * anterior; solo sale al bloque vecino cuando no hay fila a la que envolver (spec 074a).
 */
fun tableMove(
    row: Int,
    col: Int,
    dRow: Int,
    dCol: Int,
    rowCount: Int,
    columnCount: Int
): TableMove {
    if (rowCount <= 0 || columnCount <= 0) return TableMove.Stay
    val safeRow = row.coerceIn(0, rowCount - 1)
    val safeCol = col.coerceIn(0, columnCount - 1)
    if (dRow != 0) {
        val target = safeRow + dRow
        return when {
            target < 0 -> TableMove.ExitPrevious
            target >= rowCount -> TableMove.ExitNext
            else -> TableMove.ToCell(target, safeCol)
        }
    }
    if (dCol == 0) return TableMove.Stay
    val targetCol = safeCol + dCol
    return when {
        targetCol in 0 until columnCount -> TableMove.ToCell(safeRow, targetCol)
        targetCol >= columnCount ->
            if (safeRow + 1 < rowCount) TableMove.ToCell(safeRow + 1, 0) else TableMove.ExitNext
        safeRow - 1 >= 0 -> TableMove.ToCell(safeRow - 1, columnCount - 1)
        else -> TableMove.ExitPrevious
    }
}
