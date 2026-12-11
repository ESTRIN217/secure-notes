package com.example.data.updates

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

import com.example.data.updates.InstallMethod

/** Enmienda a la spec 049: estado visible e instalación automática. JVM puro. */
class UpdatePolicyTest {

    @Test
    fun `mientras se busca manda el estado de busqueda`() {
        assertEquals(UpdateStatus.CHECKING, updateStatusOf(isChecking = true, updateError = true, hasUpdate = true))
        assertEquals(UpdateStatus.CHECKING, updateStatusOf(isChecking = true, updateError = false, hasUpdate = false))
    }

    @Test
    fun `el error manda sobre pendiente y al dia`() {
        assertEquals(UpdateStatus.CHECK_FAILED, updateStatusOf(isChecking = false, updateError = true, hasUpdate = true))
        assertEquals(UpdateStatus.CHECK_FAILED, updateStatusOf(isChecking = false, updateError = true, hasUpdate = false))
    }

    @Test
    fun `con actualizacion y sin error el estado es pendiente`() {
        assertEquals(UpdateStatus.PENDING, updateStatusOf(isChecking = false, updateError = false, hasUpdate = true))
    }

    @Test
    fun `sin nada pendiente esta al dia`() {
        assertEquals(UpdateStatus.UP_TO_DATE, updateStatusOf(isChecking = false, updateError = false, hasUpdate = false))
    }

    @Test
    fun `la instalacion automatica solo se lanza una vez por version`() {
        fun should(
            hasUpdate: Boolean = true,
            autoInstall: Boolean = true,
            downloadIdle: Boolean = true,
            latestVersion: String? = "14.1.0",
            attemptedVersion: String? = null
        ) = shouldAutoInstall(hasUpdate, autoInstall, downloadIdle, latestVersion, attemptedVersion)

        assertTrue(should())
        assertTrue(!should(attemptedVersion = "14.1.0"))
        assertTrue(!should(autoInstall = false))
        assertTrue(!should(hasUpdate = false))
        assertTrue(!should(downloadIdle = false))
        assertTrue(!should(latestVersion = null))
        assertTrue(should(latestVersion = "14.2.0"))
    }

    @Test
    fun `el metodo de instalacion guardado se lee y cae al instalador del sistema`() {
        assertEquals(InstallMethod.ROOT, InstallMethod.from("ROOT"))
        assertEquals(InstallMethod.SHIZUKU, InstallMethod.from("shizuku"))
        assertEquals(InstallMethod.ANDROID, InstallMethod.from(null))
        assertEquals(InstallMethod.ANDROID, InstallMethod.from("desconocido"))
    }

    @Test
    fun `la accion del boton fijo respeta la prioridad`() {
        fun action(
            isChecking: Boolean = false,
            downloading: Boolean = false,
            preparing: Boolean = false,
            downloaded: Boolean = false,
            hasUpdate: Boolean = false,
            hasError: Boolean = false
        ) = updateActionOf(isChecking, downloading, preparing, downloaded, hasUpdate, hasError)

        assertEquals(UpdateAction.CHECKING, action(isChecking = true, downloading = true, hasUpdate = true))
        assertEquals(UpdateAction.CANCEL_DOWNLOAD, action(downloading = true, preparing = true, hasUpdate = true))
        assertEquals(UpdateAction.PREPARING, action(preparing = true, downloaded = true, hasUpdate = true))
        assertEquals(UpdateAction.INSTALL, action(downloaded = true, hasUpdate = true, hasError = true))
        assertEquals(UpdateAction.DOWNLOAD, action(hasUpdate = true, hasError = true))
        assertEquals(UpdateAction.RETRY, action(hasError = true))
        assertEquals(UpdateAction.CHECK, action())
    }

    @Test
    fun `la salida del instalador se traduce a un motivo`() {
        assertEquals(
            InstallFailure.CONFLICT,
            installFailureFromOutput("Failure [INSTALL_FAILED_VERSION_DOWNGRADE]")
        )
        assertEquals(
            InstallFailure.CONFLICT,
            installFailureFromOutput("Failure [INSTALL_FAILED_UPDATE_INCOMPATIBLE]")
        )
        assertEquals(
            InstallFailure.INCOMPATIBLE,
            installFailureFromOutput("Failure [INSTALL_FAILED_NO_MATCHING_ABIS]")
        )
        assertEquals(
            InstallFailure.STORAGE,
            installFailureFromOutput("Failure [INSTALL_FAILED_INSUFFICIENT_STORAGE]")
        )
        assertEquals(
            InstallFailure.INVALID,
            installFailureFromOutput("Failure [INSTALL_FAILED_INVALID_APK]")
        )
        assertEquals(
            InstallFailure.BLOCKED,
            installFailureFromOutput("Failure [INSTALL_FAILED_USER_RESTRICTED]")
        )
        assertEquals(InstallFailure.ABORTED, installFailureFromOutput("install aborted"))
        assertEquals(InstallFailure.GENERIC, installFailureFromOutput("algo raro"))
    }

    @Test
    fun `sin dialogo depende del metodo y de sus permisos`() {
        assertTrue(!canInstallWithoutPrompt(InstallMethod.ANDROID, canRequestPackageInstalls = false, ownsUpdates = true, shizukuGranted = true))
        assertTrue(!canInstallWithoutPrompt(InstallMethod.ANDROID, canRequestPackageInstalls = true, ownsUpdates = false, shizukuGranted = true))
        assertTrue(canInstallWithoutPrompt(InstallMethod.ANDROID, canRequestPackageInstalls = true, ownsUpdates = true, shizukuGranted = false))
        assertTrue(canInstallWithoutPrompt(InstallMethod.ROOT, canRequestPackageInstalls = false, ownsUpdates = false, shizukuGranted = false))
        assertTrue(!canInstallWithoutPrompt(InstallMethod.SHIZUKU, canRequestPackageInstalls = true, ownsUpdates = true, shizukuGranted = false))
        assertTrue(canInstallWithoutPrompt(InstallMethod.SHIZUKU, canRequestPackageInstalls = false, ownsUpdates = false, shizukuGranted = true))
    }
}
