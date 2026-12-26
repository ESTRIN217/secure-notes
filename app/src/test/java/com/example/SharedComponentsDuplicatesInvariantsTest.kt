package com.example

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 099. Vigila, leyendo la fuente (sin comentarios ni textos), que los duplicados
 * migrados consumen las piezas compartidas de `com.estrin217.tema.components`.
 */
class SharedComponentsDuplicatesInvariantsTest {

    // Rutas relativas al directorio del módulo `:app`.
    private val manageTagsDialogPath = "src/main/java/com/example/ui/ManageTagsDialog.kt"
    private val floatingNoteCardPath = "src/main/java/com/example/ui/floating/FloatingNoteCard.kt"
    private val aiSettingsScreenPath = "src/main/java/com/example/ui/settings/AiSettingsScreen.kt"
    private val updateOverviewScreenPath = "src/main/java/com/example/ui/settings/UpdateOverviewScreen.kt"
    private val editableDrawingBlockPath = "src/main/java/com/example/ui/EditableDrawingBlock.kt"
    private val pageBlockSheetPath = "src/main/java/com/example/ui/PageBlockSheet.kt"
    private val noteEditorDialogsPath = "src/main/java/com/example/ui/NoteEditorDialogs.kt"
    private val meetingTextPath = "src/main/java/com/example/ui/meeting/MeetingText.kt"
    private val pdfViewerScreenPath = "../visor-pdf/src/main/java/com/example/ui/PdfViewerScreen.kt"
    private val visorPdfBuildScriptPath = "../visor-pdf/build.gradle.kts"
    private val noteEditorScreenPath = "src/main/java/com/example/ui/NoteEditorScreen.kt"
    private val floatingEditorToolbarPath = "src/main/java/com/example/ui/FloatingEditorToolbar.kt"

    @Test
    fun `the manage tags dialog uses the shared dialog shell`() {
        val source = sinComentariosNiTextos(manageTagsDialogPath)
        assertTrue(source.contains("SettingsDialogShell("), "ManageTagsDialog no usa la superficie compartida")
        assertFalse(source.contains("Dialog(onDismissRequest"), "ManageTagsDialog volvió a crear el diálogo a mano")
    }

    @Test
    fun `the recent notes tab of the floating note card uses the shared search bar`() {
        val body = functionBody(floatingNoteCardPath, "private fun FloatingRecentNotesTab(")
        assertTrue(body.contains("SettingsSearchBar("), "la búsqueda de Recientes no usa el buscador compartido")
        assertFalse(body.contains("OutlinedTextField("), "la búsqueda de Recientes volvió a un campo con borde")
    }

    @Test
    fun `the note editor uses the markup search replace bar instead of the inline bar`() {
        val noteEditor = sinComentariosNiTextos(noteEditorScreenPath)
        assertTrue(noteEditor.contains("SearchReplaceBar("), "el editor de notas no usa la barra de Markup")
        assertFalse(noteEditor.contains("InlineSearchBar("), "el editor de notas volvió a la barra inline")
        val toolbar = sinComentariosNiTextos(floatingEditorToolbarPath)
        assertFalse(toolbar.contains("InlineSearchBar"), "el toolbar conserva la barra inline")
        assertFalse(toolbar.contains("EditorToolbarMode.SEARCH"), "el toolbar conserva el modo SEARCH")
    }

    @Test
    fun `the model option row uses the shared selection row`() {
        val body = functionBody(aiSettingsScreenPath, "private fun ModelOptionRow(")
        assertTrue(body.contains("SettingsSelectionRow("), "ModelOptionRow no usa la fila de selección compartida")
        assertFalse(body.contains("RadioButton("), "ModelOptionRow volvió a su radio manual")
    }

    @Test
    fun `the installer method sheet rows use the shared selection row`() {
        val body = functionBody(updateOverviewScreenPath, "private fun InstallerMethodSheet(")
        assertTrue(body.contains("SettingsSelectionRow("), "el selector de instalador no usa la fila de selección compartida")
        assertFalse(body.contains("RadioButton("), "el selector de instalador volvió a su radio manual")
        assertTrue(body.contains("groupedCardShape("), "el selector de instalador no forma grupo con las filas")
    }

    @Test
    fun `the drawing palette points use the shared selection row`() {
        val source = sinComentariosNiTextos(editableDrawingBlockPath)
        assertTrue(source.contains("SettingsSelectionRow("), "los puntos de color no usan la fila de selección compartida")
        assertFalse(source.contains("selectable("), "los puntos de color volvieron a selectable manual")
    }

    @Test
    fun `the page block link field uses the shared text field`() {
        val body = functionBody(pageBlockSheetPath, "private fun PageBlockUploadTab(")
        assertTrue(body.contains("SettingsTextField("), "el campo de enlace no usa el campo compartido")
        assertFalse(body.contains("OutlinedTextField("), "el campo de enlace volvió a un campo con borde")
    }

    @Test
    fun `the equation latex field uses the shared text field`() {
        val body = functionBody(noteEditorDialogsPath, "private fun EquationLatexField(")
        assertTrue(body.contains("SettingsTextField("), "el campo LaTeX no usa el campo compartido")
        assertFalse(body.contains("OutlinedTextField("), "el campo LaTeX volvió a un campo con borde")
    }

    @Test
    fun `the meeting field syncs through the shared bridge`() {
        val body = functionBody(meetingTextPath, "internal fun MeetingField(")
        assertTrue(body.contains("rememberSyncedTextFieldState("), "MeetingField no usa el puente compartido")
        assertFalse(body.contains("LaunchedEffect(value)"), "MeetingField vuelve a sincronizar a mano")
        assertFalse(body.contains("snapshotFlow"), "MeetingField vuelve a sincronizar con snapshotFlow")
    }

    @Test
    fun `the pdf viewer uses the shared state bridge`() {
        val source = sinComentariosNiTextos(pdfViewerScreenPath)
        assertTrue(source.contains("import com.estrin217.tema.components.rememberSyncedTextFieldState"),
            "PdfViewerScreen no importa el puente compartido")
        assertFalse(source.contains("fun rememberSyncedPageState("),
            "PdfViewerScreen vuelve a definir su puente local")
    }

    @Test
    fun `the visor pdf module depends on tema`() {
        val source = File(visorPdfBuildScriptPath).readText()
        assertTrue(source.contains("project(\":tema\")"), "el módulo visor-pdf no depende de :tema")
    }

    // ---------------------------------------------------------------------
    // Helpers (misma técnica que SheetsSettingsLanguageInvariantsTest).
    // ---------------------------------------------------------------------

    private fun sinComentariosNiTextos(path: String): String {
        val text = File(path).readText()
        val out = StringBuilder()
        var i = 0
        var inBlock = false
        var inLine = false
        var inString = false
        var escaped = false
        while (i < text.length) {
            val c = text[i]
            val next = if (i + 1 < text.length) text[i + 1] else ' '
            when {
                inBlock -> {
                    if (c == '*' && next == '/') { inBlock = false; i++ }
                    i++
                }
                inLine -> {
                    if (c == '\n') { inLine = false; out.append('\n') }
                    i++
                }
                inString -> {
                    when {
                        escaped -> escaped = false
                        c == '\\' -> escaped = true
                        c == '"' -> { inString = false; out.append("\"\"") }
                    }
                    i++
                }
                c == '/' && next == '*' -> { inBlock = true; i += 2 }
                c == '/' && next == '/' -> { inLine = true; i += 2 }
                c == '"' -> { inString = true; i++ }
                else -> { out.append(c); i++ }
            }
        }
        return out.toString()
    }

    private fun functionBody(path: String, signature: String): String {
        val source = sinComentariosNiTextos(path)
        val start = source.indexOf(signature)
        assertTrue(start >= 0, "no se encontró $signature en $path")
        val bodyStart = bodyOpeningBrace(source, start)
        var depth = 0
        for (i in bodyStart until source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(start, i + 1)
                }
            }
        }
        return source.substring(start)
    }

    private fun bodyOpeningBrace(source: String, start: Int): Int {
        var parens = 0
        for (i in start until source.length) {
            when (source[i]) {
                '(' -> parens++
                ')' -> parens--
                '{' -> if (parens == 0) return i
            }
        }
        return start
    }
}
