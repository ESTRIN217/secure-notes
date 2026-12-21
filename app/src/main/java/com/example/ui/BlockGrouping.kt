package com.example.ui

import com.example.data.model.BlockType

/**
 * Posición de un bloque dentro de su grupo de superficies expresivas (enmienda 061c).
 * [index] es 0-based y [count] el tamaño del grupo.
 */
data class BlockGroupPosition(val index: Int, val count: Int) {
    val isFirst: Boolean get() = index == 0
    val isLast: Boolean get() = index == count - 1
}

/** Superficies que comparten el lenguaje expresivo y se unen cuando son consecutivas. */
private val expressiveBlockTypes = setOf(
    BlockType.PAGE,
    BlockType.PAGE_LINK,
    BlockType.COLLAPSIBLE,
    BlockType.CALLOUT,
    BlockType.QUOTE,
    BlockType.TABLE,
    BlockType.DRAWING,
    BlockType.IMAGE,
    BlockType.VIDEO,
    BlockType.AUDIO,
    BlockType.CODE_BLOCK,
    BlockType.FILE,
    BlockType.BOOKMARK,
    BlockType.MEETING
)

internal fun BlockType.isExpressiveSurface(): Boolean = this in expressiveBlockTypes

/**
 * Posición de cada bloque dentro de su racha de bloques expresivos consecutivos, o `null` si va
 * suelto (una racha de uno no necesita forma de grupo). Pura y probada en JVM (RNF-339).
 */
internal fun blockGroupPositions(types: List<BlockType>): List<BlockGroupPosition?> {
    val positions = MutableList<BlockGroupPosition?>(types.size) { null }
    var start = 0
    while (start < types.size) {
        if (!types[start].isExpressiveSurface()) {
            start++
            continue
        }
        var end = start
        while (end + 1 < types.size && types[end + 1].isExpressiveSurface()) end++
        val count = end - start + 1
        if (count > 1) {
            for (index in start..end) positions[index] = BlockGroupPosition(index - start, count)
        }
        start = end + 1
    }
    return positions
}
