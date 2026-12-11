package com.example.ui.settings

import com.example.R
import com.example.data.updates.InstallFailure
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/**
 * Spec 049, RF-404. Etiquetas de presentación del updater. El formateador y las plantillas se
 * inyectan: nada de `Context`, `SimpleDateFormat` ni recursos aquí, así que se prueban sin
 * Robolectric (RNF-238).
 */

/**
 * Etiqueta de la última búsqueda; `timestamp <= 0` significa «nunca se buscó». Solo se enseña la
 * hora si la búsqueda fue hoy: en otro día se da la fecha completa para no confundirla con la de
 * ahora mismo.
 */
fun lastCheckLabel(
    timestamp: Long,
    neverLabel: String,
    today: LocalDate,
    zone: ZoneId,
    timeFormat: (Long) -> String,
    dateTimeFormat: (Long) -> String
): String {
    if (timestamp <= 0L) return neverLabel
    val day = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
    return if (day == today) timeFormat(timestamp) else dateTimeFormat(timestamp)
}

/** Título de la hoja de notas de una release, con la plantilla traducida inyectada. */
fun releaseNotesTitle(template: String, appName: String, version: String): String =
    template.format(appName, version)

/**
 * Antigüedad de una release en días completos, o `null` si es de hoy, futura o la fecha no se
 * puede interpretar. `today` entra como parámetro: es pura y se prueba en JVM (RF-494, RNF-267).
 */
fun releaseAgeDays(date: String, today: LocalDate): Long? {
    val published = try {
        LocalDate.parse(date)
    } catch (_: DateTimeParseException) {
        return null
    }
    return ChronoUnit.DAYS.between(published, today).takeIf { it > 0 }
}

/** Fecha de la release con su antigüedad, o sola si no hay antigüedad que enseñar. */
fun releaseSubtitle(date: String, ageLabel: String?): String =
    if (ageLabel.isNullOrBlank()) date else "$date · $ageLabel"

/** Cadena visible de un motivo de fallo de instalación (RF-506). */
fun installFailureLabel(failure: InstallFailure): Int = when (failure) {
    InstallFailure.ABORTED -> R.string.update_install_failed_aborted
    InstallFailure.BLOCKED -> R.string.update_install_failed_blocked
    InstallFailure.CONFLICT -> R.string.update_install_failed_conflict
    InstallFailure.INCOMPATIBLE -> R.string.update_install_failed_incompatible
    InstallFailure.INVALID -> R.string.update_install_failed_invalid
    InstallFailure.STORAGE -> R.string.update_install_failed_storage
    InstallFailure.TIMEOUT -> R.string.update_install_failed_timeout
    InstallFailure.GENERIC -> R.string.update_install_failed_generic
}
