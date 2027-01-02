package com.example.ui.settings

import androidx.compose.foundation.layout.WindowInsets
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.viewmodel.BackupViewModel

import com.example.util.BackupAttachmentHelper

import java.io.File
import kotlinx.coroutines.launch
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.SettingsBadge
import com.estrin217.tema.components.SettingsDialogShell
import com.estrin217.tema.components.SettingsGroupedCard
import com.estrin217.tema.components.SettingsSecureField
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.SettingsSelectionRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    viewModel: BackupViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()


    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.restoreFromUri(it, context) }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        if (uiState.isLoading) {
            SkeletonBody(modifier = Modifier.padding(innerPadding))
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp)
            ) {
                // Cloud Section (solo flavor full)
                if (com.example.BuildConfig.HAS_GOOGLE_DRIVE) {
                    item {
                        DriveCloudSection(viewModel = viewModel, uiState = uiState)
                    }
                }

                // Encryption & Auto-Backup Section
                item {
                    SettingsSectionHeader(title = stringResource(R.string.backup_encrypt_title))
                }
                item {
                    EncryptionSection(
                        isPasswordSet = uiState.isPasswordSet,
                        encryptBackups = uiState.encryptBackups,
                        onEncryptBackupsChange = { viewModel.cloudSyncManagerPublic.setEncryptBackups(it) },
                        autoBackupEnabled = uiState.autoBackupEnabled,
                        onAutoBackupEnabledChange = { viewModel.cloudSyncManagerPublic.setAutoBackupEnabled(it) },
                        autoBackupInterval = uiState.autoBackupInterval,
                        onAutoBackupIntervalChange = { viewModel.cloudSyncManagerPublic.setAutoBackupInterval(it) }
                    )
                }

                // Local Section
                item {
                    SettingsSectionHeader(title = stringResource(R.string.backup_local_section))
                }
                item {
                    LocalSection(
                        isEncrypted = uiState.isPasswordSet && uiState.encryptBackups,
                        backupSize = uiState.lastBackupSizeLocal,
                        onCreateBackup = {
                            scope.launch {
                                try {
                                    val encrypt = uiState.encryptBackups && uiState.isPasswordSet
                                    val exportsDir = File(context.cacheDir, "exports").also { it.mkdirs() }
                                    val tempDir = File(context.cacheDir, "backup_attachments_${System.currentTimeMillis()}")
                                    tempDir.mkdirs()
                                    val tempAttachmentsDir = File(tempDir, "attachments")
                                    val warnings = mutableListOf<String>()
                                    val allPathMaps: Map<String, String>
                                    try {
                                        val rawNotes = viewModel.cloudSyncManagerPublic.rawNotes.value
                                        val collectedMaps = mutableMapOf<String, String>()
                                        rawNotes.forEach { note ->
                                            val pathMap = BackupAttachmentHelper.collectAndCopyAttachments(
                                                note.content, note.backgroundImagePath, context, tempAttachmentsDir, warnings
                                            )
                                            collectedMaps.putAll(pathMap)
                                        }
                                        allPathMaps = collectedMaps
                                        val json = viewModel.buildBackupJson(encrypt, allPathMaps)
                                        val zipFile = File(exportsDir, "secure_notes_backup.zip")
                                        BackupAttachmentHelper.buildBackupZip(json, allPathMaps, tempAttachmentsDir, zipFile)
                                        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                            putExtra(android.content.Intent.EXTRA_STREAM, androidx.core.content.FileProvider.getUriForFile(
                                                context, "${context.packageName}.fileprovider", zipFile
                                            ))
                                            type = "application/zip"
                                        }
                                        context.startActivity(android.content.Intent.createChooser(sendIntent, context.getString(R.string.backup_restore_title)))
                                        if (warnings.isNotEmpty()) {
                                            viewModel.showSnackbarMessage(context.getString(R.string.backup_attachments_warnings, warnings.size))
                                        }
                                    } finally {
                                        tempDir.deleteRecursively()
                                    }
                                } catch (e: Exception) {
                                    viewModel.showSnackbarMessage(e.message ?: context.getString(R.string.toast_export_backup_error))
                                }
                            }
                        },
                        onRestoreBackup = { filePickerLauncher.launch(arrayOf("application/json", "application/zip")) }
                    )
                }
            }
        }
    }

    var restorePassword by remember { mutableStateOf("") }
    if (uiState.restorePasswordRequired) {
        RestorePasswordDialog(
            password = restorePassword,
            onPasswordChange = { restorePassword = it },
            onDismiss = {
                restorePassword = ""
                viewModel.provideRestorePassword("")
            },
            onConfirm = {
                viewModel.provideRestorePassword(restorePassword)
                restorePassword = ""
            }
        )
    }

    if (uiState.cloudBackupPromptVisible) {
        CloudBackupPromptDialog(
            onDismiss = { viewModel.dismissRestorePrompt() },
            onRestore = { viewModel.confirmRestore() }
        )
    }

    if (uiState.versionConflictVisible) {
        VersionConflictDialog(
            cloudBackupTime = uiState.cloudBackupTime,
            localBackupTime = uiState.localBackupTime,
            onDismiss = { viewModel.dismissVersionConflict() },
            onOverwrite = { viewModel.confirmOverwrite() },
            onDownload = { viewModel.confirmDownload() }
        )
    }
}

@Composable
private fun RestorePasswordDialog(
    password: String,
    onPasswordChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    SettingsDialogShell(
        title = stringResource(R.string.restore_password_dialog_title),
        onDismiss = onDismiss
    ) {
        Text(
            text = stringResource(R.string.restore_password_dialog_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        SettingsSecureField(
            value = password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.password_hint)
        )
        DialogActions {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.restore_password_dialog_cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.restore_password_dialog_confirm))
            }
        }
    }
}

@Composable
private fun CloudBackupPromptDialog(
    onDismiss: () -> Unit,
    onRestore: () -> Unit
) {
    SettingsDialogShell(
        title = stringResource(R.string.cloud_backup_found_title),
        onDismiss = onDismiss
    ) {
        DialogMessageIcon(Icons.Outlined.CloudDownload)
        Text(
            text = stringResource(R.string.cloud_backup_found_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DialogActions {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cloud_backup_restore_later))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = onRestore) {
                Text(stringResource(R.string.cloud_backup_restore_action))
            }
        }
    }
}

@Composable
private fun VersionConflictDialog(
    cloudBackupTime: Long,
    localBackupTime: Long,
    onDismiss: () -> Unit,
    onOverwrite: () -> Unit,
    onDownload: () -> Unit
) {
    SettingsDialogShell(
        title = stringResource(R.string.version_conflict_title),
        onDismiss = onDismiss
    ) {
        DialogMessageIcon(Icons.Outlined.SyncProblem)
        Text(
            text = stringResource(
                R.string.version_conflict_message,
                formatBackupTime(cloudBackupTime),
                formatBackupTime(localBackupTime),
                formatBackupDiff(LocalContext.current, cloudBackupTime, localBackupTime)
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DialogActions {
            TextButton(onClick = onOverwrite) {
                Text(stringResource(R.string.version_conflict_overwrite))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = onDownload) {
                Text(stringResource(R.string.version_conflict_download))
            }
        }
    }
}

@Composable
private fun DialogMessageIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(28.dp)
    )
    Spacer(modifier = Modifier.height(12.dp))
}

@Composable
private fun ColumnScope.DialogActions(content: @Composable RowScope.() -> Unit) {
    Spacer(modifier = Modifier.height(24.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

// ---------------------------------------------------------------------------
// Encryption & Auto-Backup Section
// ---------------------------------------------------------------------------

/** Número de tarjetas del grupo: cifrado, copia automática (full) e intervalo (si activa). */
private fun encryptionCardCount(autoBackupEnabled: Boolean): Int {
    val hasDrive = com.example.BuildConfig.HAS_GOOGLE_DRIVE
    return 1 + (if (hasDrive) 1 else 0) + (if (hasDrive && autoBackupEnabled) 1 else 0)
}

@Composable
fun EncryptionSection(
    isPasswordSet: Boolean,
    encryptBackups: Boolean,
    onEncryptBackupsChange: (Boolean) -> Unit,
    autoBackupEnabled: Boolean,
    onAutoBackupEnabledChange: (Boolean) -> Unit,
    autoBackupInterval: String,
    onAutoBackupIntervalChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val hasDrive = com.example.BuildConfig.HAS_GOOGLE_DRIVE
    val cardCount = encryptionCardCount(autoBackupEnabled)
    var showIntervalDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (isPasswordSet) {
            SettingsSwitchRow(
                title = stringResource(R.string.backup_encrypt_title),
                subtitle = stringResource(R.string.backup_encrypt_desc),
                icon = Icons.Outlined.Lock,
                checked = encryptBackups,
                onCheckedChange = onEncryptBackupsChange,
                shape = groupedCardShape(0, cardCount)
            )
        } else {
            SettingsGroupedCard(index = 0, count = cardCount) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(R.string.desc_e2e_encryption_disabled),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (hasDrive) {
            SettingsSwitchRow(
                title = stringResource(R.string.backup_auto_title),
                subtitle = stringResource(R.string.backup_auto_desc),
                icon = Icons.Outlined.Schedule,
                checked = autoBackupEnabled,
                onCheckedChange = onAutoBackupEnabledChange,
                shape = groupedCardShape(1, cardCount)
            )

            if (autoBackupEnabled) {
                SettingsActionRow(
                    title = stringResource(R.string.backup_interval_label),
                    icon = Icons.Outlined.Schedule,
                    trailingBadge = autoBackupIntervalLabel(autoBackupInterval),
                    shape = groupedCardShape(2, cardCount),
                    onClick = { showIntervalDialog = true }
                )
            }
        }
    }

    if (showIntervalDialog) {
        AutoBackupIntervalDialog(
            selectedInterval = autoBackupInterval,
            onSelect = { interval ->
                onAutoBackupIntervalChange(interval)
                showIntervalDialog = false
            },
            onDismiss = { showIntervalDialog = false }
        )
    }
}

@Composable
private fun AutoBackupIntervalDialog(
    selectedInterval: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val intervals = listOf("6h", "12h", "24h", "weekly")
    SettingsDialogShell(
        title = stringResource(R.string.backup_interval_label),
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            intervals.forEachIndexed { index, interval ->
                SettingsSelectionRow(
                    title = autoBackupIntervalLabel(interval),
                    selected = selectedInterval == interval,
                    onClick = { onSelect(interval) },
                    shape = groupedCardShape(index, intervals.size)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    }
}

@Composable
private fun autoBackupIntervalLabel(interval: String): String = when (interval) {
    "6h" -> stringResource(R.string.backup_interval_6h)
    "12h" -> stringResource(R.string.backup_interval_12h)
    "24h" -> stringResource(R.string.backup_interval_24h)
    "weekly" -> stringResource(R.string.backup_interval_weekly)
    else -> interval
}

// ---------------------------------------------------------------------------
// Local Section
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LocalSection(
    isEncrypted: Boolean = false,
    backupSize: Long = 0L,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    SettingsGroupedCard(index = 0, count = 1, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Outlined.PhoneAndroid,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.backup_local_section),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SettingsBadge(
                        text = if (isEncrypted) stringResource(R.string.backup_e2ee_badge)
                               else stringResource(R.string.backup_e2ee_disabled_badge)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.backup_export_desc),
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant
        )
        if (backupSize > 0L) {
            Text(
                text = stringResource(R.string.backup_size_label, formatSize(LocalContext.current, backupSize)),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val exportLabel = stringResource(R.string.backup_export)
        val importLabel = stringResource(R.string.backup_import)
        // Sin fillMaxWidth: en Material3 1.5.0 el desbordamiento recorta el maxWidth del
        // indicador pero conserva el minWidth fijo y lanza IllegalArgumentException.
        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            }
        ) {
            clickableItem(onClick = onCreateBackup, label = exportLabel)
            clickableItem(onClick = onRestoreBackup, label = importLabel)
        }
    }
}

// ---------------------------------------------------------------------------
// Skeleton Loading (Shimmer)
// ---------------------------------------------------------------------------

@Composable
fun SkeletonBody(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alphaAnim by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .alpha(alphaAnim)
    ) {
        SkeletonCard()
        Spacer(modifier = Modifier.height(16.dp))
        SkeletonCard()
    }
}

private fun formatSize(context: Context, bytes: Long): String {
    return when {
        bytes < 1024 -> context.getString(R.string.size_bytes, bytes)
        bytes < 1024 * 1024 -> context.getString(R.string.size_kb, bytes / 1024.0)
        else -> context.getString(R.string.size_mb, bytes / (1024.0 * 1024.0))
    }
}

private fun formatBackupTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    val sdf = java.text.SimpleDateFormat("dd/MM/yy HH:mm", java.util.Locale.getDefault())
    return sdf.format(java.util.Date(epochMillis))
}

private fun formatBackupDiff(context: Context, cloudTime: Long, localTime: Long): String {
    val diff = Math.abs(cloudTime - localTime)
    val minutes = diff / 60000L
    return when {
        minutes < 60 -> context.getString(R.string.diff_minutes, minutes)
        minutes < 24 * 60 -> context.getString(R.string.diff_hours, minutes / 60.0)
        else -> context.getString(R.string.diff_days, minutes / (24.0 * 60.0))
    }
}

@Composable
fun SkeletonCard() {
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)

    SettingsGroupedCard(index = 0, count = 1) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(28.dp).background(placeholderColor, CircleShape))
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.size(140.dp, 20.dp).background(placeholderColor, RoundedCornerShape(4.dp)))
        }
        Spacer(modifier = Modifier.height(18.dp))
        Box(modifier = Modifier.fillMaxWidth().height(14.dp).background(placeholderColor, RoundedCornerShape(4.dp)))
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.size(200.dp, 12.dp).background(placeholderColor, RoundedCornerShape(4.dp)))
        Spacer(modifier = Modifier.height(24.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.weight(1f).height(40.dp).background(placeholderColor, RoundedCornerShape(20.dp)))
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f).height(40.dp).background(placeholderColor, RoundedCornerShape(20.dp)))
        }
    }
}
