package com.example.data.ai

import android.content.Context
import android.util.Log
import com.example.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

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

    @Volatile
    private var currentCall: okhttp3.Call? = null

    @Volatile
    private var currentPartial: File? = null

    @Volatile
    private var cancelRequested = false

    private val busy = AtomicBoolean(false)

    fun getModelFile(model: OnDeviceModel): File? {
        val file = File(modelsDir, model.ggufFileName)
        return file.takeIf { isGgufFile(it) }
    }

    fun isDownloaded(model: OnDeviceModel): Boolean = isGgufFile(File(modelsDir, model.ggufFileName))

    fun getModelPath(model: OnDeviceModel): String? {
        return getModelFile(model)?.absolutePath
    }

    suspend fun download(model: OnDeviceModel) = withContext(Dispatchers.IO) {
        if (!busy.compareAndSet(false, true)) return@withContext
        val file = File(modelsDir, model.ggufFileName)
        val partial = partialFileFor(file)
        try {
            if (isGgufFile(file)) {
                _state.value = DownloadState.Completed(file)
                return@withContext
            }
            cancelRequested = false
            currentPartial = partial
            partial.delete()
            downloadToPartial(model, partial)
            currentCoroutineContext().ensureActive()
            if (cancelRequested) {
                partial.delete()
                _state.value = DownloadState.Idle
                return@withContext
            }
            if (_state.value is DownloadState.Failed) {
                partial.delete()
                return@withContext
            }
            finishDownload(partial, file, model)
        } catch (e: CancellationException) {
            currentCall?.cancel()
            partial.delete()
            _state.value = DownloadState.Idle
            throw e
        } catch (e: Exception) {
            partial.delete()
            currentCoroutineContext().ensureActive()
            if (cancelRequested) {
                partial.delete()
                _state.value = DownloadState.Idle
                return@withContext
            }
            Log.e(TAG, "Download failed", e)
            _state.value = DownloadState.Failed(
                e.message ?: context.getString(R.string.ai_err_download_failed)
            )
        } finally {
            currentCall = null
            if (currentPartial == partial) currentPartial = null
            busy.set(false)
        }
    }

    private suspend fun downloadToPartial(model: OnDeviceModel, partial: File) {
        _state.value = DownloadState.Downloading(0f, 0, model.fileSizeMb.toLong(), 0L)
        val startTime = System.nanoTime()
        val request = Request.Builder()
            .url(model.downloadUrl)
            .header("User-Agent", "SecureNotes/3.0 (Android; arm64-v8a)")
            .build()
        currentCall = client.newCall(request)
        currentCall!!.execute().use { response ->
            if (!response.isSuccessful) {
                _state.value = DownloadState.Failed(
                    context.getString(R.string.ai_err_http_status, response.code, response.message)
                )
                return
            }
            val body = response.body
            val contentLength = body.contentLength()
            val totalBytes = if (contentLength > 0) contentLength else model.fileSizeMb * MIB
            val bytesRead = writeResponseBody(body.byteStream(), partial, totalBytes, startTime)
            if (!isCompleteDownload(bytesRead, contentLength)) {
                partial.delete()
                _state.value = DownloadState.Failed(context.getString(R.string.ai_err_download_failed))
            }
        }
    }

    private suspend fun writeResponseBody(
        inputStream: java.io.InputStream,
        partial: File,
        totalBytes: Long,
        startTime: Long
    ): Long {
        val throttle = DownloadProgressThrottle()
        var bytesRead = 0L
        FileOutputStream(partial).use { output ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val read = inputStream.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                bytesRead += read
                val now = System.nanoTime()
                if (throttle.shouldEmit(now) && totalBytes > 0) {
                    publishProgress(bytesRead, totalBytes, now - startTime)
                }
            }
        }
        return bytesRead
    }

    private fun publishProgress(bytesRead: Long, totalBytes: Long, elapsedNanos: Long) {
        val elapsedSecs = elapsedNanos.toDouble() / 1_000_000_000.0
        val speed = if (elapsedSecs > 0) (bytesRead.toDouble() / elapsedSecs).toLong() else 0L
        _state.value = DownloadState.Downloading(
            progress = (bytesRead.toFloat() / totalBytes).coerceAtMost(1f),
            downloadedMb = bytesRead / MIB,
            totalMb = totalBytes / MIB,
            speedBytesPerSec = speed
        )
    }

    private fun finishDownload(partial: File, file: File, model: OnDeviceModel) {
        if (!isGgufFile(partial)) {
            val hadBytes = partial.length() > 0L
            partial.delete()
            _state.value = DownloadState.Failed(
                if (hadBytes) context.getString(R.string.ai_err_download_invalid_gguf)
                else context.getString(R.string.ai_err_download_empty)
            )
            return
        }
        if (file.exists() && !file.delete()) {
            partial.delete()
            _state.value = DownloadState.Failed(context.getString(R.string.ai_err_download_failed))
            return
        }
        if (!partial.renameTo(file)) {
            partial.delete()
            _state.value = DownloadState.Failed(context.getString(R.string.ai_err_download_failed))
            return
        }
        _state.value = DownloadState.Completed(file)
        Log.i(TAG, "Model downloaded: ${file.absolutePath} (${file.length() / MIB}MB) [${model.id}]")
    }

    fun cancel() {
        cancelRequested = true
        currentCall?.cancel()
        currentPartial?.let { if (it.exists()) it.delete() }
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
        private const val MIB = 1024L * 1024L
    }
}
