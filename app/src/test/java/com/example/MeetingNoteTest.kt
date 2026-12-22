package com.example

import com.example.data.model.MAX_PROMPT_TRANSCRIPT_CHARS
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.data.model.MeetingEvent
import com.example.data.model.MeetingFormat
import com.example.data.model.MeetingFormatEntry
import com.example.data.model.MeetingFormats
import com.example.data.model.MeetingLink
import com.example.data.model.MeetingNote
import com.example.data.model.MeetingNoteContent
import com.example.data.model.MeetingPhase
import com.example.data.model.MeetingStage
import com.example.data.model.MeetingStageState
import com.example.data.model.RelativeDay
import com.example.data.model.TranscriptSegment
import com.example.data.meeting.MeetingSpeechError
import com.example.data.meeting.meetingSpeechError
import com.example.data.meeting.parseSpeechError
import com.example.data.meeting.speechErrorCode
import com.example.data.model.clipTranscript
import com.example.data.model.formatElapsed
import com.example.data.model.formatTimestamp
import com.example.data.model.meetingStages
import com.example.data.model.nextMeetingPhase
import com.example.data.model.relativeDay
import com.example.data.model.summaryPrompt
import com.example.data.model.summaryFromModel
import androidx.compose.material3.SnackbarHostState
import com.example.ui.blockHasContent
import com.example.ui.editor.deleteBlockWithUndo
import com.example.util.RichTextConverter
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Spec 080: piezas puras del Anotador de reuniones. JVM puro, sin Robolectric. */
class MeetingNoteTest {

    @Test
    fun `json round trip keeps every field`() {
        val note = MeetingNote(
            title = "Weekly",
            phase = MeetingPhase.COMPLETED,
            transcript = "hola",
            summary = "resumen",
            formatId = MeetingFormats.STANDUP,
            languageTag = "es-ES",
            autoPlayConsent = true,
            elapsedMs = 65_000,
            error = "",
            notes = "nota mía",
            segments = listOf(TranscriptSegment(timeMs = 1_000, text = "hola"))
        )
        assertEquals(note, MeetingNote.fromJson(note.serialize()))
    }

    @Test
    fun `broken json falls back to an empty meeting`() {
        assertEquals(MeetingNote(), MeetingNote.fromJson("{no es json"))
        assertEquals(MeetingNote(), MeetingNote.fromJson(""))
        assertEquals(MeetingNote(), MeetingNote.fromJson(null))
    }

    @Test
    fun `an unknown phase reads as idle`() {
        assertEquals(MeetingPhase.IDLE, MeetingNote.fromJson("""{"phase":"WAT"}""").phase)
    }

    @Test
    fun `a saved recording is not restored as recording`() {
        val saved = MeetingNote(phase = MeetingPhase.RECORDING)
        val restored = MeetingNote.fromJson(saved.serialize()).restoredForDisplay()
        assertEquals(MeetingPhase.IDLE, restored.phase)
    }

    @Test
    fun `a saved recording with text is restored as recoverable error`() {
        val saved = MeetingNote(phase = MeetingPhase.RECORDING, transcript = "algo")
        val restored = MeetingNote.fromJson(saved.serialize()).restoredForDisplay()
        assertEquals(MeetingPhase.ERROR, restored.phase)
        assertEquals(MeetingNote.ERROR_INTERRUPTED, restored.error)
        assertEquals("algo", restored.transcript)
    }

    @Test
    fun `a saved process is restored as an error with its text`() {
        val saved = MeetingNote(phase = MeetingPhase.PROCESSING, transcript = "algo")
        val restored = MeetingNote.fromJson(saved.serialize()).restoredForDisplay()
        assertEquals(MeetingPhase.ERROR, restored.phase)
        assertEquals(MeetingNote.ERROR_INTERRUPTED, restored.error)
        assertEquals("algo", restored.transcript)
    }

    @Test
    fun `the timer is mm ss below an hour and h mm ss above`() {
        assertEquals("00:00", formatElapsed(0))
        assertEquals("01:05", formatElapsed(65_000))
        assertEquals("59:59", formatElapsed(3_599_000))
        assertEquals("1:00:00", formatElapsed(3_600_000))
        assertEquals("2:03:04", formatElapsed(7_384_000))
        assertEquals("00:00", formatElapsed(-5))
    }

    @Test
    fun `the segment timestamp drops the leading zero of minutes`() {
        assertEquals("0:01", formatTimestamp(1_000))
        assertEquals("1:05", formatTimestamp(65_000))
        assertEquals("1:00:00", formatTimestamp(3_600_000))
    }

    @Test
    fun `speech errors keep their reason`() {
        assertEquals(MeetingSpeechError.PERMISSION, meetingSpeechError(9))
        assertEquals(MeetingSpeechError.LANGUAGE, meetingSpeechError(12))
        assertEquals(MeetingSpeechError.LANGUAGE, meetingSpeechError(13))
        assertEquals(MeetingSpeechError.NETWORK, meetingSpeechError(2))
        assertEquals(MeetingSpeechError.NETWORK, meetingSpeechError(4))
        assertEquals(MeetingSpeechError.AUDIO, meetingSpeechError(3))
        assertEquals(MeetingSpeechError.OTHER, meetingSpeechError(5))

        val stored = speechErrorCode(MeetingSpeechError.LANGUAGE)
        assertEquals(MeetingSpeechError.LANGUAGE, parseSpeechError(stored))
        assertEquals(null, parseSpeechError("no-summary"))
        assertEquals(null, parseSpeechError("speech:NOPE"))
    }

    @Test
    fun `the model reasoning never becomes the summary`() {
        assertEquals("hola", summaryFromModel("hola"))
        assertEquals("## Summary\nPuntos", summaryFromModel("## Summary\nPuntos"))
        assertEquals("", summaryFromModel("Thinking Process: bla bla"))
        assertEquals("", summaryFromModel("Thinking: bla\nmás bla"))
        assertEquals("## Summary\nPuntos", summaryFromModel("Thinking Process: bla\nmás\n## Summary\nPuntos"))
        assertEquals("hola", summaryFromModel("Thinking: x\nFinal Answer: hola"))
        assertEquals("hola", summaryFromModel("<|think|>x<|/think|> hola"))
    }

    @Test
    fun `a stored reasoning summary is cleaned before showing it`() {
        assertEquals("", MeetingNote(summary = "Thinking Process: bla").withCleanSummary().summary)
        assertEquals(
            "## Summary\nok",
            MeetingNote(summary = "Thinking Process: bla\n## Summary\nok").withCleanSummary().summary
        )
        assertEquals("hola", MeetingNote(summary = "hola").withCleanSummary().summary)
    }

    @Test
    fun `the relative day tells today, yesterday and the rest apart`() {
        val zone = java.time.ZoneId.of("UTC")
        val now = java.time.Instant.parse("2026-12-22T12:00:00Z").toEpochMilli()
        val yesterday = java.time.Instant.parse("2026-12-21T23:00:00Z").toEpochMilli()
        val older = java.time.Instant.parse("2026-12-01T12:00:00Z").toEpochMilli()
        assertEquals(RelativeDay.TODAY, relativeDay(now - 1_000, now, zone))
        assertEquals(RelativeDay.YESTERDAY, relativeDay(yesterday, now, zone))
        assertEquals(RelativeDay.OTHER, relativeDay(older, now, zone))
        assertEquals(RelativeDay.OTHER, relativeDay(0, now, zone))
    }

    @Test
    fun `the state machine follows the happy path`() {
        var phase = MeetingPhase.IDLE
        phase = nextMeetingPhase(phase, MeetingEvent.START)
        assertEquals(MeetingPhase.RECORDING, phase)
        phase = nextMeetingPhase(phase, MeetingEvent.PAUSE)
        assertEquals(MeetingPhase.PAUSED, phase)
        phase = nextMeetingPhase(phase, MeetingEvent.RESUME)
        assertEquals(MeetingPhase.RECORDING, phase)
        phase = nextMeetingPhase(phase, MeetingEvent.STOP)
        assertEquals(MeetingPhase.PROCESSING, phase)
        phase = nextMeetingPhase(phase, MeetingEvent.PROCESS_OK)
        assertEquals(MeetingPhase.COMPLETED, phase)
    }

    @Test
    fun `a paused meeting can also be stopped`() {
        assertEquals(
            MeetingPhase.PROCESSING,
            nextMeetingPhase(MeetingPhase.PAUSED, MeetingEvent.STOP)
        )
    }

    @Test
    fun `the state machine refuses invalid moves`() {
        assertEquals(
            MeetingPhase.PROCESSING,
            nextMeetingPhase(MeetingPhase.PROCESSING, MeetingEvent.START)
        )
        assertEquals(
            MeetingPhase.IDLE,
            nextMeetingPhase(MeetingPhase.IDLE, MeetingEvent.STOP)
        )
        assertEquals(
            MeetingPhase.ERROR,
            nextMeetingPhase(MeetingPhase.PROCESSING, MeetingEvent.PROCESS_ERROR)
        )
        assertEquals(
            MeetingPhase.PROCESSING,
            nextMeetingPhase(MeetingPhase.ERROR, MeetingEvent.RETRY)
        )
        assertEquals(
            MeetingPhase.IDLE,
            nextMeetingPhase(MeetingPhase.RECORDING, MeetingEvent.CANCEL)
        )
    }

    @Test
    fun `a missing default falls back to auto`() {
        val formats = listOf(MeetingFormat(MeetingFormats.AUTO, "Auto", "x", builtIn = true))
        assertEquals(MeetingFormats.AUTO, MeetingFormats.effectiveDefault(formats, "gone"))
        assertEquals(MeetingFormats.AUTO, MeetingFormats.effectiveDefault(formats, MeetingFormats.AUTO))
    }

    @Test
    fun `merge keeps factory order and lets a custom override win`() {
        val builtIn = listOf(
            MeetingFormat(MeetingFormats.AUTO, "Auto", "", true),
            MeetingFormat(MeetingFormats.STANDUP, "Standup", "", true)
        )
        val custom = listOf(
            MeetingFormat(MeetingFormats.STANDUP, "Duplicado", ""),
            MeetingFormat("custom_1", "Mía", "resume corto")
        )
        val merged = MeetingFormats.merge(builtIn, custom)
        assertEquals(listOf(MeetingFormats.AUTO, MeetingFormats.STANDUP, "custom_1"), merged.map { it.id })
        assertEquals("Duplicado", MeetingFormats.find(merged, MeetingFormats.STANDUP)?.name)
        assertEquals("Mía", MeetingFormats.find(merged, "custom_1")?.name)
    }

    @Test
    fun `format entries survive their json`() {
        val entries = listOf(
            MeetingFormatEntry("interview", noteId = 12, name = "Entrevistas"),
            MeetingFormatEntry("custom_1", noteId = 0, name = "Mía")
        )
        assertEquals(entries, MeetingFormatEntry.listFromJson(MeetingFormatEntry.listToJson(entries)))
        assertEquals(emptyList<MeetingFormatEntry>(), MeetingFormatEntry.listFromJson("roto"))
        assertEquals(emptyList<MeetingFormatEntry>(), MeetingFormatEntry.listFromJson(null))
    }

    @Test
    fun `the prompt carries the instruction, the title and the transcript`() {
        val format = MeetingFormat(MeetingFormats.INTERVIEW, "Entrevista", "Evalúa a cada candidato.")
        val prompt = summaryPrompt(format, "Entrevistas", "Nota mía", "Yo: cuéntame de ti.")
        assertTrue(prompt.contains("Evalúa a cada candidato."))
        assertTrue(prompt.contains("Entrevistas"))
        assertTrue(prompt.contains("Nota mía"))
        assertTrue(prompt.contains("Yo: cuéntame de ti."))
        assertTrue(prompt.contains("same language"))
    }

    @Test
    fun `the prompt skips empty notes`() {
        val prompt = summaryPrompt(null, "", "", "hola")
        assertFalse(prompt.contains("My notes:"))
    }

    @Test
    fun `a huge transcript is clipped for the prompt`() {
        val huge = "a".repeat(MAX_PROMPT_TRANSCRIPT_CHARS + 500)
        val prompt = summaryPrompt(null, "", "", huge)
        assertTrue(prompt.contains("truncated"))
        assertFalse(prompt.contains("a".repeat(MAX_PROMPT_TRANSCRIPT_CHARS + 1)))
    }

    @Test
    fun `segments keep time and text together`() {
        val note = MeetingNote()
            .withTranscriptSegment("hola", 1_000)
            .withTranscriptSegment("adiós", 5_000)
        assertEquals("hola\nadiós", note.transcript)
        assertEquals(
            listOf(TranscriptSegment(1_000, "hola"), TranscriptSegment(5_000, "adiós")),
            note.segments
        )
        assertEquals(note, MeetingNote.fromJson(note.serialize()))
    }

    @Test
    fun `an empty final result is not a segment`() {
        val note = MeetingNote().withTranscriptSegment("   ", 1_000)
        assertTrue(note.segments.isEmpty())
        assertEquals("", note.transcript)
    }

    @Test
    fun `deleting the transcript keeps manual notes and returns to idle`() {
        val note = MeetingNote(
            phase = MeetingPhase.COMPLETED,
            transcript = "texto",
            segments = listOf(TranscriptSegment(1_000, "texto")),
            summary = "resumen",
            notes = "mía",
            title = "Reunión",
            elapsedMs = 3_000
        ).withoutTranscript()
        assertEquals(MeetingPhase.IDLE, note.phase)
        assertEquals("", note.transcript)
        assertEquals("", note.summary)
        assertEquals(emptyList<TranscriptSegment>(), note.segments)
        assertEquals("mía", note.notes)
        assertEquals("Reunión", note.title)
        assertEquals(0, note.elapsedMs)
    }

    @Test
    fun `the auto title comes from the first useful line`() {
        assertEquals("Semana", MeetingNote(summary = "# Semana\nDetalle").autoTitle())
        assertEquals("Hola a todos", MeetingNote(transcript = "Hola a todos.").autoTitle())
        assertEquals("", MeetingNote().autoTitle())
        assertTrue(MeetingNote(summary = "x".repeat(200)).autoTitle().endsWith("…"))
    }

    @Test
    fun `the stages follow the process`() {
        assertEquals(
            listOf(
                MeetingStage.TRANSCRIBING to MeetingStageState.DONE,
                MeetingStage.SUMMARIZING to MeetingStageState.ACTIVE
            ),
            meetingStages(MeetingPhase.PROCESSING, hasAudio = false)
        )
        assertEquals(
            listOf(
                MeetingStage.LOADING_AUDIO to MeetingStageState.DONE,
                MeetingStage.TRANSCRIBING to MeetingStageState.DONE,
                MeetingStage.SUMMARIZING to MeetingStageState.ACTIVE
            ),
            meetingStages(MeetingPhase.PROCESSING, hasAudio = true)
        )
        assertEquals(
            listOf(
                MeetingStage.TRANSCRIBING to MeetingStageState.ACTIVE,
                MeetingStage.SUMMARIZING to MeetingStageState.PENDING
            ),
            meetingStages(MeetingPhase.RECORDING, hasAudio = false)
        )
        assertTrue(
            meetingStages(MeetingPhase.COMPLETED, hasAudio = false)
                .all { it.second == MeetingStageState.DONE }
        )
    }

    @Test
    fun `clip never splits a surrogate pair`() {
        val text = "a" + "\uD83D\uDE00" + "b" // el emoji ocupa dos chars
        assertEquals("a", clipTranscript(text, 2))
        assertEquals(text, clipTranscript(text, 10))
        assertEquals("", clipTranscript(text, 0))
    }

    @Test
    fun `plain text joins title, summary and transcript`() {
        val note = MeetingNote(title = "Reunión", summary = "Resumen", transcript = "Texto")
        assertEquals("Reunión\n\nResumen\n\nTexto", note.plainText())
        assertEquals("Reunión", MeetingNote(title = "Reunión").plainText())
    }

    @Test
    fun `an empty meeting has no content to save`() {
        assertFalse(MeetingNote(title = "Nueva reunión").hasContent)
        assertTrue(MeetingNote(transcript = "algo").hasContent)
        assertTrue(MeetingNote(summary = "algo").hasContent)
    }

    @Test
    fun `the title fallback comes from the caller`() {
        assertEquals("Nueva reunión", MeetingNote().titleOr("Nueva reunión"))
        assertEquals("Mía", MeetingNote(title = "Mía").titleOr("Nueva reunión"))
    }

    @Test
    fun `a meeting block only counts as note content when it has text`() {
        val empty = DataBlock(BlockType.MEETING)
        val withText = DataBlock(
            BlockType.MEETING,
            meta = mapOf(MeetingNote.META_KEY to MeetingNote(transcript = "hola").serialize())
        )
        assertFalse(blockHasContent(empty))
        assertTrue(blockHasContent(withText))
        assertTrue(
            blockHasContent(
                DataBlock(BlockType.MEETING, meta = mapOf(MeetingNote.META_KEY to "{roto"))
            )
        )
    }

    @Test
    fun `the markdown export keeps the meeting text`() {
        val block = DataBlock(
            BlockType.MEETING,
            meta = mapOf(
                MeetingNote.META_KEY to MeetingNote(
                    title = "Weekly",
                    summary = "Resumen",
                    transcript = "Transcripción"
                ).serialize()
            )
        )
        val markdown = RichTextConverter.blocksToMarkdown(listOf(block))
        assertTrue(markdown.contains("Weekly"))
        assertTrue(markdown.contains("Resumen"))
        assertTrue(markdown.contains("Transcripción"))
    }

    @Test
    fun `the meeting link keeps the id and the recovery copy`() {
        val meeting = MeetingNote(title = "R", transcript = "hola")
        val linked = MeetingLink.withLinkedNote(MeetingLink.withCache(emptyMap(), meeting), noteId = 42)
        assertEquals(42, MeetingLink.linkedNoteId(linked))
        assertEquals(meeting, MeetingLink.cached(linked))
        assertFalse(MeetingLink.isOwner(linked))

        val owner = MeetingLink.ownerMeta(meeting)
        assertTrue(MeetingLink.isOwner(owner))
        assertEquals(null, MeetingLink.linkedNoteId(owner))
    }

    @Test
    fun `the meeting is read and written inside its note`() {
        val owner = DataBlock(BlockType.MEETING, meta = MeetingLink.ownerMeta(MeetingNote(title = "uno")))
        val content = DataBlock.serialize(listOf(DataBlock(BlockType.TEXT, content = "x"), owner))
        assertEquals("uno", MeetingNoteContent.meetingIn(content)?.title)

        val updated = MeetingNoteContent.update(content, MeetingNote(title = "dos", transcript = "y"))!!
        assertEquals("dos", MeetingNoteContent.meetingIn(updated)?.title)
        assertEquals("y", MeetingNoteContent.meetingIn(updated)?.transcript)

        val withoutMeeting = DataBlock.serialize(listOf(DataBlock(BlockType.TEXT, content = "x")))
        assertEquals(null, MeetingNoteContent.update(withoutMeeting, MeetingNote()))
        assertEquals(null, MeetingNoteContent.meetingIn(withoutMeeting))
    }

    @Test
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun `deleting a meeting offers undo and restores it in place`() {
        runTest {
            val snackbar = SnackbarHostState()
            var blocks = listOf(
                DataBlock(BlockType.TEXT, content = "uno"),
                DataBlock(BlockType.TEXT, content = "dos")
            )
            val job = launch {
                deleteBlockWithUndo(
                    blocks = { blocks },
                    onBlocksChange = { blocks = it },
                    index = 0,
                    message = "borrado",
                    actionLabel = "deshacer",
                    snackbarHostState = snackbar
                )
            }
            runCurrent()
            assertEquals(1, blocks.size)
            snackbar.currentSnackbarData?.performAction()
            job.join()
            assertEquals(listOf("uno", "dos"), blocks.map { it.content })
        }
    }
}
