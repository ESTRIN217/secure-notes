package com.example.ui.editor

import com.example.data.model.DataBlock
import com.example.data.model.TableData
import com.example.data.model.TextSegment
import com.example.ui.table.CellKey

/**
 * Puente entre la barra de formato y la celda activa de una tabla.
 *
 * La barra trabaja con «los tramos del bloque activo»; en una tabla el bloque no tiene texto, lo
 * tiene una celda. Estas funciones traducen en los dos sentidos y son puras a propósito: la
 * decisión se prueba en JVM, sin pantalla (spec 067).
 */

/** Los tramos de la celda activa, o vacío si la tabla no se puede leer o no hay celda. */
fun tableActiveSegments(block: DataBlock, cell: CellKey?): List<TextSegment> {
    if (cell == null) return emptyList()
    val data = TableData.fromJson(block.meta["table"]) ?: return emptyList()
    return data.cellSegments(cell.row, cell.col)
}

/**
 * El bloque con la celda activa editada, o null si no hay nada que escribir.
 *
 * Devuelve null cuando la tabla no se puede leer y cuando los tramos no cambian nada: quien
 * llama no debe apilar un paso de historial por una edición que no existe.
 */
fun tableBlockWithCellSegments(
    block: DataBlock,
    cell: CellKey,
    segments: List<TextSegment>
): DataBlock? {
    val data = TableData.fromJson(block.meta["table"]) ?: return null
    val updated = data.withCellSegments(cell.row, cell.col, segments)
    if (updated == data) return null
    return block.copy(content = "", meta = block.meta + ("table" to updated.toJson()))
}
