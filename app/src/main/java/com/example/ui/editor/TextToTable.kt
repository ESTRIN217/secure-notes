package com.example.ui.editor

import com.example.data.model.TableData
import com.example.data.model.TextSegment
import com.example.data.model.richCellWritten
import com.example.data.model.serializedRichCell
import com.example.util.RichTextConverter

/**
 * Convierte el texto de un bloque en una tabla (spec 070).
 *
 * Detecta el separador que el texto usa de forma más consistente y reparte cada elemento en su
 * celda. Es una función pura: no sabe de la pantalla ni del bloque, solo de sus tramos, y devuelve
 * `null` cuando el texto no se puede leer como tabla (una sola celda por línea).
 *
 * Los separadores reconocidos son tabulación, `|`, coma, punto y coma y el guion **rodeado de
 * espacios** (para no partir fechas ni números negativos). El enriquecido de cada celda se recorta
 * con `AnnotatedString.subSequence`, que ajusta los spans al rango, y vuelve a tramos con
 * `annotatedStringToSegments`.
 */
fun textToTable(segments: List<TextSegment>): TableData? {
    val plain = segments.joinToString(separator = "") { it.text }
    val grid = detectGrid(plain) ?: return null
    val annotated = RichTextConverter.segmentsToAnnotatedString(segments)
    val rows = grid.rows.map { row -> row.map { plain.substring(it.start, it.end) } }
    val width = rows.maxOfOrNull { it.size } ?: return null
    var rich = emptyList<List<String>>()
    grid.rows.forEachIndexed { rowIndex, row ->
        row.forEachIndexed { col, cell ->
            val cellSegments = RichTextConverter.annotatedStringToSegments(
                annotated.subSequence(cell.start, cell.end)
            )
            val serialized = serializedRichCell(cellSegments)
            if (serialized.isNotEmpty()) {
                rich = richCellWritten(rich, rowIndex, col, serialized, rows.size, width)
            }
        }
    }
    return TableData(rows = rows, showHeader = grid.hasHeader, richRows = rich)
}

private data class SourceLine(val text: String, val start: Int)

private data class CellRange(val start: Int, val end: Int) {
    fun isEmpty(): Boolean = start == end
}

private data class Grid(val rows: List<List<CellRange>>, val hasHeader: Boolean)

/** Separadores por prioridad: el primero gana cuando dos empatan en consistencia. */
private val SeparatorCandidates = listOf(
    Regex("\\t"),
    Regex("\\|"),
    Regex(","),
    Regex(";"),
    Regex("\\s+[-–]\\s+")
)

/** La fila de guiones de Markdown: `---`, `:---`, `---:` o `:---:`. */
private val HeaderSeparator = Regex("^:?-{2,}:?$")

private fun detectGrid(plain: String): Grid? {
    val lines = sourceLines(plain)
    if (lines.isEmpty()) return null
    val best = SeparatorCandidates
        .map { separator -> lines.map { cellsOf(it, separator) } }
        .filter(::readsAsTable)
        .maxByOrNull(::score)
        ?: return null
    return withHeader(best, plain)
}

/**
 * Solo es tabla si al menos dos líneas se parten en varias celdas (o una única línea con tres
 * celdas o más). Evita ofrecer la conversión a una frase con una coma.
 */
private fun readsAsTable(rows: List<List<CellRange>>): Boolean {
    val multi = rows.count { it.size > 1 }
    if (multi >= 2) return true
    return rows.size == 1 && rows.first().size >= 3
}

/** Más líneas partidas manda; después, cuántas comparten el mismo número de celdas y su tope. */
private fun score(rows: List<List<CellRange>>): Int {
    val counts = rows.map { it.size }
    val multi = counts.count { it > 1 }
    val consistent = counts.groupingBy { it }.eachCount().values.maxOrNull() ?: 0
    return multi * 100 + consistent * 10 + (counts.maxOrNull() ?: 0)
}

private fun withHeader(rows: List<List<CellRange>>, plain: String): Grid {
    val hasHeader = rows.size > 1 && rows[1].isNotEmpty() &&
        rows[1].all { HeaderSeparator.matches(plain.substring(it.start, it.end).trim()) }
    val data = if (hasHeader) listOf(rows.first()) + rows.drop(2) else rows
    val width = data.maxOfOrNull { it.size } ?: 0
    val padded = data.map { row ->
        val fill = row.lastOrNull()?.end ?: 0
        List(width) { index -> row.getOrNull(index) ?: CellRange(fill, fill) }
    }
    return Grid(padded, hasHeader)
}

private fun sourceLines(plain: String): List<SourceLine> {
    val lines = mutableListOf<SourceLine>()
    var start = 0
    for (raw in plain.split('\n')) {
        val text = raw.trimEnd('\r')
        if (text.isNotBlank()) lines.add(SourceLine(text, start))
        start += raw.length + 1
    }
    return lines
}

/** Divide una línea y recorta cada celda; las celdas vacías de los extremos no son columnas. */
private fun cellsOf(line: SourceLine, separator: Regex): List<CellRange> {
    val matches = separator.findAll(line.text).toList()
    if (matches.isEmpty()) return listOf(trimmed(line, 0, line.text.length))
    val cells = mutableListOf<CellRange>()
    var start = 0
    matches.forEach { match ->
        cells.add(trimmed(line, start, match.range.first))
        start = match.range.last + 1
    }
    cells.add(trimmed(line, start, line.text.length))
    return cells.dropWhile { it.isEmpty() }.dropLastWhile { it.isEmpty() }
}

private fun trimmed(line: SourceLine, from: Int, to: Int): CellRange {
    var start = from.coerceIn(0, line.text.length)
    var end = to.coerceIn(start, line.text.length)
    while (start < end && line.text[start].isWhitespace()) start++
    while (end > start && line.text[end - 1].isWhitespace()) end--
    return CellRange(line.start + start, line.start + end)
}
