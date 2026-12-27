package com.example.ui

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material3.*
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.MarkupEditorActivity
import com.example.ui.theme.currentThemeIsDark
import com.example.R
import com.example.data.model.Attachment
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.MeetingFormat
import com.example.data.model.MeetingFormats
import com.example.data.model.MeetingLink
import com.example.data.model.MeetingNote
import com.example.data.model.MeetingNoteContent
import com.example.data.model.MeetingTags
import com.example.data.model.DecryptedNote
import com.example.data.model.Note
import com.example.data.model.NoteContentBlock
import com.example.data.model.TableData
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.ChatHistoryViewModel
import com.example.data.model.createRawContent
import com.example.data.model.parseNoteContentAndAttachments
import com.example.data.model.parseTags
import com.example.ui.viewmodel.NotesViewModel
import com.example.ui.editor.applyTagToSelection
import com.example.ui.editor.buildTableRows
import com.example.ui.editor.convertBlockToTable
import com.example.ui.editor.textToTable
import com.example.ui.editor.tableActiveSegments
import com.example.ui.editor.tableBlockWithCellSegments
import com.example.ui.editor.findUrlAt
import com.example.ui.editor.setTagValue
import com.example.ui.editor.clearTagValue
import com.example.ui.editor.tagValueOf
import com.example.ui.editor.toggleTagTransform
import com.example.data.model.summarySegments
import com.example.data.model.withSummarySegments
import com.example.ui.editor.TextFieldSlot
import com.estrin217.editormarkup.MarkupEditor
import com.estrin217.editormarkup.data.model.CodeFile
import com.estrin217.editormarkup.ui.components.SearchReplaceBar
import com.estrin217.tema.components.rememberSyncedTextFieldState
import com.example.ui.editor.PendingTextSelectionState
import com.example.ui.chat.isLargeScreenWidth
import com.example.ui.chat.DOCKED_ASSISTANT_WIDTH_DP
import com.example.ui.chat.EditorAssistantPresentation
import com.example.ui.chat.editorAssistantPresentation
import com.example.ui.chat.selectedRangeText
import com.example.ui.editor.NoteSearchMatch
import com.example.ui.editor.NoteSearchSlot
import com.example.ui.editor.findNoteSearchMatches
import com.example.ui.editor.noteSearchTargetSegments
import com.example.ui.editor.replaceAllNoteSearchMatches
import com.example.ui.editor.replaceNoteSearchMatch
import com.example.ui.editor.computeToolbarStyle
import com.example.ui.editor.convertBlockAt
import com.example.ui.editor.deleteBlockAt
import com.example.ui.editor.deleteBlockWithUndo
import com.example.ui.editor.headingTypeForTag
import com.example.ui.editor.insertPlanFor
import com.example.ui.editor.insertionIndex
import com.example.ui.editor.selectSlashCommand
import com.example.ui.editor.moveBlockBy
import com.example.ui.editor.prepareNoteBlockMove
import com.example.ui.editor.styleApplies
import com.example.data.ai.noteAsInstructions
import com.example.data.meeting.MeetingFormatStore
import com.example.data.meeting.formatInstruction
import com.example.data.meeting.meetingFormatEntryForNote
import com.example.ui.meeting.MeetingFormatUi
import com.example.ui.meeting.MeetingNotesHost
import com.example.ui.meeting.createCustomMeetingFormatNote
import com.example.ui.meeting.openMeetingFormatNote
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.LocalFluentGlassState
import com.estrin217.tema.components.fluentGlassBar
import com.example.util.RichTextConverter
import com.example.util.getNoteBackgroundColor
import com.example.util.exportMultipleToHtml
import com.example.util.exportMultipleToTxt
import com.example.util.exportToMarkdown
import com.example.util.exportToPdf
import com.example.util.exportSingleNoteToJson
import com.example.util.ImageUrlResolver
import com.example.util.BookmarkMetadataFetcher
import com.example.util.MediaBlock
import com.example.util.JsonColorizer
import com.example.util.RichTextParser
import com.example.util.highlightMatches
import com.example.util.parseToContentBlocks
import com.example.util.removeAttachmentFromContent
import com.example.util.removeMediaFromContent
import com.example.util.toggleNthChecklistItem
import com.example.util.MediaStorageHelper
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.core.content.FileProvider
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, FlowPreview::class)
@Composable
fun NoteEditorScreen(
    noteId: Int,
    creationMode: NoteCreationMode = NoteCreationMode.NORMAL,
    viewModel: NotesViewModel,
    aiViewModel: AiViewModel,
    chatHistoryViewModel: ChatHistoryViewModel,
    onBack: () -> Unit,
    onNavigateToDrawing: (Int, String?) -> Unit = { _, _ -> },
    onNavigateToMediaViewer: (String, String) -> Unit = { _, _ -> },
    onNavigateToAiChat: (Int) -> Unit = {},
    onNavigateToNote: (Int) -> Unit = { _ -> },
    draftGuard: DraftGuard? = null,
    tabBarContent: @Composable () -> Unit = {},
    onOpenPdfTab: (Uri, String) -> Unit,
    onOpenTextTab: (Uri, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isPasswordSet by viewModel.isPasswordSet.collectAsState()
    val acquireUriPermission: (Uri) -> Unit = { uri ->
        try {
            val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        } catch (e: Exception) {
            Log.e("NoteEditorScreen", "acquireUriPermission failed", e)
        }
    }
    
    var tts: TextToSpeech? by remember { mutableStateOf(null) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsPaused by remember { mutableStateOf(false) }
    var ttsParts by remember { mutableStateOf<List<String>>(emptyList()) }
    var ttsPartIndex by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        var ttsEngineRef: TextToSpeech? = null
        val ttsEngine = TextToSpeech(context) { status ->
            val engine = ttsEngineRef
            if (status == TextToSpeech.SUCCESS && engine != null) {
                val locale = Locale.getDefault()
                engine.language = if (engine.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) {
                    locale
                } else {
                    Locale.US
                }
                engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        ttsPartIndex = ttsPartIndex.coerceAtLeast(utteranceId?.toIntOrNull() ?: 0)
                    }
                    override fun onDone(utteranceId: String?) {
                        if (ttsPaused) return
                        if (utteranceId?.toIntOrNull() == ttsParts.lastIndex) {
                            isSpeaking = false
                            ttsPaused = false
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (ttsPaused) return
                        isSpeaking = false
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        if (ttsPaused) return
                        isSpeaking = false
                    }
                })
                ttsReady = true
            }
        }
        ttsEngineRef = ttsEngine
        tts = ttsEngine
        onDispose {
            ttsEngine.stop()
            ttsEngine.shutdown()
        }
    }

    fun ttsMissingFeedback() {
        Toast.makeText(context, context.getString(R.string.tts_engine_missing), Toast.LENGTH_LONG).show()
        try {
            context.startActivity(Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE))
        } catch (e: Exception) {
            Log.e("NoteEditorScreen", "open tts engine store failed", e)
        }
    }

    fun speakTts(parts: List<String>, startIndex: Int) {
        val engine = tts
        if (engine == null || !ttsReady) {
            ttsMissingFeedback()
            return
        }
        for (i in startIndex until parts.size) {
            if (engine.speak(parts[i], TextToSpeech.QUEUE_ADD, null, i.toString()) == TextToSpeech.ERROR) {
                isSpeaking = false
                ttsPaused = false
                return
            }
        }
        isSpeaking = true
    }

    /** Mensaje de consentimiento del Anotador (spec 080, RF-876): corta lo que se esté leyendo. */
    fun speakConsent(text: String) {
        val engine = tts
        if (engine == null || !ttsReady) {
            ttsMissingFeedback()
            return
        }
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "meeting-consent") == TextToSpeech.ERROR) {
            Log.e("NoteEditorScreen", "consent message could not be spoken")
        }
    }
    
    var title by remember { mutableStateOf("") }
    val titleState = rememberSyncedTextFieldState(title) { title = it }
    var isEncrypted by remember { mutableStateOf(isPasswordSet) }
    var blocks by remember { mutableStateOf(initialBlocksFor(noteId, creationMode)) }
    val editorInteractionState = remember(noteId) { NoteEditorInteractionState() }
    // La puerta de escritura, con la misma clave: al promoverse el borrador la pantalla se recrea (spec 027).
    val draftWrite = remember(noteId) { DraftWriteGate(noteId) }
    var contentValue by editorInteractionState.contentValue
    val content by remember { derivedStateOf { DataBlock.serialize(blocks) } }
    val history = remember { mutableStateListOf<List<DataBlock>>() }
    val textUndoController = remember { TextFieldUndoController() }
    var historyIndex by remember { mutableStateOf(-1) }
    var showSlashMenu by remember { mutableStateOf(false) }
    var slashFilter by remember { mutableStateOf("") }
    var contentLoaded by remember { mutableStateOf(noteId == 0) }
    var toolbarActiveBlockIndex by editorInteractionState.toolbarActiveBlockIndex
    var toolbarActiveCursorOffset by editorInteractionState.toolbarActiveCursorOffset
    var activeSelection by editorInteractionState.activeSelection
    var pendingTypingStyle by editorInteractionState.pendingTypingStyle
    var pendingFocusBlockIndex by editorInteractionState.pendingFocusBlockIndex
    val pendingTagInsert = remember { mutableStateOf<String?>(null) }
    val pendingInsert = remember { mutableStateOf<String?>(null) }
    val pendingSelection = editorInteractionState.pendingSelection
    var toolbarParseResult by editorInteractionState.toolbarParseResult
    var activeField by editorInteractionState.activeField
    var activeTableCell by editorInteractionState.activeTableCell

    fun setContentValue(v: EditorContentValue) {
        editorInteractionState.setContentValue(v, noteId, toolbarActiveBlockIndex, blocks)
    }
    
    var showInsertImageDialog by remember { mutableStateOf(false) }
    var showInsertVideoDialog by remember { mutableStateOf(false) }
    var showInsertUrlDialog by remember { mutableStateOf(false) }
    var showInsertTableDialog by remember { mutableStateOf(false) }
    var tableRows by remember { mutableIntStateOf(3) }
    var tableCols by remember { mutableIntStateOf(3) }
    var tableHasHeader by remember { mutableStateOf(true) }
    var isImageLinkExpanded by remember { mutableStateOf(false) }
    var isVideoLinkExpanded by remember { mutableStateOf(false) }
    
    var imageInputUrl by remember { mutableStateOf("") }
    var videoInputUrl by remember { mutableStateOf("") }
    var urlInputAddress by remember { mutableStateOf("") }
    var urlInputText by remember { mutableStateOf("") }
    
    var showUrlDialog by remember { mutableStateOf(false) }
    var clickedUrlAddress by remember { mutableStateOf("") }
    val aiEnabled by aiViewModel.aiEnabled.collectAsStateWithLifecycle()
    val pendingAiInsert by aiViewModel.pendingInsert.collectAsStateWithLifecycle()
    var clickedUrlAbsoluteOffset by remember { mutableStateOf(-1) }
    var urlEditRange by remember { mutableStateOf<IntRange?>(null) }
    
    var isSearchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var searchMatches by remember { mutableStateOf<List<NoteSearchMatch>>(emptyList()) }
    var currentMatchIndex by remember { mutableStateOf(0) }
    var scrollToBlockIndex by remember { mutableIntStateOf(-1) }
    val editorFocusRequester = remember { FocusRequester() }

    // ── AI Integration State ─────────────────────────────────
    // Spec 050: asistente IA anclado a la derecha en tablet/PC (RF-405…RF-415).
    var showDockedAssistant by remember { mutableStateOf(false) }
    var aiSelectionStart by remember { mutableIntStateOf(0) }
    var aiSelectionEnd by remember { mutableIntStateOf(0) }

    val isKeyboardVisible = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isLargeScreen = remember(screenWidthDp) { isLargeScreenWidth(screenWidthDp) }

    // Spec 050 RF-413: al pasar a Compacto (<600 dp) se cierra el panel anclado sin perder estado.
    LaunchedEffect(isLargeScreen) {
        if (!isLargeScreen) showDockedAssistant = false
    }

    // Texto seleccionado del bloque activo, con la celda de tabla si toca (enmienda 050a).
    fun activeSelectionText(): String {
        val block = blocks.getOrNull(toolbarActiveBlockIndex) ?: return ""
        val segments = if (block.type == BlockType.TABLE) {
            tableActiveSegments(block, activeTableCell)
        } else {
            block.ensureSegments()
        }
        return selectedRangeText(
            segments.joinToString(separator = "") { it.text },
            activeSelection.first,
            activeSelection.last
        )
    }

    // Spec 050 + enmienda 050a: la superficie la decide una función pura y el contexto del
    // editor (nota + selección) se adjunta antes de abrirla.
    fun openAiAssistant() {
        val selection = activeSelectionText()
        aiSelectionStart = activeSelection.first
        aiSelectionEnd = activeSelection.last
        aiViewModel.attachEditorContext(
            noteId,
            title,
            content,
            selection,
            context.getString(R.string.ai_selection_attachment)
        )
        when (editorAssistantPresentation(isLargeScreen)) {
            EditorAssistantPresentation.DOCKED_PANEL -> showDockedAssistant = true
            EditorAssistantPresentation.FULLSCREEN_NAV -> onNavigateToAiChat(noteId)
        }
    }

    fun saveBlocksToHistory() {
        if (historyIndex == -1 || history.getOrNull(historyIndex) != blocks) {
            while (history.size > historyIndex + 1) {
                history.removeAt(history.size - 1)
            }
            history.add(blocks.toList())
            historyIndex = history.size - 1
        }
    }

    fun activeSegments(): List<com.example.data.model.TextSegment> {
        val block = blocks.getOrNull(toolbarActiveBlockIndex) ?: return emptyList()
        // La tabla no tiene texto propio: lo que la barra formatea es la celda activa (spec 067).
        if (block.type == BlockType.TABLE) return tableActiveSegments(block, activeTableCell)
        return if (activeField == TextFieldSlot.SUMMARY && block.type == BlockType.COLLAPSIBLE) {
            block.summarySegments()
        } else {
            block.ensureSegments()
        }
    }

    var convertBlockMode by remember { mutableStateOf(false) }
    var showFontSizeSheet by remember { mutableStateOf(false) }
    val toolbarStyleState = remember(activeSegments(), activeSelection, toolbarActiveBlockIndex, pendingTypingStyle) {
        computeToolbarStyle(
            blockType = blocks.getOrNull(toolbarActiveBlockIndex)?.type,
            segments = activeSegments(),
            selection = activeSelection,
            pending = pendingTypingStyle
        )
    }
    val activeTextStyles = toolbarStyleState.active
    val mixedTextStyles = toolbarStyleState.mixed

    fun adjustIndent(delta: Int) {
        if (toolbarActiveBlockIndex !in blocks.indices) return
        val block = blocks[toolbarActiveBlockIndex]
        val current = block.meta["indentLevel"]?.toIntOrNull() ?: 0
        val newLevel = (current + delta).coerceAtLeast(0)
        if (newLevel == current) return
        val updated = if (newLevel == 0) {
            block.copy(meta = block.meta - "indentLevel")
        } else {
            block.copy(meta = block.meta + ("indentLevel" to newLevel.toString()))
        }
        blocks = blocks.toMutableList().apply { set(toolbarActiveBlockIndex, updated) }
        saveBlocksToHistory()
    }

    fun convertBlockToHeading(tag: String) {
        val type = headingTypeForTag(tag) ?: return
        val block = blocks.getOrNull(toolbarActiveBlockIndex) ?: return
        // Una tabla no se convierte en título desde la barra: con una celda enfocada, el toque
        // destruiría la tabla entera (spec 067).
        if (block.type == BlockType.TABLE) return
        if (block.type == type) return
        val nuevo = convertBlockAt(blocks, toolbarActiveBlockIndex, type, block.meta) ?: return
        // **No** por `applyBlocksChange`: eso repone el cursor al final del bloque y aquí el cursor
        // se está eligiendo justo ahora, que es el punto de convertir a título.
        blocks = nuevo
        saveBlocksToHistory()
    }

    val commitSegments: (List<com.example.data.model.TextSegment>) -> Unit = { newSegs ->
        val block = blocks.getOrNull(toolbarActiveBlockIndex)
        if (block != null) {
            val updated = if (activeField == TextFieldSlot.SUMMARY && block.type == BlockType.COLLAPSIBLE) {
                block.withSummarySegments(newSegs)
            } else if (block.type == BlockType.TABLE) {
                activeTableCell?.let { tableBlockWithCellSegments(block, it, newSegs) }
            } else if (block.contentIsText) {
                val storedSegs = if (block.type == BlockType.CODE_BLOCK) {
                    listOf(
                        com.example.data.model.TextSegment(
                            text = com.example.util.RichTextConverter.segmentsToPlainText(newSegs)
                        )
                    )
                } else {
                    newSegs
                }
                block.copy(
                    content = "",
                    richTextJson = com.example.data.model.TextSegment.serialize(storedSegs)
                )
            } else {
                null
            }
            if (updated != null) {
                blocks = blocks.toMutableList().apply { set(toolbarActiveBlockIndex, updated) }
                saveBlocksToHistory()
            }
        }
    }

    /**
     * Aplica [newSegs] y deja la selección [selection] viva en el campo.
     *
     * Conservarla es lo que hace que una segunda pulsación de formato actúe sobre el mismo rango:
     * antes se colapsaba al inicio y el segundo toque solo cambiaba un carácter (spec 077,
     * RF-836).
     */
    fun commitSegmentsWithSelection(newSegs: List<com.example.data.model.TextSegment>, selection: IntRange) {
        commitSegments(newSegs)
        val plain = com.example.util.RichTextConverter.segmentsToPlainText(newSegs)
        val start = selection.first.coerceIn(0, plain.length)
        val end = selection.last.coerceIn(start, plain.length)
        val range = start..end
        if (activeField == TextFieldSlot.SUMMARY) {
            // El resumen no toca `contentValue`, que es la sombra del contenido: si la
            // escribiera, `syncActiveBlock` acabaría llevando el título al cuerpo.
            activeSelection = range
            editorInteractionState.publishPendingSelection(
                noteId, toolbarActiveBlockIndex, blocks, range, TextFieldSlot.SUMMARY
            )
            return
        }
        if (blocks.getOrNull(toolbarActiveBlockIndex)?.type == BlockType.TABLE) {
            // La celda es la que recibe el cursor: `contentValue` es la sombra del bloque, y la
            // tabla no tiene texto de bloque (spec 067).
            activeSelection = range
            editorInteractionState.publishPendingSelection(
                noteId, toolbarActiveBlockIndex, blocks, range,
                TextFieldSlot.CONTENT, activeTableCell
            )
            return
        }
        contentValue = EditorContentValue(text = plain, selection = TextRange(start, end))
        activeSelection = range
        editorInteractionState.publishPendingSelection(noteId, toolbarActiveBlockIndex, blocks, range)
    }

    /** La misma escritura con el cursor suelto, que es el caso de casi todas las llamadas. */
    fun commitSegmentsWithSelection(newSegs: List<com.example.data.model.TextSegment>, cursor: Int) =
        commitSegmentsWithSelection(newSegs, cursor..cursor)

    fun applyEquationEdit(blockIndex: Int, offset: Int, latex: String) {
        val block = blocks.getOrNull(blockIndex) ?: return
        val cell = activeTableCell
        if (block.type == BlockType.TABLE && cell != null) {
            val segs = tableActiveSegments(block, cell)
            val updated = com.example.util.RichTextConverter.replaceEquationAt(segs, offset, latex)
            if (updated === segs) return
            val newBlock = tableBlockWithCellSegments(block, cell, updated) ?: return
            blocks = blocks.toMutableList().apply { set(blockIndex, newBlock) }
            saveBlocksToHistory()
            return
        }
        if (!block.contentIsText) return
        val segs = block.ensureSegments()
        val updated = com.example.util.RichTextConverter.replaceEquationAt(segs, offset, latex)
        if (updated === segs) return
        blocks = blocks.toMutableList().apply {
            set(
                blockIndex,
                block.copy(
                    content = "",
                    richTextJson = com.example.data.model.TextSegment.serialize(updated)
                )
            )
        }
        saveBlocksToHistory()
    }

    fun syncActiveBlock() {
        if (toolbarActiveBlockIndex !in blocks.indices) return
        val block = blocks[toolbarActiveBlockIndex]
        if (!block.contentIsText) return
        val segs = block.ensureSegments()
        val segPlain = com.example.util.RichTextConverter.segmentsToPlainText(segs)
        val text = contentValue.text
        if (segPlain == text) return
        val prefix = segPlain.commonPrefixWith(text).length
        var oldEnd = segPlain.length
        var newEnd = text.length
        while (oldEnd > prefix && newEnd > prefix && segPlain[oldEnd - 1] == text[newEnd - 1]) {
            oldEnd--
            newEnd--
        }
        val newSegs = com.example.util.RichTextConverter.replaceTextRange(segs, prefix, oldEnd, text.substring(prefix, newEnd))
        commitSegments(newSegs)
    }

    fun switchActiveBlock(newIndex: Int) {
        syncActiveBlock()
        toolbarActiveBlockIndex = newIndex
        activeField = TextFieldSlot.CONTENT
        // La celda activa es del bloque que se deja: al entrar en la tabla, su celda se anuncia
        // después de activar el bloque y vuelve a fijarse (spec 067).
        activeTableCell = null
        // Con un arrastre en curso no se reenfoca ni se restaura selección: la edición
        // queda en pausa hasta que el bloque se asiente (spec 073c).
        if (editorInteractionState.dragging.value) return
        if (newIndex in blocks.indices) {
            val plain = com.example.util.RichTextConverter.segmentsToPlainText(blocks[newIndex].ensureSegments())
            contentValue = EditorContentValue(text = plain, selection = TextRange(plain.length))
            activeSelection = plain.length..plain.length
        }
    }

    fun applyBlocksChange(newBlocks: List<DataBlock>) {
        val newIdx = toolbarActiveBlockIndex.coerceIn(0, (newBlocks.size - 1).coerceAtLeast(0))
        blocks = newBlocks
        toolbarActiveBlockIndex = newIdx
        activeField = TextFieldSlot.CONTENT
        val segs = blocks.getOrNull(newIdx)?.ensureSegments() ?: emptyList<com.example.data.model.TextSegment>()
        val blockText = com.example.util.RichTextConverter.segmentsToPlainText(segs)
        contentValue = EditorContentValue(text = blockText, selection = TextRange(blockText.length))
        activeSelection = blockText.length..blockText.length
        saveBlocksToHistory()
    }

    var imageDialogMode by remember { mutableIntStateOf(-1) }

    var videoDialogMode by remember { mutableIntStateOf(-1) }

    var audioDialogMode by remember { mutableIntStateOf(-1) }

    var fileDialogMode by remember { mutableIntStateOf(-1) }
    var showFileSourceDialog by remember { mutableStateOf(false) }
    var showInternalFilePicker by remember { mutableStateOf(false) }

    var showBookmarkUrlDialog by remember { mutableStateOf(false) }
    var bookmarkUrlInput by remember { mutableStateOf("") }
    var bookmarkDialogMode by remember { mutableIntStateOf(-1) }
    val fetchingBookmarkIndices = remember { mutableStateOf(setOf<Int>()) }

    /**
     * Inserta un bloque de medio donde está el cursor (RF-89).
     *
     * Sustituye a **cinco** insertadores que eran byte a byte idénticos: lo único que cambiaba era
     * el bloque que construían. Cada uno repetía la decisión de *dónde* insertar —sustituir el
     * bloque vacío del cursor o empujar hacia abajo— y el normalizado del cursor al terminar. Esa
     * decisión está ahora en [insertPlanFor], que es pura y tiene prueba para los dos desenlaces.
     *
     * Devuelve el índice donde ha quedado el bloque, que el de marcador necesita para ir a buscar
     * sus metadatos después.
     */
    fun insertBlockAtCursor(block: DataBlock): Int {
        showSlashMenu = false
        val currentIdx = toolbarActiveBlockIndex.coerceIn(0, blocks.size)
        val plan = insertPlanFor(
            activeIndex = currentIdx,
            activePlainText = blocks.getOrNull(currentIdx)
                ?.let { com.example.util.RichTextConverter.segmentsToPlainText(it.ensureSegments()) },
            blockCount = blocks.size
        )
        val newBlocks = blocks.toMutableList()
        if (plan.replaceInPlace) newBlocks[plan.index] = block else newBlocks.add(plan.index, block)
        blocks = newBlocks
        toolbarActiveBlockIndex = plan.index.coerceAtMost(newBlocks.size - 1)
        contentValue = EditorContentValue(text = "", selection = TextRange(0))
        activeSelection = 0..0
        saveBlocksToHistory()
        return plan.index
    }

    fun insertAudioBlock(src: String) {
        insertBlockAtCursor(DataBlock(type = BlockType.AUDIO, content = src))
    }

    fun applyAudioSelection(src: String) {
        val replaceIdx = audioDialogMode
        audioDialogMode = -1
        if (replaceIdx >= 0 && replaceIdx in blocks.indices) {
            val newBlocks = blocks.toMutableList()
            newBlocks[replaceIdx] = blocks[replaceIdx].copy(content = src)
            applyBlocksChange(newBlocks)
        } else {
            insertAudioBlock(src)
        }
    }

    fun insertFileBlock(path: String, name: String) {
        insertBlockAtCursor(DataBlock(type = BlockType.FILE, content = path, meta = mapOf("name" to name)))
    }

    fun applyFileSelection(path: String, name: String) {
        val replaceIdx = fileDialogMode
        fileDialogMode = -1
        if (replaceIdx >= 0 && replaceIdx in blocks.indices) {
            val newBlocks = blocks.toMutableList()
            newBlocks[replaceIdx] = blocks[replaceIdx].copy(
                content = path,
                meta = blocks[replaceIdx].meta + ("name" to name)
            )
            applyBlocksChange(newBlocks)
        } else {
            insertFileBlock(path, name)
        }
    }

    fun refreshBookmarkMeta(idx: Int, url: String) {
        if (idx !in blocks.indices || url.isBlank()) return
        fetchingBookmarkIndices.value = fetchingBookmarkIndices.value + idx
        scope.launch {
            val meta = BookmarkMetadataFetcher.fetch(url)
            val current = blocks.getOrNull(idx)
            if (current != null && current.type == BlockType.BOOKMARK && current.content == url) {
                val newBlocks = blocks.toMutableList()
                newBlocks[idx] = current.copy(meta = current.meta + mapOf(
                    "title" to meta.title,
                    "description" to meta.description,
                    "favicon" to meta.favicon
                ))
                blocks = newBlocks
                saveBlocksToHistory()
            }
            fetchingBookmarkIndices.value = fetchingBookmarkIndices.value - idx
        }
    }

    fun insertBookmarkBlock(rawUrl: String) {
        // El menú se cierra **antes** de validar la URL. Es lo que había, y no es un descuido: si la
        // URL sale mal, el menú tampoco debe reaparecer. Por eso esta línea no puede delegarse solo
        // en `insertBlockAtCursor`, que se ejecuta más abajo y no se alcanza con una URL vacía.
        showSlashMenu = false
        val url = normalizeBookmarkUrl(rawUrl)
        if (url.isBlank()) return
        val idx = insertBlockAtCursor(
            DataBlock(
                type = BlockType.BOOKMARK,
                content = url,
                meta = mapOf(
                    "title" to (BookmarkMetadataFetcher.hostOf(url) ?: url),
                    "favicon" to BookmarkMetadataFetcher.faviconFor(url)
                )
            )
        )
        refreshBookmarkMeta(idx, url)
    }

    fun applyBookmarkUrl(rawUrl: String) {
        val url = normalizeBookmarkUrl(rawUrl)
        if (url.isBlank()) return
        val replaceIdx = bookmarkDialogMode
        bookmarkDialogMode = -1
        if (replaceIdx >= 0 && replaceIdx in blocks.indices && blocks[replaceIdx].type == BlockType.BOOKMARK) {
            val newBlocks = blocks.toMutableList()
            newBlocks[replaceIdx] = blocks[replaceIdx].copy(
                content = url,
                meta = blocks[replaceIdx].meta - setOf("title", "description", "favicon")
            )
            blocks = newBlocks
            saveBlocksToHistory()
            refreshBookmarkMeta(replaceIdx, url)
        } else {
            insertBookmarkBlock(url)
        }
    }

    fun insertVideoBlock(src: String) {
        insertBlockAtCursor(DataBlock(type = BlockType.VIDEO, content = src))
    }

    fun applyVideoSelection(src: String) {
        val replaceIdx = videoDialogMode
        videoDialogMode = -1
        if (replaceIdx >= 0 && replaceIdx in blocks.indices) {
            val newBlocks = blocks.toMutableList()
            newBlocks[replaceIdx] = blocks[replaceIdx].copy(content = src)
            applyBlocksChange(newBlocks)
        } else {
            insertVideoBlock(src)
        }
    }

    fun insertImageBlock(src: String, linkUrl: String? = null) {
        val meta = if (linkUrl != null) mapOf("linkUrl" to linkUrl) else emptyMap()
        insertBlockAtCursor(DataBlock(type = BlockType.IMAGE, content = src, meta = meta))
    }

    fun insertDrawingBlock() {
        insertBlockAtCursor(
            DataBlock(type = BlockType.DRAWING, content = "", meta = mapOf("wysiwyg" to "true"))
        )
    }

    fun applyImageSelection(src: String) {
        val replaceIdx = imageDialogMode
        imageDialogMode = -1
        scope.launch {
            val resolved = ImageUrlResolver.resolveImageUrl(src)
            if (replaceIdx >= 0 && replaceIdx in blocks.indices) {
                val newBlocks = blocks.toMutableList()
                newBlocks[replaceIdx] = blocks[replaceIdx].copy(content = resolved)
                applyBlocksChange(newBlocks)
            } else {
                insertImageBlock(resolved)
            }
        }
    }

    fun moveActiveBlockUp() {
        val idx = toolbarActiveBlockIndex
        val nuevos = moveBlockBy(blocks, idx, -1) ?: return
        toolbarActiveBlockIndex = idx - 1
        applyBlocksChange(nuevos)
    }

    fun moveActiveBlockDown() {
        val idx = toolbarActiveBlockIndex
        val nuevos = moveBlockBy(blocks, idx, 1) ?: return
        toolbarActiveBlockIndex = idx + 1
        applyBlocksChange(nuevos)
    }

    fun deleteActiveBlock() {
        val nuevos = deleteBlockAt(blocks, toolbarActiveBlockIndex) ?: return
        applyBlocksChange(nuevos)
    }

    fun convertActiveBlock(type: BlockType, meta: Map<String, String> = emptyMap()) {
        val nuevos = convertBlockAt(blocks, toolbarActiveBlockIndex, type, meta) ?: return
        applyBlocksChange(nuevos)
    }

    // Convierte el bloque activo en tabla a partir de su propio texto (spec 070). Si el texto no
    // se puede leer como tabla no hay comando que pulsar, así que aquí solo queda la guarda.
    fun convertActiveTextToTable() {
        val block = blocks.getOrNull(toolbarActiveBlockIndex) ?: return
        val table = textToTable(block.ensureSegments()) ?: return
        val nuevos = convertBlockToTable(blocks, toolbarActiveBlockIndex, table) ?: return
        applyBlocksChange(nuevos)
    }

    val handleUrlClick: (String, Int) -> Unit = { url, _ ->
        if (url.startsWith("note://")) {
            url.substringAfter("note://").toIntOrNull()?.let { onNavigateToNote(it) }
        } else if (url.startsWith("http://") || url.startsWith("https://")) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, context.getString(R.string.toast_cannot_open_url), Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    val allTags by viewModel.availableTags.collectAsState()
    val allNotes by viewModel.notesList.collectAsState()

    /**
     * Guarda **otra** nota con sus propios campos: mover un bloque y actualizar la reunión
     * enlazada pasan por aquí. Es el único `saveNote` de la pantalla (RF-85).
     */
    fun saveOtherNote(target: com.example.data.model.DecryptedNote, content: String, title: String = target.title) {
        viewModel.saveNote(
            id = target.note.id,
            title = title,
            content = content,
            isEncrypted = target.note.isEncrypted,
            tagsList = target.note.parseTags(),
            backgroundColor = target.note.backgroundColor,
            backgroundImagePath = target.note.backgroundImagePath,
            isPinned = target.note.isPinned,
            isFavorite = target.note.isFavorite,
            isArchived = target.note.isArchived
        )
    }

    fun moveBlockToAnotherNote(index: Int, targetNoteId: Int): DataBlock? {
        if (index !in blocks.indices) return null
        val target = allNotes.find { it.note.id == targetNoteId } ?: return null
        val move = prepareNoteBlockMove(blocks, index, target.content) ?: return null
        saveOtherNote(target, move.destinationContent)
        applyBlocksChange(move.sourceBlocks)
        Toast.makeText(context, context.getString(R.string.toast_block_moved, target.title), Toast.LENGTH_SHORT).show()
        return move.movedBlock
    }

    var selectedNoteTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedBgColorId by remember { mutableStateOf<Int?>(null) }
    var selectedBgImagePath by remember { mutableStateOf<String?>(null) }
    
    var isPinned by remember { mutableStateOf(false) }
    var isFavorite by remember { mutableStateOf(false) }
    var isArchived by remember { mutableStateOf(false) }
    
    var showPaletteSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showUseWithAiSheet by remember { mutableStateOf(false) }
    var pendingAgentPrompt by remember { mutableStateOf<String?>(null) }
    val meetingFormatStore = remember { MeetingFormatStore(context) }
    var meetingFormatEntries by remember { mutableStateOf(meetingFormatStore.entries()) }
    var meetingDefaultFormatId by remember { mutableStateOf(meetingFormatStore.defaultFormatId()) }

    var showNoteLinkPicker by remember { mutableStateOf(false) }
    var pageLinkTargetBlockIndex by remember { mutableIntStateOf(-1) }
    var inlineLinkMode by remember { mutableStateOf(false) }

    var moveBlockIndex by remember { mutableIntStateOf(-1) }
    var showMoveBlockPicker by remember { mutableStateOf(false) }

    var showEquationDialog by remember { mutableStateOf(false) }
    var equationInput by remember { mutableStateOf("") }
    // Edición de ecuación existente: (índice de bloque, offset del placeholder). Null = insertar.
    var equationEditTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    var attachments by remember { mutableStateOf<List<Attachment>>(emptyList()) }
    var showVoiceFileSheet by remember { mutableStateOf(false) }
    var showMoreFormattingSheet by remember { mutableStateOf(false) }

    // El guardado vive aquí y no más abajo por una razón que no es estética: Kotlin **no admite
    // referencias adelantadas a funciones locales**, y los dos efectos de la IA de abajo lo llaman.
    // Una `var` sí se puede capturar desde una lambda declarada antes (el cuerpo del efecto se
    // evalúa cuando corre), pero una función local se resuelve al compilar, en orden.
    val contentForSave: () -> String = {
        val jsonContent = DataBlock.serialize(blocks)
        if (attachments.isEmpty()) jsonContent
        else createRawContent(jsonContent, attachments)
    }

    // Vive aquí y no más abajo por el motivo del comentario de [contentForSave]: `persistNote` la necesita.
    // La regla «vacía» vive en la pieza pura (spec 032, RF-210): nada de `content.isNotBlank()`, que con
    // `"[]"` daba `true` para una nota nueva sin nada dentro.
    val hasContentToSave: () -> Boolean = {
        !isNoteEmpty(title, blocks, attachments)
    }

    // Persistir es otra cosa: una nota **existente** vaciada debe guardarse igualmente (las tachadas del
    // usuario tienen que llegar a la base de datos, RF-214); un borrador solo persiste con contenido.
    val canPersistChanges: () -> Boolean = { noteId != 0 || hasContentToSave() }

    /** El guardado completo, con el id que le toque. Va **antes** que [persistNote] por lo de arriba. */
    suspend fun guardarConId(destino: Int, content: String): Int = viewModel.saveNoteAndGetId(
        id = destino,
        title = title.trim(),
        content = content,
        isEncrypted = isEncrypted,
        tagsList = selectedNoteTags,
        backgroundColor = selectedBgColorId,
        backgroundImagePath = selectedBgImagePath,
        isPinned = isPinned,
        isFavorite = isFavorite,
        isArchived = isArchived
    )

    /**
     * Guarda la nota que se está editando (RF-85).
     *
     * **El único sitio** por el que se envía, salvo la llamada de `moveBlockToAnotherNote`, que
     * guarda *otra* nota con los campos de aquella. El contenido llega como parámetro porque quien
     * llama puede tener algo ya serializado y volver a hacerlo aquí sería tirar el trabajo.
     *
     * **No lleva guarda de «¿hay algo que guardar?»**: esa vigilancia se queda donde ya estaba, que
     * es [saveCurrentNote] y el guardado al salir. Añadirla aquí cambiaría lo que se guarda en los
     * caminos que hoy guardan siempre (RF-85, RNF-39).
     *
     * **El id no es el de la pestaña** sino el de la puerta: en una nota nueva, el id de su primera
     * inserción —sin eso se inserta una nota por escritura (RF-180)—. [onWritten] promueve el borrador.
     */
    fun persistNote(content: String, onWritten: (Int) -> Unit = {}) {
        draftWrite.launch()
        // La bandera se recalcula aquí, no solo en el efecto: el atrás lee `hasUnsaved` en la línea siguiente.
        draftGuard?.hasUnsaved = isDraftUnsaved(noteId, draftWrite.state, hasContentToSave())
        viewModel.launchInViewModelScope {
            onWritten(draftWrite.write { destino -> guardarConId(destino, content) })
        }
    }

    // Level 3: Streaming insertion — animate segment insertion char by char
    LaunchedEffect(pendingAiInsert, contentLoaded) {
        val text = pendingAiInsert ?: return@LaunchedEffect
        if (!contentLoaded || text.isEmpty()) return@LaunchedEffect
        val segs = activeSegments()
        if (segs.isEmpty()) return@LaunchedEffect
        val plain = com.example.util.RichTextConverter.segmentsToPlainText(segs)
        // La inserción streaming va **desde** el cursor, nunca sustituye una selección: se escribe letra
        // a letra y lo que hubiera seleccionado se queda delante.
        val insertFrom = contentValue.selection.start.coerceIn(0, plain.length)
        var currentSegs = segs
        for (i in text.indices) {
            val chunk = text.substring(0, i + 1)
            currentSegs = com.example.util.RichTextConverter.replaceTextRange(currentSegs, insertFrom, insertFrom + i, chunk)
            if (toolbarActiveBlockIndex in blocks.indices && blocks[toolbarActiveBlockIndex].contentIsText) {
                val updated = blocks[toolbarActiveBlockIndex].copy(
                    content = "",
                    richTextJson = com.example.data.model.TextSegment.serialize(currentSegs)
                )
                blocks = blocks.toMutableList().apply { set(toolbarActiveBlockIndex, updated) }
            }
            kotlinx.coroutines.delay(15)
        }
        commitSegmentsWithSelection(currentSegs, insertFrom + text.length)
        persistNote(contentForSave())
        aiViewModel.clearInsertResult()
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            acquireUriPermission(it)
            selectedBgImagePath = it.toString()
        }
    }

    var pendingCameraType by remember { mutableStateOf<String?>(null) }
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    var cameraVideoUri by remember { mutableStateOf<Uri?>(null) }

    val insertCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            cameraImageUri?.let { uri -> applyImageSelection(uri.toString()) }
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success: Boolean ->
        if (success) {
            cameraVideoUri?.let { uri -> applyVideoSelection(uri.toString()) }
        }
    }

    val launchCamera: (String) -> Unit = { type ->
        try {
            val ext = if (type == "image") "jpg" else "mp4"
            val prefix = if (type == "image") "img" else "vid"
            val tempFile = File(
                MediaStorageHelper.mediaDir(context),
                "${prefix}_${System.currentTimeMillis()}.$ext"
            )
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, tempFile)
            if (type == "image") {
                cameraImageUri = uri
                insertCameraLauncher.launch(uri)
            } else {
                cameraVideoUri = uri
                captureVideoLauncher.launch(uri)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(R.string.toast_camera_error) + ": ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pendingCameraType?.let { launchCamera(it) }
        } else {
            Toast.makeText(context, context.getString(R.string.camera_permission_required), Toast.LENGTH_SHORT).show()
        }
        pendingCameraType = null
    }

    val checkCameraPermissionAndLaunch: (String) -> Unit = { type ->
        val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        
        if (hasPermission) {
            launchCamera(type)
        } else {
            pendingCameraType = type
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val insertGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            acquireUriPermission(it)
            scope.launch {
                val imported = MediaStorageHelper.importMedia(context, it, noteId, "img")
                applyImageSelection(imported ?: it.toString())
            }
        }
    }

    val insertVideoGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            acquireUriPermission(it)
            scope.launch {
                val imported = MediaStorageHelper.importMedia(context, it, noteId, "vid")
                applyVideoSelection(imported ?: it.toString())
            }
        }
    }

    var originalNote: Note? by remember { mutableStateOf(null) }
    var showTextBgColorSheet by remember { mutableStateOf(false) }
    // Load note data initially, and reactively reload when externally updated
    LaunchedEffect(noteId) {
        if (noteId == 0) return@LaunchedEffect

        suspend fun loadNoteFromList() {
            val match = viewModel.notesList.value.find { it.note.id == noteId }
            if (match != null) {
                originalNote = match.note
                title = match.title

                val (rawText, parsedAttachments) = parseNoteContentAndAttachments(match.content)
                attachments = parsedAttachments

                val parsedBlocks = DataBlock.deserialize(rawText)
                    ?: DataBlock.migrateLegacyContent(rawText)

                // Migración one-shot: bloques de texto legacy → richTextJson como única fuente.
                val (migratedBlocks, needsMigration) = DataBlock.migrateToSegments(parsedBlocks)
                blocks = migratedBlocks

                if (needsMigration) {
                    val migratedJson = DataBlock.serialize(migratedBlocks)
                    val migratedContent = createRawContent(migratedJson, parsedAttachments)
                    viewModel.saveNoteAndGetId(
                        id = match.note.id,
                        title = match.title,
                        content = migratedContent,
                        isEncrypted = match.note.isEncrypted,
                        tagsList = match.note.parseTags(),
                        backgroundColor = match.note.backgroundColor,
                        backgroundImagePath = match.note.backgroundImagePath,
                        isPinned = match.note.isPinned,
                        isFavorite = match.note.isFavorite,
                        isArchived = match.note.isArchived,
                        categoryId = match.note.categoryId,
                        isDeleted = match.note.isDeleted,
                        deletedAt = match.note.deletedAt,
                        lastModified = match.note.lastModified,
                        salt = match.note.salt,
                        iv = match.note.iv
                    )
                }

                // Self-heal: drawings saved by DrawingCanvas appear as attachments (block-JSON
                // notes). Insert a DRAWING block for any drawing attachment not yet in blocks,
                // at the block the user was editing when they opened the canvas.
                val pendingDrawingIndex = viewModel.pendingDrawingInsertIndex
                viewModel.pendingDrawingInsertIndex = null
                val blockDrawingPaths = blocks
                    .filter { it.type == BlockType.DRAWING }
                    .mapNotNull { it.content }
                    .toSet()
                val newDrawings = attachments.filter { it.type == "drawing" && it.path !in blockDrawingPaths }
                if (newDrawings.isNotEmpty()) {
                    val insertAt = pendingDrawingIndex?.coerceIn(0, blocks.size) ?: blocks.size
                    val list = blocks.toMutableList()
                    var offset = insertAt
                    newDrawings.forEach { drawing ->
                        list.add(offset, DataBlock(type = BlockType.DRAWING, content = drawing.path, meta = mapOf("previewPath" to drawing.name)))
                        offset++
                    }
                    blocks = list
                    val selfHealedContent = createRawContent(DataBlock.serialize(list), attachments)
                    viewModel.saveNoteAndGetId(
                        id = match.note.id,
                        title = match.title,
                        content = selfHealedContent,
                        isEncrypted = match.note.isEncrypted,
                        tagsList = match.note.parseTags(),
                        backgroundColor = match.note.backgroundColor,
                        backgroundImagePath = match.note.backgroundImagePath,
                        isPinned = match.note.isPinned,
                        isFavorite = match.note.isFavorite,
                        isArchived = match.note.isArchived,
                        categoryId = match.note.categoryId,
                        isDeleted = match.note.isDeleted,
                        deletedAt = match.note.deletedAt,
                        lastModified = match.note.lastModified,
                        salt = match.note.salt,
                        iv = match.note.iv
                    )
                }

                if (blocks.isNotEmpty()) {
                    val blockPlain = com.example.util.RichTextConverter.segmentsToPlainText(blocks[0].ensureSegments())
                    contentValue = EditorContentValue(text = blockPlain, selection = TextRange(blockPlain.length))
                    toolbarActiveBlockIndex = 0
                }

                history.clear()
                history.add(blocks.toList())
                historyIndex = 0

                isEncrypted = match.note.isEncrypted
                selectedBgColorId = match.note.backgroundColor
                selectedBgImagePath = match.note.backgroundImagePath
                isPinned = match.note.isPinned
                isFavorite = match.note.isFavorite
                isArchived = match.note.isArchived

                selectedNoteTags = match.note.parseTags()
            }
        }

        // If note not immediately available (race with Room Flow), wait for it
        var match = viewModel.notesList.value.find { it.note.id == noteId }
        if (match == null) {
            match = viewModel.notesList.first { list ->
                list.any { it.note.id == noteId }
            }.find { it.note.id == noteId }
        }
        if (match != null) {
            loadNoteFromList()
            contentLoaded = true
        }

        // React to external modifications (DrawingCanvas, etc.)
        viewModel.noteExternallyUpdated
            .filter { it == noteId }
            .collect {
                loadNoteFromList()
            }
    }

    LaunchedEffect(contentValue.text) {
        if (contentValue.text.isNotEmpty()) {
            kotlinx.coroutines.delay(800)
            syncActiveBlock(); saveBlocksToHistory()
        }
    }

    LaunchedEffect(contentValue.text, contentValue.selection) {
        val text = contentValue.text
        val cursor = contentValue.selection.start
        if (text.startsWith("/") && cursor in 1..text.length && !text.substring(0, cursor).contains(" ")) {
            if (!showSlashMenu) showSlashMenu = true
            slashFilter = text.substring(1, cursor)
        } else {
            if (showSlashMenu) showSlashMenu = false
        }
    }

    fun handleSlashSelect(block: DataBlock) {
        showSlashMenu = false
        val selection = selectSlashCommand(blocks, toolbarActiveBlockIndex, pendingFocusBlockIndex, block)
        blocks = selection.blocks
        toolbarActiveBlockIndex = selection.activeBlockIndex
        pendingFocusBlockIndex = selection.pendingFocusBlockIndex
        val blockPlain = com.example.util.RichTextConverter.segmentsToPlainText(block.ensureSegments())
        contentValue = EditorContentValue(text = blockPlain, selection = TextRange(blockPlain.length))
        activeSelection = blockPlain.length..blockPlain.length
        saveBlocksToHistory()
    }

    LaunchedEffect(title, content, attachments.size, noteId, draftWrite.state, blocks) {
        draftGuard?.hasUnsaved = isDraftUnsaved(noteId, draftWrite.state, hasContentToSave())
    }

    // El «Guardar» del aviso es el mismo guardado que el de atrás, no otra copia con `id = 0`: esa era la
    // que insertaba la nota duplicada (spec 027, RF-184).
    draftGuard?.saveAction = { onSaved -> persistNote(contentForSave(), onSaved) }

    // «Descartar» del diálogo: si la sesión creó la fila y la nota queda vacía, se borra (RF-212).
    // Hoy es inalcanzable (el diálogo exige `writeState == 0`), pero es la defensa correcta si cambia.
    draftGuard?.discardAction = {
        val created = draftWrite.createdRowId
        if (created > 0 && !hasContentToSave()) viewModel.deleteNoteById(created)
    }

    fun saveCurrentNote() {
        if (!canPersistChanges()) return
        persistNote(contentForSave())
    }

    // Persist media/text on background (e.g. process death within the autosave debounce).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, noteId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && draftWriteId(noteId, draftWrite.state) != 0) {
                saveCurrentNote()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }


    val fileOperations = NoteEditorFileOperations(
        context = context,
        noteId = noteId,
        scope = scope,
        onAudioAttached = { path ->
            applyAudioSelection(path)
            Toast.makeText(context, context.getString(R.string.toast_audio_attached), Toast.LENGTH_SHORT).show()
        },
        onFileAttached = { path, name ->
            applyFileSelection(path, name)
            Toast.makeText(context, context.getString(R.string.toast_file_attached), Toast.LENGTH_SHORT).show()
        },
        onPickerCompleted = { showVoiceFileSheet = false },
        persistNote = { persistNote(contentForSave()) },
        onPickedFileError = { error ->
            Toast.makeText(
                context,
                context.getString(R.string.toast_file_select_error) + ": ${error.message}",
                Toast.LENGTH_SHORT
            ).show()
        },
        onOpenPdfTab = onOpenPdfTab,
        onOpenTextTab = onOpenTextTab,
        onOpenFileError = {
            Toast.makeText(context, context.getString(R.string.toast_file_open_error), Toast.LENGTH_SHORT).show()
        }
    )

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let(fileOperations::handlePickedFile)
    }
    val decreaseIndent: () -> Unit = {
                adjustIndent(-1)
    }

    fun handleBlockCommand(cmd: BlockCommand) {
        showSlashMenu = false
        fun clearSlashPlaceholder() {
            val currentIdx = toolbarActiveBlockIndex.coerceIn(0, blocks.size)
            val currentBlock = blocks.getOrNull(currentIdx) ?: return
            val plain = com.example.util.RichTextConverter.segmentsToPlainText(currentBlock.ensureSegments())
            if (plain.startsWith("/")) {
                val newBlocks = blocks.toMutableList()
                newBlocks[currentIdx] = currentBlock.copy(
                    content = "",
                    richTextJson = com.example.data.model.TextSegment.serialize(emptyList())
                )
                blocks = newBlocks
                contentValue = EditorContentValue(text = "")
            }
        }
        when (cmd.action) {
            BlockAction.NONE -> cmd.blockType?.let { type ->
                handleSlashSelect(DataBlock(type = type, content = cmd.defaultContent, meta = cmd.meta))
            }
            BlockAction.URL_DIALOG -> {
                clearSlashPlaceholder()
                val ss = contentValue.selection.start
                val se = contentValue.selection.end
                urlInputText = if (ss != se) contentValue.text.substring(ss, se) else ""
                urlInputAddress = ""
                showInsertUrlDialog = true
            }
            BlockAction.TEXT_TO_TABLE -> convertActiveTextToTable()
            BlockAction.TABLE_DIALOG -> {
                clearSlashPlaceholder()
                showInsertTableDialog = true
            }
            BlockAction.IMAGE_DIALOG -> {
                clearSlashPlaceholder()
                imageDialogMode = -1
                showInsertImageDialog = true
            }
            BlockAction.VIDEO_DIALOG -> {
                clearSlashPlaceholder()
                videoDialogMode = -1
                showInsertVideoDialog = true
            }
            BlockAction.VOICE_FILE_DIALOG -> {
                clearSlashPlaceholder()
                showVoiceFileSheet = true
            }
            BlockAction.FILE_DIALOG -> {
                clearSlashPlaceholder()
                fileDialogMode = -1
                showFileSourceDialog = true
            }
            BlockAction.BOOKMARK_DIALOG -> {
                clearSlashPlaceholder()
                bookmarkDialogMode = -1
                bookmarkUrlInput = ""
                showBookmarkUrlDialog = true
            }
            BlockAction.DRAWING_DIALOG -> {
                clearSlashPlaceholder()
                insertDrawingBlock()
            }
            BlockAction.INSERT_PAGE -> scope.launch {
                syncActiveBlock()
                val newId = viewModel.saveNoteAndGetId(
                    id = 0,
                    title = "",
                    content = "",
                    isEncrypted = isEncrypted,
                    tagsList = selectedNoteTags
                )
                if (newId != 0) {
                    handleSlashSelect(DataBlock(type = BlockType.PAGE, content = "", meta = mapOf("noteId" to newId.toString())))
                    // El mismo guardado que el resto, por la puerta: era una tercera copia de la lista de
                    // campos escribiendo con `id = noteId` (RF-85, RF-186). La guarda se queda: insertar una
                    // página no debe crear la nota en borrador.
                    if (noteId != 0) persistNote(contentForSave())
                    onNavigateToNote(newId)
                }
            }
            BlockAction.LINK_PAGE -> {
                clearSlashPlaceholder()
                inlineLinkMode = false
                pageLinkTargetBlockIndex = -1
                showNoteLinkPicker = true
            }
            BlockAction.LINK_INLINE -> {
                clearSlashPlaceholder()
                inlineLinkMode = true
                pageLinkTargetBlockIndex = -1
                showNoteLinkPicker = true
            }
            BlockAction.EQUATION_DIALOG -> {
                clearSlashPlaceholder()
                equationInput = ""
                equationEditTarget = null
                showEquationDialog = true
            }
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow {
            listOf(contentValue.text, content, title, selectedNoteTags.size, selectedBgColorId, blocks)
        }
        .debounce(2000)
        .collectLatest {
            if (!editorInteractionState.dragging.value) syncActiveBlock()
            // `draftWriteId` y no `noteId`: una nota nueva que ya tiene fila —se le adjuntó algo— se actualiza (RF-185).
            // `canPersistChanges()`: una nota vacía no se persiste en una fila que el borrador creó esta sesión,
            // pero una nota existente sí —sus tachadas tienen que llegar a la base de datos (RF-214).
            if (canPersistChanges() && draftWriteId(noteId, draftWrite.state) != 0) {
                persistNote(contentForSave())
            }
        }
    }

    val handleSaveAndExit = {
        // Una nota existente (o una nueva con contenido) guarda y toastea; un borrador nuevo vacío no guarda,
        // no muestra toast y borra la fila que la sesión creó (spec 032).
        if (noteId != 0 || hasContentToSave()) {
            saveCurrentNote()
            Toast.makeText(context, context.getString(R.string.toast_note_saved), Toast.LENGTH_SHORT).show()
        } else if (draftWrite.createdRowId > 0) {
            viewModel.deleteNoteById(draftWrite.createdRowId)
        }
        onBack()
    }
    val clipboard = LocalClipboard.current
    val snackbarHostState = remember { SnackbarHostState() }
            val pasteFromClipboard: () -> Unit = {
                scope.launch {
                val clipText = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.text?.toString() ?: ""
                if (clipText.isNotEmpty()) {
                    if (RichTextParser.isSecureNotesJson(clipText)) {
                        val defaultTitle = context.getString(R.string.title_imported_note)
                        val (importedTitle, importedContent) = RichTextParser.parseSecureNotesJson(clipText, defaultTitle)
                        title = importedTitle
                        val (importedBlocks, _) = DataBlock.migrateToSegments(DataBlock.migrateLegacyContent(importedContent))
                        blocks = importedBlocks
                        if (blocks.isNotEmpty()) {
                            val importedPlain = com.example.util.RichTextConverter.segmentsToPlainText(blocks[0].ensureSegments())
                            contentValue = EditorContentValue(text = importedPlain, selection = TextRange(importedPlain.length))
                            toolbarActiveBlockIndex = 0
                        }
                        saveBlocksToHistory()
                        Toast.makeText(context, context.getString(R.string.toast_imported), Toast.LENGTH_SHORT).show()
                    } else {
                        val converted = if (clipText.trimStart().startsWith("<") || clipText.contains("</")) {
                            try { RichTextParser.convertHtmlToSecureNotes(clipText) } catch (e: Exception) { clipText }
                        } else {
                            clipText
                        }
                        pendingInsert.value = converted
                    }
                }
                }
            }
            val insertCurrentDate: () -> Unit = {
                val formattedDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                pendingInsert.value = formattedDate
            }

    /** Las etiquetas que encienden y apagan un tramo. Las de título y la sangría van aparte. */
    val STYLE_TAGS = setOf(
        "b", "i", "u", "s", "code", "sub", "sup", "mark", "small", "kbd", "var", "samp", "normal", "quote"
    )

    fun applyTag(tag: String) {
        if (blocks.getOrNull(toolbarActiveBlockIndex)?.type == BlockType.CODE_BLOCK) return
        if (tag in setOf("h1", "h2", "h3", "h4", "h5", "h6")) {
            convertBlockToHeading(tag)
            return
        }
        if (tag == "indent") {
            adjustIndent(+1)
            return
        }
        if (tag !in STYLE_TAGS) return
        val segs = activeSegments()
        if (segs.isEmpty()) return
        // «normal» no conmuta: apaga todos los formatos a la vez, se ponga lo que se ponga debajo.
        val quita = tag == "normal"
        if (quita) pendingTypingStyle = null
        val r = applyTagToSelection(
            segments = segs,
            plainLength = RichTextConverter.segmentsToPlainText(segs).length,
            selStart = activeSelection.first,
            selEnd = activeSelection.last,
            currentPending = pendingTypingStyle,
            isOn = { if (quita) true else styleApplies(tag, it) },
            isAlreadyApplied = { charSeg, base ->
                (charSeg != null && !quita && styleApplies(tag, charSeg)) || styleApplies(tag, base)
            },
            transform = { seg, yaEstaba -> toggleTagTransform(tag, seg, yaEstaba) }
        )
        pendingTypingStyle = r.pending.takeIf { it.hasTypingStyle }
        if (r.segments != null) commitSegmentsWithSelection(r.segments, activeSelection)
    }

    fun applyTagWithVal(tag: String, value: String) {
        if (blocks.getOrNull(toolbarActiveBlockIndex)?.type == BlockType.CODE_BLOCK) return
        val segs = activeSegments()
        if (segs.isEmpty()) return
        val esDefecto = value == "default" || value.isEmpty()
        val r = applyTagToSelection(
            segments = segs,
            plainLength = RichTextConverter.segmentsToPlainText(segs).length,
            selStart = activeSelection.first,
            selEnd = activeSelection.last,
            currentPending = pendingTypingStyle,
            isOn = { !esDefecto && tagValueOf(it, tag) == value },
            // **Solo lo pendiente**: la letra que hay debajo no entra en la decisión. Es lo que
            // hacía el editor y se conserva a propósito; ver la nota de `applyTagToSelection`.
            isAlreadyApplied = { _, base -> !esDefecto && tagValueOf(base, tag) == value },
            transform = { seg, yaEstaba ->
                if (esDefecto || yaEstaba) clearTagValue(seg, tag) else setTagValue(seg, tag, value)
            }
        )
        pendingTypingStyle = r.pending.takeIf { it.hasTypingStyle }
        if (r.segments != null) commitSegmentsWithSelection(r.segments, activeSelection)
    }

    fun searchMatchPlain(match: NoteSearchMatch): String? {
        val block = blocks.getOrNull(match.blockIndex) ?: return null
        val segments = noteSearchTargetSegments(block, match.slot, match.cell) ?: return null
        return RichTextConverter.segmentsToPlainText(segments)
    }
    fun focusSearchMatchBlock(match: NoteSearchMatch) {
        if (match.blockIndex == toolbarActiveBlockIndex) return
        scrollToBlockIndex = match.blockIndex
        switchActiveBlock(match.blockIndex)
    }
    fun selectSearchMatchRange(match: NoteSearchMatch, range: IntRange, plain: String) {
        if (match.slot == NoteSearchSlot.CONTENT && blocks.getOrNull(match.blockIndex)?.type != BlockType.TABLE) {
            activeField = TextFieldSlot.CONTENT
            activeTableCell = null
            setContentValue(EditorContentValue(text = plain, selection = TextRange(range.first, range.last)))
            return
        }
        val slot = if (match.slot == NoteSearchSlot.SUMMARY) TextFieldSlot.SUMMARY else TextFieldSlot.CONTENT
        activeField = slot
        activeTableCell = match.cell
        activeSelection = range
        editorInteractionState.publishPendingSelection(
            noteId, match.blockIndex, blocks, range, slot = slot, cell = match.cell
        )
    }
    fun showSearchMatch(match: NoteSearchMatch) {
        val plain = searchMatchPlain(match) ?: return
        focusSearchMatchBlock(match)
        val start = match.range.first.coerceIn(0, plain.length)
        val end = match.range.last.coerceIn(start, plain.length)
        selectSearchMatchRange(match, start..end, plain)
    }
    fun recomputeSearchMatches(resetIndex: Boolean) {
        val matches = findNoteSearchMatches(blocks, searchQuery)
        searchMatches = matches
        currentMatchIndex = when {
            matches.isEmpty() -> 0
            resetIndex -> 0
            currentMatchIndex >= matches.size -> 0
            else -> currentMatchIndex
        }
    }
    fun moveSearchMatch(delta: Int) {
        if (searchMatches.isEmpty()) return
        currentMatchIndex = (currentMatchIndex + delta + searchMatches.size) % searchMatches.size
        showSearchMatch(searchMatches[currentMatchIndex])
    }
    fun showReplacementSelection(match: NoteSearchMatch) {
        val plain = searchMatchPlain(match) ?: return
        val cursor = (match.range.first + replaceQuery.length).coerceIn(0, plain.length)
        selectSearchMatchRange(match, cursor..cursor, plain)
    }
    fun refreshActiveShadowAfterReplaceAll() {
        val block = blocks.getOrNull(toolbarActiveBlockIndex) ?: return
        if (block.type == BlockType.TABLE) {
            activeSelection = 0..0
            return
        }
        if (activeField == TextFieldSlot.SUMMARY && block.type == BlockType.COLLAPSIBLE) {
            activeSelection = 0..0
            return
        }
        val plain = RichTextConverter.segmentsToPlainText(block.ensureSegments())
        contentValue = EditorContentValue(text = plain, selection = TextRange(0))
        activeSelection = 0..0
    }
    fun replaceCurrentMatch() {
        val match = searchMatches.getOrNull(currentMatchIndex) ?: return
        val newBlocks = replaceNoteSearchMatch(blocks, match, replaceQuery)
        if (newBlocks == blocks) return
        blocks = newBlocks
        saveBlocksToHistory()
        focusSearchMatchBlock(match)
        showReplacementSelection(match)
        recomputeSearchMatches(resetIndex = false)
    }
    fun replaceAllMatches() {
        if (searchMatches.isEmpty()) return
        val newBlocks = replaceAllNoteSearchMatches(blocks, searchMatches, replaceQuery)
        if (newBlocks == blocks) return
        blocks = newBlocks
        saveBlocksToHistory()
        refreshActiveShadowAfterReplaceAll()
        recomputeSearchMatches(resetIndex = true)
    }
    LaunchedEffect(searchQuery) {
        recomputeSearchMatches(resetIndex = true)
        if (searchQuery.isNotEmpty()) searchMatches.firstOrNull()?.let(::showSearchMatch)
    }
    LaunchedEffect(blocks) {
        if (searchQuery.isEmpty()) {
            if (searchMatches.isNotEmpty()) searchMatches = emptyList()
            currentMatchIndex = 0
        } else {
            recomputeSearchMatches(resetIndex = false)
        }
    }

    @Composable
    fun NoteEditorToolbar(toolbarModifier: Modifier = Modifier, inTopBar: Boolean = false) {
        if (inTopBar) {
                                EditorToolbarContent(
                                    modifier = toolbarModifier,
                                activeTextStyles = activeTextStyles,
                                mixedTextStyles = mixedTextStyles,
                                isSpeaking = isSpeaking,
                                aiEnabled = aiEnabled,
                                canUndo = historyIndex > 0 || textUndoController.canUndo,
                                canRedo = historyIndex < history.lastIndex || textUndoController.canRedo,
                                onUndo = {
                                    if (!textUndoController.undo()) {
                                        syncActiveBlock()
                                        if (historyIndex > 0) {
                                            historyIndex--
                                            val prevBlocks = history[historyIndex]
                                            blocks = prevBlocks
                                            val idx = toolbarActiveBlockIndex.coerceIn(0, (blocks.size - 1).coerceAtLeast(0))
                                            toolbarActiveBlockIndex = idx
                                            val segs = blocks.getOrNull(idx)?.ensureSegments() ?: emptyList<com.example.data.model.TextSegment>()
                                            val text = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                            contentValue = EditorContentValue(text = text, selection = TextRange(text.length))
                                            activeSelection = text.length..text.length
                                        }
                                    }
                                },
                                onRedo = {
                                    if (!textUndoController.redo()) {
                                        syncActiveBlock()
                                        if (historyIndex < history.lastIndex) {
                                            historyIndex++
                                            val nextBlocks = history[historyIndex]
                                            blocks = nextBlocks
                                            val idx = toolbarActiveBlockIndex.coerceIn(0, (blocks.size - 1).coerceAtLeast(0))
                                            toolbarActiveBlockIndex = idx
                                            val segs = blocks.getOrNull(idx)?.ensureSegments() ?: emptyList<com.example.data.model.TextSegment>()
                                            val text = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                            contentValue = EditorContentValue(text = text, selection = TextRange(text.length))
                                            activeSelection = text.length..text.length
                                        }
                                    }
                                },
                                onToggleTag = { applyTag(it) },
                                decreaseIndent = decreaseIndent,
                                pasteFromClipboard = pasteFromClipboard,
                                insertCurrentDate = insertCurrentDate,
                                applyTagWithVal = { tag, value -> applyTagWithVal(tag, value) },
                                onClearFormatting = {
                                    pendingTypingStyle = null
                                    val segs = activeSegments()
                                    if (segs.isNotEmpty()) {
                                        val plain = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                        val selStart = activeSelection.first.coerceIn(0, plain.length)
                                        val selEnd = activeSelection.last.coerceIn(0, plain.length).coerceAtLeast(selStart)
                                        val start = if (selStart == selEnd) 0 else selStart
                                        val end = if (selStart == selEnd) plain.length else selEnd
                                        val newSegs = com.example.util.RichTextConverter.applySpanStyle(segs, start, end) {
                                            it.copy(
                                                bold = false, italic = false, underline = false, strikethrough = false,
                                                code = false, colorHex = null, bgColorHex = null,
                                                fontFamily = null, fontSizeSp = null,
                                                baseline = com.example.data.model.TextBaseline.NORMAL
                                            )
                                        }
                                        commitSegmentsWithSelection(newSegs, selStart)
                                    }
                                },
                                onOpenMoreFormatting = { showMoreFormattingSheet = true },
                                onOpenPalette = { showPaletteSheet = true },
                                onTtsToggle = {
                                    when {
                                        isSpeaking -> {
                                            tts?.stop()
                                            ttsPaused = true
                                            isSpeaking = false
                                        }
                                        ttsPaused -> {
                                            speakTts(ttsParts, ttsPartIndex.coerceIn(0, (ttsParts.size - 1).coerceAtLeast(0)))
                                        }
                                        else -> {
                                            val sel = activeSelection
                                            val parts = if (sel.first != sel.last) {
                                                val plain = com.example.util.RichTextConverter.segmentsToPlainText(activeSegments())
                                                listOf(
                                                    plain.substring(
                                                        sel.first.coerceIn(0, plain.length),
                                                        sel.last.coerceIn(sel.first, plain.length)
                                                    )
                                                )
                                            } else {
                                                com.example.util.buildTtsChunks(title, blocks)
                                            }
                                            val clean = parts.map { it.trim() }.filter { it.isNotBlank() }
                                            if (clean.isEmpty()) {
                                                Toast.makeText(context, context.getString(R.string.nothing_to_read), Toast.LENGTH_SHORT).show()
                                            } else {
                                                ttsParts = clean
                                                ttsPartIndex = 0
                                                ttsPaused = false
                                                speakTts(clean, 0)
                                            }
                                        }
                                    }
                                },
                                onOpenDrawing = {
                                    insertDrawingBlock()
                                },
                                onOpenAttachments = { showVoiceFileSheet = true },
                                onOpenAi = { openAiAssistant() },
                                onToggleKeyboard = {
                                    if (isKeyboardVisible) {
                                        keyboardController?.hide()
                                    } else {
                                        editorFocusRequester.requestFocus()
                                    }
                                },
                                onOpenbgFontColor = { showTextBgColorSheet = true },
                                onOpenInlineLink = {
                                    val cursor = toolbarActiveCursorOffset.coerceIn(0, toolbarParseResult.text.length)
                                    val urlAtCursor = toolbarParseResult.text.getStringAnnotations("URL", cursor, cursor).firstOrNull()?.item
                                    if (urlAtCursor != null) {
                                        clickedUrlAddress = urlAtCursor
                                        clickedUrlAbsoluteOffset = cursor
                                        urlEditRange = null
                                        showUrlDialog = true
                                    } else {
                                        inlineLinkMode = true
                                        pageLinkTargetBlockIndex = -1
                                        showNoteLinkPicker = true
                                    }
                                },
                                onOpenEquation = { showEquationDialog = true },
                                onOpenSearch = { isSearchVisible = true },
                                onOpenFontSizeSheet = { showFontSizeSheet = true },
                                onConvertBlock = {
                                    convertBlockMode = true
                                    showMoreFormattingSheet = true
                                },
                                onDeleteBlock = {
                                    val deletedBlock = blocks.getOrNull(toolbarActiveBlockIndex)
                                    deleteActiveBlock()
                                    if (deletedBlock?.isLegacyDrawing == true) {
                                        attachments = attachments.filterNot { it.type == "drawing" && it.path == deletedBlock.content }
                                    }
                                },
                                onMoveBlockUp = { moveActiveBlockUp() },
                                onMoveBlockDown = { moveActiveBlockDown() }
                            )
        } else {
                                EditorToolbarContainer(
                                    modifier = toolbarModifier,
                                activeTextStyles = activeTextStyles,
                                mixedTextStyles = mixedTextStyles,
                                isSpeaking = isSpeaking,
                                aiEnabled = aiEnabled,
                                canUndo = historyIndex > 0 || textUndoController.canUndo,
                                canRedo = historyIndex < history.lastIndex || textUndoController.canRedo,
                                onUndo = {
                                    if (!textUndoController.undo()) {
                                        syncActiveBlock()
                                        if (historyIndex > 0) {
                                            historyIndex--
                                            val prevBlocks = history[historyIndex]
                                            blocks = prevBlocks
                                            val idx = toolbarActiveBlockIndex.coerceIn(0, (blocks.size - 1).coerceAtLeast(0))
                                            toolbarActiveBlockIndex = idx
                                            val segs = blocks.getOrNull(idx)?.ensureSegments() ?: emptyList<com.example.data.model.TextSegment>()
                                            val text = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                            contentValue = EditorContentValue(text = text, selection = TextRange(text.length))
                                            activeSelection = text.length..text.length
                                        }
                                    }
                                },
                                onRedo = {
                                    if (!textUndoController.redo()) {
                                        syncActiveBlock()
                                        if (historyIndex < history.lastIndex) {
                                            historyIndex++
                                            val nextBlocks = history[historyIndex]
                                            blocks = nextBlocks
                                            val idx = toolbarActiveBlockIndex.coerceIn(0, (blocks.size - 1).coerceAtLeast(0))
                                            toolbarActiveBlockIndex = idx
                                            val segs = blocks.getOrNull(idx)?.ensureSegments() ?: emptyList<com.example.data.model.TextSegment>()
                                            val text = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                            contentValue = EditorContentValue(text = text, selection = TextRange(text.length))
                                            activeSelection = text.length..text.length
                                        }
                                    }
                                },
                                onToggleTag = { applyTag(it) },
                                decreaseIndent = decreaseIndent,
                                pasteFromClipboard = pasteFromClipboard,
                                insertCurrentDate = insertCurrentDate,
                                applyTagWithVal = { tag, value -> applyTagWithVal(tag, value) },
                                onClearFormatting = {
                                    pendingTypingStyle = null
                                    val segs = activeSegments()
                                    if (segs.isNotEmpty()) {
                                        val plain = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                        val selStart = activeSelection.first.coerceIn(0, plain.length)
                                        val selEnd = activeSelection.last.coerceIn(0, plain.length).coerceAtLeast(selStart)
                                        val start = if (selStart == selEnd) 0 else selStart
                                        val end = if (selStart == selEnd) plain.length else selEnd
                                        val newSegs = com.example.util.RichTextConverter.applySpanStyle(segs, start, end) {
                                            it.copy(
                                                bold = false, italic = false, underline = false, strikethrough = false,
                                                code = false, colorHex = null, bgColorHex = null,
                                                fontFamily = null, fontSizeSp = null,
                                                baseline = com.example.data.model.TextBaseline.NORMAL
                                            )
                                        }
                                        commitSegmentsWithSelection(newSegs, selStart)
                                    }
                                },
                                onOpenMoreFormatting = { showMoreFormattingSheet = true },
                                onOpenPalette = { showPaletteSheet = true },
                                onTtsToggle = {
                                    when {
                                        isSpeaking -> {
                                            tts?.stop()
                                            ttsPaused = true
                                            isSpeaking = false
                                        }
                                        ttsPaused -> {
                                            speakTts(ttsParts, ttsPartIndex.coerceIn(0, (ttsParts.size - 1).coerceAtLeast(0)))
                                        }
                                        else -> {
                                            val sel = activeSelection
                                            val parts = if (sel.first != sel.last) {
                                                val plain = com.example.util.RichTextConverter.segmentsToPlainText(activeSegments())
                                                listOf(
                                                    plain.substring(
                                                        sel.first.coerceIn(0, plain.length),
                                                        sel.last.coerceIn(sel.first, plain.length)
                                                    )
                                                )
                                            } else {
                                                com.example.util.buildTtsChunks(title, blocks)
                                            }
                                            val clean = parts.map { it.trim() }.filter { it.isNotBlank() }
                                            if (clean.isEmpty()) {
                                                Toast.makeText(context, context.getString(R.string.nothing_to_read), Toast.LENGTH_SHORT).show()
                                            } else {
                                                ttsParts = clean
                                                ttsPartIndex = 0
                                                ttsPaused = false
                                                speakTts(clean, 0)
                                            }
                                        }
                                    }
                                },
                                onOpenDrawing = {
                                    insertDrawingBlock()
                                },
                                onOpenAttachments = { showVoiceFileSheet = true },
                                onOpenAi = { openAiAssistant() },
                                onToggleKeyboard = {
                                    if (isKeyboardVisible) {
                                        keyboardController?.hide()
                                    } else {
                                        editorFocusRequester.requestFocus()
                                    }
                                },
                                onOpenbgFontColor = { showTextBgColorSheet = true },
                                onOpenInlineLink = {
                                    val cursor = toolbarActiveCursorOffset.coerceIn(0, toolbarParseResult.text.length)
                                    val urlAtCursor = toolbarParseResult.text.getStringAnnotations("URL", cursor, cursor).firstOrNull()?.item
                                    if (urlAtCursor != null) {
                                        clickedUrlAddress = urlAtCursor
                                        clickedUrlAbsoluteOffset = cursor
                                        urlEditRange = null
                                        showUrlDialog = true
                                    } else {
                                        inlineLinkMode = true
                                        pageLinkTargetBlockIndex = -1
                                        showNoteLinkPicker = true
                                    }
                                },
                                onOpenEquation = { showEquationDialog = true },
                                onOpenSearch = { isSearchVisible = true },
                                onOpenFontSizeSheet = { showFontSizeSheet = true },
                                onConvertBlock = {
                                    convertBlockMode = true
                                    showMoreFormattingSheet = true
                                },
                                onDeleteBlock = {
                                    val deletedBlock = blocks.getOrNull(toolbarActiveBlockIndex)
                                    deleteActiveBlock()
                                    if (deletedBlock?.isLegacyDrawing == true) {
                                        attachments = attachments.filterNot { it.type == "drawing" && it.path == deletedBlock.content }
                                    }
                                },
                                onMoveBlockUp = { moveActiveBlockUp() },
                                onMoveBlockDown = { moveActiveBlockDown() }
                            )
        }
    }

    BackHandler(onBack = handleSaveAndExit)

    Row(modifier = Modifier.fillMaxSize()) {
    Scaffold(
      modifier = Modifier
        .weight(1f)
        .statusBarsPadding()
        .navigationBarsPadding(),
        // El Scaffold ya está paddado por las barras del sistema: que innerPadding no sume insets otra vez.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
          Column {
            tabBarContent()
            TopAppBar(
            modifier = Modifier.fluentGlassBar(),
            title = {
              if (isLargeScreen) {
                NoteEditorToolbar(toolbarModifier = Modifier.fillMaxWidth(), inTopBar = true)
              }
            },
            navigationIcon = {
              IconButton(onClick = handleSaveAndExit) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
              }
            },
            actions = {
              IconButton(
                onClick = { showMoreSheet = true },
                modifier = Modifier.testTag("more_note_btn")
              ) {
                Icon(Icons.Default.MoreVert, contentDescription = stringResource(id = R.string.more_options), tint = MaterialTheme.colorScheme.primary)
              }
            }
            )
            SearchReplaceBar(
              isVisible = isSearchVisible,
              searchQuery = searchQuery,
              replaceQuery = replaceQuery,
              matchCount = searchMatches.size,
              currentMatchIndex = currentMatchIndex,
              onSearchChange = { searchQuery = it },
              onReplaceChange = { replaceQuery = it },
              onNextMatch = { moveSearchMatch(1) },
              onPrevMatch = { moveSearchMatch(-1) },
              onReplaceSingle = { replaceCurrentMatch() },
              onReplaceAll = { replaceAllMatches() },
              onClose = {
                isSearchVisible = false
                searchQuery = ""
              },
              searchPlaceholder = stringResource(R.string.search_hint)
            )
          }
        },
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        val isDark = currentThemeIsDark()
        val currentBgColor = if (selectedBgColorId != null && selectedBgColorId != 0) {
            getNoteBackgroundColor(selectedBgColorId!!, isDark)
        } else {
            MaterialTheme.colorScheme.background
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(currentBgColor)
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            selectedBgImagePath?.let { bgPath ->
                AsyncImage(
                    model = bgPath,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.22f
                )
            }


            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                TextField(
                    state = titleState,
                    placeholder = { Text(stringResource(id = R.string.label_title), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    textStyle = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input"),
                    shape = RoundedCornerShape(15.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (selectedNoteTags.isNotEmpty()) {
                    // Horizontal Pill tag tagging selectors
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        allTags.filter { selectedNoteTags.contains(it.name) }.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .background(
                                        color = Color(android.graphics.Color.parseColor(tag.colorHex)).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = Color(android.graphics.Color.parseColor(tag.colorHex)),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        selectedNoteTags = selectedNoteTags - tag.name
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(tag.name, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(id = R.string.cd_remove_tag),
                                        modifier = Modifier.size(12.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                
                Spacer(modifier = Modifier.height(8.dp))

                val meetingBuiltInFormats = listOf(
                    MeetingFormat(MeetingFormats.AUTO, stringResource(R.string.meeting_format_auto), stringResource(R.string.meeting_format_auto_instruction), true),
                    MeetingFormat(MeetingFormats.INTERVIEW, stringResource(R.string.meeting_format_interview), stringResource(R.string.meeting_format_interview_instruction), true),
                    MeetingFormat(MeetingFormats.CLIENT_CALL, stringResource(R.string.meeting_format_client_call), stringResource(R.string.meeting_format_client_call_instruction), true),
                    MeetingFormat(MeetingFormats.STANDUP, stringResource(R.string.meeting_format_standup), stringResource(R.string.meeting_format_standup_instruction), true)
                )
                val meetingFormats = MeetingFormats.merge(
                    meetingBuiltInFormats,
                    meetingFormatEntries.map { entry ->
                        val note = allNotes.find { it.note.id == entry.noteId }
                        val fallback = meetingBuiltInFormats.firstOrNull { it.id == entry.id }
                        MeetingFormat(
                            id = entry.id,
                            name = note?.title?.takeIf { it.isNotBlank() } ?: entry.name.ifBlank { fallback?.name.orEmpty() },
                            instruction = formatInstruction(note?.content.orEmpty(), note?.title.orEmpty()).takeIf { it.isNotBlank() } ?: fallback?.instruction.orEmpty(),
                            builtIn = fallback != null
                        )
                    }
                )
                val meetingDefaultId = MeetingFormats.effectiveDefault(meetingFormats, meetingDefaultFormatId)
                val formatNoteId = draftWriteId(noteId, draftWrite.state)
                val isMeetingFormatNote = formatNoteId != 0 && meetingFormatEntries.any { it.noteId == formatNoteId }

                fun openMeetingFormat(format: MeetingFormat) {
                    scope.launch {
                        val target = openMeetingFormatNote(format, meetingFormatStore, context, allNotes,
                            updateNote = { targetNote, repaired -> saveOtherNote(targetNote, repaired) }) { title, body ->
                            viewModel.saveNoteAndGetId(0, title, body, isEncrypted, listOf(MeetingTags.FORMAT))
                        } ?: return@launch
                        meetingFormatEntries = meetingFormatStore.entries()
                        onNavigateToNote(target)
                    }
                }

                fun addMeetingFormat() {
                    scope.launch {
                        val name = context.getString(R.string.meeting_custom_format_name)
                        val target = createCustomMeetingFormatNote(meetingFormatStore, context, name) { title, body ->
                            viewModel.saveNoteAndGetId(0, title, body, isEncrypted, listOf(MeetingTags.FORMAT))
                        } ?: return@launch
                        meetingFormatEntries = meetingFormatStore.entries()
                        onNavigateToNote(target)
                    }
                }

                val meetingFormatUi = MeetingFormatUi(
                    formats = meetingFormats,
                    defaultId = meetingDefaultId,
                    onSetDefault = { id ->
                        meetingDefaultFormatId = id
                        meetingFormatStore.saveDefaultFormatId(id)
                    },
                    onOpen = { format -> openMeetingFormat(format) },
                    onAdd = { addMeetingFormat() }
                )

                val meetingDefaultTitle = stringResource(R.string.meeting_default_title)

                suspend fun createMeetingNote(meeting: MeetingNote): Int? {
                    val owner = DataBlock(BlockType.MEETING, meta = MeetingLink.ownerMeta(meeting))
                    val newId = viewModel.saveNoteAndGetId(
                        id = 0,
                        title = meeting.title.ifBlank { meetingDefaultTitle },
                        content = DataBlock.serialize(listOf(owner)),
                        isEncrypted = isEncrypted,
                        tagsList = listOf(MeetingTags.MEETING)
                    )
                    return newId.takeIf { it != 0 }
                }

                fun updateMeetingNote(noteId: Int, meeting: MeetingNote) {
                    val target = allNotes.find { it.note.id == noteId } ?: return
                    val content = MeetingNoteContent.update(target.content, meeting) ?: return
                    saveOtherNote(target, content, title = meeting.title.ifBlank { target.title })
                }

                val meetingNotesHost = MeetingNotesHost(
                    read = { id ->
                        allNotes.find { it.note.id == id }?.let { MeetingNoteContent.meetingIn(it.content) }
                    },
                    exists = { id -> allNotes.any { it.note.id == id } },
                    update = { id, meeting -> updateMeetingNote(id, meeting) },
                    create = { meeting -> createMeetingNote(meeting) }
                )

                if (isMeetingFormatNote) {
                    Surface(
                        shape = groupedCardShape(0, 1),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.meeting_format_note_notice),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    BlockEditor(
                        blocks = blocks,
                        onBlocksChange = { newBlocks ->
                            val removedDrawingPaths = blocks
                                .filter { it.isLegacyDrawing }
                                .mapNotNull { it.content }
                                .filter { path -> newBlocks.none { it.isLegacyDrawing && it.content == path } }
                            if (removedDrawingPaths.isNotEmpty()) {
                                attachments = attachments.filterNot { it.type == "drawing" && it.path in removedDrawingPaths }
                            }
                            val newIdx = toolbarActiveBlockIndex.coerceIn(0, (newBlocks.size - 1).coerceAtLeast(0))
                            blocks = newBlocks
                            toolbarActiveBlockIndex = newIdx
                            // La celda de una tabla es dueña de su selección: pisarla aquí con la
                            // sombra del bloque dejaría la barra apuntando a 0..0 tras cada tecla.
                            if (blocks.getOrNull(newIdx)?.type != BlockType.TABLE) {
                                val segs = blocks.getOrNull(newIdx)?.ensureSegments() ?: emptyList<com.example.data.model.TextSegment>()
                                val blockText = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                contentValue = EditorContentValue(text = blockText, selection = TextRange(blockText.length))
                                activeSelection = blockText.length..blockText.length
                            }
                            saveBlocksToHistory()
                        },
                        activeBlockIndex = toolbarActiveBlockIndex,
                        onActiveBlockChange = { switchActiveBlock(it) },
                        attachments = attachments,
                        noteId = noteId,
                        creationMode = creationMode,
                        onNavigateToMediaViewer = onNavigateToMediaViewer,
                        onNavigateToDrawing = onNavigateToDrawing,
                        onNavigateToNote = onNavigateToNote,
                        noteTitleById = { id -> allNotes.find { it.note.id == id }?.title ?: "" },
                        onMoveBlockTo = { index ->
                            moveBlockIndex = index
                            showMoveBlockPicker = true
                        },
                        onDeleteBlockWithUndo = { index ->
                            scope.deleteBlockWithUndo(
                                blocks = { blocks },
                                onBlocksChange = { blocks = it },
                                index = index,
                                message = context.getString(R.string.meeting_deleted),
                                actionLabel = context.getString(R.string.meeting_undo),
                                snackbarHostState = snackbarHostState,
                                onChanged = {
                                    saveBlocksToHistory()
                                    toolbarActiveBlockIndex = toolbarActiveBlockIndex
                                        .coerceIn(0, (blocks.size - 1).coerceAtLeast(0))
                                }
                            )
                        },
                        onMeetingSpeakConsent = { text -> speakConsent(text) },
                        onMeetingSummarize = { prompt -> aiViewModel.summarizeMeeting(prompt) },
                        meetingFormatUi = meetingFormatUi,
                        meetingNotesHost = meetingNotesHost,
                        noteTitle = title,
                        onShowMessage = { message, actionLabel, action ->
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = message,
                                    actionLabel = actionLabel,
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) action?.invoke()
                            }
                        },
                        onConvertTo = { _ ->
                            convertBlockMode = true
                            showMoreFormattingSheet = true
                        },
                        onEditPageLink = { idx ->
                            pageLinkTargetBlockIndex = idx
                            showNoteLinkPicker = true
                        },
                        onConvertToMention = { idx ->
                            val block = blocks.getOrNull(idx)
                            if (block != null && block.type == BlockType.BOOKMARK) {
                                val url = block.content
                                val title = block.meta["title"]?.takeIf { it.isNotBlank() } ?: url
                                val newBlocks = blocks.toMutableList()
                                newBlocks[idx] = DataBlock(
                                    type = BlockType.TEXT,
                                    content = "",
                                    richTextJson = com.example.data.model.TextSegment.serialize(
                                        listOf(com.example.data.model.TextSegment(text = title, linkUrl = url))
                                    )
                                )
                                blocks = newBlocks
                                saveBlocksToHistory()
                            }
                        },
                        onEditImage = { idx ->
                            imageDialogMode = idx
                            showInsertImageDialog = true
                        },
                        onEditVideo = { idx ->
                            videoDialogMode = idx
                            showInsertVideoDialog = true
                        },
                        onEditAudio = { idx ->
                            audioDialogMode = idx
                            showVoiceFileSheet = true
                        },
                        onEditFile = { idx ->
                            fileDialogMode = idx
                            showFileSourceDialog = true
                        },
                        onEditBookmark = { idx ->
                            bookmarkDialogMode = idx
                            val existing = blocks.getOrNull(idx)
                            bookmarkUrlInput = existing?.content ?: ""
                            showBookmarkUrlDialog = true
                        },
                        onRefreshBookmark = { idx ->
                            blocks.getOrNull(idx)?.let { refreshBookmarkMeta(idx, it.content) }
                        },
                        bookmarkFetchingIndexes = fetchingBookmarkIndices.value,
                        onOpenFile = { path, _ ->
                            fileOperations.openExternalFile(path)
                        },
                        onUrlClicked = handleUrlClick,
                        pendingTagInsert = pendingTagInsert,
                        pendingInsert = pendingInsert,
                        pendingSelection = pendingSelection,
                        pendingTypingStyle = pendingTypingStyle,
                        onActiveCursorChange = { toolbarActiveCursorOffset = it },
                        onActiveSelectionChange = { activeSelection = it },
                        onDragActiveChange = { dragging ->
                            editorInteractionState.dragging.value = dragging
                            if (dragging) {
                                // Un arrastre empieza cerrando toda selección viva (spec 073b).
                                pendingSelection.value = PendingTextSelectionState()
                                activeSelection = IntRange.EMPTY
                                contentValue = contentValue.copy(selection = TextRange(contentValue.selection.end))
                            }
                        },
                        onActiveFieldChange = { activeField = it },
                        onActiveTableCellChange = { activeTableCell = it },
                        bottomContentPadding = if (!isLargeScreen && isKeyboardVisible) ToolbarOverlaySpace else 0.dp,
                        onParseResult = { toolbarParseResult = it },
                        onEquationClicked = { blockIndex, latex, range ->
                            equationInput = latex
                            equationEditTarget = blockIndex to range.first
                            showEquationDialog = true
                        },
                        pendingFocusBlockIndex = pendingFocusBlockIndex,
                        onFocusHandled = { pendingFocusBlockIndex = -1 },
                        scrollToBlockIndex = scrollToBlockIndex,
                        onScrollToBlockHandled = { scrollToBlockIndex = -1 },
                        textUndoController = textUndoController,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (showSlashMenu) {
                        Box(modifier = Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = 4.dp)) {
                            SlashCommandMenu(
                                filter = slashFilter,
                                onSelect = { cmd -> handleBlockCommand(cmd) },
                                onDismiss = { showSlashMenu = false }
                            )
                        }
                }
                    }

                // Insert Image Dialog
                InsertMediaDialog(
                    show = showInsertImageDialog,
                    onDismiss = {
                        showInsertImageDialog = false
                        imageDialogMode = -1
                        isImageLinkExpanded = false
                    },
                    titleResId = R.string.dialog_insert_image_title,
                    mediaType = "image",
                    galleryMime = "image/*",
                    cameraIcon = Icons.Default.PhotoCamera,
                    linkExpanded = isImageLinkExpanded,
                    onLinkExpandedChange = { isImageLinkExpanded = it },
                    inputUrl = imageInputUrl,
                    onInputUrlChange = { imageInputUrl = it },
                    onGalleryClick = {
                        insertGalleryLauncher.launch("image/*")
                        showInsertImageDialog = false
                        isImageLinkExpanded = false
                    },
                    onCameraClick = {
                        checkCameraPermissionAndLaunch("image")
                        showInsertImageDialog = false
                        isImageLinkExpanded = false
                    },
                    onInsertLink = { url ->
                        if (url.isNotBlank()) applyImageSelection(url)
                        imageInputUrl = ""
                        showInsertImageDialog = false
                        imageDialogMode = -1
                        isImageLinkExpanded = false
                    }
                )

                // Insert Video Dialog
                InsertMediaDialog(
                    show = showInsertVideoDialog,
                    onDismiss = {
                        showInsertVideoDialog = false
                        isVideoLinkExpanded = false
                    },
                    titleResId = R.string.dialog_insert_video_title,
                    mediaType = "video",
                    galleryMime = "video/*",
                    cameraIcon = Icons.Default.Videocam,
                    linkExpanded = isVideoLinkExpanded,
                    onLinkExpandedChange = { isVideoLinkExpanded = it },
                    inputUrl = videoInputUrl,
                    onInputUrlChange = { videoInputUrl = it },
                    onGalleryClick = {
                        insertVideoGalleryLauncher.launch("video/*")
                        showInsertVideoDialog = false
                        isVideoLinkExpanded = false
                    },
                    onCameraClick = {
                        checkCameraPermissionAndLaunch("video")
                        showInsertVideoDialog = false
                        isVideoLinkExpanded = false
                    },
                    onInsertLink = { url ->
                        if (url.isNotBlank()) applyVideoSelection(url)
                        videoInputUrl = ""
                        showInsertVideoDialog = false
                        isVideoLinkExpanded = false
                    }
                )
                
                // Insert URL Dialog
                if (showInsertUrlDialog) {
                    InsertUrlDialog(
                        address = urlInputAddress,
                        text = urlInputText,
                        onAddressChange = { urlInputAddress = it },
                        onTextChange = { urlInputText = it },
                        onConfirm = { address, display ->
                            val segs = activeSegments()
                            val editRange = urlEditRange
                            if (segs.isEmpty()) {
                                pendingInsert.value = "<url=$address>$display</url>"
                            } else {
                                val plain = com.example.util.RichTextConverter.segmentsToPlainText(segs)
                                val selStart = editRange?.first
                                    ?: activeSelection.first.coerceIn(0, plain.length)
                                val selEnd = editRange?.let { it.last + 1 }
                                    ?: activeSelection.last.coerceIn(0, plain.length).coerceAtLeast(selStart)
                                val insert = listOf(
                                    com.example.data.model.TextSegment(text = display, linkUrl = address)
                                )
                                val newSegs = com.example.util.RichTextConverter.insertSegments(segs, selStart, selEnd, insert)
                                commitSegmentsWithSelection(newSegs, selStart + display.length)
                            }
                        },
                        // Confirmar y cancelar hacen **lo mismo** al cerrar: limpiar los campos.
                        // Tocar fuera, en cambio, solo cierra y los deja puestos: es lo que había.
                        onCerrar = {
                            urlInputAddress = ""
                            urlInputText = ""
                            urlEditRange = null
                            showInsertUrlDialog = false
                        },
                        onDismissRequest = { showInsertUrlDialog = false }
                    )
                }
                
                // Insert Bookmark Dialog
                if (showBookmarkUrlDialog) {
                    InsertBookmarkDialog(
                        url = bookmarkUrlInput,
                        onUrlChange = { bookmarkUrlInput = it },
                        // Se entrega la URL **antes** de cerrar y de vaciar el campo, que es como
                        // estaba: al confirmar, `applyBookmarkUrl` necesita leerla.
                        onConfirm = { url -> applyBookmarkUrl(url) },
                        onCerrar = {
                            bookmarkUrlInput = ""
                            showBookmarkUrlDialog = false
                        },
                        onDismissRequest = { showBookmarkUrlDialog = false }
                    )
                }

                // Insert Table Dialog
                if (showInsertTableDialog) {
                    val tableHeaderCellLabel = stringResource(R.string.table_header_cell)
                    InsertTableDialog(
                        rows = tableRows,
                        columns = tableCols,
                        hasHeader = tableHasHeader,
                        onRowsChange = { tableRows = it },
                        onColumnsChange = { tableCols = it },
                        onHasHeaderChange = { tableHasHeader = it },
                        onConfirm = { filas, columnas, conCabecera ->
                            // La cabecera es la primera fila y solo existe si se ha pedido: antes se
                            // creaba siempre, con cadenas vacías cuando no había cabecera, y quedaba
                            // una fila fantasma que no era de nadie (RF-48).
                            val tableData = TableData(
                                rows = buildTableRows(filas, columnas, conCabecera) {
                                    String.format(tableHeaderCellLabel, it)
                                },
                                showHeader = conCabecera
                            )
                            handleSlashSelect(
                                DataBlock(
                                    type = BlockType.TABLE,
                                    content = "",
                                    meta = mapOf("table" to tableData.toJson())
                                )
                            )
                        },
                        onCerrar = { showInsertTableDialog = false }
                    )
                }

                // URL Click Action Dialog (Open, Copy, Delete)
                if (showUrlDialog) {
                    val clipboard = LocalClipboard.current
                    UrlActionDialog(
                        url = clickedUrlAddress,
                        // Cada acción cierra ella misma: el orden entre cerrar este diálogo y abrir
                        // el otro está en el `onEdit`, y por eso no hay un `onCerrar` compartido.
                        onOpen = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clickedUrlAddress)))
                            } catch (e: Exception) {
                                Toast.makeText(context, context.getString(R.string.toast_cannot_open_url), Toast.LENGTH_SHORT).show()
                            }
                            showUrlDialog = false
                        },
                        onCopy = {
                            scope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("secure_notes", clickedUrlAddress)))
                            }
                            Toast.makeText(context, context.getString(R.string.url_dialog_copy) + ": " + clickedUrlAddress, Toast.LENGTH_SHORT).show()
                            showUrlDialog = false
                        },
                        onEdit = {
                            val segs = activeSegments()
                            val offset = clickedUrlAbsoluteOffset.coerceIn(0,
                                com.example.util.RichTextConverter.segmentsToPlainText(segs).length)
                            val url = findUrlAt(segs, offset)
                            if (url != null) {
                                urlInputAddress = url.segment.linkUrl ?: ""
                                urlInputText = url.segment.text
                                urlEditRange = url.range
                                showUrlDialog = false
                                showInsertUrlDialog = true
                            } else {
                                showUrlDialog = false
                            }
                        },
                        onDelete = {
                            val segs = activeSegments()
                            val offset = clickedUrlAbsoluteOffset.coerceIn(0,
                                com.example.util.RichTextConverter.segmentsToPlainText(segs).length)
                            val url = findUrlAt(segs, offset)
                            if (url != null) {
                                val newSegs = com.example.util.RichTextConverter.replaceTextRange(
                                    segs, url.start, url.start + url.segment.text.length, ""
                                )
                                commitSegmentsWithSelection(newSegs, url.start)
                            }
                            showUrlDialog = false
                        },
                        onCerrar = { showUrlDialog = false }
                    )
                }
                

            }

            if (showTextBgColorSheet) {
                TextBgColorSheet(
                    onDismiss = { showTextBgColorSheet = false },
                    onTextColorSelected = { color -> applyTagWithVal("color", color) },
                    onBgColorSelected = { color -> applyTagWithVal("bg", color) }
                )
            }

            if (showFontSizeSheet) {
                FontSizeSheet(
                    onDismiss = { showFontSizeSheet = false },
                    onFontSelected = { font -> applyTagWithVal("font", font) },
                    onSizeSelected = { size -> applyTagWithVal("size", size) }
                )
            }

            

        if (showMoreFormattingSheet) {
            val textToTableAvailable = convertBlockMode &&
                blocks.getOrNull(toolbarActiveBlockIndex)
                    ?.takeIf { it.contentIsText }
                    ?.let { textToTable(it.ensureSegments()) != null } == true
            fun handleBlockSelect(cmd: BlockCommand) {
                if (convertBlockMode) {
                    convertBlockMode = false
                    if (cmd.action == BlockAction.TEXT_TO_TABLE) {
                        convertActiveTextToTable()
                        return
                    }
                    cmd.blockType?.let { type ->
                        val oldBlock = blocks.getOrNull(toolbarActiveBlockIndex)
                        convertActiveBlock(type, cmd.meta)
                        if (oldBlock?.isLegacyDrawing == true && type != BlockType.DRAWING) {
                            attachments = attachments.filterNot { it.type == "drawing" && it.path == oldBlock.content }
                        }
                        return
                    }
                }
                handleBlockCommand(cmd)
            }

            MoreFormattingSheet(
                convertBlockMode = convertBlockMode,
                textToTableAvailable = textToTableAvailable,
                onDismiss = {
                    convertBlockMode = false
                    showMoreFormattingSheet = false
                },
                onCommandSelected = { cmd ->
                    handleBlockSelect(cmd)
                    showMoreFormattingSheet = false
                }
            )
        }

            // La barra de formato flota sobre el contenido (spec 082): centrada abajo, sin reservar
            // altura; el `imePadding()` del Box la mantiene justo encima del teclado.
            FloatingToolbarSlot(visible = !isLargeScreen && isKeyboardVisible) {
                NoteEditorToolbar(inTopBar = false)
            }
        }

        // Palette Bottom Sheet
        if (showPaletteSheet) {
            NoteEditorPaletteSheet(
                selectedColorId = selectedBgColorId,
                onColorSelected = { selectedBgColorId = it },
                backgroundImagePath = selectedBgImagePath,
                onPickImage = { imagePickerLauncher.launch("image/*") },
                onClearImage = { selectedBgImagePath = null },
                isDark = isDark,
                onDismiss = { showPaletteSheet = false }
            )
        }

        EditorMoreOptions(
            show = showMoreSheet,
            viewModel = viewModel,
            noteId = noteId,
            originalNote = originalNote,
            title = title,
            content = content,
            isEncrypted = isEncrypted,
            isPinned = isPinned,
            isFavorite = isFavorite,
            isArchived = isArchived,
            isPasswordSet = isPasswordSet,
            onEncryptionChange = { isEncrypted = it },
            onPinChange = { isPinned = it },
            onFavoriteChange = { isFavorite = it },
            onArchiveChange = { isArchived = it },
            onDeleted = {
                showMoreSheet = false
                onBack()
            },
            onDismiss = { showMoreSheet = false },
            onOpenPalette = { showPaletteSheet = true },
            onUseWithAi = {
                showMoreSheet = false
                showUseWithAiSheet = true
            }
        )

        if (showUseWithAiSheet) {
            UseWithAiSheet(
                onUseAsAgentInstructions = {
                    showUseWithAiSheet = false
                    val prompt = noteAsInstructions(title, content)
                    when {
                        prompt.isBlank() -> scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.use_with_ai_empty))
                        }
                        aiViewModel.systemPrompt.value.isNotBlank() && aiViewModel.systemPrompt.value != prompt -> {
                            pendingAgentPrompt = prompt
                        }
                        else -> {
                            aiViewModel.setSystemPrompt(prompt)
                            scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.use_with_ai_agent_done))
                            }
                        }
                    }
                },
                onUseAsMeetingInstructions = {
                    showUseWithAiSheet = false
                    if (!hasContentToSave()) {
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.use_with_ai_empty))
                        }
                    } else {
                        if (MeetingTags.FORMAT !in selectedNoteTags) {
                            selectedNoteTags = selectedNoteTags + MeetingTags.FORMAT
                        }
                        persistNote(contentForSave(), onWritten = { rowId ->
                            if (rowId > 0) {
                                val existing = meetingFormatStore.entries()
                                val already = existing.any { it.noteId == rowId }
                                val entry = meetingFormatEntryForNote(
                                    entries = existing,
                                    noteId = rowId,
                                    title = title,
                                    fallbackName = context.getString(R.string.meeting_custom_format_name),
                                    now = System.currentTimeMillis()
                                )
                                if (entry != null && !already) meetingFormatStore.putEntry(entry)
                                meetingFormatEntries = meetingFormatStore.entries()
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(
                                            if (already) R.string.use_with_ai_meeting_already
                                            else R.string.use_with_ai_meeting_done
                                        )
                                    )
                                }
                            }
                        })
                    }
                },
                onDismiss = { showUseWithAiSheet = false }
            )
        }

        pendingAgentPrompt?.let { prompt ->
            AlertDialog(
                onDismissRequest = { pendingAgentPrompt = null },
                title = { Text(stringResource(R.string.use_with_ai_agent_confirm_title)) },
                text = { Text(stringResource(R.string.use_with_ai_agent_confirm_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        pendingAgentPrompt = null
                        aiViewModel.setSystemPrompt(prompt)
                        scope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.use_with_ai_agent_done))
                        }
                    }) {
                        Text(stringResource(R.string.use_with_ai_agent_replace))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingAgentPrompt = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }

        if (showFileSourceDialog) {
            FileSourceDialog(
                onSharedStorage = {
                    showFileSourceDialog = false
                    filePickerLauncher.launch("*/*")
                },
                onInternalStorage = {
                    showFileSourceDialog = false
                    showInternalFilePicker = true
                },
                onDismiss = { showFileSourceDialog = false }
            )
        }

        if (showInternalFilePicker) {
            val appContext = LocalContext.current.applicationContext
            val store = remember(appContext) { MarkupEditor.fileStore(appContext) }
            val filesFlow = remember(store) { store.files }
            val codeFiles by filesFlow.collectAsStateWithLifecycle(initialValue = emptyList<CodeFile>())
            val localFiles = remember(codeFiles, store) {
                codeFiles.filter { store.localPathOf(it) != null }
            }
            InternalFilePickerSheet(
                files = localFiles,
                onFileSelected = { file ->
                    val path = store.localPathOf(file)
                    if (path != null) {
                        fileOperations.attachExistingFile(path, file.name)
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.toast_file_select_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    showInternalFilePicker = false
                },
                onDismiss = { showInternalFilePicker = false }
            )
        }

        // Voice and File Attachment Bottom Sheet
        //
        // El `if` NO se mueve dentro de la hoja (decisión 7 del plan): sus `remember` —el grabador,
        // el reproductor, el archivo grabado— se descartan con la hoja, y si el hijo se
        // autocondicionara por su cuenta una grabación seguiría viva con la hoja cerrada.
        if (showVoiceFileSheet) {
            NoteEditorVoiceFileSheet(
                noteId = noteId,
                onInsertImage = {
                    showVoiceFileSheet = false
                    imageDialogMode = -1
                    showInsertImageDialog = true
                },
                onInsertVideo = {
                    showVoiceFileSheet = false
                    videoDialogMode = -1
                    showInsertVideoDialog = true
                },
                onPickFile = {
                    showVoiceFileSheet = false
                    fileDialogMode = -1
                    showFileSourceDialog = true
                },
                onAttachRecording = { path ->
                    applyAudioSelection(path)
                    scope.launch {
                        persistNote(contentForSave())
                    }
                    showVoiceFileSheet = false
                },
                onDismiss = {
                    showVoiceFileSheet = false
                    audioDialogMode = -1
                }
            )
        }

        if (showNoteLinkPicker) {
            PageLinkNotePickerSheet(
                notes = allNotes,
                currentNoteId = noteId,
                onDismiss = {
                    showNoteLinkPicker = false
                    inlineLinkMode = false
                },
                onNoteSelected = { linkedId ->
                    if (inlineLinkMode) {
                        val segs = activeSegments()
                        val selStart = activeSelection.first.coerceIn(0, com.example.util.RichTextConverter.segmentsToPlainText(segs).length)
                        val selEnd = activeSelection.last.coerceIn(0, com.example.util.RichTextConverter.segmentsToPlainText(segs).length).coerceAtLeast(selStart)
                        if (selStart != selEnd && segs.isNotEmpty()) {
                            val selected = com.example.util.RichTextConverter.segmentsToPlainText(segs).substring(selStart, selEnd)
                            val insert = listOf(com.example.data.model.TextSegment(text = selected.ifBlank { linkedId.toString() }, linkUrl = "note://$linkedId"))
                            val newSegs = com.example.util.RichTextConverter.insertSegments(segs, selStart, selEnd, insert)
                            commitSegmentsWithSelection(newSegs, selStart + insert.sumOf { it.text.length })
                        } else {
                            val title = allNotes.find { it.note.id == linkedId }?.title ?: linkedId.toString()
                            pendingInsert.value = "<url=note://$linkedId>$title</url>"
                        }
                        showNoteLinkPicker = false
                        inlineLinkMode = false
                    } else {
                        val target = pageLinkTargetBlockIndex
                        if (target in blocks.indices) {
                            val newBlocks = blocks.toMutableList()
                            newBlocks[target] = newBlocks[target].copy(meta = mapOf("noteId" to linkedId.toString()))
                            blocks = newBlocks
                            saveBlocksToHistory()
                        } else {
                            handleSlashSelect(DataBlock(type = BlockType.PAGE_LINK, content = "", meta = mapOf("noteId" to linkedId.toString())))
                        }
                        showNoteLinkPicker = false
                    }
                }
            )
        }

        if (showMoveBlockPicker) {
            PageLinkNotePickerSheet(
                notes = allNotes,
                currentNoteId = noteId,
                onDismiss = {
                    showMoveBlockPicker = false
                    moveBlockIndex = -1
                },
                onNoteSelected = { targetId ->
                    val idx = moveBlockIndex
                    showMoveBlockPicker = false
                    moveBlockIndex = -1
                    if (idx >= 0) {
                        val movedBlock = moveBlockToAnotherNote(idx, targetId)
                        if (movedBlock?.isLegacyDrawing == true) {
                            attachments = attachments.filterNot { it.type == "drawing" && it.path == movedBlock.content }
                        }
                    }
                }
            )
        }

        if (showEquationDialog) {
            EquationDialog(
                latex = equationInput,
                isEdit = equationEditTarget != null,
                onLatexChange = { equationInput = it },
                onConfirm = { latex ->
                    val target = equationEditTarget
                    if (target != null) applyEquationEdit(target.first, target.second, latex)
                    else pendingInsert.value = "<eq>$latex</eq>"
                },
                onCerrar = {
                    equationInput = ""
                    equationEditTarget = null
                    showEquationDialog = false
                }
            )
        }

    }

    // ── Level 4: Asistente IA anclado a la derecha (spec 050) ──────────
    if (showDockedAssistant) {
        NoteEditorDockedAiPanel(
            aiViewModel = aiViewModel,
            chatHistoryViewModel = chatHistoryViewModel,
            noteId = noteId,
            selectedText = selectedRangeText(contentValue.text, aiSelectionStart, aiSelectionEnd),
            onClose = { showDockedAssistant = false },
            onInsert = { text -> aiViewModel.requestInsert(text) },
        )
    }

    }
}

private fun normalizeBookmarkUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    if (Uri.parse(trimmed).host != null) return "https://$trimmed"
    return trimmed
}
