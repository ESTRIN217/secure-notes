package com.example.data.ai

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** Progreso de una importación desde el almacenamiento compartido (spec 052). */
sealed class ImportState {
    data object Idle : ImportState()
    data class Copying(val progress: Float, val importedMb: Long, val totalMb: Long) : ImportState()
    data class Completed(val fileName: String) : ImportState()
    data class Failed(val message: String) : ImportState()
}

/**
 * Copia un `.gguf` elegido con el selector del sistema al directorio privado de modelos.
 * El `Context` solo resuelve la URI; la copia y la validación van en IO (RNF-257, RNF-259).
 */
class ModelImporter(
    private val context: Context,
    private val modelsDir: File
) {
    private val _state = MutableStateFlow<ImportState>(ImportState.Idle)
    val state: StateFlow<ImportState> = _state.asStateFlow()

    fun reset() {
        _state.value = ImportState.Idle
    }

    suspend fun import(uri: Uri, takenNames: Set<String>): Result<File> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val fileName = uniqueFileName(takenNames, sanitizeModelFileName(resolver.displayNameOf(uri)))
        val target = File(modelsDir, fileName)
        val partial = File(modelsDir, "$fileName.part")
        try {
            val totalBytes = resolver.sizeOf(uri)
            if (totalBytes > 0 && modelsDir.usableSpace < totalBytes + SPACE_MARGIN_BYTES) {
                return@withContext fail(context.getString(R.string.ai_import_no_space))
            }
            val source = resolver.openInputStream(uri)
                ?: return@withContext fail(context.getString(R.string.ai_import_open_failed))
            source.use { input ->
                partial.outputStream().use { output ->
                    copyWithProgress(input, output, totalBytes, publishProgress(totalBytes))
                }
            }
            if (!isGgufFile(partial)) {
                partial.delete()
                return@withContext fail(context.getString(R.string.ai_import_invalid_gguf))
            }
            if (!partial.renameTo(target)) {
                partial.delete()
                return@withContext fail(context.getString(R.string.ai_import_failed))
            }
            _state.value = ImportState.Completed(fileName)
            Result.success(target)
        } catch (e: CancellationException) {
            partial.delete()
            _state.value = ImportState.Idle
            throw e
        } catch (e: Exception) {
            partial.delete()
            Log.e(TAG, "Import failed", e)
            _state.value = ImportState.Failed(e.message ?: context.getString(R.string.ai_import_failed))
            Result.failure(e)
        }
    }

    private fun publishProgress(totalBytes: Long): (Long) -> Unit {
        var lastMb = -1L
        return { copied ->
            val copiedMb = copied / MIB
            if (copiedMb != lastMb) {
                lastMb = copiedMb
                _state.value = ImportState.Copying(
                    progress = if (totalBytes > 0) (copied.toFloat() / totalBytes).coerceAtMost(1f) else 0f,
                    importedMb = copiedMb,
                    totalMb = if (totalBytes > 0) totalBytes / MIB else 0
                )
            }
        }
    }

    private fun fail(message: String): Result<File> {
        _state.value = ImportState.Failed(message)
        return Result.failure(IllegalStateException(message))
    }

    companion object {
        private const val TAG = "ModelImporter"
    }
}

private const val MIB = 1024L * 1024L
private const val SPACE_MARGIN_BYTES = 64L * MIB
private const val COPY_BUFFER_BYTES = 32 * 1024

/** Copia en bloques comprobando cancelación entre bloques (RF-462/RF-463). */
internal suspend fun copyWithProgress(
    input: InputStream,
    output: OutputStream,
    totalBytes: Long,
    onCopied: (Long) -> Unit
) {
    val buffer = ByteArray(COPY_BUFFER_BYTES)
    var copied = 0L
    while (true) {
        currentCoroutineContext().ensureActive()
        val read = input.read(buffer)
        if (read == -1) break
        output.write(buffer, 0, read)
        copied += read
        onCopied(copied)
    }
}

/** Nombre seguro y siempre con extensión `.gguf` (RF-459): sin rutas ni caracteres problemáticos. */
internal fun sanitizeModelFileName(raw: String): String {
    val base = raw.substringAfterLast('/').substringAfterLast('\\').trim().ifBlank { "modelo.gguf" }
    val safe = base.replace(Regex("[^A-Za-z0-9._()\\- ]"), "_")
    return if (safe.endsWith(GGUF_EXTENSION, ignoreCase = true)) safe else safe + GGUF_EXTENSION
}

private fun ContentResolver.displayNameOf(uri: Uri): String {
    val fromProvider = query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
    return fromProvider ?: uri.lastPathSegment ?: "modelo.gguf"
}

private fun ContentResolver.sizeOf(uri: Uri): Long {
    val fromProvider = query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
    }
    return fromProvider ?: -1L
}
