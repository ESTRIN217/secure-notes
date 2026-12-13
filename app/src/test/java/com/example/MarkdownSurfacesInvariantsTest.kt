package com.example

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 060, RNF-327: las tres superficies de Markdown de Ajustes comparten estilo y familia, y el
 * motor conserva la de la vista cuando no se le pide una (vista previa del editor). El chat queda
 * fuera a propósito: su apariencia está congelada por la spec 018.
 */
class MarkdownSurfacesInvariantsTest {

    @Test
    fun `the settings markdown surfaces share the body style`() {
        for (file in surfaces) {
            val source = File(file).readText()
            assertTrue(
                source.contains("markdownBodyStyle()"),
                "$file no usa el estilo de cuerpo compartido"
            )
            assertTrue(
                source.contains("MarkdownTypeface"),
                "$file no usa la familia compartida"
            )
        }
    }

    @Test
    fun `the shared style and family live in one place`() {
        val source = File("src/main/java/com/example/ui/markdown/MarkdownTypography.kt").readText()
        assertTrue(source.contains("val MarkdownTypeface"), "la familia compartida no tiene un sitio único")
        assertTrue(source.contains("fun markdownBodyStyle()"), "el estilo compartido no tiene un sitio único")
    }

    @Test
    fun `the engine keeps the view typeface when no family is shared`() {
        val source = File(engine).readText()
        assertTrue(
            source.contains("familia ?: vista.typeface"),
            "el motor no cae a la familia que ya tiene la vista"
        )
        assertFalse(
            source.contains("Typeface.DEFAULT"),
            "el motor volvió a forzar la familia por defecto"
        )
    }

    private companion object {
        val surfaces = listOf(
            "src/main/java/com/example/ui/settings/LegalInfoScreen.kt",
            "src/main/java/com/example/ui/settings/ChangelogSheet.kt",
            "src/main/java/com/example/ui/settings/UpdateInfoScreen.kt"
        )
        const val engine = "../markdown/src/main/java/com/estrin217/markdown/MarkdownText.kt"
    }
}
