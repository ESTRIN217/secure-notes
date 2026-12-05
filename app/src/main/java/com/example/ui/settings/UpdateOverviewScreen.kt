package com.example.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.estrin217.markdown.MarkdownEngine
import com.example.R
import com.example.data.updates.GithubRelease
import com.example.data.updates.InstallMethod
import com.example.data.updates.UpdateStatus
import com.example.data.updates.updateStatusOf
import com.example.ui.markdown.markdownColors
import com.example.ui.viewmodel.UpdaterViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "UpdateOverview"

/**
 * Spec 049, RF-397/RF-400/RF-402: resumen de actualizaciones con tarjeta de detalle, ajustes,
 * compartir APK e historial de versiones. Una sola `LazyColumn`; el motor Markdown se provee una
 * vez para la pantalla y la hoja de notas comparte ese provider.
 */
@Composable
fun UpdateOverviewScreen(
    viewModel: UpdaterViewModel,
    onOpenDetail: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedRelease by remember { mutableStateOf<GithubRelease?>(null) }
    var pendingNotificationEnable by rememberSaveable { mutableStateOf(false) }
    var showInstallerSheet by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
        pendingNotificationEnable = false
        if (granted) viewModel.toggleNotifications(true)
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
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) { viewModel.loadReleases() }

    val shareApk: () -> Unit = {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val target = File(context.cacheDir, "secure-notes-shared.apk")
                File(context.applicationInfo.sourceDir).copyTo(target, overwrite = true)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.update_share_apk)))
                }
            }.onFailure { e -> Log.e(TAG, "failed to share APK", e) }
        }
    }

    MarkdownEngine.ProvidesMarkdownEngine(colores = markdownColors()) {
        Scaffold(contentWindowInsets = WindowInsets(0)) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)
            ) {
                item(key = "detail", contentType = "row") {
                    SettingsSectionHeader(title = stringResource(R.string.settings_check_update))
                    Spacer(modifier = Modifier.height(8.dp))
                    val status = when (updateStatusOf(uiState.isChecking, uiState.updateError, uiState.hasUpdate)) {
                        UpdateStatus.CHECKING -> stringResource(R.string.update_checking)
                        UpdateStatus.CHECK_FAILED -> stringResource(R.string.update_status_check_failed)
                        UpdateStatus.PENDING -> stringResource(R.string.update_status_pending)
                        UpdateStatus.UP_TO_DATE -> stringResource(R.string.update_status_up_to_date)
                    }
                    SettingsActionRow(
                        title = stringResource(R.string.update_detail_title),
                        subtitle = "${stringResource(R.string.settings_update_summary)} · $status",
                        icon = Icons.Default.Update,
                        shape = groupedCardShape(0, 1),
                        onClick = onOpenDetail
                    )
                }
                item(key = "settings", contentType = "section") {
                    SettingsSectionHeader(title = stringResource(R.string.update_settings_title))
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.update_auto_check),
                            icon = Icons.Default.Update,
                            checked = uiState.autoUpdate,
                            onCheckedChange = { viewModel.toggleAutoUpdate(it) },
                            shape = groupedCardShape(0, 5)
                        )
                        SettingsSwitchRow(
                            title = stringResource(R.string.update_notifications),
                            icon = Icons.Default.Share,
                            subtitle = if (uiState.notifications && !uiState.notificationPermissionGranted) {
                                stringResource(R.string.update_notifications_permission_missing)
                            } else null,
                            checked = uiState.notifications &&
                                (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || uiState.notificationPermissionGranted),
                            onCheckedChange = { handleNotificationToggle(it) },
                            shape = groupedCardShape(1, 5)
                        )
                        SettingsActionRow(
                            title = stringResource(R.string.update_android_notification_settings),
                            subtitle = stringResource(R.string.update_android_notification_settings_desc),
                            icon = Icons.Default.Notifications,
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    )
                                }.onFailure { e -> Log.e(TAG, "failed to open Android notification settings", e) }
                            },
                            shape = groupedCardShape(2, 5)
                        )
                        SettingsActionRow(
                            title = stringResource(R.string.update_install_with),
                            subtitle = stringResource(installMethodLabel(uiState.installMethod)),
                            icon = Icons.Default.Download,
                            trailingIcon = Icons.Default.ChevronRight,
                            onClick = { showInstallerSheet = true },
                            shape = groupedCardShape(3, 5)
                        )
                        SettingsSwitchRow(
                            title = stringResource(R.string.update_install_auto),
                            subtitle = stringResource(R.string.update_install_auto_desc),
                            icon = Icons.Default.Update,
                            checked = uiState.autoInstall,
                            onCheckedChange = { viewModel.toggleAutoInstall(it) },
                            shape = groupedCardShape(4, 5)
                        )
                    }
                }
                item(key = "share", contentType = "section") {
                    SettingsSectionHeader(title = stringResource(R.string.update_share_title))
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsActionRow(
                        title = stringResource(R.string.update_share_apk),
                        subtitle = stringResource(R.string.update_share_apk_desc),
                        icon = Icons.Default.Share,
                        shape = groupedCardShape(0, 1),
                        onClick = shareApk
                    )
                }
                item(key = "history-title", contentType = "header") {
                    SettingsSectionHeader(title = stringResource(R.string.settings_changelog))
                }
                when {
                    uiState.isLoadingReleases -> item(key = "history-loading", contentType = "status") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    uiState.releasesError -> item(key = "history-error", contentType = "status") {
                        Text(
                            text = stringResource(R.string.changelog_error),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    uiState.releases.isEmpty() -> item(key = "history-empty", contentType = "status") {
                        Text(
                            text = stringResource(R.string.changelog_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    else -> item(key = "history-list", contentType = "releases") {
                        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp)) {
                            uiState.releases.forEachIndexed { index, release ->
                                SettingsActionRow(
                                    title = stringResource(R.string.update_current_version_label, release.version),
                                    subtitle = release.date,
                                    icon = Icons.Default.History,
                                    shape = groupedCardShape(index, uiState.releases.size),
                                    onClick = { selectedRelease = release }
                                )
                            }
                        }
                    }
                }
            }
        }
        selectedRelease?.let { release ->
            ReleaseNotesSheet(release = release, onDismiss = { selectedRelease = null })
        }
        if (showInstallerSheet) {
            InstallerMethodSheet(
                current = uiState.installMethod,
                onSelect = { method ->
                    viewModel.selectInstallMethod(method)
                    showInstallerSheet = false
                },
                onDismiss = { showInstallerSheet = false }
            )
        }
    }
}

private fun installMethodLabel(method: InstallMethod): Int = when (method) {
    InstallMethod.ANDROID -> R.string.update_install_with_android
    InstallMethod.ROOT -> R.string.update_installer_root
    InstallMethod.SHIZUKU -> R.string.update_installer_shizuku
}

private fun installMethodDescription(method: InstallMethod): Int = when (method) {
    InstallMethod.ANDROID -> R.string.update_installer_android_desc
    InstallMethod.ROOT -> R.string.update_installer_root_desc
    InstallMethod.SHIZUKU -> R.string.update_installer_shizuku_desc
}

/** Selector de instalador (enmienda 049): las tres opciones, con la actual marcada. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstallerMethodSheet(
    current: InstallMethod,
    onSelect: (InstallMethod) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(R.string.update_install_with),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            InstallMethod.entries.forEach { method ->
                ListItem(
                    supportingContent = { Text(stringResource(installMethodDescription(method))) },
                    leadingContent = {
                        RadioButton(selected = method == current, onClick = { onSelect(method) })
                    },
                    modifier = Modifier.clickable { onSelect(method) }
                ) {
                    Text(stringResource(installMethodLabel(method)))
                }
            }
        }
    }
}
