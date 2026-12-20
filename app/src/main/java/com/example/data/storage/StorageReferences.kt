package com.example.data.storage

import java.io.File

/**
 * ¿Esta ruta está a salvo de la limpieza de almacenamiento?
 *
 * Las notas y el índice del editor referencian **ficheros**, pero el registro de fallos protege su
 * **carpeta** entera (informe, marca y temporales): por eso una referencia vale para ella y para
 * todo lo que cuelga de ella. Se compara con el separador delante para que `crash` no proteja a
 * `crash_otra_cosa`.
 *
 * **Pura** (solo `java.io.File`): se prueba sin `Context` ni Robolectric.
 */
internal fun estaReferenciada(absolutePath: String, referencedPaths: Set<String>): Boolean =
    referencedPaths.any { referencia ->
        absolutePath == referencia || absolutePath.startsWith(referencia + File.separator)
    }
