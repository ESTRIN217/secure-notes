package com.example.data.meeting

import android.content.Context
import android.util.Log
import com.example.data.model.MeetingFormats

/**
 * Plantillas de instrucciones de los formatos, empaquetadas en `assets` (spec 080).
 *
 * Son el contenido inicial de la nota de cada formato; si esa nota se borra, se vuelve a crear
 * a partir de aquí. `Auto` no tiene nota y no se edita.
 */
object MeetingFormatTemplates {

    private const val FOLDER = "meeting_formats"

    fun assetFor(formatId: String): String = when (formatId) {
        MeetingFormats.INTERVIEW -> "EntrevistasConCandidatos.md"
        MeetingFormats.CLIENT_CALL -> "LlamadasConClientes.md"
        MeetingFormats.STANDUP -> "Standup.md"
        else -> "Nuevas instrucciones para el resumen.md"
    }

    /** Texto de la plantilla, o cadena vacía si el asset no está (se registra y no rompe). */
    fun read(context: Context, formatId: String): String = try {
        context.assets.open("$FOLDER/${assetFor(formatId)}")
            .bufferedReader()
            .use { it.readText() }
            // Las plantillas vienen de otro editor: su «aside» es el «callout» de esta app.
            .replace("<aside>", "<callout>")
            .replace("</aside>", "</callout>")
    } catch (e: Exception) {
        Log.e("MeetingFormatTemplates", "read meeting format template failed", e)
        ""
    }
}
