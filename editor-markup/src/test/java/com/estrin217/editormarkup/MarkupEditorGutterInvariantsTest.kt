package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariante de fuentes de la numeración con ajuste de línea en el editor Markup.
 *
 * Es una prueba pura: medir el texto depende de Compose/TextMeasurer, pero aquí se
 * comprueba que el gutter mida el ancho real del área de texto y pinte las continuaciones.
 */
class MarkupEditorGutterInvariantsTest {

    private companion object {
        const val RUTA = "src/main/java/com/estrin217/editormarkup/ui/components/MarkupEditorView.kt"
    }

    private fun sinComentarios(texto: String): String {
        val sinBloques = texto.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ")
        return sinBloques.lines().joinToString("\n") { linea -> linea.substringBefore("//") }
    }

    @Test
    fun `el gutter mide las lineas visuales con el ancho real del texto`() {
        val codigo = sinComentarios(File(RUTA).readText())
        assertTrue(codigo.lines().size >= 20, "no se está leyendo MarkupEditorView.kt")

        assertTrue(codigo.contains("rememberTextMeasurer()"))
        assertTrue(codigo.contains("Constraints(maxWidth = contentWidthPx)"))
        assertTrue(codigo.contains("gutterRows(visualLinesPerLine)"))
        assertTrue(codigo.contains("onSizeChanged { contentWidthPx = it.width }"))
        assertTrue(codigo.contains("softWrap = false"))
    }
}
