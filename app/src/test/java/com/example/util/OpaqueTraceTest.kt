package com.example.util

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.FileNotFoundException

/**
 * Cubre solo `failureMessage`: es la función pura que compone el mensaje de reemplazo y la
 * única a la que la Decisión 22 de la spec 001 abre la excepción de RF-19.
 *
 * Sin `@ExtendWith(RobolectricExtension::class)`, sin `@Config` y sin `ApplicationProvider` a
 * propósito: la función no toca Android y las suites Robolectric no tienen runtime nativo para
 * `linux/aarch64`.
 */
class OpaqueTraceTest {

    private val idOpaque = "op7/i2"

    @Test
    fun `message contains kind and opaque id with and without exception`() {
        val conExcepcion = OpaqueTrace.failureMessage(
            "copy media to export", "IMAGE", idOpaque, FileNotFoundException::class.java
        )
        val sinExcepcion = OpaqueTrace.failureMessage("openInputStream", "image", idOpaque, null)

        listOf(conExcepcion, sinExcepcion).forEach { mensaje ->
            assertTrue(mensaje.contains("kind="), mensaje)
            assertTrue(mensaje.contains(idOpaque), mensaje)
        }
        assertTrue(conExcepcion.contains("IMAGE"))
        assertTrue(sinExcepcion.contains("image"))
    }

    @Test
    fun `message does not contain the exception text`() {
        val rutaSecreta = "/storage/emulated/0/DCIM/private-note.jpg"
        val falla = IllegalStateException("no se pudo leer $rutaSecreta")
        val texto = requireNotNull(falla.message)

        val mensaje = OpaqueTrace.failureMessage(
            "copy media to export", "IMAGE", idOpaque, falla.javaClass
        )

        assertFalse(mensaje.contains(rutaSecreta), mensaje)
        assertFalse(mensaje.contains(texto), mensaje)
        // Lo único que se toma de la excepción es su clase, nunca su texto.
        assertTrue(mensaje.contains("exc=IllegalStateException"), mensaje)
    }
}