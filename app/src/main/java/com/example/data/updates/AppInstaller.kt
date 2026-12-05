package com.example.data.updates

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import rikka.shizuku.Shizuku
import java.io.File
import java.util.concurrent.TimeUnit

/** Resultado de instalar el APK ya descargado (enmienda a la spec 049). */
sealed class InstallOutcome {
    /** El instalador del sistema está abierto; el usuario decide. */
    data object SystemInstallerOpened : InstallOutcome()

    /** Falta el permiso de «instalar aplicaciones desconocidas». */
    data object NeedsInstallPermission : InstallOutcome()

    /** Root o Shizuku instalaron sin diálogo del sistema. */
    data object Installed : InstallOutcome()

    data class Failed(val message: String) : InstallOutcome()
}

/**
 * Instala el APK descargado con el método elegido: instalador del sistema, root o Shizuku.
 *
 * Root y Shizuku reciben el APK por stdin/descriptor: el proceso privilegiado no puede leer el
 * directorio privado de la app, así que nunca se le pasa una ruta.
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
     * Instala el APK con [method]. El resultado llega siempre en el hilo principal; root y Shizuku
     * hacen su trabajo fuera de él.
     */
    fun install(apk: File, method: InstallMethod, onResult: (InstallOutcome) -> Unit) {
        when (method) {
            InstallMethod.ANDROID -> postToMain { onResult(openSystemInstaller(apk)) }
            InstallMethod.ROOT -> runInBackground(onResult) { installWithRoot(apk) }
            InstallMethod.SHIZUKU -> installWithShizuku(apk, onResult)
        }
    }

    private fun openSystemInstaller(apk: File): InstallOutcome {
        if (!context.packageManager.canRequestPackageInstalls()) {
            return InstallOutcome.NeedsInstallPermission
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(intent)
            InstallOutcome.SystemInstallerOpened
        } catch (e: Exception) {
            Log.e(TAG, "install intent failed", e)
            InstallOutcome.Failed(e.message ?: "install intent failed")
        }
    }

    private fun installWithRoot(apk: File): InstallOutcome = runCatching {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "pm install -r -S ${apk.length()}"))
        feedAndWait(process, apk)
    }.getOrElse { InstallOutcome.Failed(it.message ?: "root install failed") }

    /**
     * Shizuku: se enlaza un user service ([ShellInstaller]) que corre con su identidad; el APK
     * viaja por descriptor de fichero.
     */
    private fun installWithShizuku(apk: File, onResult: (InstallOutcome) -> Unit) {
        if (!isShizukuAvailable()) {
            onResult(InstallOutcome.Failed("Shizuku is not running"))
            return
        }
        if (!hasShizukuPermission()) {
            onResult(InstallOutcome.Failed("Shizuku permission denied"))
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
        lateinit var connection: ServiceConnection
        connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                Thread {
                    val outcome = runCatching {
                        val service = ShellInstallerClient(binder)
                        ParcelFileDescriptor.open(apk, ParcelFileDescriptor.MODE_READ_ONLY).use { apkFd ->
                            val exit = service.install(apkFd, apk.length())
                            if (exit == 0) {
                                InstallOutcome.Installed
                            } else {
                                InstallOutcome.Failed(service.lastOutput().ifBlank { "exit $exit" })
                            }
                        }
                    }.getOrElse { InstallOutcome.Failed(it.message ?: "shizuku install failed") }
                    postToMain {
                        runCatching { Shizuku.unbindUserService(args, connection, true) }
                        onResult(outcome)
                    }
                }.start()
            }

            override fun onServiceDisconnected(name: ComponentName) {
                postToMain { onResult(InstallOutcome.Failed("Shizuku service disconnected")) }
            }
        }
        runCatching { Shizuku.bindUserService(args, connection) }
            .onFailure { onResult(InstallOutcome.Failed(it.message ?: "Shizuku bind failed")) }
    }

    private fun feedAndWait(process: Process, apk: File): InstallOutcome {
        process.outputStream.use { stdin -> apk.inputStream().use { it.copyTo(stdin) } }
        val output = process.inputStream.bufferedReader().use { it.readText() } +
            process.errorStream.bufferedReader().use { it.readText() }
        if (!process.waitFor(INSTALL_TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
            process.destroy()
            return InstallOutcome.Failed("install timed out")
        }
        return if (process.exitValue() == 0 && !output.contains("Failure")) {
            InstallOutcome.Installed
        } else {
            InstallOutcome.Failed(output.trim().ifBlank { "exit ${process.exitValue()}" })
        }
    }

    private fun runInBackground(onResult: (InstallOutcome) -> Unit, block: () -> InstallOutcome) {
        Thread {
            val outcome = block()
            postToMain { onResult(outcome) }
        }.start()
    }

    private fun postToMain(block: () -> Unit) {
        Handler(Looper.getMainLooper()).post(block)
    }

    companion object {
        private const val TAG = "AppInstaller"
        private const val INSTALL_TIMEOUT_MINUTES = 2L
    }
}
