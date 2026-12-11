package com.example.data.updates

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import com.example.AppConstants

/**
 * Recoge el resultado de la sesión del instalador del sistema (RF-504, RF-505).
 *
 * El proceso puede morir durante la instalación, así que el fallo se deja en preferencias y el
 * ViewModel lo recoge al volver a la app; la confirmación pendiente se lanza aquí mismo.
 */
class UpdateInstallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> launchConfirmation(context, intent)
            PackageInstaller.STATUS_SUCCESS -> clearResult(context)
            else -> storeResult(context, failureOf(status), message)
        }
    }

    /** La confirmación del sistema viaja como IntentSender: hay que abrir su Intent. */
    private fun launchConfirmation(context: Context, intent: Intent) {
        val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
        val launched = confirm != null && runCatching {
            context.startActivity(Intent(confirm).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
        if (!launched) storeResult(context, InstallFailure.GENERIC, "confirmation unavailable")
    }

    private fun failureOf(status: Int): InstallFailure = when (status) {
        PackageInstaller.STATUS_FAILURE_ABORTED -> InstallFailure.ABORTED
        PackageInstaller.STATUS_FAILURE_BLOCKED -> InstallFailure.BLOCKED
        PackageInstaller.STATUS_FAILURE_CONFLICT -> InstallFailure.CONFLICT
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> InstallFailure.INCOMPATIBLE
        PackageInstaller.STATUS_FAILURE_INVALID -> InstallFailure.INVALID
        PackageInstaller.STATUS_FAILURE_STORAGE -> InstallFailure.STORAGE
        else -> InstallFailure.GENERIC
    }

    private fun storeResult(context: Context, failure: InstallFailure, detail: String?) {
        prefs(context).edit()
            .putString(AppConstants.UPDATE_INSTALL_RESULT_KEY, "${failure.name}|${detail.orEmpty()}")
            .apply()
    }

    private fun clearResult(context: Context) {
        prefs(context).edit().remove(AppConstants.UPDATE_INSTALL_RESULT_KEY).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
}
