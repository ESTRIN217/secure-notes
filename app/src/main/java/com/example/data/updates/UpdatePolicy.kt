package com.example.data.updates

/**
 * Decisiones puras de la pantalla de actualizaciones (enmienda a la spec 049).
 * Sin `android`: se prueban en JVM.
 */

/** Estado visible del ítem «Actualización de la aplicación». */
enum class UpdateStatus {
    CHECKING,
    CHECK_FAILED,
    PENDING,
    UP_TO_DATE
}

/** Prioridad: buscando > error > pendiente > al día. */
fun updateStatusOf(isChecking: Boolean, updateError: Boolean, hasUpdate: Boolean): UpdateStatus = when {
    isChecking -> UpdateStatus.CHECKING
    updateError -> UpdateStatus.CHECK_FAILED
    hasUpdate -> UpdateStatus.PENDING
    else -> UpdateStatus.UP_TO_DATE
}

/**
 * Acción del botón fijo del detalle (enmienda 049 y 2026-12-11b). Prioridad: buscando >
 * descargando > preparando instalación > instalable > actualización pendiente > error > buscar.
 */
enum class UpdateAction {
    CHECKING,
    CANCEL_DOWNLOAD,
    PREPARING,
    INSTALL,
    DOWNLOAD,
    RETRY,
    CHECK
}

fun updateActionOf(
    isChecking: Boolean,
    downloading: Boolean,
    preparing: Boolean,
    downloaded: Boolean,
    hasUpdate: Boolean,
    hasError: Boolean
): UpdateAction = when {
    isChecking -> UpdateAction.CHECKING
    downloading -> UpdateAction.CANCEL_DOWNLOAD
    preparing -> UpdateAction.PREPARING
    downloaded -> UpdateAction.INSTALL
    hasUpdate -> UpdateAction.DOWNLOAD
    hasError -> UpdateAction.RETRY
    else -> UpdateAction.CHECK
}

/**
 * Instalación automática una sola vez por versión: con actualización pendiente, interruptor
 * activo, descarga en reposo y sin haberlo intentado ya para esa versión.
 */
fun shouldAutoInstall(
    hasUpdate: Boolean,
    autoInstall: Boolean,
    downloadIdle: Boolean,
    latestVersion: String?,
    attemptedVersion: String?
): Boolean = hasUpdate &&
    autoInstall &&
    downloadIdle &&
    latestVersion != null &&
    latestVersion != attemptedVersion

/** Motivo de fallo de instalación, común a la sesión del sistema y a root/Shizuku (RF-506). */
enum class InstallFailure {
    ABORTED,
    BLOCKED,
    CONFLICT,
    INCOMPATIBLE,
    INVALID,
    STORAGE,
    TIMEOUT,
    GENERIC
}

/**
 * Traduce la salida de `pm install` a un motivo. El texto crudo se conserva aparte como detalle.
 * El orden importa: `INSTALL_FAILED_UPDATE_INCOMPATIBLE` es un conflicto, no una incompatibilidad.
 */
fun installFailureFromOutput(output: String): InstallFailure {
    val text = output.uppercase()
    return when {
        "ABORTED" in text || "CANCEL" in text -> InstallFailure.ABORTED
        "VERSION_DOWNGRADE" in text || "UPDATE_INCOMPATIBLE" in text ||
            "ALREADY_EXISTS" in text || "SIGNATURE" in text -> InstallFailure.CONFLICT
        "INCOMPATIBLE" in text || "NO_MATCHING_ABIS" in text -> InstallFailure.INCOMPATIBLE
        "INSUFFICIENT_STORAGE" in text -> InstallFailure.STORAGE
        "INVALID_APK" in text || "PARSE_FAILED" in text -> InstallFailure.INVALID
        "USER_RESTRICTED" in text || "BLOCKED" in text || "PERMISSION" in text -> InstallFailure.BLOCKED
        else -> InstallFailure.GENERIC
    }
}

/**
 * ¿Puede el método elegido instalar sin diálogo? Root se da por concedido tras el sondeo de
 * selección (RF-502); Shizuku depende de su permiso; el sistema, del permiso de fuentes
 * desconocidas y de ser dueño de sus actualizaciones (RF-509).
 */
fun canInstallWithoutPrompt(
    method: InstallMethod,
    canRequestPackageInstalls: Boolean,
    ownsUpdates: Boolean,
    shizukuGranted: Boolean
): Boolean = when (method) {
    InstallMethod.ANDROID -> canRequestPackageInstalls && ownsUpdates
    InstallMethod.ROOT -> true
    InstallMethod.SHIZUKU -> shizukuGranted
}
