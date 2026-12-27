package com.estrin217.editormarkup

import com.estrin217.editormarkup.data.CODE_FILE_TRASH_RETENTION_DAYS
import com.estrin217.editormarkup.data.hasLocalPhysicalFile
import com.estrin217.editormarkup.data.isInTrash
import com.estrin217.editormarkup.data.nameCollisionWithActiveFiles
import com.estrin217.editormarkup.data.pastTrashRetention
import com.estrin217.editormarkup.data.model.CodeFile
import com.estrin217.editormarkup.syntax.SupportedLanguage
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class CodeFileTrashRulesTest {

    private fun file(
        name: String = "main.kt",
        isDeleted: Boolean = false,
        deletedAt: Long = 0L,
        filePath: String? = null,
        uriString: String? = null
    ) = CodeFile(
        name = name,
        language = SupportedLanguage.fromFileName(name),
        isDeleted = isDeleted,
        deletedAt = deletedAt,
        filePath = filePath,
        uriString = uriString
    )

    @Test
    fun `trash state is separate from active state`() {
        assertFalse(file().isInTrash())
        assertTrue(file(isDeleted = true).isInTrash())
    }

    @Test
    fun `retention lasts ninety days`() {
        val now = TimeUnit.DAYS.toMillis(1000)
        val cutoff = now - TimeUnit.DAYS.toMillis(CODE_FILE_TRASH_RETENTION_DAYS)
        assertFalse(file(isDeleted = true, deletedAt = cutoff).pastTrashRetention(now))
        assertTrue(file(isDeleted = true, deletedAt = cutoff - 1).pastTrashRetention(now))
        assertFalse(file(isDeleted = false, deletedAt = cutoff - 1).pastTrashRetention(now))
    }

    @Test
    fun `only local paths count as physical files`() {
        assertTrue(file(filePath = "/tmp/main.kt").hasLocalPhysicalFile())
        assertFalse(file(uriString = "content://tree/main.kt", filePath = "/tmp/main.kt").hasLocalPhysicalFile())
        assertFalse(file(uriString = null, filePath = null).hasLocalPhysicalFile())
    }

    @Test
    fun `trashed names do not participate in active-name collision`() {
        val trashed = file(name = "main.kt", isDeleted = true)
        assertFalse(trashed.nameCollisionWithActiveFiles(emptySet()))
        assertTrue(trashed.nameCollisionWithActiveFiles(setOf("MAIN.KT")))
    }
}
