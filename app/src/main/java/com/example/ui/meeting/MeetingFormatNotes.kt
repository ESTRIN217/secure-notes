package com.example.ui.meeting

import android.content.Context
import com.example.data.meeting.MeetingFormatStore
import com.example.data.meeting.MeetingFormatTemplates
import com.example.data.meeting.contentWithoutDuplicateTitle
import com.example.data.model.DecryptedNote
import com.example.data.model.MeetingFormat
import com.example.data.model.MeetingFormatEntry

/**
 * Resuelve la nota de un formato y la devuelve abierta, creándola desde su plantilla cuando la
 * nota ya no existe en la lista (spec 080: el formato no se borra de la app, su nota sí puede).
 *
 * [createNote] y [updateNote] son el único acceso a la base de datos: los pone la pantalla, que
 * tiene el ViewModel y la sesión de descifrado. Al abrir una nota de formato ya existente se
 * repara el H1 que repetía su título ([contentWithoutDuplicateTitle]); es idempotente.
 * Devuelve el id de la nota destino o `null` si falló.
 */
suspend fun openMeetingFormatNote(
    format: MeetingFormat,
    store: MeetingFormatStore,
    context: Context,
    notes: List<DecryptedNote>,
    updateNote: (DecryptedNote, String) -> Unit = { _, _ -> },
    createNote: suspend (title: String, content: String) -> Int
): Int? {
    val entry = store.entryFor(format.id)
    val existing = entry?.noteId?.takeIf { id -> notes.any { it.note.id == id } }
    if (existing != null) {
        notes.firstOrNull { it.note.id == existing }?.let { note ->
            contentWithoutDuplicateTitle(note.content, note.title)?.let { repaired ->
                updateNote(note, repaired)
            }
        }
        return existing
    }
    val newId = createNote(format.name, MeetingFormatTemplates.read(context, format.id))
    if (newId == 0) return null
    store.putEntry((entry ?: MeetingFormatEntry(format.id, name = format.name)).copy(noteId = newId))
    return newId
}

/** Crea la nota de un formato personalizado desde la plantilla y registra el formato. */
suspend fun createCustomMeetingFormatNote(
    store: MeetingFormatStore,
    context: Context,
    name: String,
    createNote: suspend (title: String, content: String) -> Int
): Int? {
    val id = "custom_${System.currentTimeMillis()}"
    val newId = createNote(name, MeetingFormatTemplates.read(context, id))
    if (newId == 0) return null
    store.putEntry(MeetingFormatEntry(id = id, noteId = newId, name = name))
    return newId
}
