package com.example.data.ai

/**
 * Resolución de referencias de nota para `get_note` (spec 051, RF-455). Los modelos pequeños suelen
 * pasar el título («la nota de bienvenida») donde la herramienta pedía un id numérico; resolverlo
 * aquí, en una pieza pura, evita el «invalid id» sin añadir una sexta herramienta. Sin Android.
 */

data class NoteRef(val id: Int, val title: String)

fun findNoteId(reference: Any?, notes: List<NoteRef>): Int? {
    val texto = reference?.toString()?.trim().orEmpty()
    if (texto.isBlank()) return null
    val id = texto.toIntOrNull()
        ?: Regex("^\\[?(\\d+)\\]?").find(texto)?.groupValues?.get(1)?.toIntOrNull()
    if (id != null && notes.any { it.id == id }) return id
    val limpio = texto.replace(
        Regex("\\b(busca|buscar|dame|lee|obt[eé]n|la|el|las|los|nota|de)\\b", RegexOption.IGNORE_CASE),
        " "
    ).replace(Regex("\\s+"), " ").trim()
    return notes.firstOrNull {
        it.title.equals(texto, ignoreCase = true) || it.title.equals(limpio, ignoreCase = true)
    }?.id ?: notes.firstOrNull {
        it.title.contains(texto, ignoreCase = true) ||
            (limpio.isNotBlank() && it.title.contains(limpio, ignoreCase = true))
    }?.id
}
