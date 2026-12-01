package com.example.ui.settings

/**
 * Spec 049, RF-404. Etiquetas de presentación del updater. El formateador y las plantillas se
 * inyectan: nada de `Context`, `SimpleDateFormat` ni recursos aquí, así que se prueban sin
 * Robolectric (RNF-238).
 */

/** Etiqueta de la última búsqueda; `timestamp <= 0` significa «nunca se buscó». */
fun lastCheckLabel(timestamp: Long, neverLabel: String, format: (Long) -> String): String =
    if (timestamp <= 0L) neverLabel else format(timestamp)

/** Título de la hoja de notas de una release, con la plantilla traducida inyectada. */
fun releaseNotesTitle(template: String, appName: String, version: String): String =
    template.format(appName, version)
