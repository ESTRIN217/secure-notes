package com.estrin217.editormarkup.ui.components

/**
 * Filas del gutter para un documento: cada línea lógica aporta su número (1-based) en la
 * primera línea visual y `null` en las continuaciones que crea el ajuste de línea.
 */
internal fun gutterRows(visualLinesPerLine: List<Int>): List<Int?> =
    visualLinesPerLine.flatMapIndexed { index, visualLines ->
        List(visualLines.coerceAtLeast(1)) { visual -> if (visual == 0) index + 1 else null }
    }
