package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.estrin217.tema.AppThemes
import com.estrin217.tema.LocalAppTheme
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.TextSegment
import com.example.ui.editor.MarkdownShortcut
import com.example.ui.editor.PendingSelectionDecision
import com.example.ui.editor.PendingTextSelectionState
import com.example.ui.editor.TextFieldSlot
import com.example.ui.editor.arrowLeavesBlock
import com.example.ui.editor.consumePendingTextSelection
import com.example.ui.editor.markdownShortcutAfterEdit
import com.example.ui.editor.mayCompleteMarkdownMarker
import com.example.ui.editor.orderedSelection
import com.estrin217.tema.components.groupedCardShape
import com.example.ui.table.CellKey
import com.example.util.RichTextConverter
import com.example.util.RichTextParser

@Composable
fun EditableTextBlock(
    segments: List<TextSegment>,
    blockType: BlockType = BlockType.TEXT,
    onChange: (List<TextSegment>) -> Unit,
    onFocusChange: (Boolean) -> Unit = {},
    onCursorChange: (Int) -> Unit = {},
    onSelectionChange: (IntRange) -> Unit = {},
    onSplit: ((before: List<TextSegment>, after: List<TextSegment>) -> Unit)? = null,
    onMoveToPreviousBlock: () -> Unit = {},
    onMoveToNextBlock: () -> Unit = {},
    onDeleteBlock: () -> Unit = {},
    onConvertToText: () -> Unit = {},
    /**
     * Aplica una marca de bloque completa (`# `, `- `, `[ ] `…) cuando el bloque acaba de
     * recibirla (spec 078). El padre actualiza el bloque entero en una sola operación; sin
     * este callback solo se convierten las marcas inline.
     */
    onMarkdownBlock: ((MarkdownShortcut.Block) -> Unit)? = null,
    onUrlClicked: (String, Int) -> Unit = { _, _ -> },
    onEquationClicked: (latex: String, range: IntRange) -> Unit = { _, _ -> },
    onParseResult: ((RichTextParser.ParseResult) -> Unit)? = null,
    modifier: Modifier = Modifier,
    numberIndex: Int? = null,
    requestFocus: Boolean = false,
    /**
     * Hay un arrastre de bloques en curso: el campo colapsa su selección y no pide foco ni
     * reabre la barra de selección mientras dure (spec 073b).
     */
    isDragging: Boolean = false,
    onFocusRequested: () -> Unit = {},
    pendingInsert: MutableState<String?> = remember { mutableStateOf(null) },
    initialSelection: Int? = null,
    pendingSelection: MutableState<PendingTextSelectionState> = remember {
        mutableStateOf(PendingTextSelectionState())
    },
    selectionSlot: TextFieldSlot = TextFieldSlot.CONTENT,
    selectionNoteId: Int? = null,
    selectionBlockIndex: Int? = null,
    selectionBlock: DataBlock? = null,
    /**
     * Celda de tabla a la que pertenece este campo, si la hay. La selección pendiente solo la
     * consume el campo de la celda que la originó (spec 067).
     */
    selectionCell: CellKey? = null,
    pendingTypingStyle: TextSegment? = null,
    showPrefix: Boolean = true,
    forcePlain: Boolean = false,
    highlightLanguage: String? = null,
    softWrap: Boolean = true,
    showLineNumbers: Boolean = false,
    textStyle: TextStyle? = null,
    shape: RoundedCornerShape = groupedCardShape(0, 1),
    textUndoController: TextFieldUndoController? = null,
    onEmptyBackspace: (() -> Unit)? = null,
    /**
     * Al recargar el texto desde fuera, acota la selección actual al nuevo largo en vez de
     * llevarla al final. Lo pide la tabla, donde recargar no debe teletransportar el cursor
     * (spec 062, RF-646; spec 066, RF-739).
     */
    preserveSelectionOnReload: Boolean = false,
    /**
     * Última palabra sobre las teclas, antes que la navegación propia del campo. La usa la tabla
     * para mover el foco entre celdas con la misma decisión de siempre ([cellMoveFor] en su
     * archivo) sin que el campo se lleve la tecla. Recibe la selección viva del campo, no un
     * espejo compartido que puede ir un paso por detrás (spec 074a).
     */
    onKeyEvent: ((KeyEvent, TextRange, Int) -> Boolean)? = null
) {
    var annotated by remember {
        mutableStateOf(RichTextConverter.segmentsToAnnotatedString(segments))
    }
    val textState = rememberTextFieldState(
        initialText = annotated.text,
        initialSelection = TextRange(
            (initialSelection ?: annotated.text.length).coerceIn(0, annotated.text.length)
        )
    )
    var isFocused by remember { mutableStateOf(false) }
    var fieldWidthPx by remember { mutableStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    // Layout vigente y foto de la flecha: los dos los lee el manejador de teclas en el momento
    // del evento, nunca la composición, así que escribirlos no recompone (spec 074, RNF-415).
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var arrowSnapshot by remember { mutableStateOf<ArrowKeySnapshot?>(null) }

    // Las props que leen los puentes (que viven en corrutinas de larga vida) se leen siempre al día.
    val latestOnChange by rememberUpdatedState(onChange)
    val latestOnFocusChange by rememberUpdatedState(onFocusChange)
    val latestOnCursorChange by rememberUpdatedState(onCursorChange)
    val latestOnSelectionChange by rememberUpdatedState(onSelectionChange)
    val latestOnSplit by rememberUpdatedState(onSplit)
    val latestOnMarkdownBlock by rememberUpdatedState(onMarkdownBlock)
    val latestBlockType by rememberUpdatedState(blockType)
    val latestPendingTypingStyle by rememberUpdatedState(pendingTypingStyle)
    val latestForcePlain by rememberUpdatedState(forcePlain)
    val latestIsDragging by rememberUpdatedState(isDragging)
    val textToolbar = LocalTextToolbar.current

    val parseResult = remember(annotated) {
        RichTextConverter.parseResultFor(RichTextConverter.annotatedStringToSegments(annotated))
    }

    LaunchedEffect(requestFocus) {
        if (requestFocus && !latestIsDragging) {
            focusRequester.requestFocus()
            // El campo ya puede estar compuesto (celda de tabla, contenido del desplegable):
            // enfocar no basta para dejar el cursor donde pidió el salto o el toque (spec 074).
            initialSelection?.let { offset ->
                textState.edit { selection = TextRange(offset.coerceIn(0, length)) }
            }
            onFocusRequested()
        }
    }

    // Durante el arrastre la selección no puede quedar viva: se colapsa a un cursor y no
    // se deja reabrir la barra de selección (spec 073b).
    LaunchedEffect(isDragging) {
        if (!isDragging) return@LaunchedEffect
        textState.edit {
            if (!selection.collapsed) selection = TextRange(selection.max.coerceIn(0, length))
        }
        textToolbar.hide()
    }

    // `rememberTextFieldState` sí se restaura (rotación o muerte de proceso) y `annotated` no:
    // si difieren al arrancar, gana la nota, que es la fuente que el usuario ve guardada.
    LaunchedEffect(Unit) {
        if (textState.text.toString() != annotated.text) {
            val selection = TextRange(
                (initialSelection ?: annotated.text.length).coerceIn(0, annotated.text.length)
            )
            textState.edit {
                replace(0, length, annotated.text)
                this.selection = selection
            }
        }
    }

    val segmentsKey = RichTextConverter.segmentsJson(segments)
    LaunchedEffect(segmentsKey) {
        val incoming = segments
        val current = RichTextConverter.annotatedStringToSegments(annotated)
        if (RichTextConverter.segmentsJson(incoming) != RichTextConverter.segmentsJson(current)) {
            val newAnnotated = RichTextConverter.segmentsToAnnotatedString(incoming)
            annotated = newAnnotated
            val length = newAnnotated.text.length
            val selection = when {
                initialSelection != null -> TextRange(initialSelection.coerceIn(0, length))
                preserveSelectionOnReload -> textState.selection.clampedTo(length)
                else -> TextRange(length)
            }
            textState.edit {
                if (asCharSequence().toString() != newAnnotated.text) {
                    replace(0, length, newAnnotated.text)
                }
                this.selection = selection
            }
            // La edición externa deja de pertenecer al historial del campo: se deshace por el de
            // bloques, y tenerla en los dos haría que deshacer deshiciera cosas distintas
            // (spec 077, RF-837).
            textState.undoState.clearHistory()
            latestOnCursorChange(selection.start)
        }
    }

    LaunchedEffect(parseResult) {
        onParseResult?.invoke(parseResult)
    }

    LaunchedEffect(pendingSelection.value, selectionNoteId, selectionBlockIndex, selectionBlock) {
        if (latestIsDragging) return@LaunchedEffect
        if (selectionNoteId == null || selectionBlockIndex == null || selectionBlock == null) {
            return@LaunchedEffect
        }
        val consumption = consumePendingTextSelection(
            pendingSelection.value,
            selectionNoteId,
            selectionBlockIndex,
            selectionBlock,
            slot = selectionSlot,
            cell = selectionCell
        )
        pendingSelection.value = consumption.state
        val range = (consumption.decision as? PendingSelectionDecision.Apply)?.range
            ?: return@LaunchedEffect
        val text = textState.text
        val start = range.first.coerceIn(0, text.length)
        val end = range.last.coerceIn(0, text.length).coerceAtLeast(start)
        textState.edit { selection = TextRange(start, end) }
        latestOnCursorChange(start)
        latestOnSelectionChange(start..end)
    }

    LaunchedEffect(pendingInsert.value) {
        val insert = pendingInsert.value ?: return@LaunchedEffect
        if (!isFocused) return@LaunchedEffect
        val selStart = textState.selection.start.coerceIn(0, textState.text.length)
        val selEnd = textState.selection.end.coerceIn(0, textState.text.length)
        val before = annotated.subSequence(0, selStart)
        val after = annotated.subSequence(selEnd, annotated.text.length)
        val insertAnnotated = RichTextConverter.segmentsToAnnotatedString(RichTextConverter.markupToSegments(insert))
        val newAnnotated = before + insertAnnotated + after
        annotated = newAnnotated
        val newCursor = selStart + insertAnnotated.text.length
        textState.edit {
            replace(0, length, newAnnotated.text)
            selection = TextRange(newCursor)
        }
        latestOnChange(RichTextConverter.annotatedStringToSegments(newAnnotated))
        latestOnCursorChange(newCursor)
        pendingInsert.value = null
    }

    /** Lleva [newSegments] al campo sin reenviarlo como edición: el aviso lo decide quien llama. */
    fun replaceFieldText(newSegments: List<TextSegment>, newCursor: Int) {
        annotated = RichTextConverter.segmentsToAnnotatedString(newSegments)
        textState.edit {
            replace(0, length, annotated.text)
            selection = TextRange(newCursor.coerceIn(0, annotated.text.length))
        }
    }

    /**
     * La marca que completa esta edición (spec 078), con las guardas del campo: no se
     * convierte mientras el IME compone, en modo plano ni en un bloque de código.
     */
    fun markdownShortcutFor(decision: TextFieldEditDecision.Apply): MarkdownShortcut {
        if (latestForcePlain || latestBlockType == BlockType.CODE_BLOCK) return MarkdownShortcut.None
        if (textState.composition != null) return MarkdownShortcut.None
        if (!mayCompleteMarkdownMarker(decision.annotated.text, decision.inserted)) return MarkdownShortcut.None
        return markdownShortcutAfterEdit(
            segments = RichTextConverter.annotatedStringToSegments(decision.annotated),
            cursor = textState.selection.start,
            inserted = decision.inserted,
            blockType = latestBlockType,
            canConvertBlock = latestOnMarkdownBlock != null
        )
    }

    /** Aplica la conversión: inline por `onChange`, de bloque por su callback entero. */
    fun applyMarkdownShortcut(decision: TextFieldEditDecision.Apply) {
        when (val shortcut = markdownShortcutFor(decision)) {
            MarkdownShortcut.None -> {
                annotated = decision.annotated
                latestOnChange(RichTextConverter.annotatedStringToSegments(decision.annotated))
            }
            is MarkdownShortcut.Inline -> {
                replaceFieldText(shortcut.segments, shortcut.cursor)
                latestOnChange(shortcut.segments)
            }
            is MarkdownShortcut.Block -> {
                replaceFieldText(shortcut.segments, shortcut.cursor)
                latestOnMarkdownBlock?.invoke(shortcut)
                // El deshacer del editor restaura tipo y texto juntos (spec 078, D8).
                textState.undoState.clearHistory()
            }
        }
    }

    // Puente de contenido: sustituye al antiguo onValueChange. Solo actúa sobre texto que no
    // venga ya de la sincronización externa (annotated es la última edición procesada).
    LaunchedEffect(textState) {
        snapshotFlow { textState.text.toString() }.collect { newText ->
            val decision = decideTextFieldEdit(
                old = annotated,
                newText = newText,
                canSplit = latestOnSplit != null && latestBlockType != BlockType.CODE_BLOCK,
                pendingTypingStyle = latestPendingTypingStyle,
                forcePlain = latestForcePlain
            )
            when (decision) {
                TextFieldEditDecision.NoChange -> Unit
                is TextFieldEditDecision.Split -> {
                    textState.edit {
                        replace(0, length, annotated.text)
                        selection = TextRange(decision.at)
                    }
                    latestOnCursorChange(decision.at)
                    latestOnFocusChange(true)
                    latestOnSplit?.invoke(
                        RichTextConverter.annotatedStringToSegments(annotated.subSequence(0, decision.at)),
                        RichTextConverter.annotatedStringToSegments(
                            annotated.subSequence(decision.at, annotated.text.length)
                        )
                    )
                }
                is TextFieldEditDecision.Apply -> applyMarkdownShortcut(decision)
            }
        }
    }

    // Puente de selección: cubre los cambios que no tocan el texto (toque, IME, flechas) y los
    // que sí (cada edición mueve el cursor). Se salta la emisión inicial.
    //
    // La API de estado **colapsa la selección al perder el foco** (`collapseSelectionToMax`). La
    // barra de la topbar en tablet/PC se lleva el foco al pulsarse: si el colapso se reenvía, la
    // barra se queda sin rango que formatear. Se ignora esa transición; al recuperar el foco,
    // `onFocusChanged` vuelve a informar la posición real.
    LaunchedEffect(textState) {
        var last = textState.selection
        snapshotFlow { textState.selection }.collect { selection ->
            if (selection == last) return@collect
            if (latestIsDragging) {
                last = selection
                if (!selection.collapsed) textState.edit { this.selection = TextRange(selection.max) }
                textToolbar.hide()
                return@collect
            }
            val collapsedFromSelection = selection.collapsed && !last.collapsed
            last = selection
            if (collapsedFromSelection) {
                // El IME puede colapsar la selección antes de que llegue el aviso de que el campo
                // perdió el foco (al pulsar la barra). Se espera un frame para decidir con el foco
                // ya actualizado: da igual el orden en que lleguen los dos avisos (spec 071).
                withFrameNanos { }
                if (!isFocused) return@collect
            }
            latestOnCursorChange(selection.start)
            // El rango viaja ordenado: un IME puede dejar el cursor antes que el ancla (spec 071).
            latestOnSelectionChange(orderedSelection(selection.start, selection.end))
        }
    }

    // La flecha decide con la foto de ANTES de la tecla: si se mira después, bajar del segundo
    // renglón al primero parecería «ya estoy en el borde» (spec 074).
    fun arrowKeyEvent(event: KeyEvent, up: Boolean): Boolean {
        when (event.type) {
            KeyEventType.KeyDown -> {
                val layoutResult = textLayout
                val cursor = textState.selection.start
                arrowSnapshot = ArrowKeySnapshot(
                    up = up,
                    line = layoutResult?.getLineForOffset(
                        cursor.coerceIn(0, layoutResult.layoutInput.text.length)
                    ),
                    lineCount = layoutResult?.lineCount,
                    offset = cursor,
                    collapsed = textState.selection.collapsed,
                    shiftPressed = event.isShiftPressed
                )
            }
            KeyEventType.KeyUp -> {
                val snapshot = arrowSnapshot
                arrowSnapshot = null
                if (snapshot == null || snapshot.up != up) return false
                val leaves = arrowLeavesBlock(
                    up = up,
                    wasCollapsed = snapshot.collapsed,
                    lineBefore = snapshot.line,
                    lineCount = snapshot.lineCount,
                    offsetBefore = snapshot.offset,
                    textLength = textState.text.length,
                    shiftPressed = snapshot.shiftPressed || event.isShiftPressed
                )
                if (!leaves) return false
                if (up) onMoveToPreviousBlock() else onMoveToNextBlock()
                return true
            }
            else -> Unit
        }
        return false
    }

    // La paleta del tema **va en la clave del remember**: sin ella, cambiar de tema no repinta el bloque y el
    // texto se queda con los colores del tema anterior hasta que se vuelva a teclear.
    val appTheme = LocalAppTheme.current
    val syntaxPalette = remember(appTheme) { AppThemes.notePalette(appTheme) }
    val displayAnnotated = remember(annotated, highlightLanguage, syntaxPalette) {
        if (highlightLanguage != null) {
            com.example.util.CodeSyntax.highlight(annotated.text, highlightLanguage, syntaxPalette)
        } else {
            annotated
        }
    }

    // Mientras el IME compone, el buffer y el modelo enriquecido difieren un instante: pintar
    // estilos con rangos del modelo sobre un texto más corto lanzaría. Misma guarda que tenía
    // la transformación visual anterior.
    val outputTransformation = remember(displayAnnotated) {
        OutputTransformation {
            if (asCharSequence().toString() == displayAnnotated.text) {
                displayAnnotated.spanStyles.forEach { addStyle(it.item, it.start, it.end) }
                displayAnnotated.paragraphStyles.forEach { addStyle(it.item, it.start, it.end) }
            }
        }
    }

    val prefix = if (!showPrefix) {
        ""
    } else {
        when (blockType) {
            BlockType.BULLET_LIST -> "•"
            BlockType.NUMBERED_LIST -> "${numberIndex ?: 1}. "
            BlockType.CODE_BLOCK -> "  "
            else -> ""
        }
    }

    val textStyle = textStyle ?: when (blockType) {
        BlockType.HEADING1 -> MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        BlockType.HEADING2 -> MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        BlockType.HEADING3 -> MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        BlockType.HEADING4 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        BlockType.QUOTE -> MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Normal
        )
        BlockType.CODE_BLOCK -> MaterialTheme.typography.bodyLarge.copy(
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface
        )
        BlockType.BULLET_LIST, BlockType.NUMBERED_LIST -> MaterialTheme.typography.bodyLarge.copy(
            color = MaterialTheme.colorScheme.onSurface
        )
        else -> MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    }

    // La viñeta es un glifo aparte: negrita y dos puntos más grande que el texto,
    // centrada verticalmente en la línea (spec: viñeta centrada/negrita/+2 sp).
    val bulletStyle = textStyle.copy(
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )

    val isNoteSurface = blockType == BlockType.CALLOUT || blockType == BlockType.QUOTE
    val rowModifier = if (isNoteSurface) {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(end = 18.dp, top = 2.dp, bottom = 2.dp)
    } else {
        modifier.fillMaxWidth()
    }

    // El prefijo de una lista acompaña a su primera línea, no al centro del bloque (spec 079):
    // en un elemento de varios renglones, centrarlo lo despega del texto al que pertenece.
    // La cita y la llamada no entran: su icono acompaña a la tarjeta entera.
    val rowAlignment = when {
        blockType == BlockType.BULLET_LIST || blockType == BlockType.NUMBERED_LIST -> Alignment.Top
        showLineNumbers && blockType == BlockType.CODE_BLOCK -> Alignment.Top
        else -> Alignment.CenterVertically
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = rowAlignment
    ) {
        if (showLineNumbers && blockType == BlockType.CODE_BLOCK) {
            LineNumberColumn(
                text = annotated.text,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textStyle = textStyle,
                contentWidthPx = if (softWrap) fieldWidthPx else 0
            )
        }

        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                style = if (blockType == BlockType.BULLET_LIST) bulletStyle else textStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(4.dp))
        }

        if (blockType == BlockType.CALLOUT || blockType == BlockType.QUOTE) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (blockType == BlockType.CALLOUT) Icons.Default.Lightbulb else Icons.Default.FormatQuote,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        val blockModifier = Modifier.weight(1f)

        BasicTextField(
            state = textState,
            readOnly = latestIsDragging,
            cursorBrush = textCursorBrush(),
            outputTransformation = outputTransformation,
            modifier = blockModifier
                .fillMaxWidth()
                .then(if (softWrap) Modifier else Modifier.horizontalScroll(scrollState))
                .onSizeChanged { fieldWidthPx = it.width }
                .focusRequester(focusRequester)
                .undoRedoKeys(textState)
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    onFocusChange(focusState.isFocused)
                    if (focusState.isFocused) {
                        textUndoController?.attach(textState.undoState)
                        // Durante el arrastre el campo no publica cursor ni selección: la
                        // barra de formato no debe despertar (spec 073c).
                        if (!latestIsDragging) {
                            onCursorChange(textState.selection.start)
                            onSelectionChange(orderedSelection(textState.selection.start, textState.selection.end))
                        }
                    } else {
                        textUndoController?.detach(textState.undoState)
                    }
                }
                .onPreviewKeyEvent { event ->
                    if (onKeyEvent?.invoke(event, textState.selection, textState.text.length) == true) {
                        return@onPreviewKeyEvent true
                    }
                    val up = when (event.key) {
                        Key.DirectionUp -> true
                        Key.DirectionDown -> false
                        else -> null
                    }
                    if (up != null) return@onPreviewKeyEvent arrowKeyEvent(event, up)
                    if (event.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Backspace -> {
                            if (textState.text.isEmpty()) {
                                when {
                                    onEmptyBackspace != null -> onEmptyBackspace()
                                    blockType in exitOnEmptyTypes -> onConvertToText()
                                    else -> onDeleteBlock()
                                }
                                true
                            } else false
                        }
                        else -> false
                    }
                },
            onTextLayout = { getResult -> textLayout = getResult() },
            textStyle = textStyle
        )
    }
}

/** Lo que el puente de texto debe hacer con un cambio del buffer (spec 063, RNF-377). */
internal sealed interface TextFieldEditDecision {
    data object NoChange : TextFieldEditDecision
    data class Split(val at: Int) : TextFieldEditDecision
    /**
     * [inserted] es el tramo añadido por esta edición, en coordenadas del texto nuevo: lo usa
     * el atajo Markdown para saber qué marca se acaba de completar (spec 078, RF-839).
     * Queda vacío al borrar.
     */
    data class Apply(val annotated: AnnotatedString, val inserted: IntRange) : TextFieldEditDecision
}

/**
 * Decide sin Compose ni Android: si el texto no cambió no hay nada que hacer; si el primer
 * cambio es un salto de línea insertado y el bloque puede partirse, se parte; si no, se
 * reaplica la edición conservando los estilos.
 */
internal fun decideTextFieldEdit(
    old: AnnotatedString,
    newText: String,
    canSplit: Boolean,
    pendingTypingStyle: TextSegment? = null,
    forcePlain: Boolean = false
): TextFieldEditDecision {
    if (old.text == newText) return TextFieldEditDecision.NoChange
    val diffStart = old.text.commonPrefixWith(newText).length
    if (canSplit && newText.length > old.text.length && diffStart < newText.length && newText[diffStart] == '\n') {
        return TextFieldEditDecision.Split(diffStart)
    }
    val edit = applyPlainEdit(old, newText, pendingTypingStyle, forcePlain)
    return TextFieldEditDecision.Apply(edit.annotated, edit.inserted)
}

/** Resultado del diff: el texto con estilos y el tramo que la edición añadió. */
private data class PlainEdit(val annotated: AnnotatedString, val inserted: IntRange)

private fun applyPlainEdit(old: AnnotatedString, newText: String, pendingTypingStyle: TextSegment? = null, forcePlain: Boolean = false): PlainEdit {
    val oldText = old.text
    if (oldText == newText) return PlainEdit(old, IntRange.EMPTY)
    val prefix = commonPrefixLen(oldText, newText)
    var oldEnd = oldText.length
    var newEnd = newText.length
    while (oldEnd > prefix && newEnd > prefix && oldText[oldEnd - 1] == newText[newEnd - 1]) {
        oldEnd--
        newEnd--
    }
    val inserted = newText.substring(prefix, newEnd)
    if (inserted.isEmpty()) {
        return PlainEdit(
            old.subSequence(0, prefix) + old.subSequence(oldEnd, old.text.length),
            IntRange.EMPTY
        )
    }
    val inheritIdx = if (prefix > 0) prefix - 1 else 0
    val inherited = inheritedStyleAtSkippingEquations(old, inheritIdx, prefix)
    val atEnd = prefix == old.text.length
    val base = if (forcePlain) {
        SpanStyle()
    } else {
        pendingTypingStyle?.let { inherited.merge(it.toSpanStyle()) }
            ?: if (atEnd) SpanStyle() else inherited
    }
    val annotated = old.subSequence(0, prefix) +
        AnnotatedString(inserted, spanStyle = base) +
        old.subSequence(oldEnd, old.text.length)
    return PlainEdit(annotated, prefix until newEnd)
}

private fun inheritedStyleAtSkippingEquations(old: AnnotatedString, inheritIdx: Int, prefix: Int): SpanStyle {
    val eqRanges = old.getStringAnnotations(RichTextConverter.EQ_ANNOTATION, 0, old.length)
    val inEquation = eqRanges.any { inheritIdx in it.start until it.end }
    if (!inEquation) return inheritedStyleAt(old, inheritIdx)
    // Escribir pegado a una ecuación no debe heredar su estilo fallback (código):
    // se hereda del siguiente carácter de texto, o vacío si no hay.
    if (prefix >= old.length) return SpanStyle()
    if (eqRanges.any { it.start == prefix }) return SpanStyle()
    return inheritedStyleAt(old, prefix)
}

private fun inheritedStyleAt(annotated: AnnotatedString, index: Int): SpanStyle {
    if (annotated.text.isEmpty()) return SpanStyle()
    val idx = index.coerceIn(0, annotated.text.length - 1)
    val covering = annotated.spanStyles.filter { it.start <= idx && it.end > idx }
    if (covering.isEmpty()) return SpanStyle()
    return covering.fold(SpanStyle()) { acc, range -> acc.merge(range.item) }
}

private fun commonPrefixLen(a: String, b: String): Int {
    val max = minOf(a.length, b.length)
    var i = 0
    while (i < max && a[i] == b[i]) i++
    return i
}

private val exitOnEmptyTypes = setOf(BlockType.BULLET_LIST, BlockType.NUMBERED_LIST, BlockType.QUOTE, BlockType.CALLOUT)

/** Colapsa una selección al nuevo largo del texto, preservando el rango. */
private fun TextRange.clampedTo(length: Int): TextRange {
    val start = start.coerceIn(0, length)
    return TextRange(start, end.coerceIn(start, length))
}

/**
 * Foto de la flecha vertical tomada antes de procesarla (spec 074): con ella se decide si la
 * tecla sale del bloque, porque después del movimiento ya no se sabe en qué línea estaba.
 */
private data class ArrowKeySnapshot(
    val up: Boolean,
    val line: Int?,
    val lineCount: Int?,
    val offset: Int,
    val collapsed: Boolean,
    val shiftPressed: Boolean
)
