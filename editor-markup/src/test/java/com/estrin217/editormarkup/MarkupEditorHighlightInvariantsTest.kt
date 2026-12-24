package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariante de fuentes de la invalidación del resaltado en el editor (spec 091, RF-1035).
 *
 * Es una prueba pura: el fallo original dependía de que el campo reutilizara la transformación
 * anterior si no cambiaba su instancia, y eso no se puede reproducir sin dispositivo.
 */
class MarkupEditorHighlightInvariantsTest {

    private companion object {
        const val RUTA = "src/main/java/com/estrin217/editormarkup/ui/components/MarkupEditorView.kt"
    }

    private fun sinComentarios(texto: String): String {
        val sinBloques = texto.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ")
        return sinBloques.lines().joinToString("\n") { linea -> linea.substringBefore("//") }
    }

    @Test
    fun `la transformacion se memoriza con el resaltado como clave`() {
        val codigo = sinComentarios(File(RUTA).readText())
        assertTrue(codigo.lines().size >= 20, "no se está leyendo MarkupEditorView.kt")

        assertTrue(
            Regex("""remember\s*\(\s*resaltado\s*\)""").containsMatchIn(codigo),
            "OutputTransformation debe recrearse con el resaltado como clave (RF-1035)"
        )
        assertTrue(codigo.contains("outputTransformation = outputTransformation"))
        assertTrue(codigo.contains("state = editorState"))
        assertFalse(codigo.contains("TextFieldValue"))
        assertFalse(codigo.contains("VisualTransformation"))
        assertFalse(codigo.contains("Suppress(\"DEPRECATION\")"))
    }
}
