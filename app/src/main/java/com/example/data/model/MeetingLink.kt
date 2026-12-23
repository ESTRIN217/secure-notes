package com.example.data.model

/** Etiquetas que la app pone a las notas que crea el Anotador (spec 080). */
object MeetingTags {
    const val MEETING = "Reunión"
    const val FORMAT = "Formato"

    /** Las que gestiona la app; el resto de etiquetas son del usuario. */
    val all = listOf(MEETING, FORMAT)

    /**
     * Color del chip cuando la etiqueta todavía no está en la tabla `tags`.
     *
     * Se guarda aquí y no en la tabla porque la app no debe escribir etiquetas que el usuario
     * no creó: en cuanto él las cree (o edite), manda su color.
     */
    fun defaultColor(name: String): String = when (name) {
        MEETING -> "#26A69A"
        FORMAT -> "#AB47BC"
        else -> "#7E57C2"
    }
}

/**
 * Enlace entre un bloque Anotador incrustado y su nota (spec 080, enmienda 080b).
 *
 * La nota es la fuente de verdad: el bloque incrustado guarda el id y una copia de
 * recuperación, y el bloque *dueño* dentro de la nota es el que escribe la reunión.
 * Las decisiones son puras para probarlas sin Android.
 */
object MeetingLink {
    const val OWNER_KEY = "meetingOwner"
    const val LINKED_NOTE_ID_KEY = "linkedNoteId"
    const val CACHE_KEY = "meetingCache"

    /** El bloque vive dentro de la nota de la reunión y es su dueño. */
    fun isOwner(meta: Map<String, String>): Boolean = meta[OWNER_KEY] == "true"

    fun linkedNoteId(meta: Map<String, String>): Int? =
        meta[LINKED_NOTE_ID_KEY]?.toIntOrNull()?.takeIf { it > 0 }

    /** Última copia conocida, para avisar y recrear la nota si se borra de la lista. */
    fun cached(meta: Map<String, String>): MeetingNote = MeetingNote.fromJson(meta[CACHE_KEY])

    fun ownerMeta(meeting: MeetingNote): Map<String, String> = mapOf(
        OWNER_KEY to "true",
        MeetingNote.META_KEY to meeting.serialize()
    )

    fun withCache(meta: Map<String, String>, meeting: MeetingNote): Map<String, String> =
        meta + (CACHE_KEY to meeting.serialize())

    fun withLinkedNote(meta: Map<String, String>, noteId: Int): Map<String, String> =
        meta + (LINKED_NOTE_ID_KEY to noteId.toString())
}
