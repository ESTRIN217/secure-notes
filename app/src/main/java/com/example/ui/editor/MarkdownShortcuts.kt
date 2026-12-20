package com.example.ui.editor

import com.example.data.model.BlockType
import com.example.data.model.TextSegment
import com.example.util.GfmMarkup
import com.example.util.RichTextConverter

/**
 * Atajos Markdown que se aplican **al completar una marca** mientras se escribe (spec 078).
 *
 * Todo se decide aquí, sin pantalla: el campo editable solo llama a [markdownShortcutAfterEdit]
 * y aplica el resultado. La marca se consume y se escribe el formato nativo del editor
 * (tramos enriquecidos o tipo de bloque), en vez de ocultarla al pintar: el modelo guardado
 * tiene que decir la verdad.
 *
 * El disparo se decide con el **rango insertado**, no solo con el cursor: un IME puede
 * insertar `# hola` de golpe y mirando solo el cursor la marca se perdería.
 */
sealed interface MarkdownShortcut {
    data object None : MarkdownShortcut

    /** Marca inline convertida: el texto nuevo y dónde queda el cursor. */
    data class Inline(val segments: List<TextSegment>, val cursor: Int) : MarkdownShortcut

    /** Marca de bloque convertida: el bloque entero cambia de tipo con este contenido. */
    data class Block(
        val type: BlockType,
        val segments: List<TextSegment>,
        val cursor: Int,
        val meta: Map<String, String> = emptyMap()
    ) : MarkdownShortcut
}

/** Caracteres con los que puede terminar una marca: sin ninguno, no hay nada que buscar. */
private val TriggerChars = setOf(' ', '*', '_', '~', '`', ')')

/**
 * Descarte rápido: si el rango insertado no contiene ningún carácter disparador no hay marca
 * que buscar. Es pura y se prueba con la decisión completa (RNF-426).
 */
fun mayCompleteMarkdownMarker(text: String, inserted: IntRange): Boolean {
    if (inserted.isEmpty()) return false
    val start = inserted.first.coerceIn(0, text.length)
    val end = (inserted.last + 1).coerceIn(start, text.length)
    return (start until end).any { text[it] in TriggerChars }
}

/**
 * Decide la conversión que corresponde a la última edición.
 *
 * [inserted] es el tramo añadido por la edición (coordenadas del texto nuevo), [blockType] el
 * tipo actual del bloque y [canConvertBlock] si hay un destino donde cambiar de tipo. Devuelve
 * [MarkdownShortcut.None] cuando no hay marca completa o la edición no la completó.
 */
fun markdownShortcutAfterEdit(
    segments: List<TextSegment>,
    cursor: Int,
    inserted: IntRange,
    blockType: BlockType,
    canConvertBlock: Boolean
): MarkdownShortcut {
    if (inserted.isEmpty()) return MarkdownShortcut.None
    val plain = plainText(segments)
    if (!mayCompleteMarkdownMarker(plain, inserted)) return MarkdownShortcut.None
    val start = inserted.first.coerceIn(0, plain.length)
    val end = (inserted.last + 1).coerceIn(start, plain.length)

    var current = segments
    var currentCursor = cursor.coerceIn(0, plain.length)
    var currentStart = start
    var currentEnd = end

    val block = if (canConvertBlock) {
        convertBlock(current, currentCursor, start until end, blockType)
    } else {
        null
    }
    if (block != null) {
        val removed = plain.length - plainText(block.segments).length
        current = block.segments
        currentCursor = block.cursor
        currentStart = (start - removed).coerceAtLeast(0)
        currentEnd = (end - removed).coerceAtLeast(currentStart)
    }

    var floor = currentStart
    var limit = minOf(currentEnd, currentCursor)
    var inlineRemoved = 0
    while (true) {
        val match = inlineMatchEndingAt(plainText(current), floor, limit) ?: break
        current = applyInline(current, match)
        currentCursor -= match.consumed
        floor -= match.consumed
        limit -= match.consumed
        inlineRemoved += match.consumed
    }

    return when {
        block != null -> block.copy(segments = current, cursor = currentCursor)
        inlineRemoved > 0 -> MarkdownShortcut.Inline(current, currentCursor)
        else -> MarkdownShortcut.None
    }
}

private fun plainText(segments: List<TextSegment>): String =
    segments.joinToString(separator = "") { it.text }

// ── Marcas de bloque ──────────────────────────────────────────────────────

private data class BlockMarker(
    val type: BlockType,
    val length: Int,
    val meta: Map<String, String> = emptyMap()
)

private val HeadingTypes = mapOf(
    1 to BlockType.HEADING1,
    2 to BlockType.HEADING2,
    3 to BlockType.HEADING3,
    4 to BlockType.HEADING4
)

/** Tipos de bloque de texto sobre los que una marca de línea tiene sentido. */
private val ConvertibleBlockTypes = setOf(
    BlockType.TEXT, BlockType.HEADING1, BlockType.HEADING2, BlockType.HEADING3, BlockType.HEADING4,
    BlockType.BULLET_LIST, BlockType.NUMBERED_LIST, BlockType.QUOTE
)

/**
 * Convierte las marcas de bloque encadenadas: primero la de línea y, sobre la viñeta recién
 * creada, la de tarea. Devuelve `null` si la marca no se acaba de escribir.
 */
private fun convertBlock(
    segments: List<TextSegment>,
    cursor: Int,
    inserted: IntRange,
    blockType: BlockType
): MarkdownShortcut.Block? {
    var current = segments
    var currentCursor = cursor
    var type = blockType
    var meta = emptyMap<String, String>()
    var shift = 0
    var converted = false
    while (true) {
        val marker = blockMarkerFor(type, plainText(current)) ?: break
        val markerEnd = marker.length - 1
        val start = (inserted.first - shift).coerceAtLeast(0)
        val end = (inserted.last + 1 - shift).coerceAtLeast(start)
        if (markerEnd < start || markerEnd >= end) break
        if (currentCursor < marker.length) break
        current = RichTextConverter.replaceTextRange(current, 0, marker.length, "")
        currentCursor -= marker.length
        shift += marker.length
        type = marker.type
        meta = meta + marker.meta
        converted = true
    }
    return if (converted) MarkdownShortcut.Block(type, current, currentCursor, meta) else null
}

private fun blockMarkerFor(type: BlockType, text: String): BlockMarker? {
    if (type == BlockType.BULLET_LIST) checklistMarker(text)?.let { return it }
    if (type !in ConvertibleBlockTypes) return null
    val hashes = text.takeWhile { it == '#' }.length
    if (hashes in 1..4 && text.getOrNull(hashes) == ' ') {
        return BlockMarker(HeadingTypes.getValue(hashes), hashes + 1)
    }
    return when {
        text.startsWith("- ") || text.startsWith("* ") || text.startsWith("+ ") ->
            BlockMarker(BlockType.BULLET_LIST, 2)
        text.startsWith("1. ") -> BlockMarker(BlockType.NUMBERED_LIST, 3)
        text.startsWith("> ") -> BlockMarker(BlockType.QUOTE, 2)
        else -> null
    }
}

private fun checklistMarker(text: String): BlockMarker? {
    val checked = when {
        text.startsWith("[ ] ") -> false
        text.startsWith("[x] ") || text.startsWith("[X] ") -> true
        else -> return null
    }
    return BlockMarker(BlockType.CHECKLIST_ITEM, 4, if (checked) mapOf("checked" to "true") else emptyMap())
}

// ── Marcas inline ────────────────────────────────────────────────────────

private sealed interface InlineStyle {
    data object Bold : InlineStyle
    data object Italic : InlineStyle
    data object Strikethrough : InlineStyle
    data object Code : InlineStyle
    data class Link(val url: String) : InlineStyle
}

private data class InlineMatch(
    val openStart: Int,
    val openLength: Int,
    val closeStart: Int,
    val closeLength: Int,
    val style: InlineStyle
) {
    val contentLength: Int get() = closeStart - (openStart + openLength)
    val consumed: Int get() = openLength + closeLength
}

/**
 * La marca inline cuyo cierre está dentro de [[floor], [limit]), o `null`.
 *
 * El cierre tiene que estar en el rango insertado (se acaba de teclear), pero la apertura
 * puede ser anterior: al cerrar `hola*` el `*` de apertura ya estaba escrito.
 */
private fun inlineMatchEndingAt(text: String, floor: Int, limit: Int): InlineMatch? {
    if (limit <= 0) return null
    val lineStart = text.lastIndexOf('\n', limit - 1) + 1
    var end = limit.coerceAtMost(text.length)
    val lower = maxOf(lineStart, floor.coerceIn(0, end))
    while (end > lower) {
        matchAt(text, end, lineStart)?.let { return it }
        end--
    }
    return null
}

private fun matchAt(text: String, end: Int, lineStart: Int): InlineMatch? {
    emphasisAt(text, end, lineStart)?.let { return it }
    strikethroughAt(text, end, lineStart)?.let { return it }
    codeAt(text, end, lineStart)?.let { return it }
    linkAt(text, end, lineStart)?.let { return it }
    return null
}

private fun emphasisAt(text: String, end: Int, lineStart: Int): InlineMatch? {
    for (marker in listOf("**", "__")) {
        if (!endsAt(text, end, marker) || escaped(text, end - marker.length)) continue
        if (!GfmMarkup.emphasisDelimiterClosesAt(text, end - marker.length, marker.length)) continue
        val open = findEmphasisOpener(text, marker, end - marker.length, lineStart) ?: continue
        if (open + marker.length >= end - marker.length) continue
        return InlineMatch(open, marker.length, end - marker.length, marker.length, InlineStyle.Bold)
    }
    val char = text.getOrNull(end - 1)?.takeIf { it == '*' || it == '_' } ?: return null
    if (!isSingleRun(text, end - 1) || escaped(text, end - 1)) return null
    if (!GfmMarkup.emphasisDelimiterClosesAt(text, end - 1, 1)) return null
    val open = findEmphasisOpener(text, char.toString(), end - 1, lineStart) ?: return null
    return InlineMatch(open, 1, end - 1, 1, InlineStyle.Italic)
}

private fun findEmphasisOpener(text: String, marker: String, closeStart: Int, lineStart: Int): Int? {
    var i = closeStart - marker.length
    while (i >= lineStart) {
        if (text.startsWith(marker, i) && !escaped(text, i) &&
            GfmMarkup.emphasisDelimiterAppliesAt(text, i, marker.length) &&
            (marker.length > 1 || isSingleRun(text, i))
        ) {
            return i
        }
        i--
    }
    return null
}

private fun strikethroughAt(text: String, end: Int, lineStart: Int): InlineMatch? {
    if (!endsAt(text, end, "~~") || escaped(text, end - 2)) return null
    var i = end - 4
    while (i >= lineStart) {
        if (text.startsWith("~~", i) && !escaped(text, i) && i + 2 < end - 2) {
            return InlineMatch(i, 2, end - 2, 2, InlineStyle.Strikethrough)
        }
        i--
    }
    return null
}

private fun codeAt(text: String, end: Int, lineStart: Int): InlineMatch? {
    val run = backtickRunEndingAt(text, end)
    if (run == 0) return null
    val closeStart = end - run
    val open = findBacktickOpener(text, run, closeStart, lineStart) ?: return null
    if (open + run >= closeStart) return null
    return InlineMatch(open, run, closeStart, run, InlineStyle.Code)
}

private fun backtickRunEndingAt(text: String, end: Int): Int {
    var i = end - 1
    while (i >= 0 && text[i] == '`') i--
    return end - 1 - i
}

private fun findBacktickOpener(text: String, run: Int, closeStart: Int, lineStart: Int): Int? {
    var found: Int? = null
    var i = lineStart
    while (i < closeStart) {
        if (text[i] != '`') {
            i++
            continue
        }
        var j = i
        while (j < closeStart && text[j] == '`') j++
        if (j - i == run) found = i
        i = j
    }
    return found
}

private val LinkEndingRegex = Regex("\\[([^\\[\\]]*)\\]\\(([^()\\s]+)\\)$")

private fun linkAt(text: String, end: Int, lineStart: Int): InlineMatch? {
    if (text.getOrNull(end - 1) != ')') return null
    val match = LinkEndingRegex.find(text.substring(lineStart, end)) ?: return null
    val open = lineStart + match.range.first
    val closeStart = open + 1 + match.groupValues[1].length
    if (closeStart <= open + 1) return null
    return InlineMatch(open, 1, closeStart, end - closeStart, InlineStyle.Link(match.groupValues[2]))
}

/** Quita las marcas y aplica el estilo al contenido; no reinterpreta lo de dentro. */
private fun applyInline(segments: List<TextSegment>, match: InlineMatch): List<TextSegment> {
    var result = RichTextConverter.replaceTextRange(
        segments,
        match.closeStart,
        match.closeStart + match.closeLength,
        ""
    )
    result = RichTextConverter.replaceTextRange(
        result,
        match.openStart,
        match.openStart + match.openLength,
        ""
    )
    val start = match.openStart
    val end = start + match.contentLength
    return RichTextConverter.applySpanStyle(result, start, end) { segment ->
        when (val style = match.style) {
            InlineStyle.Bold -> segment.copy(bold = true)
            InlineStyle.Italic -> segment.copy(italic = true)
            InlineStyle.Strikethrough -> segment.copy(strikethrough = true)
            InlineStyle.Code -> segment.copy(code = true)
            is InlineStyle.Link -> segment.copy(linkUrl = style.url)
        }
    }
}

/** [text] termina en [marker] justo en [end]. */
private fun endsAt(text: String, end: Int, marker: String): Boolean =
    end >= marker.length && text.regionMatches(end - marker.length, marker, 0, marker.length)

/** Barra invertida en número impar delante de [index]: la marca está escapada. */
private fun escaped(text: String, index: Int): Boolean {
    var count = 0
    var i = index - 1
    while (i >= 0 && text[i] == '\\') {
        count++
        i--
    }
    return count % 2 == 1
}

/** El carácter de [index] está solo: no forma parte de una tirada mayor. */
private fun isSingleRun(text: String, index: Int): Boolean {
    val char = text[index]
    val beforeDiffers = index == 0 || text[index - 1] != char
    val afterDiffers = index + 1 >= text.length || text[index + 1] != char
    return beforeDiffers && afterDiffers
}
