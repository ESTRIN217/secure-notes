package com.example.crash

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.BuildConfig
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Convierte en informe los cierres que **el sistema ya conoce** y que el manejador de excepciones
 * no puede ver (spec 020): ANR, crash nativo, crash de app, señal o muerte por falta de memoria.
 *
 * Es la mitad Android de la decisión: lee `ApplicationExitInfo` (API 30+, y en Android 10 o anterior
 * no hay salidas del sistema que leer), elige con [SalidasDelSistema] y escribe con [CrashStore].
 * El motivo por el que existe es real: un ANR no es una excepción, así que la app se cerraba sin
 * dejar ni rastro que enviar. No todo cierre se informa: una muerte forzada por el sistema no es un
 * fallo ([SalidasDelSistema.motivoInformable]).
 */
object SystemExitReports {

    /** La marca con la última salida ya informada; vive junto al informe. */
    const val NOMBRE_MARCA = "seen_exits.txt"

    /**
     * Mira las salidas del sistema y, si hay una nueva, la escribe como informe pendiente.
     *
     * @return `true` si ha escrito un informe (y entonces toca anunciarlo).
     */
    suspend fun recoger(context: Context): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@withContext false
        SalidasDelSistemaApi30.recoger(context)
    }
}

/**
 * Todo lo que toca `ApplicationExitInfo` (API 30) vive en este objeto aparte para que su clase no
 * se cargue en Android 10 o anterior.
 */
@RequiresApi(Build.VERSION_CODES.R)
private object SalidasDelSistemaApi30 {

    private const val TAG = "SystemExitReports"

    /** Techo de la traza que se lee del sistema: un tombstone o un ANR caben de sobra. */
    private const val MAX_CARACTERES_TRAZA = 256 * 1024

    fun recoger(context: Context): Boolean = try {
        val gestor = context.getSystemService(ActivityManager::class.java) ?: return false
        val marca = CrashMarker(File(CrashReporter.directorioDeInformes(context), SystemExitReports.NOMBRE_MARCA))
        val salidas = gestor.getHistoricalProcessExitReasons(context.packageName, 0, 0)
            .mapNotNull(::salidaDe)
        val nueva = SalidasDelSistema.elegirLaUltima(salidas, marca.leer()) ?: return false
        val almacen = CrashReporter.almacenDe(context)
        if (SalidasDelSistema.conservarInformeDelManejador(nueva.motivo, almacen.ultimaModificacion(), nueva.marcaTiempo)) {
            // El informe del manejador ya tiene la traza Java del mismo fallo; el del sistema
            // no puede sustituirlo. Se marca como vista para no volver a procesarla.
            marca.guardar(nueva.marcaTiempo)
            return false
        }
        almacen.guardar(CrashReportText.construir(datosDe(nueva)))
        marca.guardar(nueva.marcaTiempo)
        true
    } catch (t: Throwable) {
        Log.e(TAG, "could not collect system exits", t)
        false
    }

    /**
     * Traduce una salida del sistema a [SalidaDelSistema], o `null` si no es un fallo.
     *
     * La decisión de qué se informa vive en [SalidasDelSistema.motivoInformable]: aquí solo se
     * traduce el entero de Android a [TipoDeSalida]. Lo que se descarta a propósito: muertes por
     * falta de memoria o `SIGKILL`, cierres pedidos por el usuario, actualizaciones, cambios de
     * permiso y los procesos vacíos que el sistema libera. Informarlos convertiría el aviso en ruido.
     */
    private fun salidaDe(info: ApplicationExitInfo): SalidaDelSistema? {
        val senal = if (info.reason == ApplicationExitInfo.REASON_SIGNALED) info.status else 0
        val motivo = SalidasDelSistema.motivoInformable(tipoDe(info.reason), senal) ?: return null
        return SalidaDelSistema(
            motivo = motivo,
            marcaTiempo = info.timestamp,
            descripcion = info.description.orEmpty(),
            traza = trazaDe(info)
        )
    }

    private fun tipoDe(reason: Int): TipoDeSalida = when (reason) {
        ApplicationExitInfo.REASON_ANR -> TipoDeSalida.ANR
        ApplicationExitInfo.REASON_CRASH -> TipoDeSalida.CRASH
        ApplicationExitInfo.REASON_CRASH_NATIVE -> TipoDeSalida.CRASH_NATIVE
        ApplicationExitInfo.REASON_LOW_MEMORY -> TipoDeSalida.LOW_MEMORY
        ApplicationExitInfo.REASON_SIGNALED -> TipoDeSalida.SIGNALED
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> TipoDeSalida.INITIALIZATION_FAILURE
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> TipoDeSalida.EXCESSIVE_RESOURCE_USAGE
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> TipoDeSalida.DEPENDENCY_DIED
        else -> TipoDeSalida.OTHER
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
