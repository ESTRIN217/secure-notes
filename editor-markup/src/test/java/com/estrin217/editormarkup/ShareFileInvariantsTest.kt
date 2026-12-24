package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariantes de fuentes del menú «Compartir» (spec 092, RF-1037, RF-1038, RNF-483).
 */
class ShareFileInvariantsTest {

    private companion object {
        const val SHARE_PATH = "src/main/java/com/estrin217/editormarkup/utils/ShareFile.kt"
        const val APP_PATH = "src/main/java/com/estrin217/editormarkup/ui/MarkupEditorApp.kt"
        const val RES = "src/main/res"
    }

    private fun sinComentarios(texto: String): String {
        val sinBloques = texto.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), " ")
        return sinBloques.lines().joinToString("\n") { linea -> linea.substringBefore("//") }
    }

    private fun leerComprobando(ruta: String): String {
        val texto = File(ruta).readText()
        assertTrue(texto.lines().size >= 5, "no se está leyendo $ruta")
        return texto
    }

    @Test
    fun `compartir envia el archivo con EXTRA_STREAM y permiso de lectura`() {
        val codigo = sinComentarios(leerComprobando(SHARE_PATH))

        assertTrue(codigo.contains("FileProvider.getUriForFile"), "debe obtener una URI del FileProvider")
        assertTrue(codigo.contains("Intent.EXTRA_STREAM"), "debe adjuntar el archivo con EXTRA_STREAM")
        assertTrue(codigo.contains("ClipData.newRawUri"), "debe propagar la URI al selector")
        assertTrue(codigo.contains("FLAG_GRANT_READ_URI_PERMISSION"), "debe conceder lectura al destino")
        assertFalse(codigo.contains("Intent.EXTRA_TEXT"), "no debe enviar solo el texto")
    }

    @Test
    fun `el editor usa el compartidor de archivos y ya no pega el texto`() {
        val app = sinComentarios(leerComprobando(APP_PATH))

        assertTrue(app.contains("ShareFile.intentParaCompartir"), "el menú debe usar el compartidor de archivos")
        assertFalse(app.contains("Intent.EXTRA_TEXT"), "el menú no debe seguir enviando EXTRA_TEXT")
    }

    @Test
    fun `la etiqueta dice Compartir en todos los locales del editor`() {
        val esperadas = mapOf(
            "values" to "Share",
            "values-b+es+419" to "Compartir",
            "values-es-rES" to "Compartir",
            "values-es-rVE" to "Compartir",
            "values-fr" to "Partager",
            "values-it" to "Condividi",
            "values-pt-rBR" to "Compartilhar",
            "values-pt-rPT" to "Partilhar"
        )
        for ((locale, texto) in esperadas) {
            val strings = leerComprobando("$RES/$locale/strings.xml")
            assertTrue(
                strings.contains("<string name=\"share_script\">$texto</string>"),
                "en $locale la etiqueta debe ser «$texto»"
            )
        }
    }
}
