package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 088 y 093: `FilesPanel` usa las piezas compartidas de `:tema/components` en vez de duplicar
 * buscador, cabecera y fila de selección; y expone el menú de acciones sobre el archivo (093).
 */
class FilesPanelInvariantsTest {

    private val panelPath =
        "src/main/java/com/estrin217/editormarkup/ui/components/FilesPanel.kt"

    private fun sinComentarios(texto: String): String {
        val sinBloques = texto.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ")
        return sinBloques.lines().joinToString("\n") { it.substringBefore("//") }
    }

    private fun leer(ruta: String): String {
        val archivo = File(ruta)
        assertTrue(archivo.exists(), "no existe $ruta")
        val texto = sinComentarios(archivo.readText())
        assertTrue(texto.lines().size >= 100, "no se está leyendo $ruta")
        return texto
    }

    @Test
    fun `el panel de archivos usa las piezas compartidas`() {
        val panel = leer(panelPath)
        for (pieza in listOf(
            "SettingsSearchBar(",
            "SettingsSectionHeader(",
            "SettingsSelectionRow(",
            "groupedCardShape(",
            "contentType"
        )) {
            assertTrue(panel.contains(pieza), "el panel debe usar $pieza (RF-1017…RF-1025)")
        }
        for (tag in listOf(
            "file_filter_input",
            "file_item_",
            "menu_file_",
            "files_empty_new_btn",
            "files_empty_import_btn"
        )) {
            assertTrue(panel.contains(tag), "el panel debe conservar el testTag $tag (RF-1017…RF-1024)")
        }
    }

    @Test
    fun `el panel de archivos ofrece el menu de acciones sobre el archivo`() {
        val panel = leer(panelPath)
        for (pieza in listOf(
            "ModalBottomSheet(",
            "Icons.Default.MoreVert",
            "Icons.Default.Share",
            "Icons.Default.Delete",
            "Icons.Default.ContentCopy",
            "onLongClick = onMenu",
            "copy_file_content"
        )) {
            assertTrue(panel.contains(pieza), "el panel debe ofrecer $pieza (RF-1043…RF-1048)")
        }
        assertFalse(panel.contains("DeleteOutline"), "el panel no debe conservar el icono de papelera (RF-1042)")
    }

    @Test
    fun `el panel de archivos no conserva las copias locales`() {
        val panel = leer(panelPath)
        for (duplicado in listOf(
            "OutlinedTextField(",
            "OutlinedTextFieldDefaults",
            "fun FilesFilterField(",
            "Surface(",
            "fontSize = 13.5"
        )) {
            assertFalse(panel.contains(duplicado), "FilesPanel no debe conservar $duplicado (RF-1017…RF-1021)")
        }
    }
}
