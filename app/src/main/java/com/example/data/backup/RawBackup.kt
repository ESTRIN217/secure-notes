package com.example.data.backup

import com.example.data.model.Note
import com.example.data.model.toJson
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sobre del export JSON crudo de notas (compartir nota), versión 3.
 *
 * Lleva la **fila completa** de cada nota ([Note.toJson]) y nada derivado: ni resumen, ni
 * bloques procesados, ni una segunda copia del contenido. Es el mismo sobre que restaura la
 * copia de seguridad de la app (`notes` + `backup.json` en el zip), así que un export se puede
 * importar desde Ajustes → Copia de seguridad.
 *
 * El contenido cifrado viaja tal cual (ciphertext + `salt`/`iv`): descifrarlo es cosa de la app,
 * no del formato.
 */
object RawBackup {

    const val FORMAT = "secure-notes-export"
    const val VERSION = 3

    fun root(notes: List<Note>, exportedAt: Long): JSONObject = JSONObject().apply {
        put("format", FORMAT)
        put("version", VERSION)
        put("exportedAt", exportedAt)
        put("notes", JSONArray().apply { notes.forEach { put(it.toJson()) } })
    }
}
