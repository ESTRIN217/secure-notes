package com.example.data.meeting

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File

/**
 * Copia un audio elegido en el selector del sistema a `filesDir`, como ya se hace con la voz
 * (spec 080, RF-879 y RF-904). Sin transcripción local disponible, el fichero se conserva para
 * reintentarlo cuando exista el modelo de voz a texto.
 */
object MeetingAudioStore {

    /** Devuelve la ruta local copiada, o `null` si no se pudo leer el origen. */
    fun copyToFiles(context: Context, uri: Uri, noteId: Int): String? {
        return try {
            val extension = extensionFor(context, uri)
            val target = File(context.filesDir, "meeting_${noteId}_${System.currentTimeMillis()}.$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            target.absolutePath
        } catch (e: Exception) {
            Log.e("MeetingAudioStore", "copy meeting audio failed", e)
            null
        }
    }

    private fun extensionFor(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val fromMime = when {
            mime.contains("mpeg") -> "mp3"
            mime.contains("mp4") || mime.contains("m4a") -> "m4a"
            mime.contains("wav") -> "wav"
            mime.contains("ogg") -> "ogg"
            mime.contains("3gpp") -> "3gp"
            mime.contains("flac") -> "flac"
            else -> null
        }
        if (fromMime != null) return fromMime
        val last = uri.lastPathSegment?.substringAfterLast('.', "")?.takeIf { it.length in 1..5 }
        return last ?: "audio"
    }
}
