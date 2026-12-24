package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 087: el diálogo «Ir a la línea» habla el lenguaje de ajustes y conserva su comportamiento y
 * sus `testTag`.
 */
class JumpToLineDialogInvariantsTest {

    private val dialogsPath =
        "src/main/java/com/estrin217/editormarkup/ui/components/EditorDialogs.kt"

    private fun sinComentarios(texto: String): String {
        val sinBloques = texto.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ")
        return sinBloques.lines().joinToString("\n") { it.substringBefore("//") }
    }

    private fun leer(ruta: String): String {
        val archivo = File(ruta)
        assertTrue(archivo.exists(), "no existe $ruta")
        val texto = sinComentarios(archivo.readText())
        assertTrue(texto.lines().size >= 20, "no se está leyendo $ruta")
        return texto
    }

    private fun bloqueJumpToLine(): String {
        val dialogos = leer(dialogsPath)
        val bloque = dialogos
            .substringAfter("fun JumpToLineDialog(")
            .substringBefore("fun NewFileDialog(")
        assertTrue(bloque.isNotBlank(), "no se encontró JumpToLineDialog")
        assertTrue(bloque.length < dialogos.length, "no se delimitó JumpToLineDialog")
        return bloque
    }

    @Test
    fun `el dialogo ir a la linea usa las piezas del lenguaje de ajustes`() {
        val dialogo = bloqueJumpToLine()
        for (pieza in listOf(
            "SettingsDialogShell(",
            "SettingsTextField(",
            "jump_line_label",
            "jump_line_hint",
            "jump_line_invalid",
            "jump_line_input",
            "jump_line_confirm_btn"
        )) {
            assertTrue(dialogo.contains(pieza), "el diálogo debe conservar $pieza (RF-1009…RF-1016)")
        }
        assertFalse(dialogo.contains("AlertDialog("), "el diálogo no debe volver a AlertDialog (RF-1009)")
        assertFalse(
            dialogo.contains("OutlinedTextField("),
            "el diálogo no debe volver al campo heredado (RF-1010)"
        )
    }

    @Test
    fun `la etiqueta corta existe en todos los locales del editor`() {
        val locales = listOf(
            "values",
            "values-es-rES",
            "values-es-rVE",
            "values-b+es+419",
            "values-fr",
            "values-it",
            "values-pt-rBR",
            "values-pt-rPT"
        )
        for (locale in locales) {
            val strings = File("src/main/res/$locale/strings.xml")
            assertTrue(strings.exists(), "no existe $locale/strings.xml")
            assertTrue(
                strings.readText().contains("name=\"jump_line_label\""),
                "falta jump_line_label en $locale (RF-1016)"
            )
        }
    }
}
