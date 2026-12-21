package com.example.data.meeting

/**
 * Qué puede hacer hoy el motor de voz del Anotador (spec 080, RF-904).
 *
 * La subida de audio solo se ofrece cuando hay un modelo local de voz a texto capaz de
 * transcribir un fichero. Mientras no exista, la fila no se pinta: no se finge una transcripción.
 * Cuando el modelo se incorpore, este es el único sitio que debe cambiar.
 */
object MeetingCapabilities {
    const val canTranscribeFiles: Boolean = false
}
