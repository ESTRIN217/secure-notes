package com.example.ui.meeting

import com.example.data.model.MeetingNote

/**
 * Acceso a las notas enlazadas de las reuniones (spec 080, enmienda 080b).
 *
 * La nota es la fuente de verdad; el bloque no toca la base de datos. La pantalla del
 * editor entrega estas funciones porque es quien tiene el ViewModel y la sesión de descifrado.
 */
data class MeetingNotesHost(
    /** Reunión guardada en la nota, o `null` si la nota no existe. */
    val read: (Int) -> MeetingNote? = { null },
    val exists: (Int) -> Boolean = { false },
    /** Guarda la reunión en su nota conservando los campos de esa nota. */
    val update: suspend (Int, MeetingNote) -> Unit = { _, _ -> },
    /** Crea la nota de la reunión y devuelve su id, o `null` si falla. */
    val create: suspend (MeetingNote) -> Int? = { null }
)
