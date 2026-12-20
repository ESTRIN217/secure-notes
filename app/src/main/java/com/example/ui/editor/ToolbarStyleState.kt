package com.example.ui.editor

import com.example.data.model.BlockType
import com.example.data.model.TextBaseline
import com.example.data.model.TextSegment
import com.example.util.RichTextConverter

/**
 * Los estilos que la barra de herramientas tiene que mostrar (spec 014, RF-87; spec 077).
 *
 * [active] son las etiquetas que tiene **todo** lo seleccionado (o el tramo bajo el cursor, con
 * el cursor suelto) y [mixed] las que solo tiene una parte. La barra enciende un botón solo con
 * [active]: con una selección mixta el botón no puede prometer «quítalo» mirando el primer
 * carácter.
 */
data class ToolbarStyleState(
    val active: Set<String> = emptySet(),
    val mixed: Set<String> = emptySet()
) {
    fun isActive(tag: String): Boolean = tag in active
    fun isMixed(tag: String): Boolean = tag in mixed
}

/** Las etiquetas conmutables que la barra pinta encendidas o a medias. */
private val toggleTags = listOf("b", "i", "u", "s", "code", "sub", "sup")

/**
 * @param blockType tipo del bloque activo; de él salen las etiquetas de título.
 * @param segments los tramos del bloque activo.
 * @param selection rango seleccionado, con el final **inclusivo** como lo guarda el editor. Con
 *   `first == last` es un cursor suelto.
 * @param pending estilo con el que se está escribiendo, o `null` si no hay ninguno. Solo pesa
 *   con el cursor suelto.
 */
fun computeToolbarStyle(
    blockType: BlockType?,
    segments: List<TextSegment>,
    selection: IntRange,
    pending: TextSegment?
): ToolbarStyleState {
    val active = mutableSetOf<String>()
    val mixed = mutableSetOf<String>()
    when (blockType) {
        BlockType.HEADING1 -> active.add("h1")
        BlockType.HEADING2 -> active.add("h2")
        BlockType.HEADING3 -> active.add("h3")
        BlockType.HEADING4 -> active.add("h4")
        else -> {}
    }
    if (selection.first == selection.last) {
        collectStyles(segmentUnderCursor(segments, selection.first, pending), active)
        collectStyles(pending, active)
    } else {
        collectRangeStyles(segments, selection, active, mixed)
    }
    return ToolbarStyleState(active, mixed)
}

/**
 * Recorre **todos** los tramos que pisan el rango, no solo el primero (spec 077, RF-833).
 *
 * Las ecuaciones quedan fuera de la cuenta porque no toman estilos inline: contarlas como «no
 * tiene negrita» convertiría en mixto lo que la operación de formato ni siquiera toca.
 */
private fun collectRangeStyles(
    segments: List<TextSegment>,
    selection: IntRange,
    active: MutableSet<String>,
    mixed: MutableSet<String>
) {
    val inRange = RichTextConverter.rangeSegments(segments, selection.first, selection.last)
        .filter { it.equationLatex == null && it.text.isNotEmpty() }
    if (inRange.isEmpty()) return
    for (tag in toggleTags) {
        val present = inRange.count { styleApplies(tag, it) }
        when {
            present == 0 -> Unit
            present == inRange.size -> active.add(tag)
            else -> mixed.add(tag)
        }
    }
}

/**
 * El tramo que hay bajo el cursor, o `null` si el cursor está fuera del texto.
 *
 * Cuando hay estilo pendiente se busca también con el cursor más allá del final: se está a punto de
 * escribir y lo que importa es el tramo que se va a continuar, no uno que ya no existe.
 */
private fun segmentUnderCursor(
    segments: List<TextSegment>,
    cursor: Int,
    pending: TextSegment?
): TextSegment? {
    val total = segments.sumOf { it.text.length }
    if (cursor >= total && pending == null) return null
    var pos = 0
    for (seg in segments) {
        val fin = pos + seg.text.length
        if (pos <= cursor && cursor <= fin) return seg
        pos = fin
    }
    return null
}

private fun collectStyles(seg: TextSegment?, into: MutableSet<String>) {
    if (seg == null) return
    if (seg.bold) into.add("b")
    if (seg.italic) into.add("i")
    if (seg.underline) into.add("u")
    if (seg.strikethrough) into.add("s")
    if (seg.code) into.add("code")
    when (seg.baseline) {
        TextBaseline.SUBSCRIPT -> into.add("sub")
        TextBaseline.SUPERSCRIPT -> into.add("sup")
        else -> {}
    }
}
