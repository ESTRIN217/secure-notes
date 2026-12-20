package com.example.crash

import java.io.File

/**
 * La marca de la última salida del sistema que ya se convirtió en informe (spec 020).
 *
 * Existe porque el sistema **recuerda** los cierres entre arranques: sin una marca, el mismo ANR se
 * volvería a escribir y a avisar en cada arranque, incluso después de que el usuario lo consumiera.
 *
 * **Pura**: recibe la `File` ya resuelta, igual que [CrashStore], para probarse sin `Context`.
 * Vive en el mismo directorio que el informe para que el administrador de almacenamiento la trate
 * igual (es decir, para que no la borre).
 */
class CrashMarker(private val fichero: File) {

    /** La marca guardada, o [SIN_MARCA] si no hay ninguna o el fichero está roto. */
    fun leer(): Long =
        runCatching { fichero.readText().trim().toLong() }.getOrDefault(SIN_MARCA)

    fun guardar(marca: Long) {
        fichero.parentFile?.mkdirs()
        fichero.writeText(marca.toString())
    }

    companion object {
        /** Menor que cualquier marca de tiempo real: la primera vez entra todo. */
        const val SIN_MARCA = -1L
    }
}
