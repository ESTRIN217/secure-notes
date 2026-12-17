package com.example.ui.editor

import com.example.data.model.DataBlock
import com.example.data.model.TextSegment

/** Clave de `meta` donde vive el resumen enriquecido del bloque desplegable (spec 065). */
const val SUMMARY_RICH_META = "summaryRich"

/**
 * Segmentos del resumen del desplegable.
 *
 * La fuente es `meta["summaryRich"]`; si no está (notas antiguas o resumen plano) se cae a la
 * proyección `meta["summary"]` como un único tramo. Es lo que permite que todas las notas
 * anteriores se sigan abriendo sin migración.
 */
fun DataBlock.summarySegments(): List<TextSegment> {
    val rich = TextSegment.deserialize(meta[SUMMARY_RICH_META])
    if (!rich.isNullOrEmpty()) return rich
    val plain = meta["summary"].orEmpty()
    return if (plain.isEmpty()) emptyList() else listOf(TextSegment(plain))
}

/** Proyección plana del resumen: la que leen búsqueda, exportaciones, lectura plana y TTS. */
fun summaryPlainText(segments: List<TextSegment>): String =
    segments.joinToString(separator = "") { it.text }

/**
 * El bloque con el resumen enriquecido y su proyección plana sincronizada.
 *
 * Un resumen vacío **borra** el dato enriquecido: si se dejara, al limpiar el título volvería a
 * aparecer el texto viejo desde `summaryRich`.
 */
fun DataBlock.withSummarySegments(segments: List<TextSegment>): DataBlock {
    val plano = meta + ("summary" to summaryPlainText(segments))
    return copy(
        meta = if (segments.isEmpty()) plano - SUMMARY_RICH_META else plano + (SUMMARY_RICH_META to TextSegment.serialize(segments))
    )
}
