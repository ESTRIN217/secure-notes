package com.example.data.ai

import com.example.data.model.DataBlock
import com.example.util.FileImporter

/**
 * Contenido resultante de una edición hecha por el agente (spec 055, RF-541/RF-542).
 *
 * - Reemplazar: el Markdown nuevo sustituye todo el cuerpo.
 * - Añadir: se conservan los bloques actuales (o su migración legacy) y los nuevos van al final;
 *   así una imagen, un dibujo o una tabla del cuerpo original no se pierden.
 *
 * Puro: solo usa el modelo de bloques, por eso se prueba sin Robolectric (RNF-282).
 */
fun editedNoteContent(current: String, markdown: String, append: Boolean): String {
    val nuevos = FileImporter.markdownToBlocks(markdown)
    if (!append) return DataBlock.serialize(nuevos)
    val actuales = DataBlock.deserialize(current) ?: DataBlock.migrateLegacyContent(current)
    return DataBlock.serialize(actuales + nuevos)
}

/**
 * Cambio efectivo de una edición (spec 055, RF-538): título y contenido resultantes, o `null`
 * si no hay nada que cambiar. Un título o un Markdown en blanco se ignora: nunca borra.
 */
fun proposedNoteEdit(
    currentTitle: String,
    currentContent: String,
    newTitle: String?,
    newMarkdown: String?,
    append: Boolean
): Pair<String, String>? {
    val titulo = newTitle?.takeIf { it.isNotBlank() } ?: currentTitle
    val contenido = newMarkdown?.takeIf { it.isNotBlank() }
        ?.let { editedNoteContent(currentContent, it, append) }
        ?: currentContent
    return if (titulo == currentTitle && contenido == currentContent) null else titulo to contenido
}
