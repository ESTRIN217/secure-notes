package com.example.data.meeting

import android.speech.SpeechRecognizer

/**
 * Motivo legible de un fallo del reconocedor (spec 080, RF-903).
 *
 * El código de `SpeechRecognizer` se guarda como texto estable (`speech:LANGUAGE`) dentro de la
 * reunión, no como número: el mensaje sobrevive a cambios de versión y se puede traducir.
 */
enum class MeetingSpeechError { NOT_AVAILABLE, PERMISSION, LANGUAGE, NETWORK, AUDIO, OTHER }

fun meetingSpeechError(errorCode: Int): MeetingSpeechError = when (errorCode) {
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> MeetingSpeechError.PERMISSION
    SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
    SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> MeetingSpeechError.LANGUAGE
    SpeechRecognizer.ERROR_NETWORK,
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
    SpeechRecognizer.ERROR_SERVER -> MeetingSpeechError.NETWORK
    SpeechRecognizer.ERROR_AUDIO -> MeetingSpeechError.AUDIO
    else -> MeetingSpeechError.OTHER
}

fun speechErrorCode(error: MeetingSpeechError): String = "speech:$error"

fun parseSpeechError(value: String): MeetingSpeechError? {
    if (!value.startsWith(PREFIX)) return null
    val name = value.removePrefix(PREFIX)
    return MeetingSpeechError.entries.firstOrNull { it.name == name }
}

private const val PREFIX = "speech:"
