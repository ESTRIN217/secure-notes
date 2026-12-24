package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 086: el diálogo de resaltado de sintaxis habla el lenguaje de ajustes y comparte la fila de
 * selección con `:app` desde `:tema/components`.
 */
class LanguageSelectorDialogInvariantsTest {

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

    @Test
    fun `el dialogo de lenguajes usa las piezas del lenguaje de ajustes`() {
        val dialogos = leer(dialogsPath)
        val dialogo = dialogos.substringAfter("fun LanguageSelectorDialog(")
        assertTrue(dialogo.isNotBlank(), "no se encontró LanguageSelectorDialog")
        for (pieza in listOf(
            "SettingsDialogShell(",
            "SettingsSearchBar(",
            "SettingsSelectionRow(",
            "groupedCardShape("
        )) {
            assertTrue(dialogo.contains(pieza), "el diálogo debe usar $pieza (RF-1003/RF-1004/RF-1005)")
        }
        assertFalse(dialogo.contains("AlertDialog("), "el diálogo no debe volver a AlertDialog (RF-1003)")
        assertFalse(dialogo.contains("OutlinedTextField("), "el diálogo no debe volver al campo heredado (RF-1004)")
        assertTrue(dialogo.contains("search_language_input"), "falta el testTag de búsqueda (RF-1004)")
        assertTrue(dialogo.contains("lang_item_"), "falta el testTag de las filas (RF-1005)")
    }

    @Test
    fun `la fila de seleccion se comparte desde tema`() {
        val fila = leer("../tema/src/main/java/com/estrin217/tema/components/SettingsSelectionRow.kt")
        assertTrue(fila.contains("fun SettingsSelectionRow("), "falta la fila en :tema/components (RF-1001)")
        assertTrue(fila.contains("Role.RadioButton"), "la fila debe conservar la semántica de radio (RF-1001)")
        val componentes = leer("../app/src/main/java/com/example/ui/settings/SettingsComponents.kt")
        assertFalse(
            componentes.contains("fun SettingsSelectionRow("),
            "SettingsComponents.kt no debe conservar otra definición (RF-1001)"
        )
    }
}
