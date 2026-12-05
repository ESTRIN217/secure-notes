package com.example

import com.example.data.ai.copyWithProgress
import com.example.data.ai.isGgufFile
import com.example.data.ai.sanitizeModelFileName
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Path
import kotlin.io.path.writeBytes

/**
 * Spec 052: copia, validación y nombres de la importación (RNF-257, RNF-260, RNF-262). JVM puro.
 */
class ModelImporterTest {

    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `copia todos los bytes e informa del progreso`() = runBlocking {
        val data = ByteArray(200_000) { (it % 251).toByte() }
        val output = ByteArrayOutputStream()
        var lastCopied = 0L

        copyWithProgress(ByteArrayInputStream(data), output, data.size.toLong()) { lastCopied = it }

        assertArrayEquals(data, output.toByteArray())
        assertEquals(data.size.toLong(), lastCopied)
    }

    @Test
    fun `solo acepta ficheros con cabecera GGUF`() {
        val gguf = tempDir.resolve("modelo.gguf").also {
            it.writeBytes(byteArrayOf(0x47, 0x47, 0x55, 0x46, 1, 2, 3))
        }
        val otro = tempDir.resolve("otro.gguf").also { it.writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val vacio = tempDir.resolve("vacio.gguf").also { it.writeBytes(ByteArray(0)) }

        assertTrue(isGgufFile(gguf.toFile()))
        assertFalse(isGgufFile(otro.toFile()))
        assertFalse(isGgufFile(vacio.toFile()))
        assertFalse(isGgufFile(tempDir.resolve("no-existe.gguf").toFile()))
    }

    @Test
    fun `el nombre se sanea y siempre acaba en gguf`() {
        assertEquals("modelo.gguf", sanitizeModelFileName("modelo.gguf"))
        assertEquals("modelo.gguf", sanitizeModelFileName("carpeta/modelo"))
        assertEquals("mi modelo.bin.gguf", sanitizeModelFileName("mi modelo.bin"))
        assertEquals("modelo.gguf", sanitizeModelFileName(""))
        assertEquals("Qwen3.5-2B-Q4_K_M.gguf", sanitizeModelFileName("Qwen3.5-2B-Q4_K_M.gguf"))
        assertEquals("modelo-_.gguf", sanitizeModelFileName("modelo-ñ.gguf"))
    }
}
