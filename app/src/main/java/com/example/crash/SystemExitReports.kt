package com.example.crash

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Convierte en informe los cierres que **el sistema ya conoce** y que el manejador de excepciones
 * no puede ver (spec 020): ANR, crash nativo, señal, muerte por falta de memoria.
 *
 * Es la mitad Android de la decisión: lee `ApplicationExitInfo` (API 30+, y aquí el mínimo es 33),
 * elige con [SalidasDelSistema] y escribe con [CrashStore]. El motivo por el que existe es real: un
 * ANR no es una excepción, así que la app se cerraba sin dejar ni rastro que enviar.
 */
object SystemExitReports {

    private const val TAG = "SystemExitReports"

    /** La marca con la última salida ya informada; vive junto al informe. */
    const val NOMBRE_MARCA = "seen_exits.txt"

    /** Techo de la traza que se lee del sistema: un tombstone o un ANR caben de sobra. */
    private const val MAX_CARACTERES_TRAZA = 256 * 1024

    /**
     * Mira las salidas del sistema y, si hay una nueva, la escribe como informe pendiente.
     *
     * @return `true` si ha escrito un informe (y entonces toca anunciarlo).
     */
    suspend fun recoger(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val gestor = context.getSystemService(ActivityManager::class.java)
                ?: return@withContext false
            val marca = CrashMarker(File(CrashReporter.directorioDeInformes(context), NOMBRE_MARCA))
            val salidas = gestor.getHistoricalProcessExitReasons(context.packageName, 0, 0)
                .mapNotNull(::salidaDe)
            val nueva = SalidasDelSistema.elegirLaUltima(salidas, marca.leer())
                ?: return@withContext false
            CrashReporter.almacenDe(context).guardar(CrashReportText.construir(datosDe(nueva)))
            marca.guardar(nueva.marcaTiempo)
            true
        } catch (t: Throwable) {
            Log.e(TAG, "could not collect system exits", t)
            false
        }
    }

    /**
     * Traduce una salida del sistema a [SalidaDelSistema], o `null` si no es un fallo.
     *
     * Lo que se descarta a propósito: cierres pedidos por el usuario, actualizaciones, cambios de
     * permiso y los procesos vacíos que el sistema libera. Informarlos convertiría el aviso en ruido.
     */
    private fun salidaDe(info: ApplicationExitInfo): SalidaDelSistema? {
        val motivo = motivoDe(info.reason) ?: return null
        return SalidaDelSistema(
            motivo = motivo,
            marcaTiempo = info.timestamp,
            descripcion = info.description.orEmpty(),
            traza = trazaDe(info)
        )
    }

    private fun motivoDe(reason: Int): String? = when (reason) {
        ApplicationExitInfo.REASON_ANR -> "ANR"
        ApplicationExitInfo.REASON_CRASH -> "App crash"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "Native crash"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "Low memory kill"
        ApplicationExitInfo.REASON_SIGNALED -> "Killed by signal"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "Initialization failure"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "Excessive resource usage"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "Dependency died"
        else -> null
    }

    /** La traza que guardó el sistema, si la hay. Puede lanzar o ser enorme: se protege, se corta y se limpia. */
    private fun trazaDe(info: ApplicationExitInfo): String? = runCatching {
        info.traceInputStream?.bufferedReader()?.use { it.readText() }
    }.getOrNull()
        ?.take(MAX_CARACTERES_TRAZA)
        ?.let(SalidasDelSistema::textoImprimible)

    private fun datosDe(salida: SalidaDelSistema) = DatosInforme(
        versionApp = BuildConfig.VERSION_NAME,
        versionAndroid = Build.VERSION.RELEASE,
        dispositivo = "${Build.MANUFACTURER} ${Build.MODEL}",
        tipoBuild = if (BuildConfig.DEBUG) "DEBUG" else "RELEASE",
        hilo = "system",
        marcaTiempo = salida.marcaTiempo,
        traza = SalidasDelSistema.trazaDe(salida),
        motivo = salida.motivo
    )
}
