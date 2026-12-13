package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color

/**
 * Un cambio de la vista sobre el texto original: el rango [TextEdit.range] se sustituye por
 * [TextEdit.replacement] (vacío cuando el rango solo se oculta). Enmienda 061a, RF-625.
 */
class RichTextParser {

    private data class ActiveStyle(val type: String, val style: SpanStyle, val start: Int, val annotation: String? = null)
    
    class ParseResult(
        val text: AnnotatedString,
        sourceToTransformed: IntArray,
        transformedToSource: IntArray,
        val protectedRanges: List<IntRange>,
        /** Cambios de la vista sobre el texto original, en orden: rango oculto → glifo visible. */
        val edits: List<OffsetMapper.TextEdit>
    ) {
        private val stt = sourceToTransformed
        private val tts = transformedToSource
        val sourceLength: Int get() = stt.lastIndex

        fun originalToTransformed(originalIndex: Int): Int {
            return stt.getOrElse(originalIndex) { originalIndex.coerceIn(0, stt.lastIndex) }
        }

        fun transformedToOriginal(transformedIndex: Int): Int {
            val mapped = tts.getOrElse(transformedIndex) { transformedIndex.coerceIn(0, tts.lastIndex) }
            return snapOffset(mapped)
        }

        fun snapOffset(offset: Int): Int {
            val range = protectedRanges.firstOrNull { offset in it } ?: return offset
            if (hasVisibleGlyph(offset)) return range.last + 1
            val startDist = offset - range.first
            val endDist = range.last + 1 - offset
            return if (endDist <= startDist) range.last + 1 else range.first
        }

        fun previousVisibleOffset(offset: Int): Int {
            if (offset <= 0) return 0
            val range = protectedRanges.firstOrNull { offset - 1 in it } ?: return offset - 1
            return (range.first - 1).coerceAtLeast(0)
        }

        fun nextVisibleOffset(offset: Int): Int {
            if (offset >= sourceLength) return sourceLength
            val range = protectedRanges.firstOrNull { offset in it }
                ?: protectedRanges.firstOrNull { offset + 1 in it }
                ?: return offset + 1
            return (range.last + 1).coerceAtMost(sourceLength)
        }

        private fun hasVisibleGlyph(offset: Int): Boolean {
            if (offset !in 0..stt.lastIndex) return false
            val visual = stt[offset]
            return visual in 0..tts.lastIndex && tts[visual] == offset
        }
    }

    fun parseWithMapping(rawText: String, hideTags: Boolean, showTagsGray: Boolean = false): ParseResult {
        val N = rawText.length
        
        if (JsonColorizer.isJson(rawText)) {
            val builder = AnnotatedString.Builder()
            builder.append(rawText)
            JsonColorizer.highlightJson(rawText, builder)
            val identityMapping = IntArray(N + 1) { it }
            return ParseResult(builder.toAnnotatedString(), identityMapping, identityMapping, emptyList(), emptyList())
        }

        val builder = AnnotatedString.Builder()
        val offsetMapper = OffsetMapper()
        val mapping = offsetMapper.createMapping(N)

        // Pre-pasada de las definiciones de enlace por referencia (RF-91). Va **antes** del bucle porque el
        // bucle es de una sola pasada y una definición puede estar *después* del enlace que la usa: sin esto,
        // `[texto][r]` no encontraría nunca un `[r]:` de abajo. Sale temprano si el documento no tiene ni un
        // corchete, que es el caso de la mayoría de las notas.
        val references = GfmMarkup.collectReferenceDefinitions(rawText)

        // Estado de la línea que se está pintando, para decidir lo que solo se puede saber mirando atrás:
        // si la línea de arriba tenía texto (setext) y dónde empieza y acaba en el buffer (para aplicarle el
        // estilo cuando el subrayado llegue **después** de haberla escrito ya).
        var currentLineBuilderStart = 0
        var currentLineHadText = false
        var currentLineHadBlockMarker = false
        // Lo que **acabó** en el salto de línea anterior. El setext y la tabla con tubería necesitan mirar
        // atrás: su regla depende de si la línea de arriba tenía texto, y su estilo se aplica a un tramo que
        // ya está escrito. Se captura **antes** de reiniciar el estado de la línea nueva; si se hiciera
        // después, la información se habría perdido y ninguna de las dos se reconocería nunca.
        var previousLineBuilderStart = 0
        var previousLineBuilderEnd = 0
        var previousLineHadText = false
        var currentLineSourceStart = 0
        // Índice del primer `#` de cierre del encabezado de la línea actual, o −1 (RF-93). Se calcula al
        // empezar el encabezado, cuando la línea entera está a la vista; después solo hay que alcanzarlo.
        var closingHashesFrom = -1

        val activeStyles = mutableListOf<ActiveStyle>()
        val olIndexStack = mutableListOf<Int>()
        val ulStack = mutableListOf<Boolean>()
        val listContainerStack = mutableListOf<String>()
        val codeBlockStyle = SpanStyle(
            fontFamily = FontFamily.Monospace,
            background = Color(0x1F616161),
            color = Color(0xFFE0E0E0),
            fontSize = 13.sp
        )

        var i = 0
        var isLineStart = true
        var inCodeBlock = false
        val escapedChars = setOf('\\', '`', '*', '_', '~', '[', ']', '(', ')', '<', '>', '#', '-', '!', '|', '{', '}')

        while (i < N) {
            val char = rawText[i]

            if (isLineStart && (hideTags || showTagsGray)) {
                if (i + 2 < N && (rawText.startsWith("```", i) || rawText.startsWith("~~~", i))) {
                    if (!inCodeBlock) {
                        startStyle(activeStyles, "codeblock", codeBlockStyle, builder)
                    } else {
                        endStyle(activeStyles, "codeblock", builder)
                    }
                    inCodeBlock = !inCodeBlock
                    val fenceEnd = if (rawText.startsWith("```", i)) i + 3 else i + 3
                    skipOrGrayTagChars(rawText, builder, mapping, i, fenceEnd, showTagsGray = false)
                    i = rawText.indexOf('\n', fenceEnd).let { if (it == -1) N else it + 1 }
                    isLineStart = true
                    currentLineHadBlockMarker = true
                    continue
                }

                // --- Setext (RF-90). El subrayado llega **después** de que la línea de arriba esté ya en el
                // buffer, así que se le aplica el estilo a ese tramo ya escrito en lugar de rebobinar. La
                // condición de «la de arriba tenía texto» es lo que distingue un encabezado de una raya.
                val setext = GfmMarkup.setextAt(rawText, i, previousLineHadText)
                if (setext != null) {
                    val style = setextHeadingStyle(setext)
                    val underlineEnd = rawText.indexOf('\n', i).let { if (it == -1) N else it }
                    // Se estiliza la línea anterior, que ya está escrita, y se oculta la de subrayado.
                    if (previousLineBuilderEnd > previousLineBuilderStart) {
                        builder.addStyle(style, previousLineBuilderStart, previousLineBuilderEnd)
                    }
                    for (k in i until underlineEnd) OffsetMapper.skipChar(mapping, k)
                    i = underlineEnd
                    isLineStart = true
                    currentLineHadText = false
                    currentLineHadBlockMarker = false
                    currentLineBuilderStart = builder.length
                    currentLineSourceStart = underlineEnd + 1
                    previousLineHadText = false
                    continue
                }

                // --- Definición de enlace por referencia (RF-91): se oculta o engrise la línea entera.
                val referenceDefinition = references.at(i)
                if (referenceDefinition != null) {
                    skipOrGrayTagChars(rawText, builder, mapping, referenceDefinition.start, referenceDefinition.end, showTagsGray)
                    i = referenceDefinition.end
                    isLineStart = true
                    currentLineHadText = false
                    currentLineHadBlockMarker = true
                    currentLineBuilderStart = builder.length
                    continue
                }

                // --- Tabla con tubería que llega como texto (RF-97). Se estiliza la fila de cabecera, que
                // ya está en el buffer, y se engrise la separadora. Las filas de datos se dejan como están.
                if (GfmMarkup.tableDelimiterAt(rawText, i)) {
                    if (previousLineBuilderEnd > previousLineBuilderStart) {
                        builder.addStyle(
                            SpanStyle(fontWeight = FontWeight.Bold),
                            previousLineBuilderStart,
                            previousLineBuilderEnd
                        )
                    }
                    val delimiterEnd = rawText.indexOf('\n', i).let { if (it == -1) N else it }
                    skipOrGrayTagChars(rawText, builder, mapping, i, delimiterEnd, showTagsGray)
                    i = delimiterEnd
                    isLineStart = true
                    currentLineHadText = false
                    currentLineHadBlockMarker = true
                    currentLineBuilderStart = builder.length
                    currentLineSourceStart = delimiterEnd + 1
                    previousLineHadText = false
                    continue
                }

                val result = parseLineStartMarkers(rawText, i, builder, mapping,
                    hideTags, showTagsGray, activeStyles,
                    olIndexStack, ulStack, listContainerStack, references)
                if (result != null) {
                    i = result
                    isLineStart = false
                    currentLineHadBlockMarker = true
                    currentLineBuilderStart = builder.length
                    currentLineSourceStart = i
                    // Si lo que empieza aquí es un encabezado, se apunta dónde empieza el cierre (RF-93) —el
                    // `#` del cierre y **el espacio que lo precede**, que es parte del cierre y no del
                    // título—. Se apunta antes de que ese espacio llegue al buffer: si se apuntara solo a los
                    // `#`, el espacio ya estaría escrito y ocultarlo después no lo quitaría de la pantalla.
                    closingHashesFrom = if (isHeadingActive(activeStyles)) {
                        closingHashMarkStart(rawText, i, result)
                    } else -1
                    continue
                }
            }

            if (inCodeBlock) {
                appendChar(rawText[i], builder, mapping, i)
                if (char == '\n') isLineStart = true else isLineStart = false
                i++
                continue
            }

            if ((hideTags || showTagsGray) && char == '\\' && i + 1 < N && rawText[i + 1] in escapedChars) {
                skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, showTagsGray)
                appendChar(rawText[i + 1], builder, mapping, i + 1)
                i += 2
                isLineStart = false
                currentLineHadText = true
                continue
            }

            // --- Autolink con ángulos (RF-92). Va **antes** del `char == '<'` de las etiquetas HTML, porque
            // hoy `<https://…>` se pierde: `HtmlTagParser` lee la URL como nombre de etiqueta y oculta el
            // tramo entero. Lo que no sea autolink cae al camino de etiquetas de siempre, intacto.
            if (char == '<' && (hideTags || showTagsGray)) {
                val autolink = GfmMarkup.angleAutolink(rawText, i)
                if (autolink != null) {
                    i = paintAngleAutolink(autolink, builder, mapping, rawText, showTagsGray, activeStyles)
                    isLineStart = false
                    currentLineHadText = true
                    continue
                }
            }

            if (char == '<' && (hideTags || showTagsGray)) {
                val tagInfo = HtmlTagParser.parseTag(rawText, i)
                if (tagInfo != null) {
                    i = handleHtmlTag(tagInfo, builder, mapping, rawText, hideTags, showTagsGray, activeStyles,
                        olIndexStack, ulStack, listContainerStack)
                    isLineStart = false
                    currentLineHadText = true
                    continue
                }
            }

            if (hideTags || showTagsGray) {
                val markdownResult = parseMarkdownSyntax(rawText, i, builder, mapping, hideTags, showTagsGray, activeStyles, references)
                if (markdownResult != null) {
                    i = markdownResult
                    continue
                }
            }

            if (i == closingHashesFrom) {
                val hashesEnd = rawText.indexOf('\n', i).let { if (it == -1) N else it }
                skipOrGrayTagChars(rawText, builder, mapping, i, hashesEnd, showTagsGray)
                i = hashesEnd
                closingHashesFrom = -1
                isLineStart = false
                continue
            }

            appendChar(rawText[i], builder, mapping, i)

            if (char == '\n') {
                // Antes de reiniciar, se guarda lo que estaba escribiendo la línea que termina.
                previousLineBuilderStart = currentLineBuilderStart
                previousLineBuilderEnd = builder.length - 1
                previousLineHadText = currentLineHadText && !currentLineHadBlockMarker
                isLineStart = true
                currentLineBuilderStart = builder.length
                currentLineHadText = false
                currentLineHadBlockMarker = false
                currentLineSourceStart = i + 1
                closingHashesFrom = -1
                if (hideTags || showTagsGray) {
                    endStyle(activeStyles, "h1", builder)
                    endStyle(activeStyles, "h2", builder)
                    endStyle(activeStyles, "h3", builder)
                    endStyle(activeStyles, "h4", builder)
                    endStyle(activeStyles, "h5", builder)
                    endStyle(activeStyles, "h6", builder)
                    endStyle(activeStyles, "quote", builder)
                }
            } else {
                isLineStart = false
                currentLineHadText = true
            }
            i++
        }

        if (inCodeBlock) {
            endStyle(activeStyles, "codeblock", builder)
            inCodeBlock = false
        }

        val finalMapping = offsetMapper.finalize(mapping, builder.length, N)

        for (active in activeStyles.reversed()) {
            builder.addStyle(active.style, active.start, builder.length)
        }

        val annotated = builder.toAnnotatedString()
        return ParseResult(
            annotated,
            finalMapping.sourceToTransformed,
            finalMapping.transformedToSource,
            finalMapping.hiddenRanges,
            OffsetMapper.buildEdits(rawText, annotated.text, finalMapping.hiddenRanges, mapping.replacements)
        )
    }

    private fun parseLineStartMarkers(
        rawText: String, i: Int, builder: AnnotatedString.Builder, mapping: OffsetMapper.MappingArrays,
        hideTags: Boolean, showTagsGray: Boolean, activeStyles: MutableList<ActiveStyle>,
        olIndexStack: MutableList<Int>, ulStack: MutableList<Boolean>,
        listContainerStack: MutableList<String>,
        references: GfmMarkup.ReferenceDefinitions
    ): Int? {
        val lineEnd = rawText.indexOf('\n', i).let { if (it == -1) rawText.length else it }
        val lineContent = rawText.substring(i, lineEnd)

        if (!lineContent.contains('|')) {
            val hrCounts = listOf(
                lineContent.count { it == '-' },
                lineContent.count { it == '*' },
                lineContent.count { it == '_' }
            )
            if (hrCounts.any { it >= 3 } && lineContent.matches(hrLineRegex)) {
                skipOrGrayTagChars(rawText, builder, mapping, i, lineEnd, showTagsGray)
                OffsetMapper.addChar(mapping, i, builder.length)
                builder.append('\u2000')
                OffsetMapper.addReplacement(mapping, i, "\u2000")
                return lineEnd
            }
        }

        data class LineMarker(val prefix: String, val style: SpanStyle?, val type: String, val replacement: String? = null)
        val lineMarkers = listOf(
            LineMarker("###### ", SpanStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFBF360C)), "h6"),
            LineMarker("##### ", SpanStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFFBF360C)), "h5"),
            LineMarker("#### ", SpanStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFFBF360C)), "h4"),
            LineMarker("### ", SpanStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color(0xFFE65100)), "h3"),
            LineMarker("## ", SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFFF57C00)), "h2"),
            LineMarker("# ", SpanStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color(0xFFFB8C00)), "h1"),
            LineMarker("- [ ] ", null, "unchecked", if (showTagsGray) null else "☐ "),
            LineMarker("* [ ] ", null, "unchecked", if (showTagsGray) null else "☐ "),
            LineMarker("- [x] ", null, "checked", if (showTagsGray) null else "☑ "),
            LineMarker("* [x] ", null, "checked", if (showTagsGray) null else "☑ "),
            LineMarker("- [X] ", null, "checked", if (showTagsGray) null else "☑ "),
            LineMarker("* [X] ", null, "checked", if (showTagsGray) null else "☑ "),
            LineMarker("- ", null, "list", if (showTagsGray) null else "• "),
            LineMarker("* ", null, "list", if (showTagsGray) null else "• "),
            // `+` es viñeta en GFM (RF-94). Entra en la misma lista que `-` y `*`: el glifo y el tratamiento
            // ya están resueltos, así que es una línea más y no una rama nueva.
            LineMarker("+ ", null, "list", if (showTagsGray) null else "• ")
        )

        val lineFromI = rawText.substring(i)
        var bqLevel = 0
        var pos = 0
        while (pos < lineFromI.length) {
            if (lineFromI[pos] == '>') {
                bqLevel++
                pos++
            } else if (lineFromI[pos] == ' ' && bqLevel > 0) {
                if (pos + 1 < lineFromI.length && lineFromI[pos + 1] == '>') {
                    pos++
                } else {
                    pos++
                    break
                }
            } else {
                break
            }
        }
        val hasBlockquote = bqLevel >= 1

        if (hasBlockquote) {
            val level = bqLevel
            val tagEnd = i + pos
            skipOrGrayTagChars(rawText, builder, mapping, i, tagEnd, showTagsGray)
            val quoteColors = listOf(
                Color(0xFF546E7A), Color(0xFF6A8A9E), Color(0xFF80A6C2),
                Color(0xFF96C2E6), Color(0xFFB0D4F0)
            )
            val bqColor = quoteColors.getOrElse(level - 1) { quoteColors.last() }
            startStyle(activeStyles, "quote", SpanStyle(fontStyle = FontStyle.Italic, color = bqColor), builder)
            return tagEnd
        }

        for (marker in lineMarkers) {
            if (rawText.startsWith(marker.prefix, i)) {
                val tagEnd = i + marker.prefix.length
                if (marker.replacement != null) {
                    skipOrGrayTagChars(rawText, builder, mapping, i, tagEnd, showTagsGray)
                    OffsetMapper.addChar(mapping, i, builder.length)
                    builder.append(marker.replacement)
                    OffsetMapper.addReplacement(mapping, i, marker.replacement)
                } else {
                    skipOrGrayTagChars(rawText, builder, mapping, i, tagEnd, showTagsGray)
                }
                if (marker.style != null) {
                    startStyle(activeStyles, marker.type, marker.style, builder)
                }
                return tagEnd
            }
        }

        val nestedListMatch = nestedListRegex.find(rawText.substring(i))
        if (nestedListMatch != null && rawText.substring(i).startsWith(nestedListMatch.value)) {
            val indent = nestedListMatch.groupValues[1].length
            val tagEnd = i + nestedListMatch.value.length
            skipOrGrayTagChars(rawText, builder, mapping, i, tagEnd, showTagsGray)
            val indentStr = "  ".repeat(indent / 2).let { if (it.isEmpty()) "  " else it }
            OffsetMapper.addChar(mapping, i, builder.length)
            builder.append(indentStr + "• ")
            OffsetMapper.addReplacement(mapping, i, indentStr + "• ")
            return tagEnd
        }

        val numListMatch = numListRegex.find(rawText.substring(i))
        if (numListMatch != null) {
            val tagLen = numListMatch.value.length
            val tagEnd = i + tagLen
            if (showTagsGray) {
                skipOrGrayTagChars(rawText, builder, mapping, i, tagEnd, showTagsGray)
            } else {
                skipOrGrayTagChars(rawText, builder, mapping, i, tagEnd, showTagsGray)
                OffsetMapper.addChar(mapping, i, builder.length)
                builder.append(numListMatch.value)
                OffsetMapper.addReplacement(mapping, i, numListMatch.value)
            }
            return tagEnd
        }

        return null
    }

    /** Estilo de un encabezado setext: los mismos colores y tamaños que los ATX de la lista de marcadores. */
    private fun setextHeadingStyle(kind: SetextKind): SpanStyle = when (kind) {
        SetextKind.H1 -> SpanStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Color(0xFFFB8C00))
        SetextKind.H2 -> SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFFF57C00))
    }

    private fun isHeadingActive(activeStyles: MutableList<ActiveStyle>): Boolean =
        activeStyles.any { it.type.length == 2 && it.type[0] == 'h' && it.type[1].isDigit() }

    /**
     * Índice desde el que hay que ocultar el cierre de un encabezado (RF-93), o −1 si no cierra.
     *
     * Es el del primer `#`, **retrocediendo un espacio** si lo hay: `## Título ##` se ve como `## Título`,
     * sin el espacio colgando. Y se devuelve −1 cuando los `#` están pegados al texto, porque entonces son
     * parte del título y no su cierre.
     */
    private fun closingHashMarkStart(rawText: String, lineStart: Int, contentStart: Int): Int {
        val hashesStart = GfmMarkup.closingHashStart(rawText, lineStart, contentStart) ?: return -1
        val withSpace = if (hashesStart > contentStart && rawText[hashesStart - 1] == ' ') hashesStart - 1 else hashesStart
        return withSpace
    }

    /**
     * Pinta un autolink con ángulos: los ángulos se ocultan (o engrisan) y la URL queda como enlace con su
     * anotación, para que al pulsarla se abra (RF-92).
     *
     * Los ángulos se ocultan con `skipOrGrayTagChars`, que además los registra como rango protegido: por eso
     * el cursor salta de la URL al texto y no puede quedarse entre los dos ángulos.
     */
    private fun paintAngleAutolink(
        autolink: AngleAutolink,
        builder: AnnotatedString.Builder,
        mapping: OffsetMapper.MappingArrays,
        rawText: String,
        showTagsGray: Boolean,
        activeStyles: MutableList<ActiveStyle>
    ): Int {
        val urlStart = autolink.start + 1
        val urlEnd = urlStart + autolink.url.length
        skipOrGrayTagChars(rawText, builder, mapping, autolink.start, urlStart, showTagsGray)
        val linkStyle = SpanStyle(color = Color(0xFF1976D2), textDecoration = TextDecoration.Underline)
        startStyle(activeStyles, "url", linkStyle, builder, annotation = autolink.url)
        for (k in urlStart until urlEnd) appendChar(rawText[k], builder, mapping, k)
        endStyle(activeStyles, "url", builder)
        skipOrGrayTagChars(rawText, builder, mapping, urlEnd, autolink.end, showTagsGray)
        return autolink.end
    }

    /**
     * Enlace por referencia: `[texto][r]`, `[texto][]` o `[r]` a secas (RF-91).
     *
     * Devuelve el índice siguiente al enlace, o `null` si aquí no hay uno **o si la etiqueta no está definida**
     * en el documento. Ese `null` es lo que deja `[algo]` como texto literal: sin definición no es un enlace,
     * y es la diferencia con el tokenizador de la spec 012, donde `[ref]` sí lo es.
     */
    private fun parseReferenceLink(
        rawText: String, i: Int, builder: AnnotatedString.Builder,
        mapping: OffsetMapper.MappingArrays, showTagsGray: Boolean,
        activeStyles: MutableList<ActiveStyle>, references: GfmMarkup.ReferenceDefinitions
    ): Int? {
        if (rawText[i] != '[') return null
        val firstClose = rawText.indexOf(']', i + 1)
        if (firstClose == -1) return null
        val display = rawText.substring(i + 1, firstClose)

        // Forma completa `[texto][r]` o colapsada `[texto][]`.
        if (firstClose + 1 < rawText.length && rawText[firstClose + 1] == '[') {
            val secondClose = rawText.indexOf(']', firstClose + 2)
            if (secondClose == -1) return null
            val label = rawText.substring(firstClose + 2, secondClose).ifEmpty { display }
            return paintReferenceLink(rawText, i, firstClose + 2, secondClose + 1, display, label, references,
                builder, mapping, showTagsGray, activeStyles)
        }

        // Forma colapsada `[r]`: enlace a sí mismo, **solo** si la etiqueta existe.
        val url = references.urlFor(display) ?: return null
        return paintCollapsedReferenceLink(rawText, i, firstClose + 1, display, url,
            builder, mapping, showTagsGray, activeStyles)
    }

    private fun paintReferenceLink(
        rawText: String, start: Int, labelStart: Int, end: Int, display: String, label: String,
        references: GfmMarkup.ReferenceDefinitions, builder: AnnotatedString.Builder,
        mapping: OffsetMapper.MappingArrays, showTagsGray: Boolean,
        activeStyles: MutableList<ActiveStyle>
    ): Int? {
        val url = references.urlFor(label) ?: return null
        val linkStyle = SpanStyle(color = Color(0xFF1976D2), textDecoration = TextDecoration.Underline)
        // Los corchetes y la etiqueta son marca: se ocultan (o engrisan) y quedan fuera del texto pintado.
        skipOrGrayTagChars(rawText, builder, mapping, start, start + 1, showTagsGray)
        startStyle(activeStyles, "url", linkStyle, builder, annotation = url)
        OffsetMapper.addChar(mapping, start + 1, builder.length)
        builder.append(display)
        endStyle(activeStyles, "url", builder)
        skipOrGrayTagChars(rawText, builder, mapping, labelStart, end, showTagsGray)
        return end
    }

    private fun paintCollapsedReferenceLink(
        rawText: String, start: Int, end: Int, display: String, url: String,
        builder: AnnotatedString.Builder, mapping: OffsetMapper.MappingArrays,
        showTagsGray: Boolean, activeStyles: MutableList<ActiveStyle>
    ): Int {
        val linkStyle = SpanStyle(color = Color(0xFF1976D2), textDecoration = TextDecoration.Underline)
        skipOrGrayTagChars(rawText, builder, mapping, start, start + 1, showTagsGray)
        startStyle(activeStyles, "url", linkStyle, builder, annotation = url)
        OffsetMapper.addChar(mapping, start + 1, builder.length)
        builder.append(display)
        endStyle(activeStyles, "url", builder)
        skipOrGrayTagChars(rawText, builder, mapping, end - 1, end, showTagsGray)
        return end
    }

    private fun handleHtmlTag(
        tagInfo: HtmlTagParser.TagInfo,
        builder: AnnotatedString.Builder,
        mapping: OffsetMapper.MappingArrays,
        rawText: String,
        hideTags: Boolean,
        showTagsGray: Boolean,
        activeStyles: MutableList<ActiveStyle>,
        olIndexStack: MutableList<Int>,
        ulStack: MutableList<Boolean>,
        listContainerStack: MutableList<String>
    ): Int {
        val tagName = tagInfo.tagName
        val tagValue = tagInfo.value
        val tagEnd = tagInfo.endIndex

        if (tagInfo.isClosing) {
            endStyle(activeStyles, tagName, builder)
            if (tagName == "ol") {
                olIndexStack.removeLastOrNull()
                val idx = listContainerStack.indexOfLast { it == "ol" }
                if (idx != -1) listContainerStack.removeAt(idx)
            }
            if (tagName == "ul") {
                ulStack.removeLastOrNull()
                val idx = listContainerStack.indexOfLast { it == "ul" }
                if (idx != -1) listContainerStack.removeAt(idx)
            }
            skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            return tagEnd
        }

        val style = HtmlTagParser.tagToStyle(tagInfo)
        val needsStyle = style != null || tagName in listOf("url")

        when {
            tagName == "eq" -> {
                val close = rawText.indexOf("</eq>", tagInfo.endIndex)
                val closeEnd = if (close == -1) tagInfo.endIndex else close + "</eq>".length
                val latex = if (close == -1) "" else rawText.substring(tagInfo.endIndex, close)
                if (showTagsGray) {
                    for (k in tagInfo.startIndex until closeEnd) {
                        OffsetMapper.addChar(mapping, k, builder.length)
                        builder.append(rawText[k])
                    }
                    builder.addStyle(
                        SpanStyle(color = Color(0xFF9E9E9E)),
                        builder.length - (closeEnd - tagInfo.startIndex),
                        builder.length
                    )
                } else {
                    val rendered = MathRenderer.render(latex)
                    for (k in tagInfo.startIndex until closeEnd) {
                        OffsetMapper.skipChar(mapping, k)
                    }
                    val renderedStart = builder.length
                    for (i in rendered.text.indices) {
                        OffsetMapper.addChar(mapping, tagInfo.startIndex, renderedStart + i)
                    }
                    builder.append(rendered)
                    OffsetMapper.addReplacement(mapping, tagInfo.startIndex, rendered.text)
                    if (style != null) {
                        builder.addStyle(style, renderedStart, builder.length)
                    }
                }
                return closeEnd
            }
            HtmlTagParser.tagNeedsStyle(tagName) && needsStyle -> {
                if (showTagsGray) {
                    skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
                }
                val annot = if (tagName == "url") tagValue else null
                val isNoteLink = tagName == "url" && annot != null && annot.startsWith(NOTE_LINK_PREFIX)
                val baseLinkStyle = style ?: SpanStyle(color = Color(0xFF1976D2), textDecoration = TextDecoration.Underline)
                val resolvedStyle = if (isNoteLink) {
                    baseLinkStyle.copy(background = NOTE_LINK_CHIP_BG, textDecoration = TextDecoration.None)
                } else {
                    baseLinkStyle
                }
                startStyle(activeStyles, tagName, resolvedStyle, builder, annot)
                if (isNoteLink && !showTagsGray) {
                    OffsetMapper.addChar(mapping, tagInfo.startIndex, builder.length)
                    builder.append(NOTE_LINK_GLYPH)
                    OffsetMapper.addReplacement(mapping, tagInfo.startIndex, NOTE_LINK_GLYPH)
                    for (k in tagInfo.startIndex + 1 until tagEnd) {
                        OffsetMapper.skipChar(mapping, k)
                    }
                } else {
                    skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
                }
            }
            tagName == "indent" -> {
                if (!showTagsGray) {
                    OffsetMapper.addChar(mapping, tagInfo.startIndex, builder.length)
                    builder.append("    ")
                    OffsetMapper.addReplacement(mapping, tagInfo.startIndex, "    ")
                }
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
            tagName == "li" -> {
                if (!showTagsGray) {
                    OffsetMapper.addChar(mapping, tagInfo.startIndex, builder.length)
                    if (listContainerStack.lastOrNull() == "ol" && olIndexStack.isNotEmpty()) {
                        val idx = olIndexStack.last()
                        builder.append("$idx. ")
                        OffsetMapper.addReplacement(mapping, tagInfo.startIndex, "$idx. ")
                        olIndexStack[olIndexStack.lastIndex] = idx + 1
                    } else {
                        builder.append("• ")
                        OffsetMapper.addReplacement(mapping, tagInfo.startIndex, "• ")
                    }
                }
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
            tagName == "item" -> {
                if (!showTagsGray) {
                    OffsetMapper.addChar(mapping, tagInfo.startIndex, builder.length)
                    val isChecked = tagValue?.lowercase()?.contains("true") == true
                    val glyph = if (isChecked) "☑ " else "☐ "
                    builder.append(glyph)
                    OffsetMapper.addReplacement(mapping, tagInfo.startIndex, glyph)
                }
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
            tagName == "ol" -> {
                listContainerStack.add("ol")
                olIndexStack.add(1)
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
            tagName == "ul" -> {
                listContainerStack.add("ul")
                ulStack.add(true)
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
            tagName == "cl" -> {
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
            tagName in listOf("img", "video", "audio", "table", "tr", "td", "th", "hr") -> {
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
            else -> {
                skipOrGrayTagChars(rawText, builder, mapping, tagInfo.startIndex, tagEnd, showTagsGray)
            }
        }
        return tagEnd
    }

    private fun parseMarkdownSyntax(
        rawText: String, i: Int, builder: AnnotatedString.Builder, mapping: OffsetMapper.MappingArrays,
        hideTags: Boolean, showTagsGray: Boolean, activeStyles: MutableList<ActiveStyle>,
        references: GfmMarkup.ReferenceDefinitions
    ): Int? {
        // Enlace por referencia `[texto][r]` o `[r]`, resuelto con la pre-pasada (RF-91). Va **antes** del
        // enlace en línea porque `[texto][r]` no lo casaría, pero si lo reconociera el orden importaría:
        // primero la forma más específica. Si la etiqueta no está definida, la función devuelve `null` y el
        // texto se queda literal, con sus corchetes.
        val referenceLink = parseReferenceLink(rawText, i, builder, mapping, showTagsGray, activeStyles, references)
        if (referenceLink != null) return referenceLink

        val linkMatch = markdownLinkRegex.find(rawText.substring(i))
        if (linkMatch != null) {
            val full = linkMatch.value
            val display = linkMatch.groupValues[1]
            val url = linkMatch.groupValues[2]
            if (showTagsGray) {
                skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, true)
                val linkStyle = SpanStyle(color = Color(0xFF1976D2), textDecoration = TextDecoration.Underline)
                startStyle(activeStyles, "url", linkStyle, builder, annotation = url)
                OffsetMapper.addChar(mapping, i + 1, builder.length)
                builder.append(display)
                endStyle(activeStyles, "url", builder)
                skipOrGrayTagChars(rawText, builder, mapping, i + 1 + display.length, i + full.length, true)
            } else {
                for (k in i until i + full.length) {
                    OffsetMapper.skipChar(mapping, k)
                }
                val linkStyle = SpanStyle(color = Color(0xFF1976D2), textDecoration = TextDecoration.Underline)
                startStyle(activeStyles, "url", linkStyle, builder, annotation = url)
                OffsetMapper.addChar(mapping, i, builder.length)
                builder.append(display)
                endStyle(activeStyles, "url", builder)
            }
            return i + full.length
        }

        val boldMarkers = listOf("**", "__")
        for (marker in boldMarkers) {
            if (rawText.startsWith(marker, i)) {
                val isActive = activeStyles.any { it.type == marker }
                // La regla intraword (RF-96) decide si el delimitador aplica: para abrir mira lo de detrás y lo
                // de delante; para cerrar, solo lo de delante. Si no aplica, **no** se toca el estilo y el
                // asterisco sale como carácter normal.
                val applies = if (isActive) {
                    GfmMarkup.emphasisDelimiterClosesAt(rawText, i, 2)
                } else {
                    GfmMarkup.emphasisDelimiterAppliesAt(rawText, i, 2)
                }
                if (applies) {
                    if (showTagsGray) {
                        if (isActive) { endStyle(activeStyles, marker, builder); skipOrGrayTagChars(rawText, builder, mapping, i, i + 2, true) }
                        else { skipOrGrayTagChars(rawText, builder, mapping, i, i + 2, true); startStyle(activeStyles, marker, SpanStyle(fontWeight = FontWeight.Bold), builder) }
                    } else {
                        skipOrGrayTagChars(rawText, builder, mapping, i, i + 2, showTagsGray)
                        if (isActive) endStyle(activeStyles, marker, builder) else startStyle(activeStyles, marker, SpanStyle(fontWeight = FontWeight.Bold), builder)
                    }
                    return i + 2
                }
            }
        }

        if (rawText[i] == '*' || rawText[i] == '_') {
            val marker = rawText[i].toString()
            val isActive = activeStyles.any { it.type == marker }
            val applies = if (isActive) {
                GfmMarkup.emphasisDelimiterClosesAt(rawText, i, 1)
            } else {
                GfmMarkup.emphasisDelimiterAppliesAt(rawText, i, 1)
            }
            if (applies) {
                if (showTagsGray) {
                    if (isActive) { endStyle(activeStyles, marker, builder); skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, true) }
                    else { skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, true); startStyle(activeStyles, marker, SpanStyle(fontStyle = FontStyle.Italic), builder) }
                } else {
                    skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, showTagsGray)
                    if (isActive) endStyle(activeStyles, marker, builder) else startStyle(activeStyles, marker, SpanStyle(fontStyle = FontStyle.Italic), builder)
                }
                return i + 1
            }
        }

        if (rawText.startsWith("~~", i)) {
            val marker = "~~"
            val isActive = activeStyles.any { it.type == marker }
            if (showTagsGray) {
                if (isActive) { endStyle(activeStyles, marker, builder); skipOrGrayTagChars(rawText, builder, mapping, i, i + 2, true) }
                else { skipOrGrayTagChars(rawText, builder, mapping, i, i + 2, true); startStyle(activeStyles, marker, SpanStyle(textDecoration = TextDecoration.LineThrough), builder) }
            } else {
                skipOrGrayTagChars(rawText, builder, mapping, i, i + 2, showTagsGray)
                if (isActive) endStyle(activeStyles, marker, builder) else startStyle(activeStyles, marker, SpanStyle(textDecoration = TextDecoration.LineThrough), builder)
            }
            return i + 2
        }

        if (rawText[i] == '`') {
            // Código en línea. Con **tiradas** de acentos graves (RF-95) hay que cerrar con los mismos que
            // abren: si no hay cierre del mismo tamaño, **no** es código y los acentos se quedan a la vista.
            // Con un solo acento el comportamiento es el de siempre (abrir/cerrar alternando).
            val runLength = GfmMarkup.backtickRunLength(rawText, i)
            if (runLength > 1) {
                val closing = GfmMarkup.closingBacktickRun(rawText, i + runLength)
                if (closing != null) {
                    skipOrGrayTagChars(rawText, builder, mapping, i, i + runLength, showTagsGray)
                    val spanStyle = SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x1F808080), color = Color(0xFFE91E63))
                    startStyle(activeStyles, "`", spanStyle, builder)
                    // GFM quita **un** espacio de cada lado cuando el contenido empieza y acaba en espacio
                    // (el relleno de `` `a` ``). Si no, el código en línea llevaría espacios fantasma.
                    var contentStart = i + runLength
                    var contentEnd = closing
                    if (contentStart < contentEnd && rawText[contentStart] == ' ' && rawText[contentEnd - 1] == ' ') {
                        contentStart++
                        contentEnd--
                    }
                    for (k in contentStart until contentEnd) appendChar(rawText[k], builder, mapping, k)
                    endStyle(activeStyles, "`", builder)
                    skipOrGrayTagChars(rawText, builder, mapping, closing, closing + runLength, showTagsGray)
                    return closing + runLength
                }
                // Sin cierre del mismo tamaño, **no** es código (RF-95). La tirada entera se queda a la
                // vista: se copia carácter a carácter y se avanza más allá de ella. Devolver `null` no
                // bastaría, porque el bucle avanzaría **un** carácter y el resto de la tirada volvería a
                // evaluarse como una tirata nueva, que sí cerraría con la que hay al final.
                for (k in i until i + runLength) appendChar(rawText[k], builder, mapping, k)
                return i + runLength
            }
            val marker = "`"
            val isActive = activeStyles.any { it.type == marker }
            val codeStyle = SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x1F808080), color = Color(0xFFE91E63))
            if (showTagsGray) {
                if (isActive) { endStyle(activeStyles, marker, builder); skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, true) }
                else { skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, true); startStyle(activeStyles, marker, codeStyle, builder) }
            } else {
                skipOrGrayTagChars(rawText, builder, mapping, i, i + 1, showTagsGray)
                if (isActive) endStyle(activeStyles, marker, builder) else startStyle(activeStyles, marker, codeStyle, builder)
            }
            return i + 1
        }

        val autoLinkMatch = autoLinkRegex.find(rawText.substring(i))
        if (autoLinkMatch != null) {
            val url = autoLinkMatch.value
            val urlEnd = i + url.length
            val linkStyle = SpanStyle(color = Color(0xFF1976D2), textDecoration = TextDecoration.Underline)
            startStyle(activeStyles, "url", linkStyle, builder, annotation = url)
            for (k in i until urlEnd) {
                OffsetMapper.addChar(mapping, k, builder.length)
                builder.append(rawText[k])
            }
            endStyle(activeStyles, "url", builder)
            return urlEnd
        }

        return null
    }

    private fun appendChar(char: Char, builder: AnnotatedString.Builder, mapping: OffsetMapper.MappingArrays, index: Int) {
        OffsetMapper.addChar(mapping, index, builder.length)
        builder.append(char)
    }

    private fun skipOrGrayTagChars(rawText: String, builder: AnnotatedString.Builder, mapping: OffsetMapper.MappingArrays, start: Int, end: Int, showTagsGray: Boolean) {
        if (showTagsGray) {
            for (k in start until end) {
                OffsetMapper.addChar(mapping, k, builder.length)
                builder.append(rawText[k])
            }
            builder.addStyle(SpanStyle(color = Color(0xFF9E9E9E)), builder.length - (end - start), builder.length)
        } else {
            for (k in start until end) {
                OffsetMapper.skipChar(mapping, k)
            }
        }
    }

    private fun startStyle(activeStyles: MutableList<ActiveStyle>, type: String, style: SpanStyle, builder: AnnotatedString.Builder, annotation: String? = null) {
        activeStyles.add(ActiveStyle(type, style, builder.length, annotation))
    }

    private fun endStyle(activeStyles: MutableList<ActiveStyle>, type: String, builder: AnnotatedString.Builder) {
        val idx = activeStyles.indexOfLast { it.type == type }
        if (idx != -1) {
            val active = activeStyles[idx]
            builder.addStyle(active.style, active.start, builder.length)
            if (active.annotation != null) {
                builder.addStringAnnotation("URL", active.annotation, active.start, builder.length)
            }
            activeStyles.removeAt(idx)
        }
    }

    fun parse(rawText: String, hideTags: Boolean, showTagsGray: Boolean = false): AnnotatedString {
        return parseWithMapping(rawText, hideTags, showTagsGray).text
    }

    fun parseMediaBlocks(rawText: String): List<MediaBlock> {
        var preprocessed = rawText
        preprocessed = preprocessed.replace(mediaImgRegex, "<img src=\"$2\" />")
        preprocessed = preprocessed.replace(mediaVideoRegex, "<video src=\"$2\" />")
        preprocessed = preprocessed.replace(mediaAudioRegex, "<audio src=\"$2\" />")

        val blocks = mutableListOf<MediaBlock>()
        var currentStart = 0
        val matches = mediaTagRegex.findAll(preprocessed)
        for (match in matches) {
            val preText = preprocessed.substring(currentStart, match.range.first)
            if (preText.isNotEmpty()) {
                blocks.add(MediaBlock.TextBlock(preText))
            }

            val tagType = match.groupValues.getOrNull(1)?.takeIf { it.isNotEmpty() }
                ?: match.groupValues.getOrNull(3)?.takeIf { it.isNotEmpty() }
                ?: ""
            val src = match.groupValues.getOrNull(2)?.takeIf { it.isNotEmpty() }
                ?: match.groupValues.getOrNull(4)?.takeIf { it.isNotEmpty() }
                ?: ""

            when (tagType) {
                "img" -> blocks.add(MediaBlock.ImageBlock(src))
                "video" -> blocks.add(MediaBlock.VideoBlock(src))
                "audio" -> blocks.add(MediaBlock.AudioBlock(src))
                else -> blocks.add(MediaBlock.TextBlock(match.value))
            }
            currentStart = match.range.last + 1
        }

        if (currentStart < preprocessed.length) {
            blocks.add(MediaBlock.TextBlock(preprocessed.substring(currentStart)))
        }

        return blocks.ifEmpty { listOf(MediaBlock.TextBlock(preprocessed)) }
    }

    companion object {
        private val default = RichTextParser()

        const val NOTE_LINK_PREFIX = "note://"
        const val NOTE_LINK_GLYPH = "🔗"
        private val NOTE_LINK_CHIP_BG = Color(0x1F808080)

        private val hrLineRegex = Regex("^[-*_ ]+$")
        private val nestedListRegex = Regex("^( {2,})([-*])(\\s+)")
        private val numListRegex = Regex("^\\d+\\.\\s+")
        private val markdownLinkRegex = Regex("^\\[([^\\]]*)\\]\\(([^\\)]+)\\)")
        private val autoLinkRegex = Regex("^https?://[^\\s<>\"'(){}|\\\\^`\\[\\]]+")
        private val mediaImgRegex = Regex("!\\s*\\[([^\\]]*)\\]\\(([^\\)]+)\\)")
        private val mediaVideoRegex = Regex("!video\\s*\\[([^\\]]*)\\]\\(([^\\)]+)\\)")
        private val mediaAudioRegex = Regex("!audio\\s*\\[([^\\]]*)\\]\\(([^\\)]+)\\)")
        private val mediaTagRegex = Regex("<(img|video|audio)\\s+src=\"([^\"]+)\"\\s*/>|<(img|video|audio)=([^>]+)>")

        fun parseWithMapping(rawText: String, hideTags: Boolean, showTagsGray: Boolean = false) = default.parseWithMapping(rawText, hideTags, showTagsGray)
        fun parse(rawText: String, hideTags: Boolean, showTagsGray: Boolean = false) = default.parse(rawText, hideTags, showTagsGray)
        fun parseMediaBlocks(rawText: String) = default.parseMediaBlocks(rawText)

        fun isJson(text: String) = JsonColorizer.isJson(text)
        fun isSecureNotesJson(text: String) = JsonColorizer.isSecureNotesJson(text)
        fun parseSecureNotesJson(text: String, defaultTitle: String) = JsonColorizer.parseSecureNotesJson(text, defaultTitle)
        fun stripTags(raw: String) = MarkdownConverter.stripTags(raw)
        fun convertToMarkdown(raw: String) = MarkdownConverter.convertToMarkdown(raw)

        private fun stripAttachmentsSuffix(raw: String): String {
            val delimiter = "\n\n---Attachments---\n"
            return if (raw.contains(delimiter)) raw.substringBefore(delimiter) else raw
        }

        fun markdownForAI(raw: String): String = RichTextConverter.contentToMarkdown(stripAttachmentsSuffix(raw))
        fun convertToHtml(raw: String) = HtmlConverter.convertToHtml(raw)
        fun convertHtmlToSecureNotes(html: String) = HtmlConverter.convertHtmlToSecureNotes(html)
    }
}

sealed class MediaBlock {
    data class TextBlock(val text: String) : MediaBlock()
    data class ImageBlock(val src: String) : MediaBlock()
    data class VideoBlock(val src: String) : MediaBlock()
    data class AudioBlock(val src: String) : MediaBlock()
}
