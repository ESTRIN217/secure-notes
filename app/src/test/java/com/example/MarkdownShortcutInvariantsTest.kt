package com.example

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 078. La decisión de los atajos Markdown vive en una sola pieza pura y el campo la
 * aplica; volver a escribirla dentro del composable no cambiaría ninguna salida visible, así
 * que solo un invariante de fuentes lo notaría.
 *
 * Pruebas puras: leen el texto del fuente, sin emulador ni Robolectric. Los comentarios se
 * quitan antes de buscar para no confundir la explicación con el código.
 */
class MarkdownShortcutInvariantsTest {

    private fun codeOf(path: String): String =
        File(path).readText()
            .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
            .lineSequence()
            .joinToString("\n") { line -> line.substringBefore("//") }

    @Test
    fun `la decision de los atajos es pura`() {
        val source = codeOf("src/main/java/com/example/ui/editor/MarkdownShortcuts.kt")
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(
            imports.any { it.contains("com.example.util.GfmMarkup") },
            "los delimitadores dejaron de decidirse con la gramática GFM compartida"
        )
        assertFalse(
            imports.any { it.contains("import android.") || it.contains("import androidx.") },
            "la decisión dejó de ser pura y ya no corre en esta plataforma"
        )
    }

    @Test
    fun `el campo aplica la decision en vez de reimplementarla`() {
        val source = codeOf("src/main/java/com/example/ui/EditableTextBlock.kt")

        assertTrue(source.contains("markdownShortcutAfterEdit("), "el campo no usa la decisión pura")
        assertFalse(source.contains("emphasisDelimiter"), "el campo tiene su propia copia de las reglas de delimitadores")
    }

    @Test
    fun `solo el bloque de la nota conecta el atajo de bloque`() {
        val source = codeOf("src/main/java/com/example/ui/BlockEditor.kt")

        assertEquals(
            1,
            Regex("onMarkdownBlock\\s*=").findAll(source).count(),
            "el atajo de bloque se conecta en un solo sitio: donde hay bloque que convertir"
        )
    }
}
