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

    @Test
    fun `settings screens keep the typographic scale`() {
        for (file in languageFiles) {
            assertFalse(
                Regex("fontSize\\s*=").containsMatchIn(sinComentariosNiTextos(file)),
                "$file fija un tamaño de fuente a mano"
            )
        }
    }

    @Test
    fun `settings screens keep theme colors`() {
        for (file in languageFiles) {
            assertFalse(
                sinComentariosNiTextos(file).contains("Color(0x"),
                "$file usa un color literal"
            )
        }
    }

    @Test
    fun `settings screens use the mirrored forward icon`() {
        for (file in languageFiles) {
            assertFalse(
                sinComentariosNiTextos(file).contains("Icons.Default.ChevronRight"),
                "$file usa el chevron no espejado"
            )
        }
    }

    @Test
    fun `the switch row is a single accessible control`() {
        val source = sinComentariosNiTextos("src/main/java/com/example/ui/settings/SettingsComponents.kt")
        val body = source.substringAfter("fun SettingsSwitchRow(").substringBefore("fun SettingsActionRow(")
        assertTrue(body.contains("toggleable("), "la fila no es el objetivo de pulsación")
        assertTrue(body.contains("role = Role.Switch"), "la fila no se anuncia como interruptor")
        assertTrue(body.contains("onCheckedChange = null"), "el interruptor conserva su propio callback")
    }

    @Test
    fun `exclusive options use the shared selection row`() {
        for (file in listOf(
            "src/main/java/com/example/ui/settings/LanguageOptions.kt",
            "src/main/java/com/example/ui/settings/SettingsScreen.kt"
        )) {
            assertTrue(
                sinComentariosNiTextos(file).contains("SettingsSelectionRow("),
                "$file no usa la fila de selección compartida"
            )
        }
    }

    @Test
    fun `settings use the window size classes`() {
        val source = sinComentariosNiTextos("src/main/java/com/example/ui/settings/SettingsApp.kt")
        assertFalse(source.contains("maxWidth >="), "el hub volvió a comparar el ancho a mano")
        assertFalse(source.contains("600.dp"), "el hub volvió al umbral de 600 dp")
        assertTrue(source.contains("settingsLayoutFor("), "el hub no usa la clase de tamaño")
        assertTrue(source.contains("LargeTopAppBar("), "el hub perdió el título grande")
    }

    @Test
    fun `settings use expressive components`() {
        assertTrue(
            sinComentariosNiTextos("src/main/java/com/example/ui/settings/BackupRestoreScreen.kt")
                .contains("ButtonGroup("),
            "la copia volvió a botones sueltos"
        )
        assertTrue(
            sinComentariosNiTextos("src/full/java/com/example/ui/settings/DriveCloudSection.kt")
                .contains("LinearWavyProgressIndicator("),
            "la sincronización perdió el progreso ondulado"
        )
        assertTrue(
            sinComentariosNiTextos("src/main/java/com/example/ui/settings/SettingsComponents.kt")
                .contains("Emphasized"),
            "los estilos de énfasis desaparecieron"
        )
    }

    @Test
    fun `button groups do not receive a fixed width`() {
        // Material3 1.5.0 recorta el maxWidth del indicador de desbordamiento sin tocar el
        // minWidth fijo de fillMaxWidth y lanza IllegalArgumentException.
        val files = listOf(
            "src/main/java/com/example/ui/settings/BackupRestoreScreen.kt",
            "src/full/java/com/example/ui/settings/DriveCloudSection.kt",
            "src/main/java/com/example/ui/EditableTableBlock.kt"
        )
        for (file in files) {
            val calls = Regex("""ButtonGroup\([\s\S]*?\)\s*\{""")
                .findAll(sinComentariosNiTextos(file))
                .toList()
            assertTrue(calls.isNotEmpty(), "$file perdió su ButtonGroup")
            for (call in calls) {
                assertFalse(
                    call.value.contains("fillMaxWidth"),
                    "$file vuelve a pasar fillMaxWidth a ButtonGroup (bug de Material3 1.5.0)"
                )
            }
        }
    }

    @Test
    fun `privacy screen uses the shared settings language`() {
        val source = sinComentariosNiTextos("src/main/java/com/example/ui/settings/PrivacySettingsScreen.kt")
        for (component in listOf(
            "SettingsDialogShell(", "SettingsSelectionRow(", "SettingsActionRow(",
            "SettingsSecureField(", "SettingsGroupedCard(", "groupedCardShape("
        )) {
            assertTrue(source.contains(component), "Privacidad y Seguridad no usa $component")
        }
        assertFalse(source.contains("AlertDialog("), "Privacidad y Seguridad volvió a AlertDialog")
        assertFalse(
            source.contains("OutlinedSecureTextField("),
            "Privacidad y Seguridad volvió al campo seguro directo"
        )
    }

    @Test
    fun `backup screen uses the shared settings language`() {
        val source = sinComentariosNiTextos("src/main/java/com/example/ui/settings/BackupRestoreScreen.kt")
        for (component in listOf(
            "SettingsDialogShell(", "SettingsSelectionRow(", "SettingsActionRow(",
            "SettingsSecureField(", "SettingsGroupedCard(", "groupedCardShape("
        )) {
            assertTrue(source.contains(component), "Copia de seguridad no usa $component")
        }
        for (retired in listOf(
            "AlertDialog(", "OutlinedSecureTextField(", "OutlinedTextField(",
            "ExposedDropdownMenuBox("
        )) {
            assertFalse(source.contains(retired), "Copia de seguridad volvió a $retired")
        }
    }

    @Test
    fun `cloud section uses a button group and no manual font weights`() {
        val source = sinComentariosNiTextos("src/full/java/com/example/ui/settings/DriveCloudSection.kt")
        assertTrue(source.contains("ButtonGroup("), "la nube perdió el grupo de botones")
        assertFalse(
            Regex("fontWeight\\s*=").containsMatchIn(source),
            "la sección de nube fija un peso de fuente a mano"
        )
        assertFalse(
            Regex("fontWeight\\s*=").containsMatchIn(
                sinComentariosNiTextos("src/main/java/com/example/ui/settings/BackupRestoreScreen.kt")
            ),
            "Copia de seguridad fija un peso de fuente a mano"
        )
    }

    @Test
    fun `lock screen uses the shared settings language`() {
        val path = "src/main/java/com/example/ui/LockScreen.kt"
        val source = sinComentariosNiTextos(path)
        val raw = File(path).readText()
        for (component in listOf(
            "SettingsGroupedCard(", "SettingsSecureField(", "SettingsBadge("
        )) {
            assertTrue(source.contains(component), "Desbloqueo no usa $component")
        }
        for (tag in listOf("password_input", "unlock_button")) {
            assertTrue(raw.contains("testTag(\"$tag\")"), "Desbloqueo perdió el testTag $tag")
        }
        for (retired in listOf(
            "OutlinedSecureTextField(", "OutlinedCard(", "rememberSyncedTextFieldState(",
            "OutlinedTextFieldDefaults", "Color(0x", "fontSize =", "fontWeight ="
        )) {
            assertFalse(source.contains(retired), "Desbloqueo volvió a $retired")
        }
    }

    @Test
    fun `the secure shared field stays on approved screens`() {
        val allowed = setOf(
            "src/main/java/com/example/ui/settings/PrivacySettingsScreen.kt",
            "src/main/java/com/example/ui/settings/BackupRestoreScreen.kt",
            "src/main/java/com/example/ui/LockScreen.kt"
        )
        for (file in languageFiles - allowed) {
            assertFalse(
                sinComentariosNiTextos(file).contains("SettingsSecureField("),
                "$file usa SettingsSecureField fuera de las pantallas aprobadas"
            )
        }
    }

    private companion object {
        const val widgetsPath = "src/main/java/com/example/ui/settings/SettingsWidgets.kt"
        val filesWithoutRows = setOf(
            "src/main/java/com/example/ui/NoteEditorScreen.kt"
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
                "NoteEditorScreen.kt", "ShareFormatSheet.kt", "ManageTagsDialog.kt",
                "TagDialogParts.kt"
            ).map { "src/main/java/com/example/ui/$it" } +
            listOf("src/full/java/com/example/ui/settings/DriveCloudSection.kt")

        /** Superficies que hablan el lenguaje de ajustes; el editor de notas queda fuera. */
        val languageFiles = listOf(
            "SettingsApp.kt", "SettingsCategoryDetail.kt", "SettingsScreen.kt",
            "PrivacySettingsScreen.kt", "BackupRestoreScreen.kt", "StorageManagerScreen.kt",
            "AiSettingsScreen.kt", "AboutScreen.kt", "LicensesScreen.kt",
            "ChangelogSheet.kt", "UpdateInfoScreen.kt", "UpdateOverviewScreen.kt",
            "LanguageOptions.kt", "ThemePickerDialog.kt"
        ).map { "src/main/java/com/example/ui/settings/$it" } +
            listOf(
                "AttachmentAiSheet.kt", "MoreFormattingSheet.kt", "MoreOptionsDialog.kt",
                "ShareFormatSheet.kt", "ManageTagsDialog.kt", "TagDialogParts.kt"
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
