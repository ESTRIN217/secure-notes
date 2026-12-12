package com.example

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 053, RNF-267. Las hojas migradas al lenguaje de ajustes no deben volver a las tarjetas con
 * borde ni a los divisores entre filas. Se vigila leyendo la fuente (sin comentarios ni textos):
 * es un cambio visual y ninguna prueba de comportamiento lo notaría en este host.
 */
class SheetsSettingsLanguageInvariantsTest {

    @Test
    fun `the sort sheet uses grouped settings rows`() {
        val source = sinComentariosNiTextos(mainListPath)
        assertTrue(source.contains("groupedCardShape"), "la hoja de ordenar no usa la forma agrupada")
        val row = functionBody(mainListPath, "fun SortOptionRow(")
        assertTrue(row.contains("surfaceContainer"), "SortOptionRow no usa la superficie compartida")
        assertFalse(row.contains("OutlinedCard"), "SortOptionRow volvió a la tarjeta con borde")
    }

    @Test
    fun `the block options sheet groups its actions`() {
        val body = functionBody(blockOptionsPath, "fun BlockOptionsSheet(")
        assertTrue(body.contains("groupByDivider"), "BlockOptionsSheet no agrupa por divisores")
        assertTrue(body.contains("groupedCardShape"), "BlockOptionsSheet no usa la forma agrupada")
    }

    @Test
    fun `the block insert menu uses the shared header and row grouping`() {
        val source = sinComentariosNiTextos(moreFormattingPath)
        assertTrue(source.contains("SettingsSectionHeader"), "el menú de bloques no usa la cabecera compartida")
        assertTrue(source.contains("shape = gridCardShape("), "el menú de bloques no agrupa por fila y columna")
        assertFalse(source.contains("OutlinedCard"), "el menú de bloques volvió a la tarjeta con borde")
    }

    @Test
    fun `the add attachment sheet uses settings rows and a grouped card`() {
        val body = functionBody(noteEditorSheetsPath, "fun NoteEditorVoiceFileSheet(")
        assertTrue(body.contains("SettingsActionRow"), "la hoja de adjuntos no usa filas compartidas")
        assertTrue(body.contains("SettingsGroupedCard"), "el grabador no va en una tarjeta agrupada")
        assertFalse(body.contains("AttachmentOptionCard"), "volvió la tarjeta propia de adjuntos")
    }

    @Test
    fun `session cards and their menu follow the settings language`() {
        val card = functionBody(chatHistoryPath, "fun ChatSessionCard(")
        assertTrue(card.contains("shape: RoundedCornerShape"), "ChatSessionCard no recibe la forma del grupo")
        assertFalse(card.contains("BorderStroke"), "la sesión activa volvió al borde")
        val menu = functionBody(chatHistoryPath, "private fun SheetAction(")
        assertTrue(menu.contains("SettingsActionRow"), "el menú de la sesión no usa la fila compartida")
        for (path in listOf(chatHistoryPath, chatSearchPath, assistantRailPath)) {
            val source = sinComentariosNiTextos(path)
            assertTrue(source.contains("itemsIndexed"), "$path no agrupa sus tarjetas")
            assertTrue(source.contains("shape = groupedCardShape("), "$path no pasa la forma agrupada")
        }
    }

    @Test
    fun `tag dialogs use the shared settings shell`() {
        for (path in listOf(createTagPath, editTagPath)) {
            val source = sinComentariosNiTextos(path)
            assertTrue(source.contains("TagDialogShell("), "$path no usa la superficie compartida")
            assertTrue(source.contains("TagColorPicker("), "$path no usa el selector agrupado")
            assertFalse(source.contains("OutlinedCard"), "$path volvió a la tarjeta con borde")
        }
    }

    private companion object {
        const val mainListPath = "src/main/java/com/example/ui/MainListScreen.kt"
        const val blockOptionsPath = "src/main/java/com/example/ui/BlockOptionsSheet.kt"
        const val moreFormattingPath = "src/main/java/com/example/ui/MoreFormattingSheet.kt"
        const val noteEditorSheetsPath = "src/main/java/com/example/ui/NoteEditorSheets.kt"
        const val chatHistoryPath = "src/main/java/com/example/ui/ChatHistoryScreen.kt"
        const val chatSearchPath = "src/main/java/com/example/ui/ChatSearchScreen.kt"
        const val assistantRailPath = "src/main/java/com/example/ui/chat/AssistantRail.kt"
        const val createTagPath = "src/main/java/com/example/ui/CreateTagDialog.kt"
        const val editTagPath = "src/main/java/com/example/ui/EditTagDialog.kt"

        /** Cuerpo de la función desde su firma hasta su llave de cierre, ya sin comentarios. */
        fun functionBody(path: String, signature: String): String {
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

        /**
         * Primera `{` fuera de la lista de parámetros: los valores por defecto pueden traer
         * lambdas `{}` y no son el cuerpo.
         */
        fun bodyOpeningBrace(source: String, start: Int): Int {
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

        /**
         * Quita comentarios y literales con un escáner lineal: un KDoc que explica por qué algo
         * NO está no debe contar. Un regex con `.*?` sobre archivos grandes desborda el stack.
         */
        fun sinComentariosNiTextos(path: String): String {
            val text = File(path).readText()
            val out = StringBuilder()
            var i = 0
            var inBlock = false
            var inLine = false
            var inString = false
            var escaped = false
            while (i < text.length) {
                val c = text[i]
                val next = if (i + 1 < text.length) text[i + 1] else '\u0000'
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
    }
}
