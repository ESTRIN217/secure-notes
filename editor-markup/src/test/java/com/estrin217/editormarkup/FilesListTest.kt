package com.estrin217.editormarkup

import com.estrin217.editormarkup.data.model.CodeFile
import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.editormarkup.ui.filterCodeFiles
import com.estrin217.editormarkup.ui.uniqueCodeFileName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FilesListTest {

    private fun file(name: String): CodeFile =
        CodeFile(id = 0, name = name, language = SupportedLanguage.fromFileName(name), updatedAt = 1L)

    @Test
    fun `empty query returns the list untouched`() {
        val files = listOf(file("main.kt"), file("config.yaml"))
        assertEquals(files, filterCodeFiles(files, ""))
        assertEquals(files, filterCodeFiles(files, "   "))
    }

    @Test
    fun `filter ignores case and trims the query`() {
        val files = listOf(file("Main.kt"), file("config.yaml"), file("readme.md"))
        assertEquals(listOf(file("Main.kt")), filterCodeFiles(files, "  main "))
        assertEquals(listOf(file("config.yaml")), filterCodeFiles(files, "YAML"))
        assertEquals(emptyList<CodeFile>(), filterCodeFiles(files, "no-existe"))
    }

    @Test
    fun `unique name keeps the original when there is no collision`() {
        assertEquals("main.kt", uniqueCodeFileName("main.kt", setOf("other.kt")))
    }

    @Test
    fun `unique name adds a numeric suffix before the extension`() {
        assertEquals("main (1).kt", uniqueCodeFileName("main.kt", setOf("main.kt")))
        assertEquals("main (2).kt", uniqueCodeFileName("main.kt", setOf("main.kt", "main (1).kt")))
    }

    @Test
    fun `unique name works with names without extension`() {
        assertEquals("Dockerfile (1)", uniqueCodeFileName("Dockerfile", setOf("Dockerfile")))
    }

    @Test
    fun `unique name treats a leading dot as part of the name`() {
        assertEquals(".env (1)", uniqueCodeFileName(".env", setOf(".env")))
    }
}
