package com.example.ui.chat

import com.example.data.ai.FileAttachment

/**
 * Presentación del asistente de IA al pulsar «asistente IA» en el editor (spec 050, RF-405…RF-415;
 * enmienda 050a).
 *
 * **Pura**: sin `android` ni Compose. Reutiliza el corte de ancho de la spec 046
 * (`isLargeScreenWidth`, ≥600 dp = Media+). La selección ya no cambia la superficie: viaja como
 * adjunto al asistente en las dos presentaciones.
 */
enum class EditorAssistantPresentation {
    /** Móvil (<600 dp): navegación a `Screen.AiChat` a pantalla completa. */
    FULLSCREEN_NAV,

    /** Tablet/PC (≥600 dp): asistente compacto anclado a la derecha, sin navegar (RF-405). */
    DOCKED_PANEL
}

/**
 * Decide la superficie del asistente.
 *
 * - `isLargeScreen` = `isLargeScreenWidth(screenWidthDp)` (≥600 dp).
 * - Tablet/PC → [EditorAssistantPresentation.DOCKED_PANEL].
 * - Móvil → [EditorAssistantPresentation.FULLSCREEN_NAV].
 */
fun editorAssistantPresentation(isLargeScreen: Boolean): EditorAssistantPresentation =
    if (isLargeScreen) {
        EditorAssistantPresentation.DOCKED_PANEL
    } else {
        EditorAssistantPresentation.FULLSCREEN_NAV
    }

/** Ancho fijo del panel anclado, en dp (RF-409, RNF-241). */
const val DOCKED_ASSISTANT_WIDTH_DP: Int = 380

/**
 * Texto seleccionado `[start, end)` con límites acotados; "" si la selección está vacía o invertida.
 * Reutiliza el patrón `substring` con `coerceIn` ya usado para las acciones in-place.
 */
fun selectedRangeText(text: String, start: Int, end: Int): String {
    val safeStart = start.coerceIn(0, text.length)
    val safeEnd = end.coerceIn(safeStart, text.length)
    return text.substring(safeStart, safeEnd)
}

/** Fuente del adjunto automático de la nota entera. */
fun noteAttachmentSource(noteId: Int): String = "note:$noteId"

/** Fuente del adjunto automático del texto seleccionado. */
fun selectionAttachmentSource(noteId: Int): String = "note:$noteId:selection"

/**
 * Los adjuntos de contexto del editor: la nota y, si hay selección, el texto seleccionado
 * (enmienda 050a).
 *
 * Reemplaza los dos adjuntos automáticos anteriores de la misma nota para que reabrir el
 * asistente sin selección no deje el texto viejo pegado, y **respeta los adjuntos manuales** del
 * usuario (ficheros con otra fuente).
 */
fun editorContextAttachments(
    existing: List<FileAttachment>,
    noteId: Int,
    title: String,
    content: String,
    selection: String,
    selectionLabel: String
): List<FileAttachment> {
    val noteSource = noteAttachmentSource(noteId)
    val selectionSource = selectionAttachmentSource(noteId)
    val manual = existing.filterNot { it.source == noteSource || it.source == selectionSource }
    val note = FileAttachment(name = title.ifBlank { "note" }, content = content, source = noteSource)
    val selected = selection.takeIf { it.isNotBlank() }?.let {
        FileAttachment(name = selectionLabel, content = it, source = selectionSource)
    }
    return manual + note + listOfNotNull(selected)
}
