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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estrin217.markdown.MarkdownEngine
import com.estrin217.markdown.MarkdownText
import com.example.R
import com.example.data.storage.StorageAnalyzer
import com.example.data.updates.UpdateAction
import com.example.data.updates.UpdateStatus
import com.example.data.updates.updateActionOf
import com.example.data.updates.updateStatusOf
import com.example.ui.markdown.markdownColors
import com.example.ui.viewmodel.UpdateDownloadState
import com.example.ui.viewmodel.UpdaterViewModel
import com.example.util.CachedDateFormatters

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
    val statusTitle = if (downloading != null) {
        stringResource(R.string.update_downloading_progress, (downloading.progress * 100).toInt())
    } else when (updateStatusOf(uiState.isChecking, uiState.updateError, uiState.hasUpdate)) {
        UpdateStatus.CHECKING -> stringResource(R.string.update_checking)
        UpdateStatus.CHECK_FAILED -> stringResource(R.string.update_status_check_failed)
        UpdateStatus.PENDING -> stringResource(R.string.update_status_pending)
        UpdateStatus.UP_TO_DATE -> stringResource(R.string.update_status_up_to_date)
    }
    val lastCheck = lastCheckLabel(
        uiState.lastCheckTime,
        stringResource(R.string.update_never_checked)
    ) { CachedDateFormatters.timeOnly(it) }

    // Instalación automática (enmienda 049): solo con la pantalla abierta, porque el instalador
    // del sistema no puede lanzarse desde segundo plano.
    LaunchedEffect(uiState.hasUpdate, uiState.autoInstall, uiState.downloadState, uiState.latestVersion) {
        viewModel.maybeAutoInstall()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = {
            val action = updateActionOf(
                isChecking = uiState.isChecking,
                downloading = uiState.downloadState is UpdateDownloadState.Downloading,
                preparing = uiState.downloadState is UpdateDownloadState.PreparingInstall,
                hasUpdate = uiState.hasUpdate,
                hasError = uiState.updateError
            )
            val label = when (action) {
                UpdateAction.CHECKING -> R.string.update_checking
                UpdateAction.CANCEL_DOWNLOAD -> R.string.update_cancel_download
                UpdateAction.PREPARING -> R.string.update_preparing_install
                UpdateAction.DOWNLOAD -> R.string.update_download_install
                UpdateAction.RETRY -> R.string.update_retry_check
                UpdateAction.CHECK -> R.string.update_check_now
            }
            Button(
                onClick = {
                    when (action) {
                        UpdateAction.CANCEL_DOWNLOAD -> viewModel.cancelDownload()
                        UpdateAction.DOWNLOAD -> viewModel.downloadAndInstall()
                        UpdateAction.RETRY, UpdateAction.CHECK -> viewModel.checkForUpdates()
                        UpdateAction.CHECKING, UpdateAction.PREPARING -> Unit
                    }
                },
                enabled = action != UpdateAction.CHECKING && action != UpdateAction.PREPARING,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(stringResource(label))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "status") {
                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                if (downloading != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { downloading.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (uiState.isChecking) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            item(key = "info", contentType = "info") {
                val showSize = uiState.hasUpdate && uiState.latestSizeBytes > 0
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsGroupedCard(index = 0, count = 1) {
                        Text(
                            text = stringResource(R.string.update_current_version),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.update_current_version_label, uiState.currentVersion),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.update_device_arch_foss, deviceArch),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (showSize) {
                            SettingsGroupedCard(index = 0, count = 1, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.update_size_title),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = StorageAnalyzer.formatSize(uiState.latestSizeBytes),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                        SettingsGroupedCard(index = 0, count = 1, modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.update_last_check),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(text = lastCheck, style = MaterialTheme.typography.titleMedium)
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
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            if (uiState.hasUpdate && uiState.downloadState !is UpdateDownloadState.Idle) {
                item(key = "download", contentType = "section") {
                    SettingsSectionHeader(title = stringResource(R.string.update_download_title))
                    Spacer(modifier = Modifier.height(8.dp))
                    when (val state = uiState.downloadState) {
                        // La acción de descarga e instalación vive en el botón fijo del pie.
                        UpdateDownloadState.Idle -> Unit
                        is UpdateDownloadState.Downloading -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                SettingsActionRow(
                                    title = stringResource(R.string.update_downloading),
                                    subtitle = if (state.totalMb > 0) {
                                        stringResource(
                                            R.string.update_download_progress,
                                            state.progress,
                                            state.downloadedMb,
                                            state.totalMb
                                        )
                                    } else {
                                        unknownLabel
                                    },
                                    icon = Icons.Default.Sync,
                                    trailingIcon = Icons.Default.Close,
                                    onClick = { viewModel.cancelDownload() },
                                    shape = groupedCardShape(0, 2)
                                )
                                SettingsGroupedCard(index = 1, count = 2) {
                                    LinearProgressIndicator(
                                        progress = { state.progress },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        UpdateDownloadState.PreparingInstall -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                SettingsActionRow(
                                    title = stringResource(R.string.update_preparing_install),
                                    icon = Icons.Default.CheckCircle,
                                    onClick = {}
                                )
                            }
                        }
                        is UpdateDownloadState.DownloadFailed -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                SettingsActionRow(
                                    title = stringResource(R.string.update_download_failed),
                                    subtitle = state.error,
                                    icon = Icons.Default.Error,
                                    trailingIcon = Icons.Default.Refresh,
                                    onClick = { viewModel.checkForUpdates() }
                                )
                            }
                        }
                    }
                }
            }
            if (uiState.needsInstallPermission) {
                item(key = "install-permission") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SettingsActionRow(
                            title = stringResource(R.string.update_install_permission_title),
                            subtitle = stringResource(R.string.update_install_permission_subtitle),
                            icon = Icons.Default.Security,
                            trailingIcon = Icons.Default.ChevronRight,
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
            if (uiState.updateError) {
                item(key = "error") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SettingsActionRow(
                            title = stringResource(R.string.update_check_failed),
                            icon = Icons.Default.Error,
                            trailingIcon = Icons.Default.Refresh,
                            onClick = { viewModel.checkForUpdates() }
                        )
                    }
                }
            }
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
