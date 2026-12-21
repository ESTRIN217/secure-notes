package com.example.data.meeting

import android.content.Context
import com.example.data.model.MeetingFormatEntry
import com.example.data.model.MeetingFormats

/**
 * Registro de formatos de resumen y predeterminado (spec 080, RF-892).
 *
 * Cada formato apunta a una nota que guarda su instrucción. Las entradas **no se borran**
 * cuando la nota desaparece de la lista: el formato sigue en la app y la nota se recrea al
 * volver a editarlo (decisión del usuario). La decisión de qué es válido sigue en
 * [MeetingFormats] (pura).
 */
class MeetingFormatStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun entries(): List<MeetingFormatEntry> =
        MeetingFormatEntry.listFromJson(prefs.getString(KEY_ENTRIES, null))

    fun entryFor(id: String): MeetingFormatEntry? = entries().firstOrNull { it.id == id }

    fun putEntry(entry: MeetingFormatEntry) {
        val updated = entries().filterNot { it.id == entry.id } + entry
        prefs.edit().putString(KEY_ENTRIES, MeetingFormatEntry.listToJson(updated)).apply()
    }

    fun defaultFormatId(): String = prefs.getString(KEY_DEFAULT_FORMAT, null).orEmpty()

    fun saveDefaultFormatId(id: String) {
        prefs.edit().putString(KEY_DEFAULT_FORMAT, id).apply()
    }

    private companion object {
        const val PREFS_NAME = "meeting_formats"
        const val KEY_ENTRIES = "format_entries"
        const val KEY_DEFAULT_FORMAT = "default_format"
    }
}
