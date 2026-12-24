package com.estrin217.editormarkup

import com.estrin217.editormarkup.ui.components.searchMatchLabel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 089: la barra de buscar y reemplazar usa las piezas compartidas de `:tema/components` y
 * roles semánticos de `MaterialTheme`, y conserva su comportamiento y sus `testTag`.
 */
class SearchReplaceBarInvariantsTest {

    private val barPath =
        "src/main/java/com/estrin217/editormarkup/ui/components/SearchReplaceBar.kt"
    private val appPath = "src/main/java/com/estrin217/editormarkup/ui/MarkupEditorApp.kt"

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
    fun `el contador de coincidencias muestra actual y total`() {
        assertEquals("0/0", searchMatchLabel(currentMatchIndex = 0, matchCount = 0))
        assertEquals("1/3", searchMatchLabel(currentMatchIndex = 0, matchCount = 3))
        assertEquals("3/3", searchMatchLabel(currentMatchIndex = 2, matchCount = 3))
    }

    @Test
    fun `la barra usa las piezas compartidas y conserva los testTag`() {
        val bar = leer(barPath)
        for (pieza in listOf(
            "SettingsSearchBar(",
            "SettingsTextField(",
            "SettingsBadge(",
            "MaterialTheme.colorScheme",
            "ImeAction.Search"
        )) {
            assertTrue(bar.contains(pieza), "la barra debe usar $pieza (RF-1026…RF-1030)")
        }
        for (tag in listOf(
            "search_text_input",
            "replace_text_input",
            "search_prev_btn",
            "search_next_btn",
            "toggle_replace_btn",
            "close_search_btn",
            "replace_single_btn",
            "replace_all_btn"
        )) {
            assertTrue(bar.contains(tag), "la barra debe conservar el testTag $tag (RF-1031)")
        }
    }

    @Test
    fun `la barra no conserva campos ni colores de sintaxis locales`() {
        val bar = leer(barPath)
        for (duplicado in listOf(
            "BasicTextField(",
            "OutlinedTextField(",
            "SyntaxTheme",
            "theme.",
            "JetBrainsMono",
            "ButtonDefaults.outlinedButtonColors",
            "fontSize =",
            "Suppress(\"DEPRECATION\")"
        )) {
            assertFalse(bar.contains(duplicado), "SearchReplaceBar no debe conservar $duplicado (RF-1026…RF-1030)")
        }
        assertFalse(
            Regex("""\d+(\.\d+)?\.sp\b""").containsMatchIn(bar),
            "SearchReplaceBar no debe fijar tamaños en sp (RF-1029)"
        )
    }

    @Test
    fun `la barra ya no recibe el tema de sintaxis`() {
        val bar = leer(barPath)
        assertFalse(bar.contains("theme:"), "SearchReplaceBar no debe recibir SyntaxTheme (RF-1030)")
        val llamada = leer(appPath)
            .substringAfter("SearchReplaceBar(")
            .take(400)
        assertFalse(llamada.contains("theme ="), "MarkupEditorApp no debe pasar theme a SearchReplaceBar (RF-1030)")
    }
}
