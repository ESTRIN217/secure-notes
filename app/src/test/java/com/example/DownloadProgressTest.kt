package com.example

import com.example.data.ai.DownloadProgressThrottle
import com.example.data.ai.isCompleteDownload
import com.example.data.ai.partialFileFor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

/**
 * Spec 112: throttling de progreso, completitud y temporal `.part` (RNF-1).
 */
class DownloadProgressTest {

    @TempDir
    lateinit var tempDir: Path

    @Test
    fun `el primer progreso se emite y luego respeta el intervalo`() {
        val throttle = DownloadProgressThrottle(intervalNanos = 200_000_000L)

        assertTrue(throttle.shouldEmit(0L))
        assertFalse(throttle.shouldEmit(199_999_999L))
        assertTrue(throttle.shouldEmit(200_000_000L))
        assertFalse(throttle.shouldEmit(350_000_000L))
        assertTrue(throttle.shouldEmit(400_000_000L))
    }

    @Test
    fun `una descarga sin Content-Length se considera completa si terminó el bucle`() {
        assertTrue(isCompleteDownload(bytesRead = 123L, contentLength = -1L))
        assertTrue(isCompleteDownload(bytesRead = 123L, contentLength = 0L))
        assertTrue(isCompleteDownload(bytesRead = 123L, contentLength = 123L))
    }

    @Test
    fun `una descarga que no recibió todos los bytes anunciados es incompleta`() {
        assertFalse(isCompleteDownload(bytesRead = 122L, contentLength = 123L))
    }

    @Test
    fun `el temporal vive junto al destino y termina en part`() {
        val target = File(tempDir.toFile(), "modelo.gguf")
        val partial = partialFileFor(target)

        assertEquals("modelo.gguf.part", partial.name)
        assertEquals(tempDir.toFile(), partial.parentFile)
    }
}
