package com.estrin217.editormarkup.data

import android.content.Context
import android.net.Uri
import com.estrin217.editormarkup.data.model.CodeFile
import com.estrin217.editormarkup.data.repository.CodeFileRepository
import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.editormarkup.ui.NewFileTemplate
import com.estrin217.editormarkup.ui.uniqueCodeFileName
import com.estrin217.editormarkup.utils.CodeFileLocalPath
import com.estrin217.editormarkup.utils.FileImportExportHelper
import com.estrin217.editormarkup.utils.FileStorageManager
import kotlinx.coroutines.flow.Flow

/** Resultado de abrir o importar un documento externo (spec 081, RF-947). */
sealed interface ExternalFileOutcome {
    data class Opened(val file: CodeFile) : ExternalFileOutcome
    data object TooLarge : ExternalFileOutcome
    data object Unreadable : ExternalFileOutcome
}

/**
 * Almacén de archivos del editor visto desde fuera del editor (spec 081).
 *
 * Es la puerta por la que `:app` lista, crea, borra, abre en sitio e importa archivos sin cargar el estado
 * completo de edición del `MarkupEditorViewModel`. Todo el I/O del contenido va por `CodeFileRepository`, que
 * usa `Dispatchers.IO`.
 */
class CodeFileStore(
    private val repository: CodeFileRepository,
    private val context: Context
) {

    val files: Flow<List<CodeFile>> = repository.allFiles

    val trashedFiles: Flow<List<CodeFile>> = repository.trashedFiles

    suspend fun moveToTrash(file: CodeFile) {
        repository.moveToTrash(file)
    }

    suspend fun restoreFromTrash(file: CodeFile): Result<Unit> {
        return repository.restoreFromTrash(file)
    }

    suspend fun deletePermanently(file: CodeFile): Result<Unit> {
        return repository.deletePermanently(file)
    }

    suspend fun purgeOldTrashedFiles(nowMillis: Long): Int {
        return repository.purgeOldTrashedFiles(nowMillis)
    }

    suspend fun emptyTrash(): Int {
        return repository.emptyTrash()
    }

    suspend fun delete(file: CodeFile) {
        repository.deleteFile(file)
    }

    /** Crea un archivo nuevo en `code_files` con la plantilla de su lenguaje (RF-949, RF-950). */
    suspend fun create(name: String, language: SupportedLanguage): CodeFile {
        val initialContent = NewFileTemplate.initialContent(language)
        val newFile = CodeFile(
            name = name.ifBlank { "script.${language.fileExtension}" },
            content = "",
            language = language,
            updatedAt = System.currentTimeMillis()
        )
        val id = repository.saveFile(newFile, initialContent)
        return newFile.copy(id = id, content = initialContent)
    }

    /**
     * Vincula un documento externo por SAF y lo edita **en su sitio** (RF-945…RF-948): la entrada guarda su
     * `uriString` y el contenido sigue viviendo en el documento original. Si ya existe una entrada con ese
     * nombre se reutiliza en vez de duplicarla.
     */
    suspend fun openInPlace(uri: Uri): ExternalFileOutcome {
        if (FileImportExportHelper.isOversize(context, uri)) return ExternalFileOutcome.TooLarge
        val info = FileImportExportHelper.readExternalFile(context, uri) ?: return ExternalFileOutcome.Unreadable
        val existing = repository.getFileByName(info.name)
        val now = System.currentTimeMillis()
        val target = existing?.copy(
            content = "",
            language = info.language,
            uriString = info.uriString,
            filePath = info.filePath,
            updatedAt = now
        ) ?: CodeFile(
            name = info.name,
            content = "",
            language = info.language,
            uriString = info.uriString,
            filePath = info.filePath,
            updatedAt = now
        )
        val id = repository.saveFile(target, info.content)
        return ExternalFileOutcome.Opened(target.copy(id = id, content = info.content))
    }

    /**
     * Copia el documento externo al almacén propio del editor (RF-952…RF-954): la entrada no conserva la URI y
     * el contenido se escribe en `code_files`. Si el nombre ya existe, la copia usa un nombre único.
     */
    suspend fun importCopy(uri: Uri): ExternalFileOutcome {
        if (FileImportExportHelper.isOversize(context, uri)) return ExternalFileOutcome.TooLarge
        val info = FileImportExportHelper.readExternalFile(context, uri) ?: return ExternalFileOutcome.Unreadable
        val existingNames = (repository.allFilesOnce().map { it.name } + physicalFileNames()).toSet()
        val baseName = info.name.ifBlank { "archivo_importado.${info.language.fileExtension}" }
        val target = CodeFile(
            name = uniqueCodeFileName(baseName, existingNames),
            content = "",
            language = info.language,
            uriString = null,
            filePath = null,
            updatedAt = System.currentTimeMillis()
        )
        val id = repository.saveFile(target, info.content)
        return ExternalFileOutcome.Opened(target.copy(id = id, content = info.content))
    }

    /**
     * Ruta local del archivo en `code_files`, o `null` si no vive en el disco de la app (solo SAF).
     * La nota la usa para enlazar el archivo sin copiarlo (spec 105).
     */
    fun localPathOf(file: CodeFile): String? =
        CodeFileLocalPath.resolve(file, FileStorageManager.getStorageDirectory(context).absolutePath)

    private fun physicalFileNames(): Set<String> =
        FileStorageManager.getStorageDirectory(context).list()?.toSet().orEmpty()
}
