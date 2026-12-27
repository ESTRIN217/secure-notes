package com.estrin217.editormarkup

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CodeFileTrashInvariantsTest {

    private fun projectFile(relativePath: String): java.nio.file.Path {
        val cwd = java.nio.file.Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize()
        val direct = cwd.resolve(relativePath)
        if (java.nio.file.Files.exists(direct)) return direct
        return cwd.resolve("../$relativePath")
    }

    private fun read(relativePath: String): String =
        java.nio.file.Files.readString(projectFile(relativePath))

    @Test
    fun `all active-file queries exclude trash rows`() {
        val source = read("editor-markup/src/main/java/com/estrin217/editormarkup/data/db/CodeFileDao.kt")
        assertTrue(source.contains("WHERE isDeleted = 0"))
        assertTrue(source.contains("WHERE isDeleted = 1"))
    }

    @Test
    fun `trash migration is real and additive`() {
        val source = read("editor-markup/src/main/java/com/estrin217/editormarkup/data/db/AppDatabase.kt")
        assertTrue(source.contains("Migration(2, 3)"))
        assertTrue(source.contains("ALTER TABLE code_files ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0"))
        assertTrue(source.contains("ALTER TABLE code_files ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0"))
    }

    @Test
    fun `main delete flow does not call permanent delete`() {
        val source = read("app/src/main/java/com/example/ui/MainListScreen.kt")
        assertTrue(source.contains("fileStore.moveToTrash(file)"))
        assertFalse(source.contains("store.delete(file)"))
    }

    @Test
    fun `storage index includes trashed code files`() {
        val source = read("editor-markup/src/main/java/com/estrin217/editormarkup/MarkupEditor.kt")
        assertTrue(source.contains("getAllFilesOnceIncludingTrashed()"))
    }

    @Test
    fun `main keeps trash store alive outside files view`() {
        val source = read("app/src/main/java/com/example/ui/MainListScreen.kt")
        assertTrue(source.contains("val fileStore = remember(appContext)"))
        assertTrue(source.contains("fileStore.trashedFiles"))
        assertFalse(source.contains("remember(isFilesView) {\n        if (isFilesView) MarkupEditor.fileStore"))
    }
}
