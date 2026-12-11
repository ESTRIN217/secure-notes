package com.example

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Spec 048, RF-396. Las pantallas de ajustes deben usar los componentes compartidos de
 * `SettingsComponents.kt`. Se vigila leyendo la fuente: cambiar un tile por otro es fácil y
 * ninguna prueba de comportamiento lo notaría en este host (Robolectric no corre en linux/aarch64).
 */
class SettingsComponentsInvariantsTest {

    @Test
    fun `settings screens do not use retired widgets`() {
        for (file in settingsScreens) {
            val source = sinComentariosNiTextos(file)
            for (retired in retiredWidgets) {
                assertFalse(source.contains(retired), "$file sigue usando $retired")
            }
        }
    }

    @Test
    fun `settings screens use shared components`() {
        // Estos dos archivos solo tenían imports/contenedores huérfanos: no hay filas que migrar.
        for (file in settingsScreens - filesWithoutRows) {
            val source = sinComentariosNiTextos(file)
            assertTrue(sharedComponents.any(source::contains), "$file no usa ningún componente compartido")
        }
    }

    @Test
    fun `the old widgets file is gone`() {
        assertFalse(File(widgetsPath).exists(), "SettingsWidgets.kt sigue vivo")
    }

    @Test
    fun `backup and storage lists keep horizontal padding`() {
        val padding = Regex("contentPadding\\s*=\\s*PaddingValues\\([^)]*start\\s*=\\s*16\\.dp[^)]*end\\s*=\\s*16\\.dp")
        for (file in listsWithCardsAtScreenEdge) {
            assertTrue(padding.containsMatchIn(sinComentariosNiTextos(file)), "$file perdió el padding horizontal de su LazyColumn")
        }
    }

    @Test
    fun `the update detail stacks its cards as one group`() {
        val source = File("src/main/java/com/example/ui/settings/UpdateInfoScreen.kt").readText()
        val info = source.substringAfter("item(key = \"info\"").substringBefore("item(key = \"changelog\"")
        assertTrue(info.isNotBlank(), "no se encontró el bloque de info")
        assertFalse(info.contains("count = 1"), "el detalle volvió a apilar tarjetas como grupos de uno")
        assertTrue(info.contains("groupedRowShape"), "la fila tamaño/fecha no usa la forma horizontal")
    }

    private companion object {
        const val widgetsPath = "src/main/java/com/example/ui/settings/SettingsWidgets.kt"
        val filesWithoutRows = setOf(
            "src/main/java/com/example/ui/NoteEditorScreen.kt",
            "src/main/java/com/example/ui/MoreFormattingSheet.kt"
        )

        val listsWithCardsAtScreenEdge = listOf(
            "src/main/java/com/example/ui/settings/BackupRestoreScreen.kt",
            "src/main/java/com/example/ui/settings/StorageManagerScreen.kt"
        )

        val settingsScreens = listOf(
            "SettingsApp.kt", "SettingsCategoryDetail.kt", "SettingsScreen.kt",
            "PrivacySettingsScreen.kt", "BackupRestoreScreen.kt", "StorageManagerScreen.kt",
            "AiSettingsScreen.kt", "AboutScreen.kt", "LicensesScreen.kt",
            "ChangelogSheet.kt", "UpdateInfoScreen.kt", "LanguageOptions.kt"
        ).map { "src/main/java/com/example/ui/settings/$it" } +
            listOf(
                "AttachmentAiSheet.kt", "MoreFormattingSheet.kt", "MoreOptionsDialog.kt",
                "NoteEditorScreen.kt", "ShareFormatSheet.kt"
            ).map { "src/main/java/com/example/ui/$it" } +
            listOf("src/full/java/com/example/ui/settings/DriveCloudSection.kt")

        // SettingsBadge vuelve a vivir en SettingsComponents.kt: no es un widget retirado.
        val retiredWidgets = listOf(
            "SettingsSectionTitle", "SettingsIconContainer", "SettingsCardGroup",
            "SettingsSwitchTile", "SettingsListTile"
        )

        val sharedComponents = listOf(
            "SettingsSectionHeader", "SettingsSwitchRow", "SettingsActionRow",
            "SettingsGroupedCard", "SettingsBadge", "groupedCardShape"
        )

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
