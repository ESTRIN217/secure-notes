package com.example.ui.meeting

import android.Manifest
import android.content.ClipData
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.meeting.MeetingCapabilities
import com.example.data.meeting.MeetingSpeechError
import com.example.data.meeting.MeetingSpeechTranscriber
import com.example.data.meeting.meetingSpeechError
import com.example.data.meeting.parseSpeechError
import com.example.data.meeting.speechErrorCode
import com.example.data.model.DataBlock
import com.example.data.model.MeetingFormats
import com.example.data.model.MeetingLink
import com.example.data.model.MeetingNote
import com.example.data.model.MeetingPhase
import com.example.data.model.MeetingStage
import com.example.data.model.RelativeDay
import com.example.data.model.formatElapsed
import com.example.data.model.formatTimestamp
import com.example.data.model.meetingStages
import com.example.data.model.relativeDay
import com.example.data.model.summaryPrompt
import com.example.ui.markdown.markdownColors
import com.estrin217.tema.components.groupedCardShape
import com.example.util.CachedDateFormatters
import com.estrin217.markdown.MarkdownEngine
import com.estrin217.markdown.MarkdownText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/** Vistas del anotador: resumen IA, notas manuales y transcripción con tiempos. */
enum class MeetingView { SUMMARY, NOTES, TRANSCRIPT }

/** Margen para que llegue el último resultado del reconocedor antes de resumir. */
private const val STOP_GRACE_MS = 700L

/** Cuántos segmentos se ven en el bloque sin expandir. */
private const val COMPACT_SEGMENTS = 6

/**
 * Bloque Anotador de reuniones (spec 080).
 *
 * La lógica de la reunión vive en [MeetingNote] (pura); este composable pinta el estado y lanza
 * eventos. La transcripción usa [MeetingSpeechTranscriber] y el resumen se pide por
 * [summarize], que lo ejecuta el ViewModel de IA, nunca esta pantalla.
 */
@Composable
fun MeetingNoteBlock(
    block: DataBlock,
    noteId: Int,
    formatUi: MeetingFormatUi,
    meetingNotesHost: MeetingNotesHost,
    speakConsent: (String) -> Unit,
    summarize: suspend (prompt: String) -> Result<String>,
    onUpdate: (DataBlock) -> Unit,
    onDelete: () -> Unit,
    onMoveTo: () -> Unit,
    onShowMessage: (String, String?, (() -> Unit)?) -> Unit,
    onNavigateToNote: (Int) -> Unit = {},
    /** Título de la nota en la que se está editando; en la página de la reunión manda sobre el del bloque. */
    noteTitle: String = "",
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = groupedCardShape(0, 1)
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val defaultTitle = stringResource(R.string.meeting_default_title)
    val consentMessage = stringResource(R.string.meeting_consent_message)

    val isOwner = MeetingLink.isOwner(block.meta)
    var linkedId by remember(block.id) { mutableStateOf(MeetingLink.linkedNoteId(block.meta)) }
    val linkedMeeting = linkedId?.let { id -> meetingNotesHost.read(id) }
    val linkedExists = linkedId?.let { id -> meetingNotesHost.exists(id) } ?: true
    val initialMeeting = if (isOwner) {
        MeetingNote.fromJson(block.meta[MeetingNote.META_KEY])
    } else {
        linkedMeeting ?: MeetingLink.cached(block.meta)
    }

    var meeting by remember(block.id) { mutableStateOf(initialMeeting.restoredForDisplay().withCleanSummary()) }
    val latestMeeting by rememberUpdatedState(meeting)
    val latestBlock = rememberUpdatedState(block)
    val latestOnUpdate by rememberUpdatedState(onUpdate)
    var lastWrittenRaw by remember(block.id) { mutableStateOf(initialMeeting.serialize()) }

    fun persist(value: MeetingNote) {
        val raw = value.serialize()
        lastWrittenRaw = raw
        meeting = value
        val currentBlock = latestBlock.value
        if (isOwner) {
            latestOnUpdate(currentBlock.copy(meta = currentBlock.meta + (MeetingNote.META_KEY to raw)))
        } else {
            // La copia local solo sirve para recuperar la reunión si se borra la nota.
            latestOnUpdate(currentBlock.copy(meta = MeetingLink.withCache(currentBlock.meta, value)))
            linkedId?.let { id -> scope.launch { meetingNotesHost.update(id, value) } }
        }
    }

    val recreateLinkedNote: () -> Unit = {
        scope.launch {
            val value = latestMeeting.let {
                if (it.createdAt == 0L) it.copy(createdAt = System.currentTimeMillis()) else it
            }
            val newId = meetingNotesHost.create(value)
            if (newId != null) {
                linkedId = newId
                val currentBlock = latestBlock.value
                latestOnUpdate(
                    currentBlock.copy(
                        meta = MeetingLink.withLinkedNote(
                            MeetingLink.withCache(currentBlock.meta, value),
                            newId
                        )
                    )
                )
            }
        }
    }

    // El bloque incrustado nace con su nota: se crea al insertarlo (RF-917 de la 080b).
    LaunchedEffect(block.id) {
        if (!isOwner && linkedId == null) recreateLinkedNote()
    }

    LaunchedEffect(block.id) {
        if (meeting.createdAt == 0L) persist(meeting.copy(createdAt = System.currentTimeMillis()))
    }

    LaunchedEffect(linkedMeeting) {
        val external = linkedMeeting ?: return@LaunchedEffect
        val raw = external.serialize()
        if (!isOwner && raw != lastWrittenRaw && external != meeting) {
            meeting = external.restoredForDisplay()
        }
    }

    val formats = formatUi.formats
    val effectiveDefault = MeetingFormats.effectiveDefault(formats, formatUi.defaultId)
    val activeFormat = MeetingFormats.find(formats, meeting.formatId)
        ?: MeetingFormats.find(formats, effectiveDefault)
    val startedWithoutMeetingMeta = remember(block.id) { MeetingNote.META_KEY !in block.meta }
    LaunchedEffect(block.id) {
        if (startedWithoutMeetingMeta) persist(meeting.copy(formatId = effectiveDefault))
    }

    var view by rememberSaveable { mutableStateOf(MeetingView.SUMMARY) }
    var partial by remember { mutableStateOf("") }
    var rms by remember { mutableFloatStateOf(0f) }
    var showActions by remember { mutableStateOf(false) }
    var showFormats by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var showConsent by remember { mutableStateOf(false) }
    var showEditMenu by remember { mutableStateOf(false) }
    var showNetworkConsent by remember { mutableStateOf(false) }
    var showViewMenu by remember { mutableStateOf(false) }
    var showMissingLink by remember(block.id) { mutableStateOf(false) }
    val linkedForOpen = linkedId

    LaunchedEffect(linkedId, linkedMeeting) {
        if (linkedId == null || linkedMeeting != null) {
            showMissingLink = false
            return@LaunchedEffect
        }
        // La lista tarda un frame en ver la nota recién creada: se espera antes de acusar.
        delay(1_500)
        showMissingLink = true
    }

    val transcriber = remember(context) { MeetingSpeechTranscriber(context) }
    DisposableEffect(transcriber) {
        onDispose { transcriber.release() }
    }

    fun copyToClipboard(text: String, label: String) {
        scope.launch {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text)))
            Toast.makeText(context, context.getString(R.string.meeting_copied), Toast.LENGTH_SHORT).show()
        }
    }

    val generateSummary: (MeetingNote) -> Unit = { note ->
        val transcript = note.transcript.trim()
        if (transcript.isBlank() && note.notes.isBlank()) {
            persist(note.copy(phase = MeetingPhase.ERROR, error = MeetingNote.ERROR_EMPTY_TRANSCRIPT))
        } else {
            val format = MeetingFormats.find(formats, note.formatId) ?: activeFormat
            scope.launch {
                val promptTitle = if (isOwner) noteTitle.ifBlank { note.title } else note.title
                val result = summarize(summaryPrompt(format, promptTitle, note.notes, transcript))
                val current = latestMeeting
                result.fold(
                    onSuccess = { text ->
                        val cleaned = com.example.data.model.summaryFromModel(text)
                        if (cleaned.isBlank()) {
                            persist(current.copy(phase = MeetingPhase.ERROR, error = MeetingNote.ERROR_NO_SUMMARY))
                        } else {
                            val done = current.withSummary(cleaned).copy(phase = MeetingPhase.COMPLETED)
                            persist(if (done.title.isBlank()) done.copy(title = done.autoTitle()) else done)
                        }
                    },
                    onFailure = { error ->
                        Log.w("Meeting", "summary failed", error)
                        persist(
                            current.copy(
                                phase = MeetingPhase.ERROR,
                                error = error.message ?: MeetingNote.ERROR_NO_SUMMARY
                            )
                        )
                    }
                )
            }
        }
    }

    val listen: () -> Unit = {
        val locale = meeting.languageTag
            .takeIf { it.isNotBlank() }
            ?.let { Locale.forLanguageTag(it) }
            ?: Locale.getDefault()
        transcriber.start(
            locale,
            object : MeetingSpeechTranscriber.Listener {
                override fun onPartial(text: String) {
                    partial = text
                }

                override fun onRms(level: Float) {
                    rms = level
                }

                override fun onFinal(text: String) {
                    partial = ""
                    persist(latestMeeting.withTranscriptSegment(text, latestMeeting.elapsedMs))
                }

                override fun onError(errorCode: Int) {
                    partial = ""
                    rms = 0f
                    transcriber.stop()
                    persist(
                        latestMeeting.copy(
                            phase = MeetingPhase.ERROR,
                            error = speechErrorCode(meetingSpeechError(errorCode))
                        )
                    )
                }
            }
        )
    }

    val beginCapture: (Boolean) -> Unit = { resume ->
        if (!transcriber.isRecognitionAvailable) {
            persist(
                meeting.copy(
                    phase = MeetingPhase.ERROR,
                    error = speechErrorCode(MeetingSpeechError.NOT_AVAILABLE)
                )
            )
        } else {
            if (!resume) meeting = meeting.copy(elapsedMs = 0)
            meeting = meeting.copy(phase = MeetingPhase.RECORDING, error = "")
            partial = ""
            if (!resume && meeting.autoPlayConsent) speakConsent(consentMessage)
            listen()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, context.getString(R.string.meeting_error_permission), Toast.LENGTH_SHORT).show()
        } else if (!transcriber.isOnDeviceAvailable) {
            showNetworkConsent = true
        } else {
            beginCapture(false)
        }
    }

    val requestStart: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        when {
            !granted -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            !transcriber.isRecognitionAvailable -> persist(
                meeting.copy(
                    phase = MeetingPhase.ERROR,
                    error = speechErrorCode(MeetingSpeechError.NOT_AVAILABLE)
                )
            )
            !transcriber.isOnDeviceAvailable -> showNetworkConsent = true
            else -> beginCapture(false)
        }
    }

    val pauseCapture: () -> Unit = {
        transcriber.stop()
        rms = 0f
        persist(meeting.copy(phase = MeetingPhase.PAUSED))
    }

    val resumeCapture: () -> Unit = {
        persist(meeting.copy(phase = MeetingPhase.RECORDING))
        listen()
    }

    val stopCapture: () -> Unit = {
        transcriber.stop()
        rms = 0f
        partial = ""
        persist(latestMeeting.copy(phase = MeetingPhase.PROCESSING))
        // El reconocedor entrega el último trozo en onResults, asíncrono: se le da un respiro.
        scope.launch {
            delay(STOP_GRACE_MS)
            generateSummary(latestMeeting)
        }
    }

    val regenerateSummary: () -> Unit = {
        persist(meeting.copy(phase = MeetingPhase.PROCESSING))
        generateSummary(meeting)
    }

    val deleteTranscript: () -> Unit = {
        val before = meeting
        persist(meeting.withoutTranscript())
        onShowMessage(
            context.getString(R.string.meeting_transcript_deleted),
            context.getString(R.string.meeting_undo)
        ) { persist(before) }
    }

    LaunchedEffect(meeting.phase) {
        view = when (meeting.phase) {
            MeetingPhase.RECORDING, MeetingPhase.PAUSED -> MeetingView.NOTES
            MeetingPhase.COMPLETED -> if (meeting.summary.isNotBlank()) MeetingView.SUMMARY else MeetingView.TRANSCRIPT
            else -> view
        }
        while (meeting.phase == MeetingPhase.RECORDING) {
            delay(1_000)
            if (meeting.phase == MeetingPhase.RECORDING) {
                meeting = meeting.copy(elapsedMs = meeting.elapsedMs + 1_000)
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val path = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.example.data.meeting.MeetingAudioStore.copyToFiles(context, uri, noteId)
            }
            if (path.isNullOrBlank()) {
                Toast.makeText(context, context.getString(R.string.meeting_upload_error), Toast.LENGTH_SHORT).show()
            } else {
                persist(latestMeeting.withAudioPath(path))
            }
        }
    }

    if (isOwner) {
        MeetingPage(
            modifier = modifier,
            meeting = meeting,
            view = view,
            showViewMenu = showViewMenu,
            onExpandedChange = { showViewMenu = it },
            onSelectView = { view = it },
            partial = partial,
            rms = rms,
            dateLabel = meetingDateLabel(meeting.createdAt),
            onNotesChange = { persist(meeting.withNotes(it)) },
            onRetry = regenerateSummary,
            onActions = { showActions = true },
            onStart = requestStart,
            onPause = pauseCapture,
            onResume = resumeCapture,
            onStop = stopCapture
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                MeetingHeader(
                    meeting = meeting,
                    defaultTitle = defaultTitle,
                    showEditMenu = showEditMenu,
                    onShowEditMenu = { showEditMenu = it },
                    onTitleChange = { persist(meeting.withTitle(it)) },
                    onCopyContents = {
                        showEditMenu = false
                        copyToClipboard(meeting.contentsText(), "meeting")
                    }
                )
                Spacer(Modifier.height(6.dp))
                MeetingToolbar(
                    meeting = meeting,
                    view = view,
                    showViewMenu = showViewMenu,
                    onExpandedChange = { showViewMenu = it },
                    onSelectView = { view = it },
                    showOpenFull = linkedForOpen != null && linkedExists,
                    onOpenFull = { linkedForOpen?.let { onNavigateToNote(it) } },
                    onActions = { showActions = true },
                    onStart = requestStart,
                    onPause = pauseCapture,
                    onResume = resumeCapture,
                    onStop = stopCapture
                )
                Spacer(Modifier.height(8.dp))
                if (showMissingLink) {
                    MeetingLinkWarning(onRecreate = recreateLinkedNote)
                    Spacer(Modifier.height(8.dp))
                }
                MeetingBody(
                    meeting = meeting,
                    view = view,
                    partial = partial,
                    rms = rms,
                    onNotesChange = { persist(meeting.withNotes(it)) },
                    onRetry = regenerateSummary,
                    expanded = false
                )
                if (meeting.phase != MeetingPhase.PROCESSING) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    MeetingFooter(
                        meeting = meeting,
                        formatName = activeFormat?.name ?: stringResource(R.string.meeting_format_auto),
                        consentNotice = stringResource(R.string.meeting_consent_notice),
                        onFormat = { showFormats = true },
                        onSpeak = { speakConsent(consentMessage) },
                        onCopy = { copyToClipboard(consentMessage, "consent") }
                    )
                }
            }
        }
    }

    if (showActions) {
        MeetingActionsSheet(
            meeting = meeting,
            formatName = activeFormat?.name.orEmpty(),
            languageLabel = languageLabel(meeting.languageTag),
            canUploadAudio = MeetingCapabilities.canTranscribeFiles,
            onUploadAudio = {
                showActions = false
                audioPicker.launch(arrayOf("audio/*"))
            },
            onResumeTranscription = {
                showActions = false
                beginCapture(true)
            },
            onRegenerateSummary = {
                showActions = false
                regenerateSummary()
            },
            onDeleteTranscript = {
                showActions = false
                deleteTranscript()
            },
            onLanguage = { showActions = false; showLanguage = true },
            onFormat = { showActions = false; showFormats = true },
            onConsent = { showActions = false; showConsent = true },
            onMoveTo = { showActions = false; onMoveTo() },
            onDelete = { showActions = false; onDelete() },
            onDismiss = { showActions = false }
        )
    }

    if (showFormats) {
        MeetingFormatSheet(
            formatUi = formatUi,
            selectedId = activeFormat?.id.orEmpty(),
            onSelect = { id ->
                persist(meeting.withFormat(id))
                showFormats = false
            },
            onDismiss = { showFormats = false }
        )
    }

    if (showLanguage) {
        MeetingLanguageSheet(
            currentTag = meeting.languageTag,
            onSelect = { tag ->
                persist(meeting.withLanguage(tag))
                showLanguage = false
            },
            onDismiss = { showLanguage = false }
        )
    }

    if (showConsent) {
        MeetingConsentSheet(
            autoPlay = meeting.autoPlayConsent,
            onToggleAutoPlay = { persist(meeting.toggledConsentAutoPlay()) },
            onPlayMessage = { speakConsent(consentMessage) },
            onDismiss = { showConsent = false }
        )
    }

    if (showNetworkConsent) {
        AlertDialog(
            onDismissRequest = { showNetworkConsent = false },
            title = { Text(stringResource(R.string.meeting_network_title)) },
            text = { Text(stringResource(R.string.meeting_network_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showNetworkConsent = false
                    beginCapture(false)
                }) { Text(stringResource(R.string.meeting_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showNetworkConsent = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

}

@Composable
private fun MeetingPage(
    modifier: Modifier,
    meeting: MeetingNote,
    view: MeetingView,
    showViewMenu: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectView: (MeetingView) -> Unit,
    partial: String,
    rms: Float,
    dateLabel: String,
    onNotesChange: (String) -> Unit,
    onRetry: () -> Unit,
    onActions: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        MeetingDateProperty(dateLabel)
        Spacer(Modifier.height(10.dp))
        MeetingToolbar(
            meeting = meeting,
            view = view,
            showViewMenu = showViewMenu,
            onExpandedChange = onExpandedChange,
            onSelectView = onSelectView,
            showOpenFull = false,
            onOpenFull = {},
            onActions = onActions,
            onStart = onStart,
            onPause = onPause,
            onResume = onResume,
            onStop = onStop
        )
        Spacer(Modifier.height(10.dp))
        MeetingBody(
            meeting = meeting,
            view = view,
            partial = partial,
            rms = rms,
            onNotesChange = onNotesChange,
            onRetry = onRetry,
            expanded = true
        )
    }
}

@Composable
private fun MeetingToolbar(
    meeting: MeetingNote,
    view: MeetingView,
    showViewMenu: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectView: (MeetingView) -> Unit,
    showOpenFull: Boolean,
    onOpenFull: () -> Unit,
    onActions: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        MeetingViewSelector(
            view = view,
            expanded = showViewMenu,
            onExpandedChange = onExpandedChange,
            onSelect = onSelectView
        )
        Spacer(Modifier.weight(1f))
        if (showOpenFull) {
            IconButton(onClick = onOpenFull) {
                Icon(
                    Icons.Default.OpenInFull,
                    contentDescription = stringResource(R.string.cd_meeting_fullscreen),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onActions) {
            Icon(
                Icons.Default.Tune,
                contentDescription = stringResource(R.string.cd_meeting_actions),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        MeetingPhaseActions(
            meeting = meeting,
            onStart = onStart,
            onPause = onPause,
            onResume = onResume,
            onStop = onStop
        )
    }
}

@Composable
private fun MeetingDateProperty(dateLabel: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = stringResource(R.string.meeting_date_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun meetingDateLabel(createdAt: Long): String {
    if (createdAt <= 0L) return stringResource(R.string.meeting_date_today)
    return when (relativeDay(createdAt, System.currentTimeMillis())) {
        RelativeDay.TODAY -> stringResource(R.string.meeting_date_today)
        RelativeDay.YESTERDAY -> stringResource(R.string.meeting_date_yesterday)
        RelativeDay.OTHER -> CachedDateFormatters.noteDate(createdAt)
    }
}

@Composable
private fun MeetingHeader(
    meeting: MeetingNote,
    defaultTitle: String,
    showEditMenu: Boolean,
    onShowEditMenu: (Boolean) -> Unit,
    onTitleChange: (String) -> Unit,
    onCopyContents: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MeetingField(
            value = meeting.title,
            onValueChange = onTitleChange,
            placeholder = defaultTitle,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { onShowEditMenu(true) }) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = stringResource(R.string.cd_meeting_edit_menu),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            DropdownMenu(expanded = showEditMenu, onDismissRequest = { onShowEditMenu(false) }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.meeting_copy_contents)) },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                    onClick = onCopyContents
                )
            }
        }
    }
}

@Composable
private fun MeetingPhaseActions(
    meeting: MeetingNote,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    when (meeting.phase) {
        MeetingPhase.RECORDING -> {
            IconButton(onClick = onPause) {
                Icon(
                    Icons.Default.Pause,
                    contentDescription = stringResource(R.string.cd_meeting_pause),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onStop) {
                Icon(
                    Icons.Default.Stop,
                    contentDescription = stringResource(R.string.cd_meeting_stop),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
        MeetingPhase.PAUSED -> {
            IconButton(onClick = onResume) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.cd_meeting_resume),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onStop) {
                Icon(
                    Icons.Default.Stop,
                    contentDescription = stringResource(R.string.cd_meeting_stop),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
        MeetingPhase.PROCESSING -> CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            strokeWidth = 2.dp
        )
        else -> FilledTonalButton(onClick = onStart) {
            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.meeting_start),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MeetingViewSelector(
    view: MeetingView,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (MeetingView) -> Unit
) {
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onExpandedChange(true) }
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = meetingViewLabel(view),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            MeetingView.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(meetingViewLabel(option)) },
                    leadingIcon = if (option == view) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else null,
                    onClick = {
                        onSelect(option)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}

@Composable
private fun meetingViewLabel(view: MeetingView): String = when (view) {
    MeetingView.SUMMARY -> stringResource(R.string.meeting_summary_tab)
    MeetingView.NOTES -> stringResource(R.string.meeting_view_notes)
    MeetingView.TRANSCRIPT -> stringResource(R.string.meeting_transcript_tab)
}

@Composable
private fun MeetingBody(
    meeting: MeetingNote,
    view: MeetingView,
    partial: String,
    rms: Float,
    onNotesChange: (String) -> Unit,
    onRetry: () -> Unit,
    expanded: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (meeting.phase) {
            MeetingPhase.RECORDING, MeetingPhase.PAUSED -> {
                RecordingStrip(meeting, rms)
                if (partial.isNotBlank()) {
                    Text(
                        text = partial,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                MeetingViewContent(meeting, view, partial, expanded, onNotesChange)
            }
            MeetingPhase.PROCESSING -> MeetingStagesChecklist(meeting)
            MeetingPhase.IDLE -> {
                Text(
                    text = stringResource(R.string.meeting_helper),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (meeting.hasContent || view == MeetingView.NOTES) {
                    MeetingViewContent(meeting, view, partial, expanded, onNotesChange)
                }
            }
            MeetingPhase.ERROR -> {
                if (meeting.transcript.isBlank() && meeting.summary.isBlank()) {
                    Text(
                        text = stringResource(R.string.meeting_error_empty_capture),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    MeetingErrorCard(
                        message = meetingErrorLabel(meeting.error),
                        canRetry = meeting.transcript.isNotBlank(),
                        onRetry = onRetry
                    )
                    MeetingViewContent(meeting, view, partial, expanded, onNotesChange)
                }
            }
            MeetingPhase.COMPLETED -> MeetingViewContent(meeting, view, partial, expanded, onNotesChange)
        }
    }
}

@Composable
private fun RecordingStrip(meeting: MeetingNote, rms: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MeetingEqualizer(
            level = rms,
            active = meeting.phase == MeetingPhase.RECORDING,
            modifier = Modifier
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = formatElapsed(meeting.elapsedMs),
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Monospace
        )
        if (meeting.phase == MeetingPhase.PAUSED) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.meeting_paused),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MeetingEqualizer(level: Float, active: Boolean, modifier: Modifier = Modifier) {
    val factors = listOf(0.55f, 0.9f, 0.7f, 1f, 0.6f)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        factors.forEach { factor ->
            val height = if (active) (4f + level * 24f * factor).coerceAtLeast(4f) else 4f
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(height.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.outline
                    )
            )
        }
    }
}

@Composable
private fun MeetingStagesChecklist(meeting: MeetingNote) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        meetingStages(meeting.phase, hasAudio = meeting.audioPath.isNotBlank()).forEach { (stage, state) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (state) {
                    com.example.data.model.MeetingStageState.DONE -> Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    com.example.data.model.MeetingStageState.ACTIVE -> CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 1.5.dp
                    )
                    com.example.data.model.MeetingStageState.PENDING -> Icon(
                        Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = meetingStageLabel(stage),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state == com.example.data.model.MeetingStageState.PENDING) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

@Composable
private fun meetingStageLabel(stage: MeetingStage): String = when (stage) {
    MeetingStage.LOADING_AUDIO -> stringResource(R.string.meeting_stage_loading_audio)
    MeetingStage.TRANSCRIBING -> stringResource(R.string.meeting_stage_transcribing)
    MeetingStage.SUMMARIZING -> stringResource(R.string.meeting_stage_summarizing)
}

@Composable
private fun MeetingViewContent(
    meeting: MeetingNote,
    view: MeetingView,
    partial: String,
    expanded: Boolean,
    onNotesChange: (String) -> Unit
) {
    when (view) {
        MeetingView.SUMMARY -> {
            val cleanSummary = com.example.data.model.summaryFromModel(meeting.summary)
            if (cleanSummary.isBlank()) {
                Text(
                    text = stringResource(R.string.meeting_summary_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                MarkdownEngine.ProvidesMarkdownEngine(colores = markdownColors()) {
                    MarkdownText(
                        markdown = cleanSummary,
                        color = MaterialTheme.colorScheme.onSurface,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        MeetingView.NOTES -> MeetingField(
            value = meeting.notes,
            onValueChange = onNotesChange,
            placeholder = stringResource(R.string.meeting_notes_empty),
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth()
        )
        MeetingView.TRANSCRIPT -> TranscriptView(meeting, partial, expanded)
    }
}

@Composable
private fun TranscriptView(meeting: MeetingNote, partial: String, expanded: Boolean) {
    Column {
        if (meeting.segments.isEmpty()) {
            Text(
                text = meeting.transcript.ifBlank { stringResource(R.string.meeting_transcript_empty) },
                style = MaterialTheme.typography.bodyMedium,
                color = if (meeting.transcript.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 6,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            val visible = if (expanded) meeting.segments else meeting.segments.takeLast(COMPACT_SEGMENTS)
            if (!expanded && visible.size < meeting.segments.size) {
                Text(
                    text = "…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            visible.forEach { segment ->
                Row(modifier = Modifier.padding(vertical = 2.dp)) {
                    Text(
                        text = formatTimestamp(segment.timeMs),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.widthIn(min = 44.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = segment.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        if (partial.isNotBlank()) {
            Text(
                text = partial,
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MeetingFooter(
    meeting: MeetingNote,
    formatName: String,
    consentNotice: String,
    onFormat: () -> Unit,
    onSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    val showConsent = meeting.phase == MeetingPhase.IDLE ||
        meeting.phase == MeetingPhase.RECORDING ||
        meeting.phase == MeetingPhase.PAUSED
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!showConsent) {
            Text(
                text = stringResource(R.string.meeting_format_label) + " ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = 140.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onFormat)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = formatName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                Icons.Default.ArrowDropDown,
                contentDescription = stringResource(R.string.cd_meeting_format),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        if (showConsent) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = consentNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSpeak, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.cd_meeting_speak),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = stringResource(R.string.cd_meeting_copy),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MeetingErrorCard(message: String, canRetry: Boolean, onRetry: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (canRetry) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.meeting_retry))
                }
            }
        }
    }
}

@Composable
private fun MeetingLinkWarning(onRecreate: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.meeting_linked_deleted),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRecreate) {
                Text(stringResource(R.string.meeting_recreate_note))
            }
        }
    }
}

@Composable
private fun languageLabel(tag: String): String {
    val entry = com.example.ui.settings.LANGUAGE_ENTRIES.firstOrNull { it.locale == tag }
    return if (entry != null) stringResource(entry.labelRes)
    else stringResource(R.string.settings_lang_default)
}

@Composable
private fun meetingErrorLabel(code: String): String {
    parseSpeechError(code)?.let { error ->
        return when (error) {
            MeetingSpeechError.NOT_AVAILABLE, MeetingSpeechError.OTHER ->
                stringResource(R.string.meeting_error_recognizer)
            MeetingSpeechError.PERMISSION -> stringResource(R.string.meeting_error_permission)
            MeetingSpeechError.LANGUAGE -> stringResource(R.string.meeting_error_language)
            MeetingSpeechError.NETWORK -> stringResource(R.string.meeting_error_network)
            MeetingSpeechError.AUDIO -> stringResource(R.string.meeting_error_audio)
        }
    }
    return when (code) {
        MeetingNote.ERROR_NO_SUMMARY -> stringResource(R.string.meeting_error_no_summary)
        MeetingNote.ERROR_EMPTY_TRANSCRIPT -> stringResource(R.string.meeting_error_empty_transcript)
        MeetingNote.ERROR_INTERRUPTED -> stringResource(R.string.meeting_error_interrupted)
        else -> code
    }
}
