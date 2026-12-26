package com.example.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.model.Attachment
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.DrawingStrokeCodec
import com.example.data.model.NoteContentBlock
import com.example.data.model.TableData
import com.example.data.model.TextSegment
import com.example.ui.editor.BlockDragState
import com.example.ui.editor.BlockFocusRequest
import com.example.ui.editor.EditorScrollbar
import com.example.ui.editor.JumpDirection
import com.example.ui.editor.PendingTextSelectionState
import com.example.ui.editor.TextFieldSlot
import com.example.ui.editor.UNMEASURED_BLOCK_HEIGHT
import com.example.ui.editor.autoScrollStep
import com.example.ui.editor.blockHeightsInOrder
import com.example.ui.editor.blockScrollTarget
import com.example.ui.editor.blockTop
import com.example.ui.editor.dropIndicatorOffset
import com.example.ui.editor.gapShift
import com.example.ui.editor.movedHeights
import com.example.ui.editor.nearestTextBlock
import com.example.ui.input.rememberPrecisionInput
import com.example.ui.meeting.MeetingFormatUi
import com.example.ui.meeting.MeetingNotesHost
import com.example.ui.meeting.MeetingNoteBlock
import com.example.ui.table.CellKey
import com.example.data.model.summarySegments
import com.example.data.model.withSummarySegments
import com.estrin217.tema.components.groupedCardShape
import com.example.util.RichTextConverter
import com.example.util.RichTextParser

@Composable
fun BlockEditor(
    blocks: List<DataBlock>,
    onBlocksChange: (List<DataBlock>) -> Unit,
    activeBlockIndex: Int,
    onActiveBlockChange: (Int) -> Unit,
    attachments: List<Attachment>,
    noteId: Int,
    creationMode: NoteCreationMode = NoteCreationMode.NORMAL,
    onNavigateToMediaViewer: (String, String) -> Unit,
    onNavigateToDrawing: (Int, String?) -> Unit,
    onNavigateToNote: (Int) -> Unit = { _ -> },
    noteTitleById: (Int) -> String = { "" },
    onMoveBlockTo: (Int) -> Unit = {},
    /** Borra un bloque ofreciendo deshacer (Snackbar); si falta, se borra sin más. */
    onDeleteBlockWithUndo: ((Int) -> Unit)? = null,
    /** Reproductor del mensaje de consentimiento del Anotador (TTS de la pantalla). */
    onMeetingSpeakConsent: (String) -> Unit = {},
    /** Resumen de la reunión: lo ejecuta el ViewModel de IA, nunca el bloque. */
    onMeetingSummarize: suspend (prompt: String) -> Result<String> = {
        Result.failure(IllegalStateException("no AI available"))
    },
    /** Formatos resueltos y sus acciones (notas de formato), entregados por la pantalla. */
    meetingFormatUi: MeetingFormatUi = MeetingFormatUi(),
    /** Acceso a las notas enlazadas de las reuniones, entregado por la pantalla. */
    meetingNotesHost: MeetingNotesHost = MeetingNotesHost(),
    /** Título de la nota abierta, para la página de la reunión. */
    noteTitle: String = "",
    /** Aviso con acción opcional (Snackbar) para deshacer desde el bloque. */
    onShowMessage: (String, String?, (() -> Unit)?) -> Unit = { _, _, _ -> },
    onConvertTo: (Int) -> Unit = {},
    onConvertToMention: (Int) -> Unit = {},
    onEditPageLink: (Int) -> Unit = {},
    onEditImage: (Int) -> Unit = {},
    onEditVideo: (Int) -> Unit = {},
    onEditAudio: (Int) -> Unit = {},
    onEditFile: (Int) -> Unit = {},
    onEditBookmark: (Int) -> Unit = {},
    onRefreshBookmark: (Int) -> Unit = {},
    bookmarkFetchingIndexes: Set<Int> = emptySet(),
    onOpenFile: (String, String) -> Unit = { _, _ -> },
    onUrlClicked: (String, Int) -> Unit = { _, _ -> },
    pendingTagInsert: MutableState<String?>,
    pendingInsert: MutableState<String?> = remember { mutableStateOf(null) },
    pendingSelection: MutableState<PendingTextSelectionState> = remember {
        mutableStateOf(PendingTextSelectionState())
    },
    onActiveCursorChange: (Int) -> Unit = {},
    onActiveSelectionChange: (IntRange) -> Unit = {},
    onActiveFieldChange: (TextFieldSlot) -> Unit = {},
    onActiveTableCellChange: (CellKey?) -> Unit = {},
    onParseResult: ((RichTextParser.ParseResult) -> Unit)? = null,
    onEquationClicked: (blockIndex: Int, latex: String, range: IntRange) -> Unit = { _, _, _ -> },
    pendingFocusBlockIndex: Int = -1,
    onFocusHandled: () -> Unit = {},
    /** Bloque que la búsqueda quiere dejar a la vista; -1 cuando no hay petición. */
    scrollToBlockIndex: Int = -1,
    onScrollToBlockHandled: () -> Unit = {},
    pendingTypingStyle: TextSegment? = null,
    textUndoController: TextFieldUndoController? = null,
    /** Avisa de que hay un arrastre (o asentamiento) en curso: el editor pausa su debounce. */
    onDragActiveChange: (Boolean) -> Unit = {},
    /** Hueco al final del contenido desplazable, para que el último bloque suba por encima de un overlay. */
    bottomContentPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val dragState = remember { BlockDragState() }
    // Alturas por identidad estable del bloque: reordenar no las desfasa (spec 073a).
    val blockHeights = remember { mutableStateMapOf<Long, Float>() }
    val haptics = LocalHapticFeedback.current
    val textToolbar = LocalTextToolbar.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    var viewportHeight by remember { mutableFloatStateOf(0f) }
    // Petición de foco pendiente (toque o salto): la consume el campo destino al enfocarse.
    var focusRequest by remember { mutableStateOf<BlockFocusRequest?>(null) }

    fun measurements(): List<Float> =
        blockHeightsInOrder(blocks.map { it.id }, blockHeights)
    // La búsqueda puede saltar a un bloque fuera de la ventana: se espera al layout y se
    // desplaza lo justo para que quede visible (búsqueda global de la nota).
    LaunchedEffect(scrollToBlockIndex) {
        val index = scrollToBlockIndex
        if (index < 0) return@LaunchedEffect
        if (index !in blocks.indices) {
            onScrollToBlockHandled()
            return@LaunchedEffect
        }
        withFrameNanos { }
        val heights = measurements()
        val top = blockTop(index, heights)
        val height = heights.getOrNull(index) ?: UNMEASURED_BLOCK_HEIGHT
        val margin = with(density) { 24.dp.toPx() }
        val target = blockScrollTarget(top, height, viewportHeight, scrollState.value, margin)
            .coerceIn(0, scrollState.maxValue)
        if (target != scrollState.value) scrollState.animateScrollTo(target)
        onScrollToBlockHandled()
    }

    fun commitBlockDrop(from: Int, target: Int) {
        if (from == target) return
        val newBlocks = blocks.toMutableList()
        val item = newBlocks.removeAt(from)
        newBlocks.add(target, item)
        onBlocksChange(newBlocks)
        // No se activa el destino aquí: hacerlo reabriría el campo de texto (y su toolbar)
        // en mitad del asentamiento; se activa al terminar (spec 073b).
        textToolbar.hide()
    }

    // Los gestos viven en corrutinas que sobreviven a la recomposición: leen estas refs
    // para no reordenar con una lista vieja.
    val measurementsRef = rememberUpdatedState({ measurements() })
    val commitDropRef = rememberUpdatedState<(Int, Int) -> Unit> { from, target ->
        commitBlockDrop(from, target)
    }
    // Alturas en orden para el hueco: se calculan una vez por cambio y se leen en dibujo.
    val blocksRef = rememberUpdatedState(blocks)
    val orderedHeights by remember {
        derivedStateOf { blockHeightsInOrder(blocksRef.value.map { it.id }, blockHeights) }
    }

    // La selección no puede sobrevivir al arrastre (073b): se vacía la pendiente, se limpia
    // la activa y se oculta la toolbar flotante.
    fun dismissTextSelection() {
        pendingSelection.value = PendingTextSelectionState()
        onActiveSelectionChange(IntRange.EMPTY)
        textToolbar.hide()
    }

    // Cierra teclado, toolbar y selección al empezar a arrastrar (spec 073a/073b): el gesto
    // no debe competir con el campo de texto ni con el menú de selección que abre Gboard.
    fun endTextInteraction() {
        onDragActiveChange(true)
        focusRequest = null
        dismissTextSelection()
        onActiveBlockChange(-1) // sincroniza el texto antes de perder el foco
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        textToolbar.hide()
    }

    fun finishDrop(from: Int) {
        val target = dragState.settleTarget()
        if (target == null) {
            dragState.stop()
            textToolbar.hide()
            onDragActiveChange(false)
            return
        }
        dismissTextSelection()
        val currentHeights = measurementsRef.value()
        val visualTop = blockTop(from, currentHeights) + dragState.offset
        commitDropRef.value(from, target)
        dragState.beginSettle(
            target = target,
            initialOffset = visualTop - blockTop(target, movedHeights(currentHeights, from, target))
        )
        textToolbar.hide()
    }

    val isDragging = dragState.isDragging
    // La barra de desplazamiento solo existe con ratón, touchpad o teclado (spec 076).
    val preciseInput = rememberPrecisionInput()

    /**
     * Salto de flecha entre bloques (spec 074): mueve el foco de verdad, no solo el índice activo.
     *
     * El destino es el bloque de texto más cercano en la dirección; el cursor entra al inicio si
     * se baja y al final si se sube. La tabla y el desplegable reciben la petición sin offset y
     * deciden su celda o su campo.
     */
    fun jumpFrom(from: Int, direction: JumpDirection) {
        if (dragState.isDragging) return
        val target = nearestTextBlock(blocks.map { it.type }, from, direction) ?: return
        val fromBelow = direction == JumpDirection.PREVIOUS
        val targetBlock = blocks[target]
        val offset = when {
            targetBlock.type == BlockType.TABLE || targetBlock.type == BlockType.COLLAPSIBLE -> null
            fromBelow -> RichTextConverter.segmentsToPlainText(targetBlock.ensureSegments()).length
            else -> 0
        }
        focusRequest = BlockFocusRequest(target, offset = offset, fromBelow = fromBelow)
        onActiveBlockChange(target)
    }

    // Desplaza la lista mientras el dedo está cerca del borde y compensa el offset con lo
    // consumido, para que el bloque sujetado no se escape (RF-779).
    LaunchedEffect(isDragging, density) {
        if (!isDragging) return@LaunchedEffect
        val edge = with(density) { 72.dp.toPx() }
        val maxStep = with(density) { 10.dp.toPx() }
        while (dragState.isDragging && !dragState.settling) {
            withFrameNanos { }
            val delta = autoScrollStep(dragState.fingerY, viewportHeight, edge, maxStep)
            if (delta == 0f) continue
            val consumed = scrollState.dispatchRawDelta(delta)
            if (consumed != 0f) dragState.scrolledBy(consumed, measurementsRef.value())
        }
    }

    // Asienta el bloque en su destino nuevo (RF-784) y deja todo en modo lectura, como
    // Notion: no se reactiva el bloque, la edición empieza con un toque posterior (073d).
    LaunchedEffect(dragState.settling) {
        if (!dragState.settling) return@LaunchedEffect
        animate(
            initialValue = dragState.offset,
            targetValue = 0f,
            animationSpec = tween(durationMillis = 150)
        ) { value, _ -> dragState.updateOffset(value) }
        dragState.stop()
        textToolbar.hide()
        dismissTextSelection()
        onDragActiveChange(false)
    }

    // Mientras dura el arrastre, el editor pausa el debounce que sincroniza el bloque activo.
    LaunchedEffect(isDragging) { onDragActiveChange(isDragging) }

    // Mientras dura el arrastre, el hijo (campo de texto o tabla) no puede reabrir el menú
    // de selección ni el teclado: se vuelve a ocultar en cada frame hasta que termine (073b).
    LaunchedEffect(isDragging) {
        while (dragState.isDragging) {
            withFrameNanos { }
            textToolbar.hide()
            keyboardController?.hide()
        }
    }

    // Las alturas de bloques que ya no están no sirven a nadie: se podan al cambiar la lista.
    val blockIds = blocks.map { it.id }
    LaunchedEffect(blockIds) {
        val present = blockIds.toSet()
        blockHeights.keys.filterNot { it in present }.forEach { blockHeights.remove(it) }
    }

    Box(modifier = modifier.fillMaxSize().then(preciseInput.modifier)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { viewportHeight = it.height.toFloat() }
                .verticalScroll(scrollState),
        ) {
            var numberedCounter = 0
            val groupPositions = remember(blocks) { blockGroupPositions(blocks.map { it.type }) }
            blocks.forEachIndexed { index, block ->
                numberedCounter = if (block.type == BlockType.NUMBERED_LIST) numberedCounter + 1 else 0
                // El arrastre por pulsación larga existe en modo lectura. Se mantiene además
                // mientras el gesto está en curso, para que una activación concurrente no
                // desmonte el pointerInput a mitad de arrastre (spec 073e).
                val dragViaLongPress =
                    block.type.dragViaLongPress(index == activeBlockIndex) || dragState.isDragging

                fun insertBelow(index: Int) {
                    val newBlocks = blocks.toMutableList()
                    newBlocks.add(index + 1, DataBlock(type = BlockType.TEXT))
                    onBlocksChange(newBlocks)
                    onActiveBlockChange(index + 1)
                }

                fun duplicateBlock(index: Int) {
                    val newBlocks = blocks.toMutableList()
                    newBlocks.add(index + 1, blocks[index].duplicate())
                    onBlocksChange(newBlocks)
                    onActiveBlockChange(index + 1)
                }

                key(block.id) {
                    val currentIndex by rememberUpdatedState(index)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                val height = coords.size.height.toFloat()
                                if (blockHeights[block.id] != height) blockHeights[block.id] = height
                            }
                            .zIndex(if (dragState.draggedIndex == currentIndex) 10f else 0f)
                        // Durante el arrastre nada del bloque puede tomar foco: ni resumen,
                        // ni contenido, ni celdas de tabla (spec 073d).
                        .focusProperties { canFocus = !isDragging }
                            // Opaco mientras se arrastra: al superponerse a un vecino no se
                            // mezclan los dos textos (spec 073b).
                            .background(
                                color = if (dragState.draggedIndex == currentIndex) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    Color.Transparent
                                },
                                shape = RoundedCornerShape(8.dp)
                            )
                            .graphicsLayer {
                                val draggedIndex = dragState.draggedIndex
                                if (draggedIndex == currentIndex) {
                                    translationY = dragState.offset
                                    shadowElevation = 8f
                                } else if (!dragState.settling) {
                                    val heights = orderedHeights
                                    val draggedHeight = heights.getOrNull(draggedIndex)
                                        ?: UNMEASURED_BLOCK_HEIGHT
                                    val position = draggedIndex + dragState.offset / draggedHeight
                                    translationY = gapShift(currentIndex, draggedIndex, position, draggedHeight)
                                }
                            }
                            .then(
                                if (dragViaLongPress) Modifier.pointerInput(block.id) {
                                    awaitBlockDragGesture(
                                        index = { currentIndex },
                                        measurements = { measurementsRef.value() },
                                        contentTop = { blockTop(currentIndex, measurementsRef.value()) },
                                        scrollState = scrollState,
                                        dragState = dragState,
                                        haptics = haptics,
                                        onDragStarted = ::endTextInteraction,
                                        onFinish = { finishDrop(currentIndex) }
                                    )
                                } else Modifier
                            )
                    ) {
                        BlockRow(
                            block = block,
                            index = index,
                            noteId = noteId,
                            numberIndex = numberedCounter.takeIf { block.type == BlockType.NUMBERED_LIST },
                            onActivate = { onActiveBlockChange(index) },
                            onNavigateToNote = onNavigateToNote,
                            onNavigateToMediaViewer = onNavigateToMediaViewer,
                            noteTitleById = noteTitleById,
                            onInsertBelow = ::insertBelow,
                            onDuplicate = ::duplicateBlock,
                            onMoveTo = onMoveBlockTo,
                            onDeleteBlockWithUndo = onDeleteBlockWithUndo,
                            onMeetingSpeakConsent = onMeetingSpeakConsent,
                            onMeetingSummarize = onMeetingSummarize,
                            meetingFormatUi = meetingFormatUi,
                            meetingNotesHost = meetingNotesHost,
                            noteTitle = noteTitle,
                            onShowMessage = onShowMessage,
                            onConvertTo = onConvertTo,
                            onConvertToMention = onConvertToMention,
                            onEditPageLink = onEditPageLink,
                            onEditImage = onEditImage,
                            onEditVideo = onEditVideo,
                            onEditAudio = onEditAudio,
                            onEditFile = onEditFile,
                            onEditBookmark = onEditBookmark,
                            onRefreshBookmark = onRefreshBookmark,
                            bookmarkFetchingIndexes = bookmarkFetchingIndexes,
                            onOpenFile = onOpenFile,
                            onChange = { newBlock ->
                                val newBlocks = blocks.toMutableList()
                                newBlocks[index] = newBlock
                                onBlocksChange(newBlocks)
                            },
                            onDelete = {
                                val newBlocks = blocks.toMutableList()
                                newBlocks.removeAt(index)
                                onBlocksChange(newBlocks)
                                if (activeBlockIndex >= newBlocks.size && newBlocks.isNotEmpty()) {
                                    onActiveBlockChange(newBlocks.size - 1)
                                }
                            },
                        
                            onSplit = { before, after ->
                                val newBlocks = blocks.toMutableList()
                                if (before.isEmpty() && after.isEmpty() && block.type in exitOnEmptyTypes) {
                                    newBlocks[index] = DataBlock(type = BlockType.TEXT)
                                    onBlocksChange(newBlocks)
                                    onActiveBlockChange(index)
                                } else {
                                    newBlocks[index] = block.copy(
                                        content = "",
                                        richTextJson = TextSegment.serialize(before)
                                    )
                                    val splitType = if (block.type.name.startsWith("HEADING")) BlockType.TEXT else block.type
                                    newBlocks.add(
                                        index + 1,
                                        DataBlock(
                                            type = splitType,
                                            content = "",
                                            richTextJson = TextSegment.serialize(after)
                                        )
                                    )
                                    onBlocksChange(newBlocks)
                                    onActiveBlockChange(index + 1)
                                }
                            },
                            onCursorChange = onActiveCursorChange,
                            onSelectionChange = onActiveSelectionChange,
                            onActiveFieldChange = onActiveFieldChange,
                            onActiveTableCellChange = onActiveTableCellChange,
                            pendingTagInsert = pendingTagInsert,
                            pendingInsert = pendingInsert,
                            pendingSelection = pendingSelection,
                            pendingTypingStyle = pendingTypingStyle,
                            onTapToEdit = { originalOffset ->
                                if (!dragState.isDragging) {
                                    focusRequest = BlockFocusRequest(index, offset = originalOffset)
                                    onActiveBlockChange(index)
                                }
                            },
                            onRequestFieldFocus = { offset ->
                                focusRequest = BlockFocusRequest(index, offset = offset)
                            },
                            onUrlClicked = onUrlClicked,
                            onEquationClicked = onEquationClicked,
                            activeBlockIndex = activeBlockIndex,
                            groupPosition = groupPositions[index],
                            textUndoController = textUndoController,
                            requestFocus = !isDragging &&
                                (index == pendingFocusBlockIndex || index == focusRequest?.blockIndex),
                            fromBelow = focusRequest?.takeIf { it.blockIndex == index }?.fromBelow == true,
                            isDragging = isDragging,
                            initialSelection = if (!isDragging && index == focusRequest?.blockIndex) {
                                focusRequest?.offset
                            } else null,
                            onFocusRequested = {
                                focusRequest = null
                                onFocusHandled()
                            },
                            onSplitCollapsibleSummary = { before, after ->
                                val newBlocks = blocks.toMutableList()
                                newBlocks[index] = block.withSummarySegments(before)
                                newBlocks.add(
                                    index + 1,
                                    DataBlock(type = BlockType.COLLAPSIBLE, content = "").withSummarySegments(after)
                                )
                                onBlocksChange(newBlocks)
                                onActiveBlockChange(index + 1)
                            },
                            onMoveToPreviousBlock = { jumpFrom(index, JumpDirection.PREVIOUS) },
                            onMoveToNextBlock = { jumpFrom(index, JumpDirection.NEXT) },
                            onDeleteBlock = {
                                val newBlocks = blocks.toMutableList()
                                if (newBlocks.size > 1) {
                                    val focusIdx = (if (index > 0) index - 1 else 0).coerceAtMost(newBlocks.size - 2)
                                    newBlocks.removeAt(index)
                                    onBlocksChange(newBlocks)
                                    onActiveBlockChange(focusIdx)
                                }
                            },
                            onParseResult = onParseResult,
                            onDragHandleStart = {
                                endTextInteraction()
                                val currentHeights = measurementsRef.value()
                                val top = blockTop(currentIndex, currentHeights)
                                val height = currentHeights.getOrNull(currentIndex) ?: UNMEASURED_BLOCK_HEIGHT
                                dragState.start(currentIndex, top + height - scrollState.value)
                            },
                            onDragHandleBy = { delta -> dragState.dragBy(delta, measurementsRef.value()) },
                            onDragHandleEnd = { finishDrop(currentIndex) },
                            onDragHandleCancel = { dragState.stop() }
                        )
                    }
                }
            }

            BlockAddButton(onAdd = {
                onBlocksChange(blocks + blockAddedByPlus(noteId, creationMode))
                onActiveBlockChange(blocks.size)
                if (isTaskListCreation(noteId, creationMode)) {
                    focusRequest = BlockFocusRequest(blocks.size, offset = 0)
                }
            })

            if (bottomContentPadding > 0.dp) {
                Spacer(Modifier.height(bottomContentPadding))
            }
        }

        BlockDropIndicator(
            dragState = dragState,
            heights = { measurements() },
            scrollState = scrollState,
            color = MaterialTheme.colorScheme.primary
        )

        // Overlay en el borde: no reserva ancho, así que aparecer no re-mide los bloques.
        EditorScrollbar(
            scrollState = scrollState,
            visible = preciseInput.detected,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

/**
 * Línea del destino del arrastre, pintada fuera del flujo del layout para no desplazar al
 * bloque sujetado (RF-777). [dragState], [heights] y el scroll se leen en fase de dibujo:
 * mover el dedo no recompone la lista (RNF-411).
 */
@Composable
private fun BlockDropIndicator(
    dragState: BlockDragState,
    heights: () -> List<Float>,
    scrollState: ScrollState,
    color: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        if (dragState.settling) return@Canvas
        val y = dropIndicatorOffset(dragState.draggedIndex, dragState.targetIndex, heights())
            ?.minus(scrollState.value) ?: return@Canvas
        if (y < 0f || y > size.height) return@Canvas
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Arrastre por pulsación larga de un bloque (RF-775, RF-780, RF-781).
 *
 * [index] es una lectura del índice actual, no el índice capturado: con `key(block.id)` el
 * nodo viaja con el bloque y el valor viejo ya no valdría (spec 073a). [onDragStarted] cierra
 * teclado, toolbar y selección; [measurements] da el alto real de cada bloque; [contentTop]
 * la posición del bloque en el contenido; [onFinish] confirma el destino y arranca el
 * asentamiento. Todo se lee en la corrutina del gesto, nunca en composición (RNF-411).
 */
private suspend fun PointerInputScope.awaitBlockDragGesture(
    index: () -> Int,
    measurements: () -> List<Float>,
    contentTop: () -> Float,
    scrollState: ScrollState,
    dragState: BlockDragState,
    haptics: HapticFeedback,
    onDragStarted: () -> Unit,
    onFinish: () -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial, requireUnconsumed = false)
        val longPress = awaitLongPressAtInitial(down) ?: return@awaitEachGesture
        longPress.consume()
        onDragStarted()
        dragState.start(index(), contentTop() - scrollState.value + longPress.position.y)
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        var completed = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                // Se consume el UP: si no, el toque del hijo (ReadOnlyTextBlock, campo de
                // texto) lo recibe y activa el bloque al soltar (spec 073d).
                change.consume()
                completed = true
                break
            }
            change.consume()
            val delta = change.position.y - change.previousPosition.y
            val before = dragState.targetIndex
            dragState.dragBy(delta, measurements())
            dragState.moveFingerTo(contentTop() - scrollState.value + change.position.y)
            if (dragState.targetIndex != before) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
        }
        if (completed) onFinish() else dragState.stop()
    }
}

/**
 * Espera la pulsación larga en el pase Initial, **por tiempo**: corre antes que los hijos y
 * se dispara aunque el dedo no vuelva a generar eventos. Devuelve el último cambio, o `null`
 * si el dedo se suelta, se mueve más que el slop o lo consume otro.
 *
 * El timeout lo pone el propio `AwaitPointerEventScope`: su expiración lanza
 * [PointerEventTimeoutCancellationException], que no es la de kotlinx y hay que capturar aquí.
 */
private suspend fun AwaitPointerEventScope.awaitLongPressAtInitial(down: PointerInputChange): PointerInputChange? {
    var last = down
    try {
        withTimeout(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial)
                    .changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed ||
                    (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                ) {
                    return@withTimeout
                }
                last = change
            }
        }
    } catch (_: PointerEventTimeoutCancellationException) {
        return last
    }
    return null
}

private fun BlockType.dragViaLongPress(isActive: Boolean): Boolean = when (this) {
    BlockType.TABLE -> false
    BlockType.TEXT, BlockType.HEADING1, BlockType.HEADING2, BlockType.HEADING3, BlockType.HEADING4,
    BlockType.BULLET_LIST, BlockType.NUMBERED_LIST, BlockType.CHECKLIST_ITEM, BlockType.COLLAPSIBLE,
    BlockType.QUOTE, BlockType.CODE_BLOCK -> !isActive
    BlockType.DRAWING -> !isActive
    else -> true
}

@Composable
private fun BlockRow(
    block: DataBlock,
    index: Int,
    noteId: Int,
    numberIndex: Int? = null,
    onActivate: () -> Unit,
    onNavigateToNote: (Int) -> Unit = { _ -> },
    onNavigateToMediaViewer: (String, String) -> Unit = { _, _ -> },
    noteTitleById: (Int) -> String = { "" },
    onInsertBelow: (Int) -> Unit = {},
    onDuplicate: (Int) -> Unit = {},
    onMoveTo: (Int) -> Unit = {},
    onDeleteBlockWithUndo: ((Int) -> Unit)? = null,
    onMeetingSpeakConsent: (String) -> Unit = {},
    onMeetingSummarize: suspend (String) -> Result<String> = { Result.failure(IllegalStateException("no AI available")) },
    meetingFormatUi: MeetingFormatUi = MeetingFormatUi(),
    meetingNotesHost: MeetingNotesHost = MeetingNotesHost(),
    noteTitle: String = "",
    onShowMessage: (String, String?, (() -> Unit)?) -> Unit = { _, _, _ -> },
    onConvertTo: (Int) -> Unit = {},
    onConvertToMention: (Int) -> Unit = {},
    onEditPageLink: (Int) -> Unit = {},
    onEditImage: (Int) -> Unit = {},
    onEditVideo: (Int) -> Unit = {},
    onEditAudio: (Int) -> Unit = {},
    onEditFile: (Int) -> Unit = {},
    onEditBookmark: (Int) -> Unit = {},
    onRefreshBookmark: (Int) -> Unit = {},
    bookmarkFetchingIndexes: Set<Int> = emptySet(),
    onOpenFile: (String, String) -> Unit = { _, _ -> },
    onChange: (DataBlock) -> Unit,
    onDelete: () -> Unit,
    onSplit: (List<TextSegment>, List<TextSegment>) -> Unit,
    onCursorChange: (Int) -> Unit,
    onSelectionChange: (IntRange) -> Unit = {},
    onActiveFieldChange: (TextFieldSlot) -> Unit = {},
    onActiveTableCellChange: (CellKey?) -> Unit = {},
    onParseResult: ((RichTextParser.ParseResult) -> Unit)? = null,
    onEquationClicked: (blockIndex: Int, latex: String, range: IntRange) -> Unit = { _, _, _ -> },
    pendingTagInsert: MutableState<String?>,
    pendingInsert: MutableState<String?> = remember { mutableStateOf(null) },
    pendingSelection: MutableState<PendingTextSelectionState> = remember {
        mutableStateOf(PendingTextSelectionState())
    },
    pendingTypingStyle: TextSegment? = null,
    onTapToEdit: (Int) -> Unit = { _ -> },
    onUrlClicked: (String, Int) -> Unit = { _, _ -> },
    activeBlockIndex: Int = -1,
    requestFocus: Boolean = false,
    /** La petición de foco llega subiendo: los bloques compuestos entran por el final. */
    fromBelow: Boolean = false,
    isDragging: Boolean = false,
    initialSelection: Int? = null,
    onFocusRequested: () -> Unit = {},
    /** Vuelve a pedir el foco (y el cursor) cuando la conversión cambia el campo de composable. */
    onRequestFieldFocus: (Int) -> Unit = {},
    onSplitCollapsibleSummary: (List<TextSegment>, List<TextSegment>) -> Unit = { _, _ -> },
    onMoveToPreviousBlock: () -> Unit = {},
    onMoveToNextBlock: () -> Unit = {},
    onDeleteBlock: () -> Unit = {},
    onDragHandleStart: () -> Unit = {},
    onDragHandleBy: (Float) -> Unit = {},
    onDragHandleEnd: () -> Unit = {},
    onDragHandleCancel: () -> Unit = {},
    textUndoController: TextFieldUndoController? = null,
    groupPosition: BlockGroupPosition? = null,
    modifier: Modifier = Modifier
) {
    val (baseTop, baseBottom) = block.type.blockVerticalMargins()
    val isExpressive = block.type.isExpressiveSurface()
    val edgeTop = if (isExpressive) 8.dp else baseTop
    val edgeBottom = if (isExpressive) 8.dp else baseBottom
    val topMargin = if (groupPosition != null && !groupPosition.isFirst) 2.dp else edgeTop
    val bottomMargin = if (groupPosition != null && !groupPosition.isLast) 2.dp else edgeBottom
    val groupShape = groupPosition?.let { groupedCardShape(it.index, it.count) }
        ?: groupedCardShape(0, 1)
    val indentLevel = (block.meta["indentLevel"]?.toIntOrNull() ?: 0).coerceAtLeast(0)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = (indentLevel * 24).dp, top = topMargin, bottom = bottomMargin),
        verticalAlignment = Alignment.Top
    ) {

        when (block.type) {
            BlockType.TEXT, BlockType.HEADING1, BlockType.HEADING2, BlockType.HEADING3, BlockType.HEADING4,
            BlockType.BULLET_LIST, BlockType.NUMBERED_LIST,
            BlockType.QUOTE, BlockType.CALLOUT -> {
                if (index == activeBlockIndex) {
                    val editorSegments = block.ensureSegments()
                    EditableTextBlock(
                        segments = editorSegments,
                        blockType = block.type,
                        onChange = { newSegs ->
                            onChange(
                                block.copy(
                                    content = "",
                                    richTextJson = TextSegment.serialize(newSegs)
                                )
                            )
                        },
                        onFocusChange = { if (it) onActivate() },
                        onCursorChange = onCursorChange,
                        onSelectionChange = onSelectionChange,
                        onSplit = onSplit,
                        onMoveToPreviousBlock = onMoveToPreviousBlock,
                        onMoveToNextBlock = onMoveToNextBlock,
                        onDeleteBlock = onDeleteBlock,
                        onConvertToText = { onChange(block.copy(type = BlockType.TEXT)) },
                        onMarkdownBlock = { atajo ->
                            val meta = if (atajo.type == BlockType.CHECKLIST_ITEM) {
                                (block.meta - "checked") + atajo.meta
                            } else {
                                block.meta
                            }
                            onChange(
                                block.copy(
                                    type = atajo.type,
                                    content = "",
                                    richTextJson = TextSegment.serialize(atajo.segments),
                                    meta = meta
                                )
                            )
                            // La tarea vive en otro composable: sin volver a pedir el foco (y el
                            // cursor) se cerraría el teclado al convertir la viñeta (spec 078).
                            if (atajo.type == BlockType.CHECKLIST_ITEM) {
                                onRequestFieldFocus(atajo.cursor)
                            }
                        },
                        onUrlClicked = onUrlClicked,
                        onEquationClicked = { latex, range -> onEquationClicked(index, latex, range) },
                        onParseResult = onParseResult,
                        modifier = Modifier.weight(1f),
                        numberIndex = numberIndex,
                        requestFocus = requestFocus,
                        isDragging = isDragging,
                        onFocusRequested = onFocusRequested,
                        pendingInsert = pendingInsert,
                        initialSelection = initialSelection,
                        pendingSelection = pendingSelection,
                        selectionNoteId = noteId,
                        selectionBlockIndex = index,
                        selectionBlock = block,
                        pendingTypingStyle = pendingTypingStyle,
                        shape = groupShape
                    )
                } else {
                    ReadOnlyTextBlock(
                        segments = block.ensureSegments(),
                        blockType = block.type,
                        numberIndex = numberIndex,
                        onActivate = onTapToEdit,
                        onUrlClicked = onUrlClicked,
                        modifier = Modifier.weight(1f),
                        isDragging = isDragging,
                        shape = groupShape
                    )
                }
            }
            BlockType.CODE_BLOCK -> {
                WysiwygCodeBlock(
                    block = block,
                    isActive = index == activeBlockIndex,
                    onChange = onChange,
                    onActivate = onActivate,
                    onTapToEdit = onTapToEdit,
                    onCursorChange = onCursorChange,
                    onSelectionChange = onSelectionChange,
                    onParseResult = onParseResult,
                    onMoveToPreviousBlock = onMoveToPreviousBlock,
                    onMoveToNextBlock = onMoveToNextBlock,
                    onDeleteBlock = onDeleteBlock,
                    onConvertToText = { onChange(block.copy(type = BlockType.TEXT)) },
                    onConvertTo = { onConvertTo(index) },
                    onInsertBelow = { onInsertBelow(index) },
                    onDuplicate = { onDuplicate(index) },
                    onMoveTo = { onMoveTo(index) },
                    onDelete = onDelete,
                    onUrlClicked = onUrlClicked,
                    requestFocus = requestFocus,
                    initialSelection = initialSelection,
                    onFocusRequested = onFocusRequested,
                    pendingInsert = pendingInsert,
                    pendingSelection = pendingSelection,
                    selectionNoteId = noteId,
                    selectionBlockIndex = index,
                    selectionBlock = block,
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.TABLE -> {
                val tableData = TableData.fromJson(block.meta["table"])
                    ?: TableData.fromLegacyHtml(block.content)
                    ?: TableData.default3x3()
                EditableTableBlock(
                    tableData = tableData,
                    onChange = { newData ->
                        onChange(block.copy(content = "", meta = block.meta + ("table" to newData.toJson())))
                    },
                    onFocusChange = { if (it) onActivate() },
                    onDeleteBlock = onDeleteBlock,
                    onInsertBelow = { onInsertBelow(index) },
                    onDuplicate = { onDuplicate(index) },
                    onMoveTo = { onMoveTo(index) },
                    onDragTableStart = onDragHandleStart,
                    onDragTableBy = onDragHandleBy,
                    onDragTableEnd = onDragHandleEnd,
                    onDragTableCancel = onDragHandleCancel,
                    pendingInsert = pendingInsert,
                    pendingSelection = pendingSelection,
                    pendingTypingStyle = pendingTypingStyle,
                    selectionNoteId = noteId,
                    selectionBlockIndex = index,
                    selectionBlock = block,
                    onCellActivated = onActiveTableCellChange,
                    onCursorChange = onCursorChange,
                    onSelectionChange = onSelectionChange,
                    onParseResult = onParseResult,
                    textUndoController = textUndoController,
                    requestFocus = requestFocus,
                    fromBelow = fromBelow,
                    onFocusRequestConsumed = onFocusRequested,
                    onMoveToPreviousBlock = onMoveToPreviousBlock,
                    onMoveToNextBlock = onMoveToNextBlock,
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.CHECKLIST_ITEM -> {
                val checked = block.meta["checked"] == "true"
                EditableChecklistBlock(
                    segments = block.ensureSegments(),
                    isChecked = checked,
                    globalIndex = index,
                    onChange = { newSegs ->
                        onChange(
                            block.copy(
                                content = "",
                                richTextJson = TextSegment.serialize(newSegs)
                            )
                        )
                    },
                    onToggle = {
                        onChange(block.copy(meta = block.meta + ("checked" to (!checked).toString())))
                    },
                    onFocusChange = { if (it) onActivate() },
                    onCursorChange = onCursorChange,
                    onSelectionChange = onSelectionChange,
                    onSplit = onSplit,
                    onConvertToText = { onChange(block.copy(type = BlockType.TEXT)) },
                    onEquationClicked = { latex, range -> onEquationClicked(index, latex, range) },
                    onUrlClicked = onUrlClicked,
                    onParseResult = onParseResult,
                    pendingInsert = pendingInsert,
                    initialSelection = initialSelection,
                    pendingSelection = pendingSelection,
                    selectionNoteId = noteId,
                    selectionBlockIndex = index,
                    selectionBlock = block,
                    pendingTypingStyle = pendingTypingStyle,
                    onMoveToPreviousBlock = onMoveToPreviousBlock,
                    onMoveToNextBlock = onMoveToNextBlock,
                    onDeleteBlock = onDeleteBlock,
                    shape = groupShape,
                    requestFocus = requestFocus,
                    onFocusRequested = onFocusRequested,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.COLLAPSIBLE -> {
                EditableCollapsibleBlock(
                    summary = block.summarySegments(),
                    content = block.ensureSegments(),
                    onChange = { newSummary, newContent ->
                        onChange(
                            block.copy(
                                content = "",
                                richTextJson = TextSegment.serialize(newContent)
                            ).withSummarySegments(newSummary)
                        )
                    },
                    onSplitSummary = onSplitCollapsibleSummary,
                    onFocusChange = { if (it) onActivate() },
                    onCursorChange = onCursorChange,
                    onSelectionChange = onSelectionChange,
                    onMoveToPreviousBlock = onMoveToPreviousBlock,
                    onMoveToNextBlock = onMoveToNextBlock,
                    onConvertToText = { onChange(block.copy(type = BlockType.TEXT)) },
                    modifier = Modifier.weight(1f),
                    requestFocus = requestFocus,
                    fromBelow = fromBelow,
                    isDragging = isDragging,
                    onFocusRequested = onFocusRequested,
                    textUndoController = textUndoController,
                    pendingInsert = pendingInsert,
                    pendingSelection = pendingSelection,
                    selectionNoteId = noteId,
                    selectionBlockIndex = index,
                    selectionBlock = block,
                    pendingTypingStyle = pendingTypingStyle,
                    onUrlClicked = onUrlClicked,
                    onEquationClicked = { latex, range -> onEquationClicked(index, latex, range) },
                    onParseResult = onParseResult,
                    onActiveFieldChange = onActiveFieldChange,
                    shape = groupShape
                )
            }
            BlockType.PAGE -> {
                val linkedNoteId = block.meta["noteId"]?.toIntOrNull()
                val resolvedTitle = linkedNoteId?.let { noteTitleById(it) }.orEmpty()
                val pageTitle = resolvedTitle.ifBlank { block.content.ifBlank { stringResource(R.string.block_page) } }
                var showIconSheet by remember { mutableStateOf(false) }
                PageBlockRow(
                    title = pageTitle,
                    onTitleClick = { if (linkedNoteId != null) onNavigateToNote(linkedNoteId) },
                    shape = groupShape,
                    modifier = Modifier.weight(1f),
                    leading = {
                        IconButton(
                            onClick = { showIconSheet = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            PageBlockIconContent(
                                iconType = block.meta["iconType"],
                                iconValue = block.meta["iconValue"].orEmpty(),
                                size = 22.dp,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    },
                    trailing = {
                        if (linkedNoteId != null) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
                if (showIconSheet) {
                    PageBlockOptionsSheet(
                        block = block,
                        onIconSelected = { type, value ->
                            onChange(block.copy(meta = block.meta + mapOf("iconType" to type, "iconValue" to value)))
                        },
                        onDelete = {
                            showIconSheet = false
                            onDelete()
                        },
                        onDismiss = { showIconSheet = false }
                    )
                }
            }
            BlockType.PAGE_LINK -> {
                val linkedNoteId = block.meta["noteId"]?.toIntOrNull()
                val resolvedTitle = linkedNoteId?.let { noteTitleById(it) }.orEmpty()
                val pageLinkTitle = resolvedTitle.ifBlank { block.content.ifBlank { stringResource(R.string.block_page_link_pick) } }
                PageBlockRow(
                    title = pageLinkTitle,
                    onTitleClick = {
                        if (linkedNoteId != null) onNavigateToNote(linkedNoteId) else onEditPageLink(index)
                    },
                    muted = linkedNoteId == null,
                    shape = groupShape,
                    modifier = Modifier.weight(1f),
                    leading = {
                        Box(modifier = Modifier.padding(start = 18.dp)) {
                            Icon(
                                imageVector = Icons.Default.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                    },
                    trailing = {
                        if (linkedNoteId != null) {
                            IconButton(onClick = { onEditPageLink(index) }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = stringResource(R.string.block_page_link_change),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
            BlockType.IMAGE -> {
                val showCaption = block.meta["showCaption"] != "false"
                EditableImageBlock(
                    src = block.content,
                    caption = block.meta["caption"] ?: "",
                    alignment = block.meta["align"] ?: "center",
                    isActive = index == activeBlockIndex,
                    onActivate = onActivate,
                    onOpen = { onNavigateToMediaViewer("image", block.content) },
                    onCaptionChange = { newCaption ->
                        onChange(block.copy(meta = block.meta + ("caption" to newCaption)))
                    },
                    onReplace = { onEditImage(index) },
                    onDelete = onDelete,
                    onAlignmentChange = { newAlign ->
                        onChange(block.copy(meta = block.meta + ("align" to newAlign)))
                    },
                    onConvertTo = { onConvertTo(index) },
                    onInsertBelow = { onInsertBelow(index) },
                    onDuplicate = { onDuplicate(index) },
                    onMoveTo = { onMoveTo(index) },
                    showCaption = showCaption,
                    onShowCaptionChange = { newVal ->
                        onChange(block.copy(meta = block.meta + ("showCaption" to newVal.toString())))
                    },
                    onSrcResolved = { resolved ->
                        onChange(block.copy(content = resolved))
                    },
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.VIDEO -> {
                val showCaption = block.meta["showCaption"] != "false"
                EditableVideoBlock(
                    src = block.content,
                    caption = block.meta["caption"] ?: "",
                    alignment = block.meta["align"] ?: "center",
                    isActive = index == activeBlockIndex,
                    onActivate = onActivate,
                    onOpen = { onNavigateToMediaViewer("video", block.content) },
                    onCaptionChange = { newCaption ->
                        onChange(block.copy(meta = block.meta + ("caption" to newCaption)))
                    },
                    onReplace = { onEditVideo(index) },
                    onDelete = onDelete,
                    onAlignmentChange = { newAlign ->
                        onChange(block.copy(meta = block.meta + ("align" to newAlign)))
                    },
                    onConvertTo = { onConvertTo(index) },
                    onInsertBelow = { onInsertBelow(index) },
                    onDuplicate = { onDuplicate(index) },
                    onMoveTo = { onMoveTo(index) },
                    showCaption = showCaption,
                    onShowCaptionChange = { newVal ->
                        onChange(block.copy(meta = block.meta + ("showCaption" to newVal.toString())))
                    },
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.DRAWING -> {
                EditableDrawingBlock(
                    block = block,
                    isActive = index == activeBlockIndex,
                    onActivate = onActivate,
                    onChange = onChange,
                    onDelete = onDelete,
                    onInsertBelow = { onInsertBelow(index) },
                    onDuplicate = { onDuplicate(index) },
                    onMoveTo = { onMoveTo(index) },
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.AUDIO -> {
                EditableAudioBlock(
                    src = block.content,
                    onActivate = onActivate,
                    onDelete = onDelete,
                    onReplace = { onEditAudio(index) },
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.FILE -> {
                val showCaption = block.meta["showCaption"] == "true"
                EditableFileBlock(
                    name = block.meta["name"] ?: block.content.substringAfterLast('/'),
                    path = block.content,
                    caption = block.meta["caption"] ?: "",
                    color = block.meta["color"],
                    isActive = index == activeBlockIndex,
                    onActivate = onActivate,
                    onOpen = { onOpenFile(block.content, block.meta["name"] ?: block.content.substringAfterLast('/')) },
                    onCaptionChange = { newCaption ->
                        onChange(block.copy(meta = block.meta + ("caption" to newCaption)))
                    },
                    onReplace = { onEditFile(index) },
                    onDelete = onDelete,
                    onRename = { newName ->
                        onChange(block.copy(meta = block.meta + ("name" to newName)))
                    },
                    onColorChange = { hex ->
                        onChange(block.copy(meta = block.meta + ("color" to hex)))
                    },
                    onInsertBelow = { onInsertBelow(index) },
                    onDuplicate = { onDuplicate(index) },
                    onMoveTo = { onMoveTo(index) },
                    showCaption = showCaption,
                    onShowCaptionChange = { newVal ->
                        onChange(block.copy(meta = block.meta + ("showCaption" to newVal.toString())))
                    },
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.BOOKMARK -> {
                val showCaption = block.meta["showCaption"] == "true"
                EditableBookmarkBlock(
                    url = block.content,
                    title = block.meta["title"] ?: "",
                    description = block.meta["description"] ?: "",
                    favicon = block.meta["favicon"] ?: "",
                    caption = block.meta["caption"] ?: "",
                    color = block.meta["color"],
                    isFetching = index in bookmarkFetchingIndexes,
                    isActive = index == activeBlockIndex,
                    onActivate = onActivate,
                    onOpen = { onUrlClicked(block.content, 0) },
                    onCaptionChange = { newCaption ->
                        onChange(block.copy(meta = block.meta + ("caption" to newCaption)))
                    },
                    onReplace = { onEditBookmark(index) },
                    onRefresh = { onRefreshBookmark(index) },
                    onConvertToMention = { onConvertToMention(index) },
                    onColorChange = { hex ->
                        onChange(block.copy(meta = block.meta + ("color" to hex)))
                    },
                    onDelete = onDelete,
                    onInsertBelow = { onInsertBelow(index) },
                    onDuplicate = { onDuplicate(index) },
                    onMoveTo = { onMoveTo(index) },
                    showCaption = showCaption,
                    onShowCaptionChange = { newVal ->
                        onChange(block.copy(meta = block.meta + ("showCaption" to newVal.toString())))
                    },
                    shape = groupShape,
                    modifier = Modifier.weight(1f)
                )
            }
            BlockType.MEETING -> {
                MeetingNoteBlock(
                    block = block,
                    noteId = noteId,
                    formatUi = meetingFormatUi,
                    meetingNotesHost = meetingNotesHost,
                    speakConsent = onMeetingSpeakConsent,
                    summarize = onMeetingSummarize,
                    onUpdate = onChange,
                    onDelete = { onDeleteBlockWithUndo?.invoke(index) ?: onDelete() },
                    onMoveTo = { onMoveTo(index) },
                    onShowMessage = onShowMessage,
                    onNavigateToNote = onNavigateToNote,
                    modifier = Modifier.weight(1f),
                    shape = groupShape
                )
            }
            else -> {
                val renderingBlock = block.toRenderingBlock()
                var showBlockOptions by remember { mutableStateOf(false) }
                NoteContentBlockCard(
                    block = renderingBlock,
                    noteId = 0,
                    onDeleteBlock = { onDelete() },
                    onUrlClicked = onUrlClicked,
                    onOpenBlockMore = { showBlockOptions = true },
                    isActive = index == activeBlockIndex,
                    modifier = Modifier
                        .weight(1f)
                        // El divider no tiene campo que enfocar: un toque lo selecciona
                        // y entonces aparece la X para borrarlo.
                        .then(
                            if (block.type == BlockType.HORIZONTAL_RULE) {
                                Modifier.clickable { onActivate() }
                            } else Modifier
                        )
                )
                if (showBlockOptions) {
                    BlockOptionsSheet(
                        title = stringResource(block.type.displayNameRes),
                        onDismiss = { showBlockOptions = false },
                        actions = listOf(
                            BlockSheetAction(
                                label = stringResource(R.string.block_insert_below),
                                icon = Icons.Default.ArrowDownward,
                                onClick = {
                                    showBlockOptions = false
                                    onInsertBelow(index)
                                }
                            ),
                            BlockSheetAction(
                                label = stringResource(R.string.block_duplicate),
                                icon = Icons.Default.ContentCopy,
                                onClick = {
                                    showBlockOptions = false
                                    onDuplicate(index)
                                }
                            ),
                            BlockSheetAction(
                                label = stringResource(R.string.block_move_to),
                                icon = Icons.AutoMirrored.Filled.DriveFileMove,
                                onClick = {
                                    showBlockOptions = false
                                    onMoveTo(index)
                                }
                            ),
                            BlockSheetAction(
                                label = stringResource(R.string.btn_delete),
                                icon = Icons.Default.Delete,
                                danger = true,
                                onClick = {
                                    showBlockOptions = false
                                    onDelete()
                                }
                            )
                        )
                    )
                }
            }
        }
    }
}

private val BlockType.displayNameRes: Int
    get() = when (this) {
        BlockType.TEXT -> R.string.text
        BlockType.HEADING1 -> R.string.heading_1
        BlockType.HEADING2 -> R.string.heading_2
        BlockType.HEADING3 -> R.string.heading_3
        BlockType.HEADING4 -> R.string.heading_4
        BlockType.BULLET_LIST -> R.string.bulleted_list
        BlockType.NUMBERED_LIST -> R.string.numbered_list
        BlockType.CHECKLIST_ITEM -> R.string.checklist
        BlockType.QUOTE -> R.string.quote
        BlockType.CODE_BLOCK -> R.string.block_code
        BlockType.CALLOUT -> R.string.highlight
        BlockType.PAGE -> R.string.page
        BlockType.PAGE_LINK -> R.string.page_link
        BlockType.HORIZONTAL_RULE -> R.string.divider
        BlockType.IMAGE -> R.string.image
        BlockType.VIDEO -> R.string.video
        BlockType.AUDIO -> R.string.audio
        BlockType.DRAWING -> R.string.drawing
        BlockType.VOICE -> R.string.voice_note
        BlockType.FILE -> R.string.file
        BlockType.BOOKMARK -> R.string.bookmark
        BlockType.TABLE -> R.string.table
        BlockType.COLLAPSIBLE -> R.string.collapsible
        BlockType.MEETING -> R.string.block_meeting
    }

/**
 * Fila común de los bloques página y enlace a página con el lenguaje de ajustes (enmienda 061b,
 * RF-630). La forma agrupada de un solo elemento deja las cuatro esquinas exteriores.
 */
@Composable
private fun PageBlockRow(
    title: String,
    onTitleClick: () -> Unit,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
    shape: RoundedCornerShape = groupedCardShape(0, 1),
    trailing: @Composable () -> Unit = {}
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 18.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onTitleClick)
            )
            trailing()
        }
    }
}

@Composable
private fun BlockAddButton(onAdd: () -> Unit) {
    IconButton(
        onClick = onAdd,
        modifier = Modifier.padding(start = 4.dp)
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = stringResource(R.string.add_block),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
        )
    }
}

private val exitOnEmptyTypes = setOf(BlockType.BULLET_LIST, BlockType.NUMBERED_LIST, BlockType.QUOTE, BlockType.CALLOUT)

private fun BlockType.blockVerticalMargins(): Pair<Dp, Dp> = when (this) {
    BlockType.HEADING1, BlockType.HEADING2, BlockType.HEADING3, BlockType.HEADING4 -> 24.dp to 8.dp
    BlockType.PAGE, BlockType.PAGE_LINK, BlockType.TABLE, BlockType.COLLAPSIBLE, BlockType.CALLOUT,
    BlockType.MEETING, BlockType.HORIZONTAL_RULE -> 8.dp to 8.dp
    BlockType.TEXT, BlockType.BULLET_LIST, BlockType.NUMBERED_LIST, BlockType.CHECKLIST_ITEM,
    BlockType.QUOTE, BlockType.CODE_BLOCK -> 8.dp to 8.dp
    else -> 0.dp to 0.dp
}

internal fun DataBlock.toRenderingBlock(): NoteContentBlock {
    return when (type) {
        BlockType.IMAGE -> {
            val link = meta["linkUrl"]
            val imageBlock = if (link != null) NoteContentBlock.ImageBlock(src = content, linkUrl = link)
            else NoteContentBlock.ImageBlock(src = content)
            imageBlock.copy(
                caption = meta["caption"]?.takeIf { it.isNotBlank() },
                align = meta["align"]?.takeIf { it.isNotBlank() }
            )
        }
        BlockType.VIDEO -> {
            val videoBlock = NoteContentBlock.VideoBlock(src = content)
            videoBlock.copy(
                caption = meta["caption"]?.takeIf { it.isNotBlank() },
                align = meta["align"]?.takeIf { it.isNotBlank() }
            )
        }
        BlockType.AUDIO -> NoteContentBlock.AudioBlock(src = content)
        BlockType.DRAWING -> {
            if (isWysiwygDrawing) {
                NoteContentBlock.DrawingBlock(
                    jsonPath = "",
                    previewPath = "",
                    strokes = DrawingStrokeCodec.strokesFromJson(content)
                )
            } else {
                NoteContentBlock.DrawingBlock(jsonPath = content, previewPath = meta["previewPath"] ?: "")
            }
        }
        BlockType.VOICE -> NoteContentBlock.VoiceBlock(path = content)
        BlockType.FILE -> NoteContentBlock.FileBlock(name = meta["name"] ?: content.substringAfterLast('/'), path = content)
        BlockType.BOOKMARK -> NoteContentBlock.BookmarkBlock(
            url = content,
            title = meta["title"]?.takeIf { it.isNotBlank() },
            description = meta["description"]?.takeIf { it.isNotBlank() },
            favicon = meta["favicon"]?.takeIf { it.isNotBlank() },
            caption = meta["caption"]?.takeIf { it.isNotBlank() }
        )
        BlockType.TABLE -> toTableRenderingBlock()
        BlockType.HORIZONTAL_RULE -> NoteContentBlock.HorizontalRuleBlock
        BlockType.COLLAPSIBLE -> NoteContentBlock.CollapsibleBlock(
            summary = com.example.util.RichTextConverter.segmentsToAnnotatedString(summarySegments()),
            content = com.example.util.RichTextConverter.segmentsToMarkup(ensureSegments())
        )
        BlockType.MEETING -> {
            val text = com.example.data.model.MeetingNote
                .fromJson(meta[com.example.data.model.MeetingNote.META_KEY])
                .plainText()
            val parseResult = com.example.util.RichTextParser.parseWithMapping(text, hideTags = true)
            NoteContentBlock.TextBlock(parseResult = parseResult, rawStart = 0)
        }
        else -> {
            val parseResult = com.example.util.RichTextParser.parseWithMapping(
                com.example.util.RichTextConverter.segmentsToMarkup(ensureSegments()),
                hideTags = true
            )
            NoteContentBlock.TextBlock(parseResult = parseResult, rawStart = 0)
        }
    }
}

private fun DataBlock.toTableRenderingBlock(): NoteContentBlock.TableBlock {
    val table = TableData.fromJson(meta["table"])
        ?: TableData.fromLegacyHtml(content)
        ?: return NoteContentBlock.TableBlock(headers = emptyList(), rows = listOf(listOf(content)))
    val hasHeader = table.showHeader && table.rows.isNotEmpty()
    val headers = if (hasHeader) table.rows.first() else emptyList()
    val rows = if (hasHeader) table.rows.drop(1) else table.rows
    return NoteContentBlock.TableBlock(headers = headers, rows = rows)
}
