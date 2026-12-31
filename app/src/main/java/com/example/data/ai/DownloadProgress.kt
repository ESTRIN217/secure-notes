package com.example.data.ai

import java.io.File

/** Intervalo mínimo entre publicaciones de progreso de una descarga (spec 112, RF-1). */
internal const val DOWNLOAD_PROGRESS_INTERVAL_NANOS = 200_000_000L

/**
 * Limita la frecuencia de emisiones de progreso para que la UI no se recomponga cientos de
 * veces por segundo (spec 112, RF-1). Decide solo con tiempo inyectado: pura y parcial.
 */
internal class DownloadProgressThrottle(
    private val intervalNanos: Long = DOWNLOAD_PROGRESS_INTERVAL_NANOS
) {
    private var lastEmitNanos: Long? = null

    fun shouldEmit(nowNanos: Long): Boolean {
        val last = lastEmitNanos
        if (last != null && nowNanos - last < intervalNanos) return false
        lastEmitNanos = nowNanos
        return true
    }
}

/** El temporal se escribe junto al destino para que el renombrado sea atómico (RF-3). */
internal fun partialFileFor(target: File): File = File(target.parentFile, "${target.name}.part")

/** Sin `Content-Length` la única señal de fin es que el bucle llegue a EOF (RF-3). */
internal fun isCompleteDownload(bytesRead: Long, contentLength: Long): Boolean =
    contentLength <= 0L || bytesRead >= contentLength
