package com.estrin217.editormarkup

import com.estrin217.editormarkup.ui.components.TopBarLayout
import com.estrin217.editormarkup.ui.components.topBarLayoutFor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 084: la top bar del editor Markup usa el lenguaje de Material 3 Expressive y comparte el
 * buscador con `:app`. Pruebas puras: leen la fuente y la decisión compacto/expandido.
 */
class MarkupTopBarInvariantsTest {

    private val topBarPath =
        "src/main/java/com/estrin217/editormarkup/ui/components/MarkupEditorTopBar.kt"
    private val appPath = "src/main/java/com/estrin217/editormarkup/ui/MarkupEditorApp.kt"

    private fun sinComentarios(texto: String): String {
        val sinBloques = texto.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ")
        return sinBloques.lines().joinToString("\n") { it.substringBefore("//") }
    }

    private fun leer(ruta: String): String {
        val texto = sinComentarios(File(ruta).readText())
        assertTrue(texto.lines().size >= 20, "no se está leyendo $ruta")
        return texto
    }

    @Test
    fun `el umbral compacto expandido es 600 dp`() {
        assertEquals(TopBarLayout.COMPACT, topBarLayoutFor(360))
        assertEquals(TopBarLayout.COMPACT, topBarLayoutFor(599))
        assertEquals(TopBarLayout.EXPANDED, topBarLayoutFor(600))
        assertEquals(TopBarLayout.EXPANDED, topBarLayoutFor(840))
    }

    @Test
    fun `la chrome no usa la paleta de sintaxis ni tamanos sp fijos`() {
        val topBar = leer(topBarPath)
        for (token in listOf(
            "gutterBackground",
            "lineNumber",
            "activeLineBackground",
            "theme.comment"
        )) {
            assertFalse(topBar.contains(token), "la top bar no debe usar el token de sintaxis $token (RF-982)")
        }
        assertFalse(topBar.contains(".sp"), "la top bar no debe fijar tamanos en sp (RF-982/RNF-451)")
    }

    @Test
    fun `la barra conserva los testTag y usa los componentes compartidos`() {
        val topBar = leer(topBarPath)
        for (tag in listOf(
            "appbar_files_btn",
            "topbar_command_center",
            "toggle_mode_chip",
            "appbar_undo_btn",
            "appbar_redo_btn",
            "appbar_save_btn",
            "appbar_overflow_btn",
            "menu_undo",
            "menu_redo",
            "mode_item_"
        )) {
            assertTrue(topBar.contains(tag), "falta el testTag $tag en la top bar (RF-988)")
        }
        assertTrue(topBar.contains("SettingsSearchBar("), "la barra debe usar el buscador compartido (RF-985)")
        assertTrue(topBar.contains("FilledTonalButton("), "el modo debe ser un FilledTonalButton (RF-986)")
        assertTrue(topBar.contains("WindowInsets(0)"), "la barra no debe duplicar los insets (RF-989)")
    }

    @Test
    fun `la barra sale del archivo principal`() {
        val app = leer(appPath)
        assertTrue(app.contains("MarkupEditorTopBar("), "MarkupEditorApp debe usar MarkupEditorTopBar")
        assertFalse(app.contains("TopAppBar("), "no debe quedar una TopAppBar inline en MarkupEditorApp")
        assertFalse(app.contains("FilterChip("), "no debe quedar un FilterChip de modo en MarkupEditorApp")
    }
}
