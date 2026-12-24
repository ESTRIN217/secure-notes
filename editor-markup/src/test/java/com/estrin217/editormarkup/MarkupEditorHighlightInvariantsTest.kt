package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariante de fuentes de la invalidación del resaltado en el editor (spec 091, RF-1035).
 *
 * Es una prueba pura: el fallo original dependía de que `BasicTextField` no vuelve a filtrar si la
 * transformación es la misma instancia, y eso no se puede reproducir sin dispositivo.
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
            Regex("""remember\s*\(\s*resaltado\s*\)\s*\{\s*SyntaxVisualTransformation""").containsMatchIn(codigo),
            "SyntaxVisualTransformation debe memorizarse con el resaltado como clave (RF-1035)"
        )
        assertFalse(
            Regex("""remember\s*\{\s*SyntaxVisualTransformation""").containsMatchIn(codigo),
            "un remember sin clave conserva la misma instancia y BasicTextField no vuelve a filtrar (RF-1035)"
        )
    }
}
