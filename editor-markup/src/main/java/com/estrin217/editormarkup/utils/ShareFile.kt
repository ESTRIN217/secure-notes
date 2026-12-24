package com.estrin217.editormarkup.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

/**
 * Comparte el archivo abierto en el editor como **adjunto**, no como texto pegado (spec 092).
 *
 * Se escribe una instantánea en `cacheDir/share/` con el contenido en memoria: así viajan también los
 * cambios sin guardar, los archivos SAF (`content://`) y los que aún no tienen ruta física. El
 * `FileProvider` de la app ya expone `cacheDir` en `file_paths.xml`, así que no hace falta tocar el
 * manifiesto ni añadir dependencias.
 */
object ShareFile {

    private const val SHARE_DIR = "share"
    private const val DEFAULT_FILE_NAME = "script"
    private const val MIME_FALLBACK = "text/plain"

    /** Escribe la instantánea UTF-8 que se entrega al `FileProvider`; devuelve el archivo creado. */
    fun escribirInstantanea(
        directorioCache: File,
        nombre: String,
        contenido: String,
        nombrePorDefecto: String = DEFAULT_FILE_NAME
    ): File {
        val directorio = File(directorioCache, SHARE_DIR).apply { mkdirs() }
        val archivo = File(directorio, nombreSeguroParaCompartir(nombre, nombrePorDefecto))
        archivo.writeText(contenido, Charsets.UTF_8)
        return archivo
    }

    /** `ACTION_SEND` con el archivo como `EXTRA_STREAM`, tipo MIME y permiso de lectura para el destino. */
    fun intentParaCompartir(context: Context, archivo: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeDeArchivo(archivo.name)
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, archivo.name)
            putExtra(Intent.EXTRA_TITLE, archivo.name)
            clipData = ClipData.newRawUri(archivo.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun mimeDeArchivo(nombre: String): String {
        val extension = nombre.substringAfterLast('.', "").lowercase()
        if (extension.isBlank()) return MIME_FALLBACK
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: MIME_FALLBACK
    }
}

/**
 * Un nombre de archivo seguro para guardar la instantánea dentro de `cacheDir/share/`.
 *
 * Quita rutas (para que un nombre importado no pueda salir de la carpeta), sustituye caracteres de
 * control o reservados y cae al nombre por defecto si el resultado queda vacío, `.` o `..`.
 */
internal fun nombreSeguroParaCompartir(nombre: String, porDefecto: String): String {
    val limpio = nombre.substringAfterLast('/').substringAfterLast('\\').trim()
        .map { if (it.code < 0x20 || it.code == 0x7F || it in "<>:\"|?*") '_' else it }
        .joinToString("")
    return if (limpio.isBlank() || limpio == "." || limpio == "..") porDefecto else limpio
}
