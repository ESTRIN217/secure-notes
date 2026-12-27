package com.estrin217.editormarkup.utils

import com.estrin217.editormarkup.data.model.CodeFile
import java.io.File

/**
 * Ruta local de un archivo del almacén interno (`filesDir/code_files`) para referenciarlo sin copiarlo.
 *
 * Es una pieza **pura** (no importa `android` ni `androidx`): recibe la fila y el directorio de
 * almacenamiento y decide. Una fila vinculada por SAF (`content://`) no tiene ruta local y devuelve
 * `null`: un bloque de archivo de la nota no puede abrir una URI de contenido.
 */
object CodeFileLocalPath {

    private const val FILE_SCHEME = "file://"
    private const val CONTENT_SCHEME = "content://"

    fun resolve(file: CodeFile, storageDirectory: String): String? {
        if (!file.uriString.isNullOrBlank()) return null
        val raw = file.filePath?.takeIf { it.isNotBlank() }
        if (raw != null) {
            if (raw.startsWith(CONTENT_SCHEME)) return null
            return raw.removePrefix(FILE_SCHEME)
        }
        if (file.name.isBlank()) return null
        return File(storageDirectory, file.name).absolutePath
    }
}
