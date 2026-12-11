package com.example.data.updates

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.Log
import com.example.BuildConfig
import rikka.shizuku.Shizuku
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** Resultado de instalar el APK ya descargado (enmienda a la spec 049). */
sealed class InstallOutcome {
    /** La sesión del instalador del sistema quedó lanzada; el resultado llega al receptor. */
    data object SessionCommitted : InstallOutcome()

    /** Falta el permiso de «instalar aplicaciones desconocidas». */
    data object NeedsInstallPermission : InstallOutcome()

    /** Root o Shizuku instalaron sin diálogo del sistema. */
    data object Installed : InstallOutcome()

    data class Failed(
        val failure: InstallFailure,
        val detail: String? = null
    ) : InstallOutcome()
}

/**
 * Instala el APK descargado con el método elegido: instalador del sistema, root o Shizuku.
 *
 * Root y Shizuku reciben el APK por stdin/descriptor: el proceso privilegiado no puede leer el
 * directorio privado de la app, así que nunca se le pasa una ruta. Ambos reclaman además la autoría
 * de la actualización (`pm set-installer`) y la instalan como propia (`-i`), lo que permite que
 * Android las trate como actualizaciones de la app (RF-507).
 */
class AppInstaller(private val context: Context) {

    fun isShizukuAvailable(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun hasShizukuPermission(): Boolean = runCatching {
        isShizukuAvailable() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    /** Pide permiso a Shizuku. Debe llamarse desde el hilo principal; el resultado llega al callback. */
    fun requestShizukuPermission(requestCode: Int, onResult: (Boolean) -> Unit) {
        if (!isShizukuAvailable()) {
            onResult(false)
            return
        }
        lateinit var listener: Shizuku.OnRequestPermissionResultListener
        listener = Shizuku.OnRequestPermissionResultListener { code, grantResult ->
            if (code == requestCode) {
                Shizuku.removeRequestPermissionResultListener(listener)
                onResult(grantResult == PackageManager.PERMISSION_GRANTED)
            }
        }
        Shizuku.addRequestPermissionResultListener(listener)
        Shizuku.requestPermission(requestCode)
    }

    /**
     * Comprueba el acceso root ejecutando `id -u` (dispara el aviso del gestor de root). Bloquea:
     * llamarla fuera del hilo principal. Un watchdog destruye el proceso si el usuario no responde.
     */
    fun hasRootAccess(): Boolean = runCatching {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id -u"))
        val watchdog = Thread {
            runCatching {
                Thread.sleep(ROOT_PROBE_TIMEOUT_MS)
                process.destroy()
            }
        }
        watchdog.isDaemon = true
        watchdog.start()
        try {
            val output = process.inputStream.bufferedReader().use { it.readText() }
            process.waitFor()
            process.exitValue() == 0 && output.trim() == "0"
        } finally {
            watchdog.interrupt()
            process.destroy()
        }
    }.getOrDefault(false)

    /**
     * Instala el APK con [method]. El resultado llega siempre en el hilo principal; root y Shizuku
     * hacen su trabajo fuera de él.
     */
    fun install(apk: File, method: InstallMethod, onResult: (InstallOutcome) -> Unit) {
        when (method) {
            InstallMethod.ANDROID -> runInBackground(onResult) { commitSystemSession(apk) }
            InstallMethod.ROOT -> runInBackground(onResult) { installWithRoot(apk) }
            InstallMethod.SHIZUKU -> installWithShizuku(apk, onResult)
        }
    }

    /**
     * Instalador del sistema por sesión (RF-504): con `USER_ACTION_NOT_REQUIRED` Android puede
     * instalar sin diálogo cuando la app es dueña de sus actualizaciones; si no, entregará la
     * confirmación pendiente al receptor.
     */
    private fun commitSystemSession(apk: File): InstallOutcome {
        if (!context.packageManager.canRequestPackageInstalls()) {
            return InstallOutcome.NeedsInstallPermission
        }
        val installer = context.packageManager.packageInstaller
        var sessionId = -1
        return runCatching {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apk.length())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
            }
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite(APK_ENTRY, 0, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                // FLAG_MUTABLE: el instalador rellena el estado de la sesión en el Intent.
                val callback = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, UpdateInstallReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                session.commit(callback.intentSender)
            }
            InstallOutcome.SessionCommitted
        }.getOrElse { e ->
            if (sessionId >= 0) runCatching { installer.abandonSession(sessionId) }
            Log.e(TAG, "installer session failed", e)
            InstallOutcome.Failed(InstallFailure.GENERIC, e.message)
        }
    }

    private fun installWithRoot(apk: File): InstallOutcome = runCatching {
        val packageName = context.packageName
        val command = "pm set-installer $packageName $packageName >/dev/null 2>&1; " +
            "pm install -r -i $packageName -S ${apk.length()}"
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        feedAndWait(process, apk)
    }.getOrElse { InstallOutcome.Failed(InstallFailure.GENERIC, it.message) }

    /**
     * Shizuku: se enlaza un user service ([ShellInstaller]) que corre con su identidad; el APK
     * viaja por descriptor de fichero. Si el servicio no responde en cinco minutos, se abandona
     * y se desenlaza (RF-508).
     */
    private fun installWithShizuku(apk: File, onResult: (InstallOutcome) -> Unit) {
        if (!isShizukuAvailable()) {
            onResult(InstallOutcome.Failed(InstallFailure.GENERIC, SHIZUKU_NOT_RUNNING))
            return
        }
        if (!hasShizukuPermission()) {
            onResult(InstallOutcome.Failed(InstallFailure.BLOCKED, SHIZUKU_PERMISSION_DENIED))
            return
        }
        val args = Shizuku.UserServiceArgs(
            ComponentName(context.packageName, ShellInstaller::class.java.name)
        )
            .daemon(false)
            .tag("ShellInstaller")
            .processNameSuffix("installer")
            .version(BuildConfig.VERSION_CODE)
            .debuggable(BuildConfig.DEBUG)
        val handler = Handler(Looper.getMainLooper())
        val finished = AtomicBoolean(false)
        var connection: ServiceConnection? = null

        fun finish(outcome: InstallOutcome) {
            if (!finished.compareAndSet(false, true)) return
            handler.removeCallbacksAndMessages(null)
            connection?.let { runCatching { Shizuku.unbindUserService(args, it, true) } }
            onResult(outcome)
        }

        handler.postDelayed({ finish(InstallOutcome.Failed(InstallFailure.TIMEOUT)) }, SHIZUKU_TIMEOUT_MS)
        val newConnection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                Thread {
                    val outcome = runCatching {
                        val service = ShellInstallerClient(binder)
                        ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY).use { apkFd ->
                            val exit = service.install(apkFd, apk.length(), context.packageName)
                            if (exit == 0) {
                                InstallOutcome.Installed
                            } else {
                                val output = service.lastOutput()
                                InstallOutcome.Failed(
                                    installFailureFromOutput(output),
                                    output.trim().ifBlank { "exit $exit" }
                                )
                            }
                        }
                    }.getOrElse { InstallOutcome.Failed(InstallFailure.GENERIC, it.message) }
                    handler.post { finish(outcome) }
                }.start()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                handler.post { finish(InstallOutcome.Failed(InstallFailure.GENERIC, SHIZUKU_DISCONNECTED)) }
            }
        }
        connection = newConnection
        runCatching { Shizuku.bindUserService(args, newConnection) }
            .onFailure { finish(InstallOutcome.Failed(InstallFailure.GENERIC, it.message)) }
    }

    private fun feedAndWait(process: Process, apk: File): InstallOutcome {
        process.outputStream.use { stdin -> apk.inputStream().use { it.copyTo(stdin) } }
        val output = process.inputStream.bufferedReader().use { it.readText() } +
            process.errorStream.bufferedReader().use { it.readText() }
        if (!process.waitFor(INSTALL_TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
            process.destroy()
            return InstallOutcome.Failed(InstallFailure.TIMEOUT)
        }
        return if (process.exitValue() == 0 && !output.contains("Failure")) {
            InstallOutcome.Installed
        } else {
            InstallOutcome.Failed(
                installFailureFromOutput(output),
                output.trim().ifBlank { "exit ${process.exitValue()}" }
            )
        }
    }

    private fun runInBackground(onResult: (InstallOutcome) -> Unit, block: () -> InstallOutcome) {
        Thread {
            val outcome = block()
            Handler(Looper.getMainLooper()).post { onResult(outcome) }
        }.start()
    }

    companion object {
        private const val TAG = "AppInstaller"
        private const val APK_ENTRY = "base.apk"
        private const val INSTALL_TIMEOUT_MINUTES = 2L
        private const val ROOT_PROBE_TIMEOUT_MS = 60_000L
        private const val SHIZUKU_TIMEOUT_MS = 5 * 60 * 1_000L
        private const val SHIZUKU_NOT_RUNNING = "Shizuku is not running"
        private const val SHIZUKU_PERMISSION_DENIED = "Shizuku permission denied"
        private const val SHIZUKU_DISCONNECTED = "Shizuku service disconnected"
    }
}
