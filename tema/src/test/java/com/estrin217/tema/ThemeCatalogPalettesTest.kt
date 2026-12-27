package com.estrin217.tema

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Las cuatro paletas históricas del editor de código llegaron a `:tema` **sin cambiar de valor** (spec 025,
 * RF-159, RNF-103); `VSCodeDark` se corrigió después para seguir VS Code Dark Modern (spec 106);
 * `Fluent2` se añadió con el tema Windows 11 Fluent 2 (spec 107).
 *
 * Es una mudanza de código, y una mudanza no puede cambiar lo que se muda. Estas pruebas escriben los 22 valores
 * de cada paleta para que, si alguien «limpia» un color, da por hecho que un tema se puede retocar aquí o
 * arrastra un cambio de la spec 022, se entere en la prueba y no en un dispositivo.
 */
class ThemeCatalogPalettesTest {

    @Test
    fun `la paleta de VS Code Dark Modern sigue la definicion de Microsoft`() {
        val tema = SyntaxThemes.VSCodeDark

        assertEquals("vscode_dark", tema.id, "id")
        assertEquals(0xFF1F1F1F.toInt(), tema.background.argb(), "background")
        assertEquals(0xFF1F1F1F.toInt(), tema.gutterBackground.argb(), "gutterBackground")
        assertEquals(0xFF282828.toInt(), tema.activeLineBackground.argb(), "activeLineBackground")
        assertEquals(0xFFCCCCCC.toInt(), tema.text.argb(), "text")
        assertEquals(0xFF6E7681.toInt(), tema.lineNumber.argb(), "lineNumber")
        assertEquals(0xFFCCCCCC.toInt(), tema.activeLineNumber.argb(), "activeLineNumber")
        assertEquals(0xFF569CD6.toInt(), tema.keyword.argb(), "keyword")
        assertEquals(0xFFCE9178.toInt(), tema.string.argb(), "string")
        assertEquals(0xFF6A9955.toInt(), tema.comment.argb(), "comment")
        assertEquals(0xFFB5CEA8.toInt(), tema.number.argb(), "number")
        assertEquals(0xFFDCDCAA.toInt(), tema.function.argb(), "function")
        assertEquals(0xFF9CDCFE.toInt(), tema.variable.argb(), "variable")
        assertEquals(0xFF9CDCFE.toInt(), tema.propertyKey.argb(), "propertyKey")
        assertEquals(0xFFD4D4D4.toInt(), tema.operator.argb(), "operator")
        assertEquals(0xFFCCCCCC.toInt(), tema.punctuation.argb(), "punctuation")
        assertEquals(0xFF569CD6.toInt(), tema.booleanNull.argb(), "booleanNull")
        assertEquals(0xFF4EC9B0.toInt(), tema.annotation.argb(), "annotation")
        assertEquals(0xFF4EC9B0.toInt(), tema.type.argb(), "type")
        assertEquals(0xFF9E6A03.toInt(), tema.searchMatchBackground.argb(), "searchMatchBackground")
    }

    @Test
    fun `la paleta de One Dark sigue siendo la de siempre`() {
        val tema = SyntaxThemes.OneDark

        assertEquals("one_dark", tema.id, "id")
        assertEquals(0xFF1E1E2E.toInt(), tema.background.argb(), "background")
        assertEquals(0xFF181825.toInt(), tema.gutterBackground.argb(), "gutterBackground")
        assertEquals(0xFF28283D.toInt(), tema.activeLineBackground.argb(), "activeLineBackground")
        assertEquals(0xFFCDD6F4.toInt(), tema.text.argb(), "text")
        assertEquals(0xFF6C7086.toInt(), tema.lineNumber.argb(), "lineNumber")
        assertEquals(0xFF89B4FA.toInt(), tema.activeLineNumber.argb(), "activeLineNumber")
        assertEquals(0xFFCBA6F7.toInt(), tema.keyword.argb(), "keyword")
        assertEquals(0xFFA6E3A1.toInt(), tema.string.argb(), "string")
        assertEquals(0xFF7F849C.toInt(), tema.comment.argb(), "comment")
        assertEquals(0xFFFAB387.toInt(), tema.number.argb(), "number")
        assertEquals(0xFF89B4FA.toInt(), tema.function.argb(), "function")
        assertEquals(0xFFF38BA8.toInt(), tema.variable.argb(), "variable")
        assertEquals(0xFF89DCEB.toInt(), tema.propertyKey.argb(), "propertyKey")
        assertEquals(0xFF94E2D5.toInt(), tema.operator.argb(), "operator")
        assertEquals(0xFFBAC2DE.toInt(), tema.punctuation.argb(), "punctuation")
        assertEquals(0xFFF9E2AF.toInt(), tema.booleanNull.argb(), "booleanNull")
        assertEquals(0xFFF9E2AF.toInt(), tema.annotation.argb(), "annotation")
        assertEquals(0xFF89DCEB.toInt(), tema.type.argb(), "type")
        assertEquals(0x66F9E2AF.toInt(), tema.searchMatchBackground.argb(), "searchMatchBackground")
    }

    @Test
    fun `la paleta de Monokai sigue siendo la de siempre`() {
        val tema = SyntaxThemes.Monokai

        assertEquals("monokai", tema.id, "id")
        assertEquals(0xFF272822.toInt(), tema.background.argb(), "background")
        assertEquals(0xFF1E1F1C.toInt(), tema.gutterBackground.argb(), "gutterBackground")
        assertEquals(0xFF3E3D32.toInt(), tema.activeLineBackground.argb(), "activeLineBackground")
        assertEquals(0xFFF8F8F2.toInt(), tema.text.argb(), "text")
        assertEquals(0xFF75715E.toInt(), tema.lineNumber.argb(), "lineNumber")
        assertEquals(0xFFFD971F.toInt(), tema.activeLineNumber.argb(), "activeLineNumber")
        assertEquals(0xFFF92672.toInt(), tema.keyword.argb(), "keyword")
        assertEquals(0xFFE6DB74.toInt(), tema.string.argb(), "string")
        assertEquals(0xFF75715E.toInt(), tema.comment.argb(), "comment")
        assertEquals(0xFFAE81FF.toInt(), tema.number.argb(), "number")
        assertEquals(0xFFA6E22E.toInt(), tema.function.argb(), "function")
        assertEquals(0xFFFD971F.toInt(), tema.variable.argb(), "variable")
        assertEquals(0xFF66D9EF.toInt(), tema.propertyKey.argb(), "propertyKey")
        assertEquals(0xFFF92672.toInt(), tema.operator.argb(), "operator")
        assertEquals(0xFFF8F8F2.toInt(), tema.punctuation.argb(), "punctuation")
        assertEquals(0xFFAE81FF.toInt(), tema.booleanNull.argb(), "booleanNull")
        assertEquals(0xFFE6DB74.toInt(), tema.annotation.argb(), "annotation")
        assertEquals(0xFF66D9EF.toInt(), tema.type.argb(), "type")
        assertEquals(0x66FFE792.toInt(), tema.searchMatchBackground.argb(), "searchMatchBackground")
    }

    @Test
    fun `la paleta de GitHub Light sigue siendo la de siempre`() {
        val tema = SyntaxThemes.GitHubLight

        assertEquals("github_light", tema.id, "id")
        assertEquals(0xFFF6F8FA.toInt(), tema.background.argb(), "background")
        assertEquals(0xFFEBEEF2.toInt(), tema.gutterBackground.argb(), "gutterBackground")
        assertEquals(0xFFE1E4E8.toInt(), tema.activeLineBackground.argb(), "activeLineBackground")
        assertEquals(0xFF24292E.toInt(), tema.text.argb(), "text")
        assertEquals(0xFF959DA5.toInt(), tema.lineNumber.argb(), "lineNumber")
        assertEquals(0xFF0366D6.toInt(), tema.activeLineNumber.argb(), "activeLineNumber")
        assertEquals(0xFFD73A49.toInt(), tema.keyword.argb(), "keyword")
        assertEquals(0xFF032F62.toInt(), tema.string.argb(), "string")
        assertEquals(0xFF6A737D.toInt(), tema.comment.argb(), "comment")
        assertEquals(0xFF005CC5.toInt(), tema.number.argb(), "number")
        assertEquals(0xFF6F42C1.toInt(), tema.function.argb(), "function")
        assertEquals(0xFFE36209.toInt(), tema.variable.argb(), "variable")
        assertEquals(0xFF22863A.toInt(), tema.propertyKey.argb(), "propertyKey")
        assertEquals(0xFFD73A49.toInt(), tema.operator.argb(), "operator")
        assertEquals(0xFF24292E.toInt(), tema.punctuation.argb(), "punctuation")
        assertEquals(0xFF005CC5.toInt(), tema.booleanNull.argb(), "booleanNull")
        assertEquals(0xFF6F42C1.toInt(), tema.annotation.argb(), "annotation")
        assertEquals(0xFF005CC5.toInt(), tema.type.argb(), "type")
        assertEquals(0x66FFD33D.toInt(), tema.searchMatchBackground.argb(), "searchMatchBackground")
    }

    @Test
    fun `la paleta de Windows 11 Fluent 2 usa los colores claros de Fluent`() {
        val tema = SyntaxThemes.Fluent2
        assertEquals("windows_11_fluent", tema.id, "id")
        assertEquals(false, tema.isDark, "isDark")
        assertEquals(0xFFFFFFFF.toInt(), tema.background.argb(), "background")
        assertEquals(0xFFFAFAFA.toInt(), tema.gutterBackground.argb(), "gutterBackground")
        assertEquals(0xFFF3F3F3.toInt(), tema.activeLineBackground.argb(), "activeLineBackground")
        assertEquals(0xFF1B1B1B.toInt(), tema.text.argb(), "text")
        assertEquals(0xFF5D5D5D.toInt(), tema.lineNumber.argb(), "lineNumber")
        assertEquals(0xFF005FB8.toInt(), tema.activeLineNumber.argb(), "activeLineNumber")
        assertEquals(0xFF005FB8.toInt(), tema.keyword.argb(), "keyword")
        assertEquals(0xFF107C10.toInt(), tema.string.argb(), "string")
        assertEquals(0xFF5D5D5D.toInt(), tema.comment.argb(), "comment")
        assertEquals(0xFF9D5D00.toInt(), tema.number.argb(), "number")
        assertEquals(0xFF744DA9.toInt(), tema.function.argb(), "function")
        assertEquals(0xFFC42B1C.toInt(), tema.variable.argb(), "variable")
        assertEquals(0xFF00696D.toInt(), tema.propertyKey.argb(), "propertyKey")
        assertEquals(0xFF4F4F4F.toInt(), tema.operator.argb(), "operator")
        assertEquals(0xFF1B1B1B.toInt(), tema.punctuation.argb(), "punctuation")
        assertEquals(0xFF005FB8.toInt(), tema.booleanNull.argb(), "booleanNull")
        assertEquals(0xFF038387.toInt(), tema.annotation.argb(), "annotation")
        assertEquals(0xFF00696D.toInt(), tema.type.argb(), "type")
        assertEquals(0x66FFD54F.toInt(), tema.searchMatchBackground.argb(), "searchMatchBackground")
    }
    @Test
    fun `las cuatro paletas historicas conservan su orden y las nuevas se anaden`() {
        assertEquals(
            listOf(
                "vscode_dark", "one_dark", "monokai", "github_light",
                "light", "tokyo_night", "dracula", "nord", "solarized_dark", "github_dark", "black_amoled",
                "windows_11_fluent",
            ),
            SyntaxThemes.all.map { it.id },
            "las cuatro paletas del editor se quedan primero y las nuevas se añaden detrás",
        )
    }

    @Test
    fun `solo GitHub Light, Light y Windows 11 Fluent 2 son temas claros`() {
        val claros = SyntaxThemes.all.filter { !it.isDark }.map { it.id }

        assertEquals(
            listOf("github_light", "light", "windows_11_fluent"),
            claros,
            "GitHub Light, Light y Windows 11 Fluent 2 son los únicos temas claros",
        )
    }

    @Test
    fun `ninguna paleta tiene un color sin especificar`() {
        // La paleta del editor se pinta entera —fondo, canal, línea activa—, así que un `Color.Unspecified` en
        // una de ellas se vería como un agujero en la pantalla. El `Unspecified` es solo para el bloque de nota,
        // y para eso está `forNoteBlock()`.
        val sinEspecificar = SyntaxThemes.all.flatMap { tema ->
            tema.roles().filter { (_, color) -> color == Color.Unspecified }.map { "${tema.id}.${it.first}" }
        }

        assertTrue(sinEspecificar.isEmpty(), "paletas con colores sin especificar: $sinEspecificar")
    }

    @Test
    fun `el texto de cada paleta no es su fondo`() {
        SyntaxThemes.all.forEach { tema ->
            assertNotEquals(tema.background, tema.text, "${tema.id} pinta el texto igual que el fondo")
        }
    }

    /**
     * Los 22 campos de una paleta, con su nombre, para no repetirlos en cada aserción.
     *
     * Es la lista completa a propósito: un recorrido que se olvidara de un campo dejaría ese campo sin comprobar,
     * y este es justo el fichero donde un valor cambiado tiene que notarse.
     */
    private fun SyntaxTheme.roles(): List<Pair<String, Color>> = listOf(
        "background" to background,
        "gutterBackground" to gutterBackground,
        "activeLineBackground" to activeLineBackground,
        "text" to text,
        "lineNumber" to lineNumber,
        "activeLineNumber" to activeLineNumber,
        "keyword" to keyword,
        "string" to string,
        "comment" to comment,
        "number" to number,
        "function" to function,
        "variable" to variable,
        "propertyKey" to propertyKey,
        "operator" to operator,
        "punctuation" to punctuation,
        "booleanNull" to booleanNull,
        "annotation" to annotation,
        "type" to type,
        "searchMatchBackground" to searchMatchBackground,
    )
}