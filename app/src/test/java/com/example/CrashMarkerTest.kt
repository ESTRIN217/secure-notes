package com.example

import com.example.crash.CrashMarker
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Pruebas de la marca de salidas ya vistas (spec 020).
 *
 * Sin `Robolectric`: recibe una `File` de verdad, como `CrashStore`.
 */
class CrashMarkerTest {

    @TempDir
    lateinit var carpeta: File

    private fun marca(): CrashMarker = CrashMarker(File(carpeta, "crash/seen_exits.txt"))

    @Test
    fun `sin fichero no hay marca`() {
        assertEquals(CrashMarker.SIN_MARCA, marca().leer())
    }

    @Test
    fun `guardar y leer devuelve la misma marca`() {
        val marca = marca()

        marca.guardar(1_700_000_000_000L)

        assertEquals(1_700_000_000_000L, marca.leer())
    }

    @Test
    fun `una marca rota no se confunde con una buena`() {
        val fichero = File(carpeta, "crash/seen_exits.txt")
        fichero.parentFile!!.mkdirs()
        fichero.writeText("basura")

        assertEquals(CrashMarker.SIN_MARCA, marca().leer())
    }

    @Test
    fun `guardar crea el directorio que falta`() {
        marca().guardar(5L)

        assertTrue(File(carpeta, "crash/seen_exits.txt").isFile)
    }
}
