package com.example.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estrin217.markdown.MarkdownEngine
import com.estrin217.markdown.MarkdownText
import com.example.R
import com.example.data.storage.StorageAnalyzer
import com.example.data.updates.UpdateAction
import com.example.data.updates.UpdateStatus
import com.example.data.updates.updateActionOf
import com.example.data.updates.updateStatusOf
import com.example.ui.markdown.MarkdownTypeface
import com.example.ui.markdown.markdownBodyStyle
import com.example.ui.markdown.markdownColors
import com.example.ui.viewmodel.UpdateDownloadState
import com.example.ui.viewmodel.UpdaterViewModel
import com.example.util.CachedDateFormatters
import java.time.LocalDate
import java.time.ZoneId
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.groupedRowShape
import com.estrin217.tema.components.SettingsBadge
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.SettingsGroupedCard

/**
 * Spec 049, RF-398/RF-399/RF-403: detalle de actualización. El resumen vive en
 * [UpdateOverviewScreen]; aquí solo están el estado, la información de versión, la búsqueda, la
 * descarga y el permiso de instalación. La lógica del ViewModel no cambia.
 */
@Composable
fun UpdateInfoScreen(
    viewModel: UpdaterViewModel
) {
    MarkdownEngine.ProvidesMarkdownEngine(colores = markdownColors()) {
        UpdateInfoContent(viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdateInfoContent(
    viewModel: UpdaterViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onInstallPermissionResult()
    }
    val unknownLabel = stringResource(R.string.platform_unknown)
    val deviceArch = rememberDeviceArch(unknownLabel)
    val downloading = uiState.downloadState as? UpdateDownloadState.Downloading
    val downloadFailed = uiState.downloadState as? UpdateDownloadState.DownloadFailed
    val preparingInstall = uiState.downloadState is UpdateDownloadState.PreparingInstall
    val statusTitle = when {
        downloading != null ->
            stringResource(R.string.update_downloading_progress, (downloading.progress * 100).toInt())
        downloadFailed?.failure != null -> stringResource(installFailureLabel(downloadFailed.failure))
        downloadFailed != null -> stringResource(R.string.update_download_failed)
        else -> when (updateStatusOf(uiState.isChecking, uiState.updateError, uiState.hasUpdate)) {
            UpdateStatus.CHECKING -> stringResource(R.string.update_checking)
            UpdateStatus.CHECK_FAILED -> stringResource(R.string.update_status_check_failed)
            UpdateStatus.PENDING -> stringResource(R.string.update_status_pending)
            UpdateStatus.UP_TO_DATE -> stringResource(R.string.update_status_up_to_date)
        }
    }
    val lastCheck = lastCheckLabel(
        timestamp = uiState.lastCheckTime,
        neverLabel = stringResource(R.string.update_never_checked),
        today = LocalDate.now(),
        zone = ZoneId.systemDefault(),
        timeFormat = { CachedDateFormatters.timeOnly(it) },
        dateTimeFormat = { CachedDateFormatters.noteDate(it) }
    )
    val action = updateActionOf(
        isChecking = uiState.isChecking,
        downloading = uiState.downloadState is UpdateDownloadState.Downloading,
        preparing = preparingInstall,
        downloaded = uiState.downloadState is UpdateDownloadState.Downloaded,
        hasUpdate = uiState.hasUpdate,
        hasError = uiState.updateError
    )

    // Instalación automática (enmienda 049): solo con la pantalla abierta, porque el instalador
    // del sistema no puede lanzarse desde segundo plano.
    LaunchedEffect(uiState.hasUpdate, uiState.autoInstall, uiState.downloadState, uiState.latestVersion) {
        viewModel.maybeAutoInstall()
    }

    // Al volver del diálogo del instalador: permisos y resultado de la sesión del sistema.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onUpdateScreenResumed()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = uiState.isChecking,
            onRefresh = { viewModel.checkForUpdates() },
            indicator = {},
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "status") {
                    Column {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (downloadFailed != null && downloadFailed.error.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = downloadFailed.error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        when {
                            downloading != null -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearWavyProgressIndicator(
                                    progress = { downloading.progress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (downloading.totalMb > 0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.update_download_progress,
                                            downloading.progress * 100,
                                            downloading.downloadedMb,
                                            downloading.totalMb
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            uiState.isChecking || preparingInstall -> {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                                if (preparingInstall) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.update_waiting_installer),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "info", contentType = "info") {
                    val showSize = uiState.hasUpdate && uiState.latestSizeBytes > 0
                    val showDate = uiState.hasUpdate && !uiState.latestDate.isNullOrBlank()
                    val detailCount = (if (showSize) 1 else 0) + (if (showDate) 1 else 0)
                    val stackCount = 1 + (if (detailCount > 0) 1 else 0) + (if (uiState.hasUpdate) 0 else 1)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SettingsGroupedCard(index = 0, count = stackCount) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(
                                            if (uiState.hasUpdate) R.string.update_latest_version_title
                                            else R.string.update_current_version
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.update_current_version_label,
                                            if (uiState.hasUpdate) uiState.latestVersion ?: uiState.currentVersion
                                            else uiState.currentVersion
                                        ),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                SettingsBadge(text = deviceArch)
                            }
                        }
                        if (detailCount > 0) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (showSize) {
                                    SettingsGroupedCard(
                                        shape = groupedRowShape(0, detailCount),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        InfoValue(
                                            label = stringResource(R.string.update_size_title),
                                            value = StorageAnalyzer.formatSize(uiState.latestSizeBytes)
                                        )
                                    }
                                }
                                if (showDate) {
                                    SettingsGroupedCard(
                                        shape = groupedRowShape(if (showSize) 1 else 0, detailCount),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        InfoValue(
                                            label = stringResource(R.string.update_release_date),
                                            value = uiState.latestDate.orEmpty()
                                        )
                                    }
                                }
                            }
                        }
                        if (!uiState.hasUpdate) {
                            SettingsGroupedCard(index = 1, count = stackCount) {
                                InfoValue(
                                    label = stringResource(R.string.update_last_check),
                                    value = lastCheck
                                )
                            }
                        }
                    }
                }
                if (uiState.hasUpdate && !uiState.latestChangelog.isNullOrBlank()) {
                    item(key = "changelog", contentType = "section") {
                        SettingsSectionHeader(title = stringResource(R.string.settings_changelog))
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsGroupedCard(index = 0, count = 1) {
                            MarkdownText(
                                markdown = uiState.latestChangelog.orEmpty(),
                                color = MaterialTheme.colorScheme.onSurface,
                                textStyle = markdownBodyStyle(),
                                typeface = MarkdownTypeface
                            )
                        }
                    }
                }
                if (downloadFailed != null) {
                    item(key = "download-error", contentType = "section") {
                        SettingsActionRow(
                            title = stringResource(
                                if (downloadFailed.failure != null) R.string.update_install_now
                                else R.string.update_download_install
                            ),
                            icon = Icons.Default.Refresh,
                            onClick = { viewModel.retryInstallOrDownload() },
                            shape = groupedCardShape(0, 1)
                        )
                    }
                }
                if (uiState.needsInstallPermission) {
                    item(key = "install-permission") {
                        SettingsActionRow(
                            title = stringResource(R.string.update_install_permission_title),
                            subtitle = stringResource(R.string.update_install_permission_subtitle),
                            icon = Icons.Default.Security,
                            trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:${context.packageName}")
                                )
                                installPermissionLauncher.launch(intent)
                            }
                        )
                    }
                }
            }
        }
        UpdateActionBar(
            action = action,
            cached = uiState.downloadState is UpdateDownloadState.Downloaded || downloadFailed?.failure != null,
            onAction = { current ->
                when (current) {
                    UpdateAction.CANCEL_DOWNLOAD -> viewModel.cancelDownload()
                    UpdateAction.INSTALL, UpdateAction.DOWNLOAD -> viewModel.retryInstallOrDownload()
                    UpdateAction.RETRY, UpdateAction.CHECK -> viewModel.checkForUpdates()
                    UpdateAction.CHECKING, UpdateAction.PREPARING -> Unit
                }
            }
        )
    }
}

/** Fila clave-valor de la tarjeta de información (RF-497). */
@Composable
private fun InfoValue(label: String, value: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(text = value, style = MaterialTheme.typography.titleMedium)
}

/** Acción fija del pie; el contorno distingue cancelar del resto (RF-498). */
@Composable
private fun UpdateActionBar(action: UpdateAction, cached: Boolean, onAction: (UpdateAction) -> Unit) {
    val label = when (action) {
        UpdateAction.CHECKING -> R.string.update_checking
        UpdateAction.CANCEL_DOWNLOAD -> R.string.update_cancel_download
        UpdateAction.PREPARING -> R.string.update_preparing_install
        UpdateAction.INSTALL -> R.string.update_install_now
        UpdateAction.DOWNLOAD -> if (cached) R.string.update_install_now else R.string.update_download_install
        UpdateAction.RETRY -> R.string.update_retry_check
        UpdateAction.CHECK -> R.string.update_check_now
    }
    val modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)
    when (action) {
        UpdateAction.CANCEL_DOWNLOAD -> OutlinedButton(
            onClick = { onAction(action) },
            modifier = modifier
        ) {
            Text(stringResource(label))
        }
        UpdateAction.CHECKING, UpdateAction.PREPARING -> Button(
            onClick = {},
            enabled = false,
            modifier = modifier
        ) {
            Text(stringResource(label))
        }
        else -> Button(
            onClick = { onAction(action) },
            modifier = modifier
        ) {
            Text(stringResource(label))
        }
    }
}

@Composable
private fun rememberDeviceArch(unknownLabel: String): String =
    remember(unknownLabel) {
        if (Build.SUPPORTED_ABIS.isNotEmpty()) {
            Build.SUPPORTED_ABIS[0].uppercase()
        } else {
            unknownLabel
        }
    }
