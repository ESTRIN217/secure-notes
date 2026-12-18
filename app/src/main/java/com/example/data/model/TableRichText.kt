package com.example.data.model

/**
 * Texto enriquecido de las celdas de tabla.
 *
 * La tabla guarda **dos representaciones**: el texto plano en [TableData.rows] y el enriquecido
 * en [TableData.richRows]. El plano es la proyección del rico y el contrato con todo lo que ya
 * lo lee (búsqueda, TTS, vista de lectura y exportaciones); el rico solo añade los estilos que el
 * plano no puede representar (spec 066).
 *
 * Todo lo de este archivo son funciones puras: no hay estado, ni Compose, ni Android. Es la
 * condición para probar las decisiones sin levantar interfaz, que en esta plataforma es la
 * única forma de que corran.
 */

/** Proyección plana de una celda rica: el texto visible, ecuación incluida en su fuente. */
fun richCellPlainText(segments: List<TextSegment>): String =
    segments.joinToString(separator = "") { it.text }

/** ¿La celda lleva algo que el texto plano no sepa decir ya? */
fun hasRichStyles(segments: List<TextSegment>): Boolean =
    segments.any { it.hasTypingStyle || it.linkUrl != null || it.equationLatex != null }

/**
 * Los tramos de una celda.
 *
 * El enriquecido solo manda si proyecta **exactamente** al texto plano guardado. Si no coincide
 * (nota antigua, edición externa o datos rotos), gana el plano: el texto del usuario no se
 * pierde nunca por un estilo desincronizado.
 */
fun tableCellSegments(rich: String?, plain: String): List<TextSegment> {
    val parsed = TextSegment.deserialize(rich) ?: return listOf(TextSegment(text = plain))
    return if (richCellPlainText(parsed) == plain) parsed else listOf(TextSegment(text = plain))
}

/** Serializa una celda: vacío cuando no hay nada que el plano no diga ya. */
fun serializedRichCell(segments: List<TextSegment>): String =
    if (hasRichStyles(segments)) TextSegment.serialize(segments) else ""

/**
 * La matriz rica con exactamente [rowCount] filas de [columnCount] celdas.
 *
 * La matriz vacía es el estado «no hay nada enriquecido» y se conserva así: escribir filas de
 * cadenas vacías haría que dos tablas iguales no lo parecieran.
 */
fun canonicalRichRows(
    matrix: List<List<String>>,
    rowCount: Int,
    columnCount: Int
): List<List<String>> {
    if (matrix.none { row -> row.any { it.isNotBlank() } }) return emptyList()
    return List(rowCount.coerceAtLeast(0)) { row ->
        List(columnCount.coerceAtLeast(0)) { col -> matrix.getOrNull(row)?.getOrNull(col).orEmpty() }
    }
}

/** Escribe (o borra) el enriquecido de una celda sin tocar las demás. */
fun richCellWritten(
    matrix: List<List<String>>,
    row: Int,
    col: Int,
    rich: String,
    rowCount: Int,
    columnCount: Int
): List<List<String>> {
    val hayAlgo = rich.isNotEmpty() || matrix.any { cells -> cells.any { it.isNotBlank() } }
    if (!hayAlgo || row !in 0 until rowCount || col !in 0 until columnCount) {
        return canonicalRichRows(matrix, rowCount, columnCount)
    }
    val rows = List(rowCount) { r ->
        List(columnCount) { c ->
            if (r == row && c == col) rich else matrix.getOrNull(r)?.getOrNull(c).orEmpty()
        }
    }
    return canonicalRichRows(rows, rowCount, columnCount)
}

/** Una fila nueva en [at]: la matriz rica viaja con la tabla o se queda vacía. */
fun richRowInserted(matrix: List<List<String>>, at: Int, columnCount: Int): List<List<String>> {
    if (matrix.isEmpty()) return emptyList()
    val rows = matrix.toMutableList()
    rows.add(at.coerceIn(0, rows.size), List(columnCount.coerceAtLeast(0)) { "" })
    return canonicalRichRows(rows, rows.size, columnCount)
}

/** Quita la fila [at]; si era la última con enriquecido, la matriz queda vacía. */
fun richRowRemoved(matrix: List<List<String>>, at: Int): List<List<String>> {
    if (at !in matrix.indices) return matrix
    val rows = matrix.toMutableList().apply { removeAt(at) }
    return canonicalRichRows(rows, rows.size, rows.maxOfOrNull { it.size } ?: 0)
}

/** Mueve la fila [from] a [to], como viaja la fila entera. */
fun richRowMoved(matrix: List<List<String>>, from: Int, to: Int): List<List<String>> {
    if (from == to || from !in matrix.indices || to !in matrix.indices) return matrix
    val rows = matrix.toMutableList().apply { add(to, removeAt(from)) }
    return rows
}

/** Inserta una columna vacía en [at] en todas las filas ricas. */
fun richColumnInserted(matrix: List<List<String>>, at: Int): List<List<String>> {
    if (matrix.isEmpty()) return emptyList()
    val rows = matrix.map { cells ->
        cells.toMutableList().apply { add(at.coerceIn(0, size), "") }
    }
    return canonicalRichRows(rows, rows.size, rows.maxOfOrNull { it.size } ?: 0)
}

/** Quita la columna [at] de todas las filas ricas. */
fun richColumnRemoved(matrix: List<List<String>>, at: Int): List<List<String>> {
    if (matrix.isEmpty()) return emptyList()
    val rows = matrix.map { cells ->
        if (at in cells.indices) cells.toMutableList().apply { removeAt(at) } else cells
    }
    return canonicalRichRows(rows, rows.size, rows.maxOfOrNull { it.size } ?: 0)
}

/** Mueve la columna [from] a [to] en todas las filas ricas. */
fun richColumnMoved(matrix: List<List<String>>, from: Int, to: Int): List<List<String>> {
    if (from == to || matrix.isEmpty()) return matrix
    val rows = matrix.map { cells ->
        if (from in cells.indices && to in cells.indices) {
            cells.toMutableList().apply { add(to, removeAt(from)) }
        } else {
            cells
        }
    }
    return rows
}
