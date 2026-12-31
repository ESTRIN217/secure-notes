package com.example.data.ai

import java.io.File

/**
 * Reglas del formato GGUF compartidas por la descarga y la importación (spec 052).
 * Puro `java.io`: sin `android`, testeable en JVM.
 */

internal val GGUF_MAGIC = byteArrayOf(0x47.toByte(), 0x47.toByte(), 0x55.toByte(), 0x46.toByte()) // "GGUF"

internal const val GGUF_EXTENSION = ".gguf"

/** `true` solo si el fichero existe, tiene contenido y empieza por la magia GGUF. */
internal fun isGgufFile(file: File): Boolean {
    if (!file.isFile || file.length() == 0L) return false
    return try {
        file.inputStream().use { it.startsWithGgufMagic() }
    } catch (e: Exception) {
        false
    }
}

private fun java.io.InputStream.startsWithGgufMagic(): Boolean {
    val magic = ByteArray(GGUF_MAGIC.size)
    var read = 0
    while (read < magic.size) {
        val count = read(magic, read, magic.size - read)
        if (count <= 0) return false
        read += count
    }
    return magic.contentEquals(GGUF_MAGIC)
}
