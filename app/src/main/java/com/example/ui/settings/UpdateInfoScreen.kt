package com.example.ui.settings

import androidx.compose.foundation.layout.WindowInsets
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estrin217.markdown.MarkdownEngine
import com.estrin217.markdown.MarkdownText
import com.example.ui.markdown.markdownColors
import com.example.R
import com.example.data.AppUpdateConfig
import com.example.ui.viewmodel.UpdaterViewModel
import com.example.ui.viewmodel.UpdateDownloadState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateInfoScreen(
    viewModel: UpdaterViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showChangelog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onInstallPermissionResult()
    }

    var pendingNotificationEnable by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
        pendingNotificationEnable = false
        if (granted) {
            viewModel.toggleNotifications(true)
        }
    }

    fun handleNotificationToggle(enabled: Boolean) {
        if (!enabled) {
            pendingNotificationEnable = false
            viewModel.toggleNotifications(false)
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            pendingNotificationEnable = false
            viewModel.toggleNotifications(true)
        } else {
            pendingNotificationEnable = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val unknownLabel = stringResource(R.string.platform_unknown)
    val deviceArch = remember {
        if (Build.SUPPORTED_ABIS.isNotEmpty()) Build.SUPPORTED_ABIS[0].uppercase() else unknownLabel
    }

    // El motor va por encima del Scaffold (spec 018, RF-105): solo hay una lista y no se descarta, pero un
    // motor por release se reconstruiría en cada elemento. El texto se entrega **literal**: las notas se
    // escriben en GitHub y el HTML crudo de ahí es legítimo.
    MarkdownEngine.ProvidesMarkdownEngine(colores = markdownColors()) {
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
            // --- CURRENT VERSION ---
            item {
                SettingsSectionHeader(title = stringResource(R.string.update_current_version))
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        title = stringResource(R.string.update_current_version_label, uiState.currentVersion),
                        subtitle = stringResource(R.string.update_device_arch_foss, deviceArch),
                        icon = Icons.Default.Info,
                        onClick = {}
                    )
                }
            }

            // --- UPDATE SETTINGS ---
            item {
                SettingsSectionHeader(title = stringResource(R.string.update_settings_title))
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.update_auto_check),
                        icon = Icons.Default.Refresh,
                        checked = uiState.autoUpdate,
                        onCheckedChange = { viewModel.toggleAutoUpdate(it) },
                        shape = groupedCardShape(0, 2)
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.update_notifications),
                        icon = Icons.Default.NotificationsNone,
                        subtitle = if (uiState.notifications && !uiState.notificationPermissionGranted) {
                            stringResource(R.string.update_notifications_permission_missing)
                        } else {
                            null
                        },
                        checked = uiState.notifications &&
                            (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || uiState.notificationPermissionGranted),
                        onCheckedChange = { handleNotificationToggle(it) },
                        shape = groupedCardShape(1, 2)
                    )
                }
            }

            // --- CHECK FOR UPDATES ---
            item {
                SettingsSectionHeader(title = stringResource(R.string.update_check_now))
                Spacer(modifier = Modifier.height(8.dp))
                val targetIcon = when {
                    uiState.isChecking -> Icons.Default.HourglassEmpty
                    uiState.hasUpdate -> Icons.Default.Download
                    else -> Icons.Default.Refresh
                }
                val targetTitle = when {
                    uiState.isChecking -> stringResource(R.string.update_checking)
                    uiState.hasUpdate -> stringResource(R.string.update_latest_version, uiState.latestVersion ?: "")
                    else -> stringResource(R.string.update_check_now)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        title = targetTitle,
                        icon = targetIcon,
                        trailingIcon = Icons.Default.ChevronRight,
                        onClick = {
                            if (uiState.hasUpdate) {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AppUpdateConfig.releasesWebUrl))
                                context.startActivity(intent)
                            } else {
                                viewModel.checkForUpdates()
                            }
                        }
                    )
                }
            }

            // --- DOWNLOAD & INSTALL ---
            if (uiState.hasUpdate) {
                item {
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
                                        stringResource(R.string.platform_unknown)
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

            // --- INSTALL PERMISSION ---
            if (uiState.needsInstallPermission) {
                item {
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

            // --- ERROR ---
            if (uiState.updateError) {
                item {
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

            // --- CHANGELOG ---
            if (uiState.hasUpdate && uiState.latestChangelog != null) {
                item {
                    SettingsGroupedCard(index = 0, count = 1) {
                        Column {
                            TextButton(
                                onClick = { showChangelog = !showChangelog },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (showChangelog) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (showChangelog) {
                                            stringResource(R.string.update_hide_changelog)
                                        } else {
                                            stringResource(R.string.update_show_changelog)
                                        }
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showChangelog,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(bottom = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                    MarkdownText(
                                        markdown = uiState.latestChangelog ?: "",
                                        textStyle = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
