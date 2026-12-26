package com.example.ui.editor

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TableData
import com.example.data.model.TextSegment
import com.example.data.model.summarySegments
import com.example.data.model.withSummarySegments
import com.example.ui.table.CellKey
import com.example.util.RichTextConverter

/**
 * Campo de un bloque donde puede vivir una coincidencia de la búsqueda de la nota.
 */
enum class NoteSearchSlot {
    CONTENT,
    SUMMARY,
    TABLE_CELL
}

/** Tramo buscable de un bloque: su texto plano y de dónde sale. */
data class NoteSearchTarget(
    val slot: NoteSearchSlot,
    val cell: CellKey?,
    val segments: List<TextSegment>
) {
    val plainText: String get() = RichTextConverter.segmentsToPlainText(segments)
}

/**
 * Una coincidencia de la búsqueda en cualquier bloque de la nota.
 *
 * [range] usa inicio inclusivo y final exclusivo sobre el texto plano del campo.
 */
data class NoteSearchMatch(
    val blockIndex: Int,
    val slot: NoteSearchSlot,
    val cell: CellKey?,
    val range: IntRange
)

/** Todos los textos buscables de un bloque, en el orden en que se recorre la nota. */
fun noteSearchTargets(block: DataBlock): List<NoteSearchTarget> {
    if (block.type == BlockType.TABLE) return tableTargets(block)
    if (block.type == BlockType.COLLAPSIBLE) {
        return listOf(
            NoteSearchTarget(NoteSearchSlot.SUMMARY, null, block.summarySegments()),
            NoteSearchTarget(NoteSearchSlot.CONTENT, null, block.ensureSegments())
        )
    }
    if (!block.contentIsText) return emptyList()
    return listOf(NoteSearchTarget(NoteSearchSlot.CONTENT, null, block.ensureSegments()))
}

private fun tableDataOf(block: DataBlock): TableData? =
    TableData.fromJson(block.meta["table"]) ?: TableData.fromLegacyHtml(block.content)

private fun tableTargets(block: DataBlock): List<NoteSearchTarget> {
    val data = tableDataOf(block) ?: return emptyList()
    return data.rows.withIndex().flatMap { (row, cells) ->
        cells.indices.map { col ->
            NoteSearchTarget(
                slot = NoteSearchSlot.TABLE_CELL,
                cell = CellKey(row, col),
                segments = data.cellSegments(row, col)
            )
        }
    }
}

/** Tramos del campo que señala una coincidencia, o null si el bloque ya no lo tiene. */
fun noteSearchTargetSegments(
    block: DataBlock,
    slot: NoteSearchSlot,
    cell: CellKey?
): List<TextSegment>? = when (slot) {
    NoteSearchSlot.CONTENT -> if (block.contentIsText) block.ensureSegments() else null
    NoteSearchSlot.SUMMARY -> if (block.type == BlockType.COLLAPSIBLE) block.summarySegments() else null
    NoteSearchSlot.TABLE_CELL -> tableCellSegments(block, cell)
}

private fun tableCellSegments(block: DataBlock, cell: CellKey?): List<TextSegment>? {
    if (block.type != BlockType.TABLE || cell == null) return null
    val data = tableDataOf(block) ?: return null
    if (cell.row !in data.rows.indices) return null
    if (cell.col !in data.rows[cell.row].indices) return null
    return data.cellSegments(cell.row, cell.col)
}

/**
 * Busca [query] en toda la nota: todos los bloques de texto, el resumen y el contenido del
 * desplegable y cada celda de las tablas. La búsqueda es literal e ignora mayúsculas.
 */
fun findNoteSearchMatches(blocks: List<DataBlock>, query: String): List<NoteSearchMatch> {
    if (query.isEmpty()) return emptyList()
    val matches = mutableListOf<NoteSearchMatch>()
    blocks.forEachIndexed { blockIndex, block ->
        for (target in noteSearchTargets(block)) {
            val ranges = buildMatchRanges(
                cleanText = target.plainText,
                query = query,
                fullWord = false,
                caseSensitive = false,
                toRawIndex = { it }
            )
            ranges.mapTo(matches) {
                NoteSearchMatch(blockIndex, target.slot, target.cell, it)
            }
        }
    }
    return matches
}

/** Reemplaza una sola coincidencia en la copia de la nota que devuelve. */
fun replaceNoteSearchMatch(
    blocks: List<DataBlock>,
    match: NoteSearchMatch,
    replacement: String
): List<DataBlock> {
    val block = blocks.getOrNull(match.blockIndex) ?: return blocks
    val updated = replaceInBlock(block, listOf(match), replacement)
    if (updated == block) return blocks
    return blocks.toMutableList().apply { set(match.blockIndex, updated) }
}

/** Reemplaza todas las coincidencias de la nota en una sola pasada, bloque a bloque. */
fun replaceAllNoteSearchMatches(
    blocks: List<DataBlock>,
    matches: List<NoteSearchMatch>,
    replacement: String
): List<DataBlock> {
    if (matches.isEmpty()) return blocks
    var result = blocks
    for ((blockIndex, blockMatches) in matches.groupBy { it.blockIndex }) {
        val block = result.getOrNull(blockIndex) ?: continue
        val updated = replaceInBlock(block, blockMatches, replacement)
        if (updated != block) {
            result = result.toMutableList().apply { set(blockIndex, updated) }
        }
    }
    return result
}

private fun replaceInBlock(
    block: DataBlock,
    matches: List<NoteSearchMatch>,
    replacement: String
): DataBlock {
    var result = block
    for ((_, fieldMatches) in matches.groupBy { it.slot to it.cell }) {
        val first = fieldMatches.first()
        val current = noteSearchTargetSegments(result, first.slot, first.cell) ?: continue
        val updated = replaceMatchRanges(current, fieldMatches.map { it.range }, replacement)
        result = withSearchSegments(result, first.slot, first.cell, updated) ?: result
    }
    return result
}

private fun withSearchSegments(
    block: DataBlock,
    slot: NoteSearchSlot,
    cell: CellKey?,
    segments: List<TextSegment>
): DataBlock? = when (slot) {
    NoteSearchSlot.CONTENT -> if (block.contentIsText) block.withContentSegments(segments) else null
    NoteSearchSlot.SUMMARY -> if (block.type == BlockType.COLLAPSIBLE) block.withSummarySegments(segments) else null
    NoteSearchSlot.TABLE_CELL -> if (cell != null) tableBlockWithCellSegments(block, cell, segments) else null
}

private fun DataBlock.withContentSegments(segments: List<TextSegment>): DataBlock {
    val stored = if (type == BlockType.CODE_BLOCK) {
        listOf(TextSegment(text = RichTextConverter.segmentsToPlainText(segments)))
    } else {
        segments
    }
    return copy(content = "", richTextJson = TextSegment.serialize(stored))
}

/** Reemplaza una coincidencia conservando el formato del texto reemplazado. */
fun replaceMatchRange(
    segments: List<TextSegment>,
    range: IntRange,
    replacement: String
): List<TextSegment> {
    if (range.first >= range.last) return segments
    return RichTextConverter.replaceTextRange(segments, range.first, range.last, replacement)
}

/**
 * Reemplaza todas las coincidencias de un campo de atrás hacia delante para que los offsets
 * todavía no tocados sigan siendo válidos aunque cambie la longitud del texto.
 */
fun replaceMatchRanges(
    segments: List<TextSegment>,
    ranges: List<IntRange>,
    replacement: String
): List<TextSegment> {
    var result = segments
    for (range in ranges.sortedByDescending { it.first }) {
        result = replaceMatchRange(result, range, replacement)
    }
    return result
}
