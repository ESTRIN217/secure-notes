package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppConstants
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.example.data.updates.AppInstaller
import com.example.data.updates.GithubAsset
import com.example.data.updates.GithubRelease
import com.example.data.updates.InstallFailure
import com.example.data.updates.InstallMethod
import com.example.data.updates.InstallOutcome
import com.example.data.updates.UpdateFetcher
import com.example.data.updates.canInstallWithoutPrompt
import com.example.data.updates.shouldAutoInstall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class UpdaterUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val autoUpdate: Boolean = true,
    val notifications: Boolean = true,
    val autoInstall: Boolean = false,
    val installMethod: InstallMethod = InstallMethod.ANDROID,
    val notificationPermissionGranted: Boolean = true,
    val lastCheckTime: Long = 0L,
    val isChecking: Boolean = false,
    val hasUpdate: Boolean = false,
    val latestVersion: String? = null,
    val latestChangelog: String? = null,
    /** Fecha (yyyy-MM-dd) de la release pendiente, si GitHub la publica. */
    val latestDate: String? = null,
    /** Tamaño del APK de la versión pendiente en bytes; 0 si la release no lo publica. */
    val latestSizeBytes: Long = 0,
    val downloadUrl: String? = null,
    val checksum: String? = null,
    val updateError: Boolean = false,
    val needsInstallPermission: Boolean = false,
    /** El método elegido puede instalar sin diálogo (RF-509). */
    val installReady: Boolean = false,
    /** Mensaje puntual de la elección de instalador (R.string), que la pantalla consume. */
    val installMethodMessage: Int? = null,
    val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val releases: List<GithubRelease> = emptyList(),
    val isLoadingReleases: Boolean = false,
    val releasesError: Boolean = false
)

sealed class UpdateDownloadState {
    data object Idle : UpdateDownloadState()
    data class Downloading(val progress: Float, val downloadedMb: Long, val totalMb: Long) : UpdateDownloadState()

    /** APK descargado y verificado, listo para instalar sin volver a descargarlo (RF-512). */
    data object Downloaded : UpdateDownloadState()
    data object PreparingInstall : UpdateDownloadState()
    data class DownloadFailed(
        val error: String,
        val failure: InstallFailure? = null
    ) : UpdateDownloadState()
}

private data class CheckResult(
    val latestVersion: String?,
    val changelog: String?,
    val downloadUrl: String?,
    val checksum: String?,
    val isNewer: Boolean,
    val sizeBytes: Long? = null,
    val date: String? = null
)

class UpdaterViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application

    private val sharedPrefs = application.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)

    private val fetcher = UpdateFetcher()

    private val installer = AppInstaller(appContext)

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var downloadCancelled = false
    private var currentCall: okhttp3.Call? = null

    /** Última versión para la que ya se lanzó la instalación automática (no se repite al reabrir). */
    private var autoInstallAttemptedVersion: String? = null

    private val _uiState = MutableStateFlow(
        UpdaterUiState(
            autoUpdate = sharedPrefs.getBoolean(AppConstants.AUTO_UPDATE_CHECK_KEY, true),
            notifications = sharedPrefs.getBoolean(AppConstants.UPDATE_NOTIFICATIONS_KEY, true),
            autoInstall = sharedPrefs.getBoolean(AppConstants.UPDATE_AUTO_INSTALL_KEY, false),
            installMethod = InstallMethod.from(sharedPrefs.getString(AppConstants.UPDATE_INSTALL_METHOD_KEY, null)),
            notificationPermissionGranted = canPostNotifications(),
            lastCheckTime = sharedPrefs.getLong(AppConstants.LAST_UPDATE_CHECK_KEY, 0L)
        )
    )
    val uiState: StateFlow<UpdaterUiState> = _uiState.asStateFlow()

    init {
        // Spec 113: independent no lleva updater; no restaura pendientes ni sondea Shizuku.
        if (BuildConfig.HAS_UPDATER) {
            restorePendingUpdate()
            refreshInstallAvailability()
        }
    }

    /** Spec 049, RF-397: el historial se pide una vez; fallar no tira la pantalla de ajustes. */
    fun loadReleases(force: Boolean = false) {
        if (!BuildConfig.HAS_UPDATER) return
        if (_uiState.value.releases.isNotEmpty() && !force) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingReleases = true, releasesError = false) }
            try {
                val history = fetcher.fetchReleases()
                _uiState.update { it.copy(releases = history, isLoadingReleases = false) }
            } catch (e: Exception) {
                Log.e(TAG, "failed to load release history", e)
                _uiState.update { it.copy(isLoadingReleases = false, releasesError = true) }
            }
        }
    }

    fun toggleAutoUpdate(enabled: Boolean) {
        _uiState.update { it.copy(autoUpdate = enabled) }
        sharedPrefs.edit().putBoolean(AppConstants.AUTO_UPDATE_CHECK_KEY, enabled).apply()
    }

    fun toggleNotifications(enabled: Boolean) {
        _uiState.update { it.copy(notifications = enabled) }
        sharedPrefs.edit().putBoolean(AppConstants.UPDATE_NOTIFICATIONS_KEY, enabled).apply()
    }

    fun toggleAutoInstall(enabled: Boolean) {
        _uiState.update { it.copy(autoInstall = enabled) }
        sharedPrefs.edit().putBoolean(AppConstants.UPDATE_AUTO_INSTALL_KEY, enabled).apply()
    }

    /**
     * Elige el instalador (enmienda 049 y 2026-12-10b). Root se prueba con `id -u` y Shizuku con
     * ping/permiso: si no hay acceso, se conserva el método anterior y se informa (RF-502, RF-503).
     * Debe llamarse desde el hilo principal.
     */
    fun selectInstallMethod(method: InstallMethod) {
        when (method) {
            InstallMethod.ANDROID -> saveInstallMethod(method)
            InstallMethod.ROOT -> probeRootThenSave()
            InstallMethod.SHIZUKU -> probeShizukuThenSave()
        }
    }

    private fun saveInstallMethod(method: InstallMethod) {
        _uiState.update { it.copy(installMethod = method, installMethodMessage = null) }
        sharedPrefs.edit().putString(AppConstants.UPDATE_INSTALL_METHOD_KEY, method.name).apply()
        refreshInstallAvailability()
    }

    private fun probeRootThenSave() {
        viewModelScope.launch(Dispatchers.IO) {
            if (installer.hasRootAccess()) {
                saveInstallMethod(InstallMethod.ROOT)
            } else {
                _uiState.update { it.copy(installMethodMessage = R.string.update_installer_root_denied) }
            }
        }
    }

    private fun probeShizukuThenSave() {
        if (!installer.isShizukuAvailable()) {
            _uiState.update { it.copy(installMethodMessage = R.string.update_installer_shizuku_unavailable) }
            return
        }
        if (installer.hasShizukuPermission()) {
            saveInstallMethod(InstallMethod.SHIZUKU)
            return
        }
        installer.requestShizukuPermission(SHIZUKU_PERMISSION_REQUEST) { granted ->
            if (granted) {
                saveInstallMethod(InstallMethod.SHIZUKU)
            } else {
                _uiState.update { it.copy(installMethodMessage = R.string.update_installer_shizuku_denied) }
            }
        }
    }

    /** La pantalla muestra el mensaje una vez y lo limpia. */
    fun clearInstallMethodMessage() {
        _uiState.update { it.copy(installMethodMessage = null) }
    }

    /** Recalcula si el método elegido puede instalar sin diálogo (RF-509). */
    fun refreshInstallAvailability() {
        if (!BuildConfig.HAS_UPDATER) return
        val method = _uiState.value.installMethod
        _uiState.update {
            it.copy(
                installReady = canInstallWithoutPrompt(
                    method = method,
                    canRequestPackageInstalls = canRequestPackageInstalls(),
                    ownsUpdates = ownsUpdates(),
                    shizukuGranted = installer.hasShizukuPermission()
                )
            )
        }
    }

    /** Android 14+ puede dar la propiedad de las actualizaciones a otra tienda. */
    private fun ownsUpdates(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            runCatching {
                val owner = appContext.packageManager
                    .getInstallSourceInfo(appContext.packageName)
                    .updateOwnerPackageName
                owner == null || owner == appContext.packageName
            }.getOrDefault(false)

    /**
     * Recoge el fallo que dejó el receptor de la sesión del sistema (RF-505, RF-506). Al
     * cancelar se vuelve a la descarga disponible; con otro fallo se muestra el motivo.
     */
    fun consumeInstallResult() {
        val stored = sharedPrefs.getString(AppConstants.UPDATE_INSTALL_RESULT_KEY, null) ?: return
        sharedPrefs.edit().remove(AppConstants.UPDATE_INSTALL_RESULT_KEY).apply()
        val parts = stored.split('|', limit = 2)
        val failure = InstallFailure.entries.firstOrNull { it.name == parts[0] } ?: InstallFailure.GENERIC
        val detail = parts.getOrNull(1).orEmpty()
        val cached = File(appContext.cacheDir, APK_FILE_NAME).exists()
        _uiState.update {
            it.copy(
                downloadState = when {
                    failure != InstallFailure.ABORTED -> UpdateDownloadState.DownloadFailed(detail, failure)
                    cached -> UpdateDownloadState.Downloaded
                    else -> UpdateDownloadState.Idle
                }
            )
        }
    }

    /** Se llama al reanudar las pantallas de actualizaciones: permisos y resultado pendiente. */
    fun onUpdateScreenResumed() {
        refreshInstallAvailability()
        consumeInstallResult()
    }

    /**
     * Descarga y lanza el instalador una sola vez por versión cuando la instalación automática
     * está activa (enmienda a la spec 049). La decisión vive en [shouldAutoInstall].
     */
    fun maybeAutoInstall() {
        val state = _uiState.value
        if (!shouldAutoInstall(
                hasUpdate = state.hasUpdate,
                autoInstall = state.autoInstall,
                downloadIdle = state.downloadState is UpdateDownloadState.Idle,
                latestVersion = state.latestVersion,
                attemptedVersion = autoInstallAttemptedVersion
            )
        ) return
        autoInstallAttemptedVersion = state.latestVersion
        downloadAndInstall()
    }

    fun refreshNotificationPermission() {
        _uiState.update { it.copy(notificationPermissionGranted = canPostNotifications()) }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(notificationPermissionGranted = granted) }
    }

    fun checkForUpdates(force: Boolean = true) {
        if (!BuildConfig.HAS_UPDATER) return
        if (!force && !shouldCheck(lastUpdateCheckTime(), System.currentTimeMillis(), UPDATE_CHECK_INTERVAL_MS)) {
            return
        }
        _uiState.update { it.copy(isChecking = true, updateError = false) }
        viewModelScope.launch(Dispatchers.IO) {
            val result = try {
                performCheck()
            } catch (e: Exception) {
                Log.e(TAG, "check for updates failed", e)
                null
            }
            persistUpdateCheck()
            if (result == null) {
                _uiState.update { it.copy(isChecking = false, hasUpdate = false, updateError = true, checksum = null) }
            } else {
                _uiState.update { applyCheckResult(it, result) }
                persistPendingUpdate(_uiState.value)
            }
        }
    }

    fun checkForUpdatesSilently() {
        if (!BuildConfig.HAS_UPDATER) return
        if (!_uiState.value.autoUpdate) return
        val lastCheck = lastUpdateCheckTime()
        viewModelScope.launch(Dispatchers.IO) {
            if (!shouldCheck(lastCheck, System.currentTimeMillis(), UPDATE_CHECK_INTERVAL_MS)) return@launch
            val result = try {
                performCheck()
            } catch (e: Exception) {
                Log.e(TAG, "silent check for updates failed", e)
                null
            }
            persistUpdateCheck()
            result?.let { r ->
                if (r.isNewer) {
                    _uiState.update { applyCheckResult(it, r) }
                    persistPendingUpdate(_uiState.value)
                    if (_uiState.value.notifications && canPostNotifications()) {
                        notifyUpdateAvailable(r.latestVersion ?: "", r.changelog)
                    }
                }
            }
        }
    }

    private suspend fun performCheck(): CheckResult {
        val release = fetcher.fetchLatestRelease()
        if (release.version.isEmpty()) {
            return CheckResult(null, null, null, null, isNewer = false)
        }
        val currentVersion = _uiState.value.currentVersion
        val isNewer = compareVersionsInternal(release.version, currentVersion) > 0
        val apk = if (isNewer) selectApkAsset(release.assets, preferredAbi(), BuildConfig.HAS_ON_DEVICE_AI) else null
        return CheckResult(
            latestVersion = release.version,
            changelog = release.body,
            downloadUrl = apk?.url,
            checksum = if (isNewer) resolveChecksum(release, apk) else null,
            isNewer = isNewer,
            sizeBytes = apk?.sizeBytes?.takeIf { it > 0 },
            date = release.date.ifBlank { null }
        )
    }

    private suspend fun resolveChecksum(release: GithubRelease, apk: GithubAsset?): String? {
        extractSha256(release.body)?.let { return it }
        if (apk == null) return null
        val checksumAsset = release.assets.firstOrNull {
            it.name.equals("${apk.name}.sha256", ignoreCase = true) ||
                it.name.contains("sha256", ignoreCase = true)
        } ?: return null
        val text = try {
            fetcher.fetchAssetText(checksumAsset.url)
        } catch (e: Exception) {
            Log.e(TAG, "failed to fetch checksum asset", e)
            null
        } ?: return null
        return extractSha256(text)
    }

    private fun applyCheckResult(state: UpdaterUiState, result: CheckResult): UpdaterUiState {
        return if (result.isNewer) {
            state.copy(
                isChecking = false,
                hasUpdate = true,
                updateError = false,
                latestVersion = result.latestVersion,
                latestChangelog = result.changelog,
                latestDate = result.date,
                downloadUrl = result.downloadUrl,
                checksum = result.checksum,
                latestSizeBytes = result.sizeBytes ?: 0
            )
        } else {
            state.copy(
                isChecking = false,
                hasUpdate = false,
                updateError = false,
                latestVersion = null,
                latestChangelog = null,
                latestDate = null,
                downloadUrl = null,
                checksum = null,
                latestSizeBytes = 0
            )
        }
    }

    fun downloadAndInstall() {
        if (!BuildConfig.HAS_UPDATER) return
        if (_uiState.value.downloadState is UpdateDownloadState.Downloading) return
        val downloadUrl = _uiState.value.downloadUrl
        if (downloadUrl == null) {
            _uiState.update { it.copy(downloadState = UpdateDownloadState.DownloadFailed(getApplication<Application>().getString(R.string.update_err_no_url))) }
            return
        }
        val expectedChecksum = _uiState.value.checksum
        _uiState.update { it.copy(downloadState = UpdateDownloadState.Downloading(0f, 0, 0), needsInstallPermission = false) }
        val targetFile = File(appContext.cacheDir, APK_FILE_NAME)
        downloadCancelled = false

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val request = Request.Builder().url(downloadUrl).header("User-Agent", fetcher.userAgent()).build()
                val call = downloadClient.newCall(request)
                currentCall = call
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw java.io.IOException("Download returned ${response.code}")
                    }
                    val body = response.body
                    val totalBytes = if (body.contentLength() > 0) body.contentLength() else 0L
                    var bytesRead = 0L
                    targetFile.outputStream().use { output ->
                        val buffer = ByteArray(32 * 1024)
                        val inputStream = body.byteStream()
                        while (true) {
                            val read = inputStream.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            bytesRead += read
                            if (totalBytes > 0) {
                                _uiState.update {
                                    it.copy(
                                        downloadState = UpdateDownloadState.Downloading(
                                            progress = (bytesRead.toFloat() / totalBytes).coerceAtMost(1f),
                                            downloadedMb = bytesRead / (1024 * 1024),
                                            totalMb = totalBytes / (1024 * 1024)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                currentCall = null
                if (!expectedChecksum.isNullOrEmpty()) {
                    val actual = sha256Of(targetFile)
                    if (actual == null || !actual.equals(expectedChecksum, ignoreCase = true)) {
                        Log.e(TAG, "checksum mismatch: expected=$expectedChecksum actual=$actual")
                        targetFile.delete()
                        _uiState.update { it.copy(downloadState = UpdateDownloadState.DownloadFailed(getApplication<Application>().getString(R.string.update_err_checksum))) }
                        return@launch
                    }
                } else {
                    Log.w(TAG, "No checksum available; skipping integrity verification")
                }
                _uiState.update { it.copy(downloadState = UpdateDownloadState.Downloaded) }
                installApk(targetFile)
            } catch (e: Exception) {
                currentCall = null
                if (downloadCancelled) {
                    targetFile.delete()
                    _uiState.update { it.copy(downloadState = UpdateDownloadState.Idle) }
                } else {
                    Log.e(TAG, "download failed", e)
                    targetFile.delete()
                    _uiState.update { it.copy(downloadState = UpdateDownloadState.DownloadFailed(e.message ?: getApplication<Application>().getString(R.string.update_download_failed))) }
                }
            }
        }
    }

    fun cancelDownload() {
        downloadCancelled = true
        currentCall?.cancel()
        currentCall = null
        _uiState.update { it.copy(downloadState = UpdateDownloadState.Idle) }
    }

    fun onInstallPermissionResult() {
        if (!BuildConfig.HAS_UPDATER) return
        if (canRequestPackageInstalls()) {
            _uiState.update { it.copy(needsInstallPermission = false) }
            val file = File(appContext.cacheDir, APK_FILE_NAME)
            if (file.exists()) {
                installApk(file)
            } else {
                _uiState.update { it.copy(downloadState = UpdateDownloadState.Idle) }
            }
        } else {
            _uiState.update { it.copy(needsInstallPermission = true) }
        }
    }

    private fun installApk(file: File) {
        if (!BuildConfig.HAS_UPDATER) return
        if (_uiState.value.downloadState is UpdateDownloadState.PreparingInstall) return
        _uiState.update {
            it.copy(needsInstallPermission = false, downloadState = UpdateDownloadState.PreparingInstall)
        }
        val method = _uiState.value.installMethod
        viewModelScope.launch(Dispatchers.Main) {
            installer.install(file, method) { outcome -> handleInstallOutcome(outcome, file) }
        }
    }

    /**
     * Reintenta instalar el APK en caché y solo descarga si ya no está (RF-512): un fallo de
     * instalación no debe repetir la descarga.
     */
    fun retryInstallOrDownload() {
        val file = File(appContext.cacheDir, APK_FILE_NAME)
        if (file.exists()) installApk(file) else downloadAndInstall()
    }

    private fun handleInstallOutcome(outcome: InstallOutcome, file: File) {
        when (outcome) {
            InstallOutcome.SessionCommitted ->
                _uiState.update { it.copy(downloadState = UpdateDownloadState.PreparingInstall) }
            InstallOutcome.NeedsInstallPermission ->
                _uiState.update {
                    it.copy(needsInstallPermission = true, downloadState = UpdateDownloadState.Downloaded)
                }
            InstallOutcome.Installed -> {
                file.delete()
                _uiState.update { it.copy(downloadState = UpdateDownloadState.Idle, hasUpdate = false) }
            }
            is InstallOutcome.Failed -> _uiState.update {
                it.copy(downloadState = UpdateDownloadState.DownloadFailed(outcome.detail.orEmpty(), outcome.failure))
            }
        }
    }

    private fun canRequestPackageInstalls(): Boolean {
        return appContext.packageManager.canRequestPackageInstalls()
    }

    private fun canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun emitUpdateNotificationIfGranted() {
        if (!BuildConfig.HAS_UPDATER) return
        if (!canPostNotifications() || !_uiState.value.hasUpdate) return
        notifyUpdateAvailable(_uiState.value.latestVersion ?: "", _uiState.value.latestChangelog)
    }

    fun createNotificationChannel() {
        if (!BuildConfig.HAS_UPDATER) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                appContext.getString(R.string.update_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = appContext.getString(R.string.update_channel_description)
            }
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun notifyUpdateAvailable(version: String, changelog: String?) {
        val contentIntent = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_OPEN_UPDATE, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(appContext.getString(R.string.update_notification_title, version))
            .setContentText(changelog?.take(120) ?: appContext.getString(R.string.update_notification_text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(changelog ?: appContext.getString(R.string.update_notification_text)))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (e: SecurityException) {
            Log.e(TAG, "notification permission missing", e)
        }
    }

    private fun preferredAbi(): String {
        return Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
    }

    private fun lastUpdateCheckTime(): Long {
        return sharedPrefs.getLong(AppConstants.LAST_UPDATE_CHECK_KEY, 0L)
    }

    private fun persistUpdateCheck() {
        val now = System.currentTimeMillis()
        sharedPrefs.edit().putLong(AppConstants.LAST_UPDATE_CHECK_KEY, now).apply()
        _uiState.update { it.copy(lastCheckTime = now) }
    }

    /**
     * La comprobación de fondo solo dejaba la notificación: al abrir Ajustes, un ViewModel nuevo no
     * sabía nada de la actualización. El último resultado se guarda y se restaura al arrancar.
     */
    private fun persistPendingUpdate(state: UpdaterUiState) {
        if (!state.hasUpdate) {
            clearPendingUpdate()
            return
        }
        val json = JSONObject()
            .put("version", state.latestVersion)
            .put("changelog", state.latestChangelog)
            .put("date", state.latestDate)
            .put("url", state.downloadUrl)
            .put("checksum", state.checksum)
            .put("size", state.latestSizeBytes)
        sharedPrefs.edit().putString(AppConstants.PENDING_UPDATE_KEY, json.toString()).apply()
    }

    private fun restorePendingUpdate() {
        val raw = sharedPrefs.getString(AppConstants.PENDING_UPDATE_KEY, "") ?: return
        if (raw.isBlank()) return
        try {
            val json = JSONObject(raw)
            val version = json.optString("version", "")
            if (version.isEmpty() ||
                compareVersionsInternal(version, _uiState.value.currentVersion) <= 0
            ) {
                clearPendingUpdate()
                return
            }
            _uiState.update {
                it.copy(
                    hasUpdate = true,
                    latestVersion = version,
                    latestChangelog = json.optString("changelog", "").ifBlank { null },
                    latestDate = json.optString("date", "").ifBlank { null },
                    downloadUrl = json.optString("url", "").ifBlank { null },
                    checksum = json.optString("checksum", "").ifBlank { null },
                    latestSizeBytes = json.optLong("size", 0L)
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "failed to restore pending update", e)
            clearPendingUpdate()
        }
    }

    private fun clearPendingUpdate() {
        sharedPrefs.edit().putString(AppConstants.PENDING_UPDATE_KEY, "").apply()
    }

    internal companion object {
        const val TAG = "UpdaterViewModel"
        const val APK_FILE_NAME = "secure-notes.apk"
        const val NOTIFICATION_CHANNEL_ID = "updates"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_OPEN_UPDATE = "extra_open_update"
        const val UPDATE_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000
        const val SHIZUKU_PERMISSION_REQUEST = 4201

        private val SHA256_REGEX = Regex("[0-9a-fA-F]{64}")

        fun shouldCheck(lastCheck: Long, now: Long, intervalMs: Long): Boolean {
            return now - lastCheck >= intervalMs
        }

        fun cleanVersion(version: String): List<String> {
            val core = version.substringBefore("+").substringBefore("-")
            return core.split(".")
        }

        fun compareVersionsInternal(a: String, b: String): Int {
            val pa = cleanVersion(a).map { it.toIntOrNull() ?: 0 }
            val pb = cleanVersion(b).map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(pa.size, pb.size)) {
                val va = pa.getOrElse(i) { 0 }
                val vb = pb.getOrElse(i) { 0 }
                if (va != vb) return va - vb
            }
            return 0
        }

        fun extractSha256(text: String): String? {
            return SHA256_REGEX.find(text)?.value?.lowercase()
        }

        fun sha256Of(file: File): String? {
            return try {
                val digest = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        digest.update(buffer, 0, read)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }
            } catch (e: Exception) {
                null
            }
        }

        /**
         * Elige el APK del flavor en uso (`full`/`independent`, según `BuildConfig.HAS_ON_DEVICE_AI`),
         * y dentro de él por ABI, universal y el primero. Sin coincidencia de flavor se mantiene la
         * lista completa (releases antiguas con un solo APK o nombres sin flavor).
         */
        fun selectApkAsset(assets: List<GithubAsset>, abi: String?, preferFull: Boolean? = null): GithubAsset? {
            val apks = assets.filter { it.name.endsWith(".apk") }
            if (apks.isEmpty()) return null
            val flavor = preferFull?.let { full ->
                val wanted = if (full) "full" else "independent"
                apks.filter { it.name.contains(wanted, ignoreCase = true) }
            }.orEmpty()
            val candidates = flavor.ifEmpty { apks }
            abi?.let { preferred ->
                candidates.firstOrNull { it.name.contains(preferred, ignoreCase = true) }?.let { return it }
            }
            candidates.firstOrNull { it.name.contains("universal", ignoreCase = true) }?.let { return it }
            return candidates.firstOrNull()
        }

        fun parseApkUrlInternal(json: JSONObject): String? {
            return parseApkUrlForAbiInternal(json, null)
        }

        fun parseApkUrlForAbiInternal(json: JSONObject, abi: String?, preferFull: Boolean? = null): String? {
            val assets = mutableListOf<GithubAsset>()
            json.optJSONArray("assets")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i)
                    val name = obj?.optString("name", "") ?: ""
                    val url = obj?.optString("browser_download_url", "") ?: ""
                    assets.add(GithubAsset(name, url))
                }
            }
            return selectApkAsset(assets, abi, preferFull)?.url
        }
    }
}