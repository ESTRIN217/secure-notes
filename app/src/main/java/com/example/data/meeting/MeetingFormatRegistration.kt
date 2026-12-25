package com.example.data.meeting

import com.example.data.model.MeetingFormatEntry

/**
 * Entrada de formato que corresponde a una nota (spec 095).
 *
 * Si la nota ya es la instrucción de un formato —de fábrica o personalizado— devuelve esa misma
 * entrada para no duplicarla. Si no, crea una personalizada cuyo nombre es el título de la nota o
 * [fallbackName] cuando está vacío. `now` entra como parámetro para poder probar la función sin
 * depender del reloj; devuelve `null` mientras la nota no tenga fila guardada.
 */
fun meetingFormatEntryForNote(
    entries: List<MeetingFormatEntry>,
    noteId: Int,
    title: String,
    fallbackName: String,
    now: Long
): MeetingFormatEntry? {
    if (noteId <= 0) return null
    entries.firstOrNull { it.noteId == noteId }?.let { return it }
    var id = "custom_$now"
    var suffix = 1
    while (entries.any { it.id == id }) {
        id = "custom_${now}_${suffix++}"
    }
    return MeetingFormatEntry(
        id = id,
        noteId = noteId,
        name = title.trim().ifBlank { fallbackName.trim() }
    )
}
