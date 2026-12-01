package com.example

import androidx.compose.ui.graphics.Color
import com.estrin217.tema.AppThemes
import com.estrin217.tema.SyntaxThemes
import com.example.util.CodeSyntax
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariantes de la spec 022: el bloque de código **no** tiene resaltador ni catálogo propios; los reutiliza
 * del módulo del editor.
 *
 * Son pruebas **puras** que leen el texto de los ficheros, con las dos reglas del proyecto (ver `MEMORY.md`):
 * cada recorrido **quita comentarios antes de buscar** y **se autocomprueba**, para que un KDoc que explique
 * por qué algo **no** está no dé verde, ni un recorrido vacío pase por vacío.
 *
 * La otra mitad de la spec (que el bloque se vea legible en claro y oscuro) **no** se puede comprobar aquí:
 * va a dispositivo (RF-134).
 */
class CodeSyntaxInvariantsTest {

    private companion object {
        const val APP = "src/main"
        const val JAVA = "$APP/java/com/example"
        const val RES = "$APP/res"

        const val SYNTAX = "$JAVA/util/CodeSyntax.kt"
        const val SHEET = "$JAVA/ui/CodeLanguageSheet.kt"
        const val READ_ONLY = "$JAVA/ui/ReadOnlyTextBlock.kt"
        const val EDITABLE = "$JAVA/ui/EditableTextBlock.kt"

        /** El módulo del editor, tal como se ve desde el directorio de `:app`. */
        const val EDITOR = "../editor-de-codigo/src/main/java"

        /** Lo que la app tenía duplicado y ya no puede volver. */
        val DUPLICADOS_QUE_SE_FUERON = listOf(
            "$JAVA/util/CodeHighlighter.kt",
            "$JAVA/ui/CodeLanguages.kt"
        )

        /** Piso de cualquier recorrido: si baja de aquí, el recorrido está roto, no el código. */
        const val MINIMO_DE_FICHEROS = 40

        private val COMENTARIOS = Regex("/\\*.*?\\*/|//[^\\n]*", RegexOption.DOT_MATCHES_ALL)

        fun leer(ruta: String): String = File(ruta).readText()

        /** Lee el fichero **quitando comentarios**, para que un KDoc no pueda dar verde un invariante. */
        fun leerCodigo(ruta: String): String = leer(ruta).replace(COMENTARIOS, "")

        /** Todos los `.kt` de `:app` bajo `src/main`, comprobando que el recorrido mira algo de verdad. */
        fun fuentesDeLaApp(): List<File> {
            val ficheros = File(JAVA).walkTopDown().filter { it.extension == "kt" }.toList()
            assertTrue(ficheros.size >= MINIMO_DE_FICHEROS, "el recorrido de `:app` está roto: solo ve ${ficheros.size} ficheros")
            return ficheros
        }
    }

    private fun leerCodigoComprobando(ruta: String, etiqueta: String): String {
        val texto = leer(ruta)
        assertTrue(texto.lines().size >= 5, "no se está leyendo $etiqueta ($ruta): el recorrido está roto")
        val codigo = leerCodigo(ruta)
        assertTrue(codigo.isNotBlank(), "el recorrido de $etiqueta ($ruta) se ha quedado sin código")
        return codigo
    }

    // ── RNF-77: no quedan copias muertas ────────────────────────────────────────────────────

    @Test
    fun `los ficheros duplicados ya no existen`() {
        DUPLICADOS_QUE_SE_FUERON.forEach { ruta ->
            assertFalse(File(ruta).exists(), "seguía existiendo el duplicado $ruta")
        }
    }

    @Test
    fun `ninguna fuente de la app menciona el resaltador ni el catalogo retirados`() {
        val supervivientes = fuentesDeLaApp()
            .filter { fichero ->
                val codigo = leerCodigo(fichero.path)
                codigo.contains("CodeHighlighter") || codigo.contains("CodeLanguages")
            }
            .map { it.name }

        assertTrue(supervivientes.isEmpty(), "quedan referencias al resaltador o al catálogo retirados: $supervivientes")
    }

    // ── RF-131 / RF-132: una sola implementación y un solo catálogo ─────────────────────────

    @Test
    fun `solo CodeSyntax conoce el catalogo del editor`() {
        val conCatalogo = fuentesDeLaApp()
            .filter { leerCodigo(it.path).contains("SupportedLanguage") }
            .map { it.name }

        assertEquals(listOf("CodeSyntax.kt"), conCatalogo, "el catálogo del editor debe conocerse SOLO en CodeSyntax")
    }

    @Test
    fun `ninguna fuente de la app define su propia tabla de palabras clave`() {
        val conTabla = fuentesDeLaApp()
            .filter { fichero ->
                val codigo = leerCodigo(fichero.path)
                codigo.contains("keywords = setOf(") || codigo.contains("LangConfig")
            }
            .map { it.name }

        assertTrue(conTabla.isEmpty(), "hay una tabla de resaltado propia en: $conTabla")
    }

    @Test
    fun `el selector se alimenta del catalogo compartido`() {
        val codigo = leerCodigoComprobando(SHEET, "la hoja de idiomas")

        assertTrue(codigo.contains("CodeSyntax.options()"), "la hoja no usa CodeSyntax.options()")
        assertFalse(codigo.contains("SupportedLanguage"), "la hoja enumera idiomas por su cuenta")
    }

    @Test
    fun `los dos bloques resaltan con la implementacion compartida`() {
        listOf(READ_ONLY to "el bloque de lectura", EDITABLE to "el bloque de edición").forEach { (ruta, etiqueta) ->
            val codigo = leerCodigoComprobando(ruta, etiqueta)
            assertTrue(codigo.contains("CodeSyntax.highlight("), "$etiqueta no llama al resaltador compartido")
        }
    }

    // ── RNF-78: el resaltado va dentro de un remember ───────────────────────────────────────

    @Test
    fun `el resaltado se memoriza por texto, idioma y paleta`() {
        // La paleta del tema es parte de la clave desde la spec 025, y no por prolijidad: si se queda fuera,
        // cambiar de tema no repinta el bloque y el texto conserva los colores del tema anterior.
        val memorizado = Regex("""remember\(\s*annotated\s*,\s*highlightLanguage\s*,\s*syntaxPalette\s*\)\s*\{[\s\S]{0,600}?CodeSyntax\.highlight\(""")

        listOf(READ_ONLY, EDITABLE).forEach { ruta ->
            val codigo = leerCodigoComprobando(ruta, ruta)
            assertTrue(memorizado.containsMatchIn(codigo), "${ruta} resalta sin memorizar: se recalcularía en cada fotograma")
        }
    }

    @Test
    fun `el bloque saca la paleta del tema activo`() {
        listOf(READ_ONLY, EDITABLE).forEach { ruta ->
            val codigo = leerCodigoComprobando(ruta, ruta)
            assertTrue(codigo.contains("LocalAppTheme.current"), "$ruta no lee el tema activo")
            assertTrue(codigo.contains("AppThemes.notePalette("), "$ruta no pide la paleta del bloque al catálogo")
        }
    }

    // ── RNF-76: la dependencia va en un solo sentido ────────────────────────────────────────

    @Test
    fun `el modulo del editor no conoce a la app`() {
        val ficheros = File(EDITOR).walkTopDown().filter { it.extension == "kt" }.toList()
        assertTrue(ficheros.size >= 30, "el recorrido del editor está roto: solo ve ${ficheros.size} ficheros")

        val infractores = ficheros
            .filter { leerCodigo(it.path).contains("com.example.") }
            .map { it.name }
        assertTrue(infractores.isEmpty(), "el editor menciona a la app: ${infractores}")
    }

    // ── RF-134: la paleta del bloque se conserva y no pinta fondo propio ────────────────────

    @Test
    fun `la paleta del bloque viene del tema y sin fondo propio`() {
        // Antes de la spec 025 el bloque traía su propia paleta, escrita a mano aquí (RF-134). Ahora la pone el
        // tema, y lo que se comprueba es que sigue siendo la de siempre para el tema de fábrica: si alguien
        // cambiara un acento del catálogo, las notas de quien no toca el tema cambiarían de color sin avisar.
        val tema = AppThemes.notePalette(AppThemes.byId(null))

        assertEquals(Color.Unspecified, tema.text, "el color base lo pone el tema Material, no el editor")
        assertEquals(Color.Unspecified, tema.background, "el bloque no pinta fondo propio")
        assertEquals(Color.Unspecified, tema.gutterBackground, "el bloque no pinta canal propio")

        assertEquals(Color(0xFF3B82F6), tema.keyword, "keyword")
        assertEquals(Color(0xFF16A34A), tema.string, "string")
        assertEquals(Color(0xFF8B93A3), tema.comment, "comment")
        assertEquals(Color(0xFF0891B2), tema.number, "number")
        assertEquals(Color(0xFFA855F7), tema.function, "function")
        assertEquals(Color(0xFF9333EA), tema.type, "type")
        assertEquals(Color(0xFF10B981), tema.annotation, "annotation")
    }

    @Test
    fun `un tema del editor cambia los acentos del bloque`() {
        // La otra mitad del cambio de la spec 025: el bloque sigue al tema, así que con Monokai los acentos son
        // los de Monokai. No es un accidente: es lo que se pidió, y esta prueba lo deja escrito.
        val tema = AppThemes.notePalette(AppThemes.byId("monokai"))

        assertEquals(SyntaxThemes.Monokai.keyword, tema.keyword, "keyword")
        assertEquals(SyntaxThemes.Monokai.string, tema.string, "string")
        assertEquals(Color.Unspecified, tema.background)
    }

    // ── RNF-80: cero cadenas nuevas ─────────────────────────────────────────────────────────

    @Test
    fun `las etiquetas traducidas siguen existiendo en values`() {
        val strings = leer("$RES/values/strings.xml")
        assertTrue(strings.contains("name=\"code_lang_plain\""), "falta code_lang_plain")
        assertTrue(strings.contains("name=\"code_lang_shell\""), "falta code_lang_shell")
    }
}
