package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Fase del Anotador de reuniones (spec 080, RF-863).
 *
 * Las fases de captura y proceso son transitorias: al reabrir la nota se normalizan
 * ([restoredForDisplay]) porque no hay reconocedor vivo detrás de un JSON guardado.
 */
enum class MeetingPhase {
    IDLE,
    RECORDING,
    PAUSED,
    PROCESSING,
    COMPLETED,
    ERROR;

    val canStart: Boolean get() = this != RECORDING && this != PAUSED && this != PROCESSING
    val canStop: Boolean get() = this == RECORDING || this == PAUSED
    val isBusy: Boolean get() = this == RECORDING || this == PAUSED || this == PROCESSING
}

/** Eventos que mueven la máquina de estados de la reunión. */
enum class MeetingEvent { START, PAUSE, RESUME, STOP, PROCESS_OK, PROCESS_ERROR, RETRY, CANCEL }

/** Máquina de estados pura de la reunión; la UI solo la consulta (RF-863, RF-897). */
fun nextMeetingPhase(phase: MeetingPhase, event: MeetingEvent): MeetingPhase = when (event) {
    MeetingEvent.START -> if (phase.canStart) MeetingPhase.RECORDING else phase
    MeetingEvent.PAUSE -> if (phase == MeetingPhase.RECORDING) MeetingPhase.PAUSED else phase
    MeetingEvent.RESUME -> if (phase == MeetingPhase.PAUSED) MeetingPhase.RECORDING else phase
    MeetingEvent.STOP -> if (phase.canStop) MeetingPhase.PROCESSING else phase
    MeetingEvent.PROCESS_OK -> if (phase == MeetingPhase.PROCESSING) MeetingPhase.COMPLETED else phase
    MeetingEvent.PROCESS_ERROR -> if (phase == MeetingPhase.PROCESSING) MeetingPhase.ERROR else phase
    MeetingEvent.RETRY -> if (phase == MeetingPhase.ERROR) MeetingPhase.PROCESSING else phase
    MeetingEvent.CANCEL -> if (phase.isBusy) MeetingPhase.IDLE else phase
}

/** Un tramo final de la transcripción con el tiempo de la reunión en que llegó (RF-899). */
data class TranscriptSegment(
    val timeMs: Long = 0L,
    val text: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("timeMs", timeMs)
        put("text", text)
    }

    companion object {
        fun fromJson(obj: JSONObject): TranscriptSegment = TranscriptSegment(
            timeMs = obj.optLong("timeMs", 0L).coerceAtLeast(0L),
            text = obj.optString("text")
        )

        fun listToJson(segments: List<TranscriptSegment>): String =
            JSONArray(segments.map { it.toJson() }).toString()

        fun listFromJson(raw: String?): List<TranscriptSegment> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { index ->
                    arr.optJSONObject(index)?.let { fromJson(it) }
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}

/** Etapa visible del proceso de una reunión (RF-898). */
enum class MeetingStage { LOADING_AUDIO, TRANSCRIBING, SUMMARIZING }

/** Estado de una etapa en la checklist de proceso. */
enum class MeetingStageState { PENDING, ACTIVE, DONE }

/**
 * Etapas que se pintan en `Processing`/`Completed`, puras y probadas.
 *
 * `Cargando audio` solo tiene sentido cuando hay un audio subido; en vivo no existe.
 */
fun meetingStages(
    phase: MeetingPhase,
    hasAudio: Boolean
): List<Pair<MeetingStage, MeetingStageState>> {
    val stages = buildList {
        if (hasAudio) add(MeetingStage.LOADING_AUDIO)
        add(MeetingStage.TRANSCRIBING)
        add(MeetingStage.SUMMARIZING)
    }
    return stages.mapIndexed { index, stage ->
        val state = when {
            phase == MeetingPhase.COMPLETED -> MeetingStageState.DONE
            phase == MeetingPhase.PROCESSING ->
                if (index == stages.lastIndex) MeetingStageState.ACTIVE else MeetingStageState.DONE
            (phase == MeetingPhase.RECORDING || phase == MeetingPhase.PAUSED) &&
                stage == MeetingStage.TRANSCRIBING -> MeetingStageState.ACTIVE
            else -> MeetingStageState.PENDING
        }
        stage to state
    }
}

/**
 * Formato de resumen (RF-887).
 *
 * Los de fábrica traen [builtIn] = true y su nombre e instrucción se resuelven en la UI desde
 * `strings.xml`; los personalizados guardan el nombre y la instrucción escritos por el usuario.
 */
data class MeetingFormat(
    val id: String,
    val name: String,
    val instruction: String,
    val builtIn: Boolean = false
)

/**
 * Registro de un formato: su id estable y la nota que guarda su instrucción.
 *
 * Un formato no se borra de la app aunque su nota desaparezca de la lista: la entrada queda y,
 * al volver a editar, se recrea la nota desde la plantilla (decisión del usuario, spec 080).
 */
data class MeetingFormatEntry(
    val id: String,
    val noteId: Int = 0,
    val name: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("noteId", noteId)
        put("name", name)
    }

    companion object {
        fun fromJson(obj: JSONObject): MeetingFormatEntry? {
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
            return MeetingFormatEntry(
                id = id,
                noteId = obj.optInt("noteId", 0),
                name = obj.optString("name")
            )
        }

        fun listToJson(entries: List<MeetingFormatEntry>): String =
            JSONArray(entries.map { it.toJson() }).toString()

        fun listFromJson(raw: String?): List<MeetingFormatEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { index ->
                    arr.optJSONObject(index)?.let { fromJson(it) }
                }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
}

/** Catálogo compartido de formatos: ids estables de fábrica y resolución del predeterminado. */
object MeetingFormats {
    const val AUTO = "auto"
    const val INTERVIEW = "interview"
    const val CLIENT_CALL = "client_call"
    const val STANDUP = "standup"

    /** El predeterminado guardado si sigue existiendo; si no, Auto (RF-892). */
    fun effectiveDefault(formats: List<MeetingFormat>, defaultId: String): String =
        if (formats.any { it.id == defaultId }) defaultId else AUTO

    fun find(formats: List<MeetingFormat>, id: String): MeetingFormat? =
        formats.firstOrNull { it.id == id }

    /**
     * Catálogo de fábrica con los personalizados aplicados: un personalizado con el id de uno de
     * fábrica lo **sustituye** (permite editar su instrucción sin perder el hueco), y los ids
     * nuevos se añaden al final.
     */
    fun merge(builtIn: List<MeetingFormat>, custom: List<MeetingFormat>): List<MeetingFormat> {
        val result = builtIn.toMutableList()
        for (format in custom) {
            if (format.id.isBlank()) continue
            val index = result.indexOfFirst { it.id == format.id }
            if (index >= 0) result[index] = format else result.add(format)
        }
        return result
    }
}

/**
 * Contenido de una reunión dentro de su bloque (RF-870).
 *
 * Vive serializado en `meta["meeting"]`; [audioPath] viaja en `content` como en los bloques de
 * medio. Es un `data class` puro: sin `Context`, para poder probarlo en JVM.
 */
data class MeetingNote(
    val title: String = "",
    val phase: MeetingPhase = MeetingPhase.IDLE,
    val transcript: String = "",
    val summary: String = "",
    val formatId: String = MeetingFormats.AUTO,
    /** Etiqueta BCP-47 del idioma de transcripción; vacía = idioma del sistema. */
    val languageTag: String = "",
    val autoPlayConsent: Boolean = false,
    val elapsedMs: Long = 0L,
    val error: String = "",
    /** Audio subido (ruta local); la transcripción de ficheros espera al modelo local (RF-904). */
    val audioPath: String = "",
    /** Notas manuales del usuario; entran al resumen junto a la transcripción. */
    val notes: String = "",
    /** Transcripción por tramos con el tiempo de la reunión. */
    val segments: List<TranscriptSegment> = emptyList(),
    /** Fecha de la reunión (epoch ms); 0 = aún sin fijar. */
    val createdAt: Long = 0L
) {
    val displayTitle: String get() = title

    /** Título para pintar: el del usuario o el marcador que da la UI desde `strings.xml`. */
    fun titleOr(fallback: String): String = title.ifBlank { fallback }

    /** Una reunión sin texto ni resumen todavía no da contenido a la nota. */
    val hasContent: Boolean
        get() = transcript.isNotBlank() || summary.isNotBlank() || notes.isNotBlank()

    fun withTitle(value: String): MeetingNote = copy(title = value)

    fun withFormat(id: String): MeetingNote = copy(formatId = id)

    fun withLanguage(tag: String): MeetingNote = copy(languageTag = tag)

    fun toggledConsentAutoPlay(): MeetingNote = copy(autoPlayConsent = !autoPlayConsent)

    fun withError(message: String): MeetingNote = copy(phase = MeetingPhase.ERROR, error = message)

    fun withTranscript(text: String): MeetingNote = copy(transcript = text)

    fun withNotes(text: String): MeetingNote = copy(notes = text)

    /**
     * Agrega un tramo final del reconocedor: el texto plano y el segmento con su tiempo se
     * escriben juntos para que no puedan desincronizarse.
     */
    fun withTranscriptSegment(text: String, timeMs: Long): MeetingNote {
        val clean = text.trim()
        if (clean.isEmpty()) return this
        val joined = if (transcript.isBlank()) clean else transcript.trimEnd() + "\n" + clean
        return copy(
            transcript = joined,
            segments = segments + TranscriptSegment(timeMs = timeMs.coerceAtLeast(0L), text = clean)
        )
    }

    /** Borra transcripción, resumen y audio; conserva título, notas, formato, idioma y consentimiento. */
    fun withoutTranscript(): MeetingNote = copy(
        transcript = "",
        segments = emptyList(),
        summary = "",
        audioPath = "",
        elapsedMs = 0L,
        error = "",
        phase = MeetingPhase.IDLE
    )

    fun withSummary(text: String): MeetingNote = copy(summary = text, error = "")

    /** Copia con el resumen saneado: nunca se enseña el razonamiento del modelo como resumen. */
    fun withCleanSummary(): MeetingNote =
        if (summary.isBlank()) this else copy(summary = summaryFromModel(summary))

    /** Título corto a partir del resumen (o de la transcripción) para la cabecera. */
    fun autoTitle(): String {
        val source = summary.ifBlank { transcript }
        val line = source.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() } ?: return ""
        val cleaned = line.trimStart('#', '*', '-', '•', ' ').trim().removeSuffix(".")
        return if (cleaned.length <= MAX_AUTO_TITLE) {
            cleaned
        } else {
            cleaned.take(MAX_AUTO_TITLE).trimEnd() + "…"
        }
    }

    fun withAudioPath(path: String): MeetingNote = copy(audioPath = path)

    /** Proyección plana para copiar y para los exportadores (RF-871, RNF-434). */
    fun plainText(): String = buildString {
        append(displayTitle)
        if (summary.isNotBlank()) append("\n\n").append(summary)
        if (notes.isNotBlank()) append("\n\n").append(notes)
        if (transcript.isNotBlank()) append("\n\n").append(transcript)
    }

    /** Lo que copia «Copiar contenidos»: resumen y transcripción, sin el título (RF-871). */
    fun contentsText(): String = listOf(summary, transcript)
        .filter { it.isNotBlank() }
        .joinToString("\n\n")

    /**
     * Una reunión reabierta no puede seguir «grabando», «pausada» ni «procesando» sin motor vivo:
     * vuelve a un estado recuperable conservando lo transcrito (RF-870).
     */
    fun restoredForDisplay(): MeetingNote = when (phase) {
        MeetingPhase.RECORDING, MeetingPhase.PAUSED ->
            if (transcript.isNotBlank() || summary.isNotBlank()) {
                copy(phase = MeetingPhase.ERROR, error = ERROR_INTERRUPTED)
            } else {
                copy(phase = MeetingPhase.IDLE)
            }
        MeetingPhase.PROCESSING -> copy(phase = MeetingPhase.ERROR, error = ERROR_INTERRUPTED)
        else -> this
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("title", title)
        put("phase", phase.name)
        put("transcript", transcript)
        put("summary", summary)
        put("formatId", formatId)
        put("languageTag", languageTag)
        put("autoPlayConsent", autoPlayConsent)
        put("elapsedMs", elapsedMs)
        put("error", error)
        put("audioPath", audioPath)
        put("notes", notes)
        put("segments", JSONArray(segments.map { it.toJson() }))
        put("createdAt", createdAt)
    }

    /** Serializa para `meta["meeting"]`. */
    fun serialize(): String = toJson().toString()

    companion object {
        const val META_KEY = "meeting"
        const val ERROR_INTERRUPTED = "interrupted"
        const val ERROR_NO_SUMMARY = "no-summary"
        const val ERROR_EMPTY_TRANSCRIPT = "empty-transcript"

        fun fromJson(raw: String?): MeetingNote {
            if (raw.isNullOrBlank()) return MeetingNote()
            return try {
                fromJsonObject(JSONObject(raw))
            } catch (e: Exception) {
                MeetingNote()
            }
        }

        /** El JSON guardado no se deja leer: cuenta como contenido para no borrar datos raros. */
        fun isCorrupt(raw: String?): Boolean =
            !raw.isNullOrBlank() && runCatching { JSONObject(raw) }.isFailure

        private fun fromJsonObject(obj: JSONObject): MeetingNote {
            val phase = runCatching { MeetingPhase.valueOf(obj.optString("phase")) }
                .getOrDefault(MeetingPhase.IDLE)
            return MeetingNote(
                title = obj.optString("title"),
                phase = phase,
                transcript = obj.optString("transcript"),
                summary = obj.optString("summary"),
                formatId = obj.optString("formatId").ifBlank { MeetingFormats.AUTO },
                languageTag = obj.optString("languageTag"),
                autoPlayConsent = obj.optBoolean("autoPlayConsent", false),
                elapsedMs = obj.optLong("elapsedMs", 0L).coerceAtLeast(0L),
                error = obj.optString("error"),
                audioPath = obj.optString("audioPath"),
                notes = obj.optString("notes"),
                segments = obj.optJSONArray("segments")?.let { arr ->
                    (0 until arr.length()).mapNotNull { index ->
                        arr.optJSONObject(index)?.let { TranscriptSegment.fromJson(it) }
                    }
                } ?: emptyList(),
                createdAt = obj.optLong("createdAt", 0L).coerceAtLeast(0L)
            )
        }
    }
}

/** Temporizador de la reunión en `mm:ss` y `h:mm:ss` (RF-867). Puro y probado. */
fun formatElapsed(elapsedMs: Long): String {
    val totalSeconds = (elapsedMs.coerceAtLeast(0L)) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}

/** Tiempo de un segmento de transcripción: `m:ss` y `h:mm:ss` a partir de una hora. */
fun formatTimestamp(elapsedMs: Long): String {
    val totalSeconds = elapsedMs.coerceAtLeast(0L) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

/** Prompt del resumen (RF-899): la instrucción del formato manda y el idioma sale del texto. */
fun summaryPrompt(format: MeetingFormat?, title: String, notes: String, transcript: String): String {
    val instruction = format?.instruction?.takeIf { it.isNotBlank() }
        ?: "Summarize this meeting: key points, decisions and action items."
    val clipped = clipTranscript(transcript, MAX_PROMPT_TRANSCRIPT_CHARS)
    return buildString {
        append(instruction.trim())
        if (title.isNotBlank()) append("\n\nMeeting: ").append(title)
        if (notes.isNotBlank()) {
            append("\n\nMy notes:\n").append(clipTranscript(notes, MAX_PROMPT_NOTES_CHARS))
        }
        append("\n\nTranscript:\n").append(clipped)
        append("\n\nWrite the summary in the same language as the transcript.")
        append("\nRespond only with the final summary in Markdown.")
        append(" Do not include your reasoning, analysis or a \"Thinking Process\" section.")
        if (clipped.length < transcript.length) {
            append("\nThe transcript was truncated; summarize what is available.")
        }
    }
}

/** Tope de transcripción que viaja al prompt: el contexto del motor es finito. */
const val MAX_PROMPT_TRANSCRIPT_CHARS = 12_000

/** Tope de las notas manuales dentro del prompt. */
const val MAX_PROMPT_NOTES_CHARS = 4_000

/**
 * Se queda con la respuesta final del modelo, sin su razonamiento (RF-899).
 *
 * Un modelo de razonamiento puede escribir su análisis en el mismo texto que la respuesta.
 * Nunca se enseña ese análisis como resumen: si hay un bloque de pensamiento, solo se conserva
 * lo que venga tras un marcador de respuesta; si no hay marcador, no hay resumen.
 */
fun summaryFromModel(text: String): String {
    val cleaned = text
        .replace(Regex("(?is)<\\|?think\\|?>.*?<\\|?/think\\|?>"), "")
        .trim()
    val thinks = Regex("(?i)\\b(thinking process|razonamiento|thinking)\\b\\s*:").containsMatchIn(cleaned)
    if (!thinks) return cleaned
    val headings = listOf("## Summary", "# Summary", "## Resumen", "# Resumen")
    val labels = listOf("Final Answer:", "Respuesta final:", "Summary:", "Resumen:")
    val candidates = listOfNotNull(
        firstMarker(cleaned, headings)?.let { Triple(it.first, it.second, true) },
        firstMarker(cleaned, labels)?.let { Triple(it.first, it.second, false) }
    )
    val chosen = candidates.minByOrNull { it.first } ?: return ""
    return if (chosen.third) {
        cleaned.substring(chosen.first).trim()
    } else {
        cleaned.substring(chosen.first + chosen.second).trim()
    }
}

private fun firstMarker(text: String, markers: List<String>): Pair<Int, Int>? =
    markers.mapNotNull { marker ->
        text.indexOf(marker, ignoreCase = true)
            .takeIf { it >= 0 }
            ?.let { index -> index to marker.length }
    }.minByOrNull { it.first }

/** Largo máximo del título autogenerado (RF-868). */
const val MAX_AUTO_TITLE = 60

/** Recorta sin partir un par sustituto a mitad. */
fun clipTranscript(transcript: String, maxChars: Int): String {
    if (maxChars <= 0) return ""
    if (transcript.length <= maxChars) return transcript
    var end = maxChars
    if (end > 0 && Character.isHighSurrogate(transcript[end - 1])) end--
    return transcript.substring(0, end)
}

/** Día relativo de una fecha, para la propiedad «Fecha» de la página de la reunión. */
enum class RelativeDay { TODAY, YESTERDAY, OTHER }

fun relativeDay(
    timestampMs: Long,
    nowMs: Long,
    zoneId: java.time.ZoneId = java.time.ZoneId.systemDefault()
): RelativeDay {
    if (timestampMs <= 0) return RelativeDay.OTHER
    val date = java.time.Instant.ofEpochMilli(timestampMs).atZone(zoneId).toLocalDate()
    val today = java.time.Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
    return when (date) {
        today -> RelativeDay.TODAY
        today.minusDays(1) -> RelativeDay.YESTERDAY
        else -> RelativeDay.OTHER
    }
}
