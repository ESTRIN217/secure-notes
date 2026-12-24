package com.estrin217.editormarkup

import com.estrin217.editormarkup.ui.components.StatusBarLayout
import com.estrin217.editormarkup.ui.components.statusBarLayoutFor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 085: la zona inferior del editor Markup usa el lenguaje de Material 3 Expressive.
 * Pruebas puras: leen la fuente y la decisión compacto/expandido de la barra de estado.
 */
class MarkupBottomBarInvariantsTest {

    private val statusBarPath =
        "src/main/java/com/estrin217/editormarkup/ui/components/MarkupEditorStatusBar.kt"
    private val quickBarPath =
        "src/main/java/com/estrin217/editormarkup/ui/components/QuickSymbolBar.kt"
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
    fun `el umbral compacto expandido de la barra de estado es 600 dp`() {
        assertEquals(StatusBarLayout.COMPACT, statusBarLayoutFor(360))
        assertEquals(StatusBarLayout.COMPACT, statusBarLayoutFor(599))
        assertEquals(StatusBarLayout.EXPANDED, statusBarLayoutFor(600))
        assertEquals(StatusBarLayout.EXPANDED, statusBarLayoutFor(840))
    }

    @Test
    fun `la chrome inferior no usa la paleta de sintaxis ni tamanos sp fijos`() {
        for (ruta in listOf(statusBarPath, quickBarPath)) {
            val fuente = leer(ruta)
            for (token in listOf(
                "gutterBackground",
                "lineNumber",
                "activeLineBackground",
                "theme.comment",
                "theme.keyword",
                "theme.function",
                "theme.background",
                "theme.text"
            )) {
                assertFalse(fuente.contains(token), "$ruta no debe usar el token de sintaxis $token (RF-992)")
            }
            assertFalse(fuente.contains("SyntaxTheme"), "$ruta no debe depender de SyntaxTheme (RF-991)")
            assertFalse(Regex("""\d+\.sp\b""").containsMatchIn(fuente), "$ruta no debe fijar tamaños en sp (RF-992/RNF-455)")
        }
    }

    @Test
    fun `la zona inferior conserva los testTag y usa componentes del tema`() {
        val quickBar = leer(quickBarPath)
        for (tag in listOf(
            "symbol_tab",
            "action_toggle_comment",
            "action_duplicate_line",
            "action_delete_line",
            "symbol_key_"
        )) {
            assertTrue(quickBar.contains(tag), "falta el testTag $tag en QuickSymbolBar (RF-994)")
        }
        assertTrue(quickBar.contains("AssistChip("), "las acciones deben ser chips M3 (RF-993)")
        assertTrue(quickBar.contains("IconButton("), "las teclas deben envolver un objetivo táctil de 48 dp (RF-993)")
        assertTrue(quickBar.contains("MaterialTheme.typography"), "la barra debe usar tipografía del tema (RF-992)")

        val statusBar = leer(statusBarPath)
        for (tag in listOf("status_lang_badge", "zoom_out_btn", "zoom_in_btn")) {
            assertTrue(statusBar.contains(tag), "falta el testTag $tag en MarkupEditorStatusBar (RF-996/RF-997)")
        }
        assertTrue(statusBar.contains("AssistChip("), "el lenguaje debe ser un chip tonal (RF-996)")
        assertTrue(statusBar.contains("IconButton("), "el zoom debe usar IconButton (RF-997)")
        assertTrue(statusBar.contains("MaterialTheme.typography"), "la barra debe usar tipografía del tema (RF-992)")
        assertFalse(statusBar.contains("size(24.dp)"), "el zoom no debe usar un objetivo táctil de 24 dp (RF-997)")
    }

    @Test
    fun `la barra de estado sale del archivo principal`() {
        val app = leer(appPath)
        assertTrue(app.contains("MarkupEditorStatusBar("), "MarkupEditorApp debe usar MarkupEditorStatusBar (RF-991)")
        for (inline in listOf("status_cursor", "status_lang_badge", "zoom_out_btn", "zoom_in_btn")) {
            assertFalse(app.contains(inline), "no debe quedar la barra de estado inline ($inline) en MarkupEditorApp")
        }
    }
}
