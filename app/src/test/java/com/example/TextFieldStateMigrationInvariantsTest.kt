package com.example

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Enmienda 061a, RF-624. El bloque desplegable migró a `TextFieldState`; esta invariante impide
 * que vuelva a la API legacy sin que nadie lo note (aquí no corre Robolectric).
 */
class TextFieldStateMigrationInvariantsTest {

    @Test
    fun `the collapsible block edits both fields with the shared field`() {
        val source = File("src/main/java/com/example/ui/EditableCollapsibleBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertEquals(
            2,
            Regex("EditableTextBlock\\(").findAll(source).count(),
            "los dos campos del desplegable no usan el campo compartido"
        )
        assertTrue(source.contains("selectionSlot = TextFieldSlot.SUMMARY"), "el resumen no se enruta a la barra")
        assertFalse(
            imports.any { it.contains("OutputTransformation") },
            "el contenido volvió a ocultar etiquetas"
        )
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the bookmark caption uses TextFieldState`() {
        val source = File("src/main/java/com/example/ui/EditableBookmarkBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(imports.any { it.contains("rememberTextFieldState") }, "no importa el estado nuevo")
        assertTrue(source.contains("state = captionState"), "la leyenda no usa el estado nuevo")
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the file caption uses TextFieldState`() {
        val source = File("src/main/java/com/example/ui/EditableFileBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(imports.any { it.contains("rememberTextFieldState") }, "no importa el estado nuevo")
        assertTrue(source.contains("state = captionState"), "la leyenda no usa el estado nuevo")
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the code caption uses TextFieldState`() {
        val source = File("src/main/java/com/example/ui/WysiwygCodeBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(imports.any { it.contains("rememberTextFieldState") }, "no importa el estado nuevo")
        assertTrue(source.contains("state = captionState"), "la leyenda no usa el estado nuevo")
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the video caption uses TextFieldState`() {
        val source = File("src/main/java/com/example/ui/EditableVideoBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(imports.any { it.contains("rememberTextFieldState") }, "no importa el estado nuevo")
        assertTrue(source.contains("state = captionState"), "la leyenda no usa el estado nuevo")
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the image caption uses TextFieldState`() {
        val source = File("src/main/java/com/example/ui/EditableImageBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(imports.any { it.contains("rememberTextFieldState") }, "no importa el estado nuevo")
        assertTrue(source.contains("state = captionState"), "la leyenda no usa el estado nuevo")
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the drawing caption uses TextFieldState`() {
        val source = File("src/main/java/com/example/ui/EditableDrawingBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(imports.any { it.contains("rememberTextFieldState") }, "no importa el estado nuevo")
        assertTrue(source.contains("state = captionState"), "la leyenda no usa el estado nuevo")
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }

    @Test
    fun `the shared text block uses TextFieldState`() {
        val source = File("src/main/java/com/example/ui/EditableTextBlock.kt").readText()
        val imports = source.lineSequence().filter { it.startsWith("import ") }.toList()

        assertTrue(imports.any { it.contains("rememberTextFieldState") }, "no importa el estado nuevo")
        assertTrue(imports.any { it.contains("OutputTransformation") }, "no usa OutputTransformation")
        assertTrue(source.contains("state = textState"), "el campo no usa el estado nuevo")
        assertFalse(
            imports.any { it.contains("TextFieldValue") || it.contains("VisualTransformation") },
            "volvió a la API legacy de texto"
        )
        assertFalse(
            source.lineSequence().first().contains("Suppress(\"DEPRECATION\")"),
            "volvió la supresión de obsolescencia"
        )
    }
}
