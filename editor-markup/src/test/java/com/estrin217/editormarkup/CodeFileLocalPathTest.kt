package com.estrin217.editormarkup

import com.estrin217.editormarkup.data.model.CodeFile
import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.editormarkup.utils.CodeFileLocalPath
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * Resolución de la ruta local de un archivo interno para enlazarlo desde una nota sin copiarlo.
 */
class CodeFileLocalPathTest {

    private val storage = "/data/user/0/com.estrin217.securenotes/files/code_files"

    private fun fila(
        name: String = "main.kt",
        filePath: String? = null,
        uriString: String? = null
    ) = CodeFile(
        name = name,
        language = SupportedLanguage.fromFileName(name),
        filePath = filePath,
        uriString = uriString
    )

    @Test
    fun `una ruta absoluta de code files se conserva`() {
        val path = "$storage/notas.md"
        assertEquals(path, CodeFileLocalPath.resolve(fila("notas.md", filePath = path), storage))
    }

    @Test
    fun `el prefijo file se normaliza a la ruta`() {
        val path = "$storage/a.kt"
        assertEquals(path, CodeFileLocalPath.resolve(fila("a.kt", filePath = "file://$path"), storage))
    }

    @Test
    fun `sin filePath se usa el archivo dentro de code files`() {
        assertEquals("$storage/script.py", CodeFileLocalPath.resolve(fila("script.py"), storage))
    }

    @Test
    fun `una uri de contenido en uriString no tiene ruta local`() {
        assertNull(
            CodeFileLocalPath.resolve(
                fila("b.kt", uriString = "content://com.android.providers/downloads/document/42"),
                storage
            )
        )
    }

    @Test
    fun `una uri de contenido en filePath no tiene ruta local`() {
        assertNull(CodeFileLocalPath.resolve(fila("b2.kt", filePath = "content://x/document/43"), storage))
    }

    @Test
    fun `un nombre en blanco sin ruta no resuelve nada`() {
        assertNull(CodeFileLocalPath.resolve(fila("   "), storage))
    }
}
