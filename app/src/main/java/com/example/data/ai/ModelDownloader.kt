package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed class DownloadState {
    data object Idle : DownloadState()
    data class Downloading(val progress: Float, val downloadedMb: Long, val totalMb: Long, val speedBytesPerSec: Long) : DownloadState()
    data class Completed(val file: File) : DownloadState()
    data class Failed(val error: String) : DownloadState()
}

class ModelDownloader(private val context: Context) {

    private val _state = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val state: StateFlow<DownloadState> = _state.asStateFlow()

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val modelsDir: File
        get() = File(context.filesDir, "models").also {
            it.mkdirs()
            File(it, ".nomedia").createNewFile()
        }

    /** Directorio privado de modelos; la importación (spec 052) escribe en el mismo sitio. */
    val modelsDirectory: File get() = modelsDir

    /** Nombres ya ocupados en disco, para resolver colisiones al importar (RF-466). */
    fun existingFileNames(): Set<String> =
        modelsDir.listFiles().orEmpty().filter { it.isFile }.mapTo(HashSet()) { it.name }

    /** Espacio libre en el directorio de modelos, en bytes. */
    fun freeSpaceBytes(): Long = modelsDir.usableSpace

    /**
     * `.gguf` locales que no pertenecen al catálogo (spec 052): el registro de importados se
     * deriva del disco, así un borrado externo se auto-sana (RF-472). Debe llamarse fuera del
     * hilo principal.
     */
    fun importedModels(catalog: List<OnDeviceModel>): List<OnDeviceModel> {
        val catalogNames = catalog.mapTo(HashSet()) { it.ggufFileName }
        return modelsDir.listFiles().orEmpty()
            .filter { it.isFile && it.name.endsWith(GGUF_EXTENSION, ignoreCase = true) }
            .filter { it.name !in catalogNames && isGgufFile(it) }
            .map { importedModelFrom(it.name, it.length()) }
            .sortedBy { it.fileSizeMb }
    }

    private var currentCall: okhttp3.Call? = null
    private var currentFile: File? = null

    fun getModelFile(model: OnDeviceModel): File? {
        val file = File(modelsDir, model.ggufFileName)
        return file.takeIf { isGgufFile(it) }
    }

    fun isDownloaded(model: OnDeviceModel): Boolean = isGgufFile(File(modelsDir, model.ggufFileName))

    fun getModelPath(model: OnDeviceModel): String? {
        return getModelFile(model)?.absolutePath
    }

    suspend fun download(model: OnDeviceModel) = withContext(Dispatchers.IO) {
        val file = File(modelsDir, model.ggufFileName)
        currentFile = file
        if (isGgufFile(file)) {
            _state.value = DownloadState.Completed(file)
            return@withContext
        }

        val downloadUrl = model.downloadUrl

        try {
            _state.value = DownloadState.Downloading(0f, 0, model.fileSizeMb.toLong(), 0L)
            val startTime = System.nanoTime()

            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "SecureNotes/3.0 (Android; arm64-v8a)")
                .build()

            currentCall = client.newCall(request)
            val response = currentCall!!.execute()

            if (!response.isSuccessful) {
                _state.value = DownloadState.Failed(context.getString(R.string.ai_err_http_status, response.code, response.message))
                return@withContext
            }

            val body = response.body
            val contentLength = body.contentLength()
            val totalBytes = if (contentLength > 0) contentLength else model.fileSizeMb * 1024L * 1024L

            FileOutputStream(file).use { output ->
                val buffer = ByteArray(32 * 1024)
                var bytesRead: Long = 0
                val inputStream = body.byteStream()

                while (true) {
                    val read = inputStream.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    bytesRead += read

                    if (totalBytes > 0) {
                        val progress = (bytesRead.toFloat() / totalBytes).coerceAtMost(1f)
                        val elapsedSecs = (System.nanoTime() - startTime).toDouble() / 1_000_000_000.0
                        val speed = if (elapsedSecs > 0) (bytesRead.toDouble() / elapsedSecs).toLong() else 0L
                        _state.value = DownloadState.Downloading(
                            progress = progress,
                            downloadedMb = bytesRead / (1024 * 1024),
                            totalMb = totalBytes / (1024 * 1024),
                            speedBytesPerSec = speed
                        )
                    }
                }
            }

            if (isGgufFile(file)) {
                _state.value = DownloadState.Completed(file)
                Log.i(TAG, "Model downloaded: ${file.absolutePath} (${file.length() / (1024*1024)}MB)")
            } else if (file.exists() && file.length() > 0) {
                file.delete()
                _state.value = DownloadState.Failed(context.getString(R.string.ai_err_download_invalid_gguf))
            } else {
                _state.value = DownloadState.Failed(context.getString(R.string.ai_err_download_empty))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Download failed", e)
                _state.value = DownloadState.Failed(e.message ?: context.getString(R.string.ai_err_download_failed))
        } finally {
            currentCall = null
        }
    }

    fun cancel() {
        currentCall?.cancel()
        currentCall = null
        currentFile?.let {
            if (it.exists()) {
                it.delete()
            }
        }
        currentFile = null
        _state.value = DownloadState.Idle
    }

    fun deleteModel(model: OnDeviceModel): Boolean {
        val deleted = File(modelsDir, model.ggufFileName).let { !it.exists() || it.delete() }
        _state.value = DownloadState.Idle
        return deleted
    }

    fun resetState() {
        _state.value = DownloadState.Idle
    }

    companion object {
        private const val TAG = "ModelDownloader"
    }
}
