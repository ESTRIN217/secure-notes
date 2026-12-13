package com.example.util

import androidx.compose.ui.text.AnnotatedString

class OffsetMapper {

    fun createMapping(sourceLength: Int): MappingArrays {
        val sourceToTransformed = IntArray(sourceLength + 1) { -1 }
        val transformedToSource = IntArray(sourceLength + 1)
        return MappingArrays(sourceToTransformed, transformedToSource, 0, mutableListOf())
    }

    data class MappingArrays(
        val sourceToTransformed: IntArray,
        val transformedToSource: IntArray,
        var transformedCount: Int,
        val hiddenIndices: MutableList<Int>,
        val replacements: MutableList<Pair<Int, String>> = mutableListOf()
    )

    data class FinalMapping(
        val sourceToTransformed: IntArray,
        val transformedToSource: IntArray,
        val hiddenRanges: List<IntRange>
    )

    /** Un rango oculto de la vista sustituido por [replacement] (vacío si no dejó glifo). */
    data class TextEdit(val range: IntRange, val replacement: String)

    fun addChar(mapping: MappingArrays, sourceIndex: Int, builderLength: Int) {
        val idx = mapping.transformedCount
        mapping.transformedToSource[idx] = sourceIndex
        mapping.sourceToTransformed[sourceIndex] = builderLength
        mapping.transformedCount = idx + 1
    }

    fun skipChar(mapping: MappingArrays, sourceIndex: Int) {
        mapping.hiddenIndices.add(sourceIndex)
    }

    /** Registra el glifo visible que sustituye al rango oculto que empieza en [sourceIndex]. */
    fun addReplacement(mapping: MappingArrays, sourceIndex: Int, text: String) {
        mapping.replacements.add(sourceIndex to text)
    }

    fun finalize(mapping: MappingArrays, builderLength: Int, sourceLength: Int): FinalMapping {
        val (stt, tts, count, hiddenIndices) = mapping
        stt[sourceLength] = builderLength

        val totalTransformed = count + 1
        tts[count] = sourceLength

        var lastT = 0
        for (idx in 0..sourceLength) {
            if (stt[idx] == -1) {
                stt[idx] = lastT
            } else {
                lastT = stt[idx]
            }
        }

        val M = builderLength
        val filledTts = IntArray(M + 1)
        for (idx in 0..M) {
            filledTts[idx] = if (idx < totalTransformed) {
                tts[idx].coerceIn(0, sourceLength)
            } else {
                sourceLength
            }
        }

        return FinalMapping(stt, filledTts, buildHiddenRanges(hiddenIndices))
    }

    /**
     * Ediciones que transforman [source] en [target] conservando los rangos ocultos del mapeo:
     * cada rango oculto se sustituye por su glifo y lo que no encaja se borra.
     *
     * Reproduce el texto visible que hoy pinta la transformación visual, pero como cambios
     * puntuales que un `TextFieldBuffer` puede mapear (enmienda 061a, RF-625).
     */
    fun buildEdits(
        source: String,
        target: String,
        hiddenRanges: List<IntRange>,
        replacements: List<Pair<Int, String>>
    ): List<TextEdit> {
        val edits = mutableListOf<TextEdit>()
        var sourceIndex = 0
        var targetIndex = 0
        var rangeIndex = 0
        while (sourceIndex < source.length) {
            val range = hiddenRanges.getOrNull(rangeIndex)?.takeIf { it.first == sourceIndex }
            if (range != null) {
                targetIndex += appendHiddenEdits(range, replacements, edits)
                sourceIndex = range.last + 1
                rangeIndex++
            } else if (targetIndex < target.length && source[sourceIndex] == target[targetIndex]) {
                sourceIndex++
                targetIndex++
            } else {
                edits.add(TextEdit(sourceIndex..sourceIndex, ""))
                sourceIndex++
            }
        }
        return edits
    }

    /**
     * Un rango oculto puede contener varios anclajes de glifo (p. ej. dos marcadores seguidos):
     * se parte en segmentos y cada anclaje sustituye a los caracteres que le siguen hasta el
     * siguiente. Devuelve cuánto texto visible se emitió.
     */
    private fun appendHiddenEdits(
        range: IntRange,
        replacements: List<Pair<Int, String>>,
        edits: MutableList<TextEdit>
    ): Int {
        val anchors = replacements.filter { it.first in range }.sortedBy { it.first }
        var segmentStart = range.first
        var emitted = 0
        for ((anchor, text) in anchors) {
            if (anchor > segmentStart) edits.add(TextEdit(segmentStart until anchor, ""))
            val next = anchors.firstOrNull { it.first > anchor }?.first ?: (range.last + 1)
            edits.add(TextEdit(anchor until next, text))
            emitted += text.length
            segmentStart = next
        }
        if (segmentStart <= range.last) edits.add(TextEdit(segmentStart..range.last, ""))
        return emitted
    }

    private fun buildHiddenRanges(hiddenIndices: List<Int>): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var rangeStart = -1
        var prev = -2
        for (i in hiddenIndices) {
            if (i == prev + 1) {
                prev = i
            } else {
                if (rangeStart != -1) ranges.add(rangeStart..prev)
                rangeStart = i
                prev = i
            }
        }
        if (rangeStart != -1) ranges.add(rangeStart..prev)
        return ranges
    }

    companion object {
        private val default = OffsetMapper()
        fun createMapping(sourceLength: Int) = default.createMapping(sourceLength)
        fun addChar(mapping: MappingArrays, sourceIndex: Int, builderLength: Int) = default.addChar(mapping, sourceIndex, builderLength)
        fun skipChar(mapping: MappingArrays, sourceIndex: Int) = default.skipChar(mapping, sourceIndex)
        fun addReplacement(mapping: MappingArrays, sourceIndex: Int, text: String) = default.addReplacement(mapping, sourceIndex, text)
        fun buildEdits(
            source: String,
            target: String,
            hiddenRanges: List<IntRange>,
            replacements: List<Pair<Int, String>>
        ) = default.buildEdits(source, target, hiddenRanges, replacements)
        fun finalize(mapping: MappingArrays, builderLength: Int, sourceLength: Int) = default.finalize(mapping, builderLength, sourceLength)
    }
}
