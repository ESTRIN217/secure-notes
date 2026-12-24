package com.estrin217.editormarkup

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import com.estrin217.editormarkup.syntax.SyntaxVisualTransformation
import com.estrin217.editormarkup.syntax.estilosVigentes
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * La reutilización de estilos mientras el resaltado nuevo se calcula fuera del hilo principal.
 *
 * Pruebas puras sobre `AnnotatedString`: ni `Context` ni `Robolectric`.
 */
class HighlightedTextTest {

    private val rojo = SpanStyle(color = Color.Red)

    private fun anotado(texto: String, vararg tramos: Triple<Int, Int, SpanStyle>): AnnotatedString =
        AnnotatedString(
            texto,
            spanStyles = tramos.map { AnnotatedString.Range(it.third, it.first, it.second) }
        )

    @Test
    fun `sin resaltado previo devuelve el texto tal cual`() {
        val texto = AnnotatedString("hola")

        assertSame(texto, estilosVigentes(texto, null))
    }

    @Test
    fun `si el texto coincide devuelve el ultimo sin tocarlo`() {
        val ultimo = anotado("hola", Triple(0, 2, rojo))

        assertSame(ultimo, estilosVigentes(AnnotatedString("hola"), ultimo))
    }

    @Test
    fun `si el texto encogio recorta los tramos al nuevo final`() {
        val ultimo = anotado("abcdef", Triple(0, 6, rojo))

        val resultado = estilosVigentes(AnnotatedString("abc"), ultimo)

        assertEquals("abc", resultado.text)
        assertEquals(3, resultado.spanStyles.single().end)
    }

    @Test
    fun `un tramo que empieza despues del final se descarta`() {
        val ultimo = anotado("abcdef", Triple(4, 6, rojo), Triple(1, 2, SpanStyle()))

        val resultado = estilosVigentes(AnnotatedString("abc"), ultimo)

        assertTrue(resultado.spanStyles.none { it.start >= 3 })
    }

    @Test
    fun `nunca devuelve un tramo fuera del texto`() {
        val ultimo = anotado(
            "abcdef",
            Triple(0, 3, rojo),
            Triple(2, 6, SpanStyle()),
            Triple(5, 6, SpanStyle())
        )

        val resultado = estilosVigentes(AnnotatedString("abcd"), ultimo)

        assertTrue(resultado.spanStyles.all { it.start >= 0 && it.end <= 4 && it.start < it.end })
    }

    @Test
    fun `conserva los estilos que ya traia el texto actual`() {
        val actual = anotado("abc", Triple(0, 1, SpanStyle()))

        val resultado = estilosVigentes(actual, anotado("abcdef", Triple(1, 2, rojo)))

        assertEquals(2, resultado.spanStyles.size)
    }

    @Test
    fun `la transformacion memoriza el resultado mientras no cambie nada`() {
        val resaltado = anotado("abcdef", Triple(0, 6, rojo))
        val transformacion = SyntaxVisualTransformation { resaltado }

        val primero = transformacion.filter(AnnotatedString("abc")).text
        val segundo = transformacion.filter(AnnotatedString("abc")).text

        assertSame(primero, segundo)
    }

    @Test
    fun `un resaltado nuevo se aplica aunque el texto no cambie`() {
        var resaltado: AnnotatedString? = null
        val transformacion = SyntaxVisualTransformation { resaltado }

        val sinEstilos = transformacion.filter(AnnotatedString("abc")).text
        assertTrue(sinEstilos.spanStyles.isEmpty())

        val nuevo = anotado("abc", Triple(0, 3, rojo))
        resaltado = nuevo
        val aplicado = transformacion.filter(AnnotatedString("abc")).text

        assertSame(nuevo, aplicado)
    }
}
