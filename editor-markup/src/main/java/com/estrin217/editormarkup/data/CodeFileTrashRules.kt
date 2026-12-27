package com.estrin217.editormarkup.data

import com.estrin217.editormarkup.data.model.CodeFile
import java.util.concurrent.TimeUnit

const val CODE_FILE_TRASH_RETENTION_DAYS = 90L

fun CodeFile.isInTrash(): Boolean = isDeleted

fun CodeFile.pastTrashRetention(nowMillis: Long): Boolean {
    if (!isDeleted || deletedAt <= 0L) return false
    val cutoff = nowMillis - TimeUnit.DAYS.toMillis(CODE_FILE_TRASH_RETENTION_DAYS)
    return deletedAt < cutoff
}

fun CodeFile.hasLocalPhysicalFile(): Boolean = uriString.isNullOrBlank() && !filePath.isNullOrBlank()

fun CodeFile.nameCollisionWithActiveFiles(activeNames: Set<String>): Boolean =
    activeNames.any { it.equals(name, ignoreCase = true) }
