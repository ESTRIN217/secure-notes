package com.estrin217.editordecodigo

import com.estrin217.editordecodigo.syntax.JsonSyntax
import com.estrin217.editordecodigo.syntax.JsonTokenKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * El tokenizador de JSON que sustituye a los siete regex del resaltador (ANR del editor).
 *
 * Pruebas puras: no necesitan `android` ni `Robolectric`.
 */
class JsonSyntaxTest {

    private fun kinds(code: String): List<JsonTokenKind> = JsonSyntax.tokenize(code).map { it.kind }

    @Test
    fun `un objeto normal reparte claves cadenas numeros literales y puntuacion`() {
        val code = """{"a": 1, "b": [true, null], "c": "texto"}"""

        assertEquals(
            listOf(
                JsonTokenKind.PUNCTUATION, JsonTokenKind.KEY, JsonTokenKind.PUNCTUATION,
                JsonTokenKind.NUMBER, JsonTokenKind.PUNCTUATION,
                JsonTokenKind.KEY, JsonTokenKind.PUNCTUATION,
                JsonTokenKind.PUNCTUATION, JsonTokenKind.LITERAL, JsonTokenKind.PUNCTUATION,
                JsonTokenKind.LITERAL, JsonTokenKind.PUNCTUATION, JsonTokenKind.PUNCTUATION,
                JsonTokenKind.KEY, JsonTokenKind.PUNCTUATION,
                JsonTokenKind.STRING, JsonTokenKind.PUNCTUATION
            ),
            kinds(code)
        )
    }

    @Test
    fun `los espacios no producen tramos`() {
        assertTrue(JsonSyntax.tokenize("  \n\t ").isEmpty())
    }

    @Test
    fun `una clave admite espacios antes de los dos puntos`() {
        assertEquals(JsonTokenKind.KEY, JsonSyntax.tokenize("\"clave\"   : 1").first().kind)
    }

    @Test
    fun `una cadena con comillas escapadas no se corta en la comilla escapada`() {
        val code = """{"a": "di \"hola\" y adios"}"""

        val cadena = JsonSyntax.tokenize(code).last { it.kind == JsonTokenKind.STRING }

        assertEquals("\"di \\\"hola\\\" y adios\"", code.substring(cadena.start, cadena.end))
    }

    @Test
    fun `una cadena sin cerrar llega hasta el final`() {
        val code = """{"a": "sin cerrar"""

        val ultimo = JsonSyntax.tokenize(code).last()

        assertEquals(JsonTokenKind.STRING, ultimo.kind)
        assertEquals(code.length, ultimo.end)
    }

    @Test
    fun `un numero con exponente es un solo tramo`() {
        val code = "-12.5e+3"

        val token = JsonSyntax.tokenize(code).single()

        assertEquals(JsonTokenKind.NUMBER, token.kind)
        assertEquals(0, token.start)
        assertEquals(code.length, token.end)
    }

    @Test
    fun `truex no es el literal true`() {
        assertTrue(JsonSyntax.tokenize("truex").isEmpty())
    }

    @Test
    fun `un literal pegado a una palabra por delante tampoco`() {
        assertTrue(JsonSyntax.tokenize("snull").isEmpty())
    }
}
