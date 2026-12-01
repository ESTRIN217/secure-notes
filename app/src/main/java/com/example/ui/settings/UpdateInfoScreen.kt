package com.example.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppUpdateConfig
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
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onInstallPermissionResult()
    }
    val unknownLabel = stringResource(R.string.platform_unknown)
    val deviceArch = rememberDeviceArch(unknownLabel)
    val statusTitle = when {
        uiState.isChecking -> stringResource(R.string.update_checking)
        uiState.hasUpdate -> stringResource(R.string.update_status_update_available)
        else -> stringResource(R.string.update_status_up_to_date)
    }
    val lastCheck = lastCheckLabel(
        uiState.lastCheckTime,
        stringResource(R.string.update_never_checked)
    ) { CachedDateFormatters.timeOnly(it) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.surface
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
                if (uiState.isChecking) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
            item(key = "info", contentType = "info") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsGroupedCard(index = 0, count = 2) {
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
                    SettingsGroupedCard(index = 1, count = 2) {
                        Text(
                            text = stringResource(R.string.update_last_check),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(text = lastCheck, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (uiState.hasUpdate) {
                item(key = "download", contentType = "section") {
                    SettingsSectionHeader(title = stringResource(R.string.update_download_title))
                    Spacer(modifier = Modifier.height(8.dp))
                    when (val state = uiState.downloadState) {
                        UpdateDownloadState.Idle -> {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                SettingsActionRow(
                                    title = stringResource(R.string.update_download_install),
                                    subtitle = stringResource(R.string.update_download_subtitle, AppUpdateConfig.GITHUB_REPO),
                                    icon = Icons.Default.Download,
                                    trailingIcon = Icons.Default.ChevronRight,
                                    onClick = { viewModel.downloadAndInstall() }
                                )
                            }
                        }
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
            item(key = "search") {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = {
                            if (uiState.hasUpdate) {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateConfig.releasesWebUrl))
                                context.startActivity(intent)
                            } else {
                                viewModel.checkForUpdates()
                            }
                        },
                        enabled = !uiState.isChecking,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.update_check_now))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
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
