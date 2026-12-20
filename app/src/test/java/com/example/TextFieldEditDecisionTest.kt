package com.example

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.TextSegment
import com.example.ui.TextFieldEditDecision
import com.example.ui.decideTextFieldEdit
import com.example.util.RichTextConverter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Spec 063, RNF-377. La decisión de edición del bloque de texto es pura: aquí se prueba el
 * corte por salto de línea y la herencia de estilo sin Robolectric (que no corre en este host).
 */
class TextFieldEditDecisionTest {

    private fun annotated(texto: String, estilo: SpanStyle = SpanStyle()): AnnotatedString =
        buildAnnotatedString {
            append(texto)
            if (texto.isNotEmpty()) addStyle(estilo, 0, texto.length)
        }

    @Test
    fun `sin cambios no hay decision`() {
        val old = annotated("hola")

        assertEquals(TextFieldEditDecision.NoChange, decideTextFieldEdit(old, "hola", canSplit = true))
    }

    @Test
    fun `insertar en medio hereda el estilo del caracter vecino`() {
        val old = annotated("hola", SpanStyle(fontWeight = FontWeight.Bold))

        val decision = decideTextFieldEdit(old, "hoXla", canSplit = true) as TextFieldEditDecision.Apply

        assertEquals("hoXla", decision.annotated.text)
        assertTrue(decision.annotated.spanStyles.any { it.start == 2 && it.item.fontWeight == FontWeight.Bold })
    }

    @Test
    fun `un salto de linea insertado parte el bloque`() {
        val old = annotated("hola")

        assertEquals(TextFieldEditDecision.Split(4), decideTextFieldEdit(old, "hola\nque", canSplit = true))
    }

    @Test
    fun `un salto de linea sin poder partir se aplica tal cual`() {
        val old = annotated("hola")

        val decision = decideTextFieldEdit(old, "hola\nque", canSplit = false) as TextFieldEditDecision.Apply

        assertEquals("hola\nque", decision.annotated.text)
    }

    @Test
    fun `el estilo pendiente manda en lo insertado`() {
        val old = annotated("hola", SpanStyle(fontWeight = FontWeight.Bold))
        val pendiente = TextSegment(italic = true)

        val decision = decideTextFieldEdit(old, "hoXla", canSplit = false, pendingTypingStyle = pendiente) as TextFieldEditDecision.Apply

        val insertado = decision.annotated.spanStyles.filter { it.start == 2 && it.end == 3 }
        assertTrue(insertado.any { it.item.fontStyle == FontStyle.Italic })
    }

    @Test
    fun `el modo plano no hereda nada`() {
        val old = annotated("hola", SpanStyle(fontWeight = FontWeight.Bold))

        val decision = decideTextFieldEdit(old, "hoXla", canSplit = false, forcePlain = true) as TextFieldEditDecision.Apply

        val insertado = decision.annotated.spanStyles.filter { it.start == 2 && it.end == 3 }
        assertTrue(insertado.none { it.item.fontWeight == FontWeight.Bold })
    }

    @Test
    fun `borrar conserva el resto`() {
        val old = annotated("hola")

        val decision = decideTextFieldEdit(old, "hla", canSplit = false) as TextFieldEditDecision.Apply

        assertEquals("hla", decision.annotated.text)
        assertTrue(decision.inserted.isEmpty())
    }

    @Test
    fun `el rango insertado apunta a lo tecleado en medio`() {
        val old = annotated("hola")

        val decision = decideTextFieldEdit(old, "hoXla", canSplit = false) as TextFieldEditDecision.Apply

        assertEquals(2..2, decision.inserted)
    }

    @Test
    fun `el rango insertado cubre el pegado completo al final`() {
        val old = annotated("hola")

        val decision = decideTextFieldEdit(old, "hola mundo", canSplit = false) as TextFieldEditDecision.Apply

        assertEquals(4..9, decision.inserted)
    }

    @Test
    fun `el rango insertado cubre el texto que sustituye a la seleccion`() {
        val old = annotated("hola")

        val decision = decideTextFieldEdit(old, "hXYa", canSplit = false) as TextFieldEditDecision.Apply

        assertEquals(1..2, decision.inserted)
    }

    @Test
    fun `escribir tras una ecuacion hereda del texto siguiente y no del fallback`() {
        val old = buildAnnotatedString {
            append("xeqy")
            addStringAnnotation(RichTextConverter.EQ_ANNOTATION, "e", 1, 3)
            addStyle(SpanStyle(fontFamily = FontFamily.Monospace), 1, 3)
            addStyle(SpanStyle(fontWeight = FontWeight.Bold), 3, 4)
        }

        val decision = decideTextFieldEdit(old, "xeqXy", canSplit = false) as TextFieldEditDecision.Apply

        val insertado = decision.annotated.spanStyles.filter { it.start == 3 && it.end == 4 }
        assertTrue(insertado.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(insertado.none { it.item.fontFamily == FontFamily.Monospace })
    }
}
