package com.example.data.ai.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Decodificación progresiva del campo `final` (spec 051, RF-435, RNF-255). La gramática obliga a
 * JSON, pero la burbuja debe crecer con texto legible, no con comillas ni escapes a medias. JUnit 5
 * puro: sin Android, sin reloj y sin red.
 */
class JsonStringStreamDecoderTest {

    private val json = """{"final":"Hola \"mundo\" y \u00e1\nfin"}"""
    private val esperado = "Hola \"mundo\" y á\nfin"

    private fun decode(vararg trozos: String): String {
        val decoder = JsonStringStreamDecoder()
        return trozos.joinToString("") { decoder.accept(it) } + decoder.finish()
    }

    @Test
    fun `decodifica los escapes en un solo trozo`() {
        assertEquals(esperado, decode(json))
    }

    @Test
    fun `cualquier corte del stream da el mismo texto`() {
        for (corte in json.indices) {
            assertEquals(esperado, decode(json.substring(0, corte), json.substring(corte)), "corte=$corte")
        }
    }

    @Test
    fun `una escape partido no suelta caracteres`() {
        val mitad = """{"final":"hola \u00"""
        assertEquals("hola ", decode(mitad))
        val corte = mitad.length / 2
        assertEquals("hola ", decode(mitad.substring(0, corte), mitad.substring(corte)))
    }

    @Test
    fun `no emite comillas ni la clave`() {
        assertEquals("ok", decode("""{"otro":"x","final":"ok"}"""))
    }

    @Test
    fun `se detiene al cerrar el campo final`() {
        assertEquals("uno", decode("""{"final":"uno","x":"dos"}"""))
    }

    @Test
    fun `un prefijo largo no desborda el buffer de la clave`() {
        val prefijo = "x".repeat(500)
        assertEquals("listo", decode("""{"$prefijo":"ruido","final":"listo"}"""))
    }

    @Test
    fun `un salto de línea literal dentro del texto no se emite`() {
        assertEquals("ab", decode("{\"final\":\"a\nb\"}"))
    }

    @Test
    fun `un par surrogado se entrega completo`() {
        assertEquals("😀", decode("""{"final":"\uD83D\uDE00"}"""))
    }
}
