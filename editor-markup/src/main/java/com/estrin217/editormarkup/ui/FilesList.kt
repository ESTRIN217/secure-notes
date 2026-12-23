package com.estrin217.editormarkup.ui

import com.estrin217.editormarkup.data.model.CodeFile

/**
 * Filtra la lista de archivos por nombre. Pieza pura (spec 081, RF-955): la comparten la hoja del editor y la
 * vista de Archivos de Main, así el buscador se comporta igual en las dos.
 */
fun filterCodeFiles(files: List<CodeFile>, query: String): List<CodeFile> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return files
    return files.filter { it.name.contains(trimmed, ignoreCase = true) }
}

/**
 * Devuelve un nombre libre para copiar un archivo importado sin pisar ninguno existente (spec 081, RF-954).
 *
 * Un punto inicial (`.env`) es parte del nombre, no una extensión: `base = ".env"`, `ext = ""`.
 */
fun uniqueCodeFileName(name: String, existingNames: Set<String>): String {
    if (name !in existingNames) return name
    val dot = name.lastIndexOf('.')
    val hasExtension = dot > 0
    val base = if (hasExtension) name.substring(0, dot) else name
    val ext = if (hasExtension) name.substring(dot) else ""
    var index = 1
    while (true) {
        val candidate = "$base ($index)$ext"
        if (candidate !in existingNames) return candidate
        index++
    }
}
