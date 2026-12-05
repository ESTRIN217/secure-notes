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
 * Acción del botón fijo del detalle (enmienda 049). Prioridad: buscando > descargando >
 * preparando instalación > actualización pendiente > error > buscar.
 */
enum class UpdateAction {
    CHECKING,
    CANCEL_DOWNLOAD,
    PREPARING,
    DOWNLOAD,
    RETRY,
    CHECK
}

fun updateActionOf(
    isChecking: Boolean,
    downloading: Boolean,
    preparing: Boolean,
    hasUpdate: Boolean,
    hasError: Boolean
): UpdateAction = when {
    isChecking -> UpdateAction.CHECKING
    downloading -> UpdateAction.CANCEL_DOWNLOAD
    preparing -> UpdateAction.PREPARING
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
