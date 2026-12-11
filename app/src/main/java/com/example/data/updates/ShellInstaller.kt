package com.example.data.updates

import android.os.Binder
import android.os.IBinder
import android.os.Parcel
import android.os.ParcelFileDescriptor

/**
 * Contrato binder entre la app y el user service de Shizuku (enmienda 049), escrito a mano:
 * el `aidl` del sistema es una versión antigua que no entiende el `framework.aidl` del SDK.
 */
internal const val SHELL_INSTALLER_DESCRIPTOR = "com.example.data.updates.IShellInstaller"
private const val TRANSACTION_INSTALL = IBinder.FIRST_CALL_TRANSACTION
private const val TRANSACTION_LAST_OUTPUT = IBinder.FIRST_CALL_TRANSACTION + 1

/** Lado cliente: envuelve el binder del user service. */
internal class ShellInstallerClient(private val remote: IBinder) {

    /** Instala el APK del descriptor; devuelve el código de salida de `pm install` (0 = éxito). */
    fun install(apk: ParcelFileDescriptor, size: Long, packageName: String): Int {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(SHELL_INSTALLER_DESCRIPTOR)
            apk.writeToParcel(data, 0)
            data.writeLong(size)
            data.writeString(packageName)
            remote.transact(TRANSACTION_INSTALL, data, reply, 0)
            reply.readException()
            reply.readInt()
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    fun lastOutput(): String {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(SHELL_INSTALLER_DESCRIPTOR)
            remote.transact(TRANSACTION_LAST_OUTPUT, data, reply, 0)
            reply.readException()
            reply.readString().orEmpty()
        } finally {
            data.recycle()
            reply.recycle()
        }
    }
}

/**
 * User service de Shizuku: Shizuku instancia esta clase en su proceso con identidad shell o root.
 * Es el lado servidor del contrato, no un `Service` de la app (no lleva manifest).
 */
class ShellInstaller : Binder() {

    @Volatile
    private var output: String = ""

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        when (code) {
            TRANSACTION_INSTALL -> {
                data.enforceInterface(SHELL_INSTALLER_DESCRIPTOR)
                val apk = ParcelFileDescriptor.CREATOR.createFromParcel(data)
                val size = data.readLong()
                val packageName = data.readString().orEmpty()
                val exit = install(apk, size, packageName)
                reply?.writeNoException()
                reply?.writeInt(exit)
                return true
            }
            TRANSACTION_LAST_OUTPUT -> {
                data.enforceInterface(SHELL_INSTALLER_DESCRIPTOR)
                reply?.writeNoException()
                reply?.writeString(output)
                return true
            }
        }
        return super.onTransact(code, data, reply, flags)
    }

    private fun install(apk: ParcelFileDescriptor, size: Long, packageName: String): Int = try {
        require(PACKAGE_NAME.matches(packageName)) { "invalid package name" }
        // Reclama la autoría de la actualización y la instala como propia (RF-507); los errores del
        // reclamo no deben ocultar la salida real de `pm install`.
        val command = "pm set-installer $packageName $packageName >/dev/null 2>&1; " +
            "pm install -r -i $packageName -S $size"
        val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
        ParcelFileDescriptor.AutoCloseInputStream(apk).use { input ->
            process.outputStream.use { input.copyTo(it) }
        }
        output = process.inputStream.bufferedReader().readText() +
            process.errorStream.bufferedReader().readText()
        process.waitFor()
        process.exitValue()
    } catch (e: Exception) {
        output = e.message ?: e.toString()
        -1
    }

    private companion object {
        val PACKAGE_NAME = Regex("[A-Za-z0-9._]+")
    }
}
