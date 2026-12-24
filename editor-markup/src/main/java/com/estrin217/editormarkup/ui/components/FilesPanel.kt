package com.estrin217.editormarkup.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.estrin217.editormarkup.R
import com.estrin217.editormarkup.data.model.CodeFile
import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.editormarkup.ui.filterCodeFiles
import com.estrin217.editormarkup.utils.ShareFile
import com.estrin217.tema.components.SettingsSearchBar
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.SettingsSelectionRow
import com.estrin217.tema.components.groupedCardShape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "FilesPanel"

/**
 * Lista de archivos del editor compartida por la hoja modal del editor y la vista de Archivos de Main
 * (spec 081, RF-955, RNF-436): buscador, encabezado, filas y estado vacío.
 *
 * No conoce a quién pertenece el estado: recibe la lista y avisa de lo que se pulsa. [onNewFile] y
 * [onImportFile] son opcionales y solo alimentan el estado vacío (RF-958).
 *
 * Las filas ofrecen un menú (icono de menú o longpress); el menú muestra un `ModalBottomSheet`
 * con las acciones sobre el archivo (spec 093).
 */
@Composable
fun FilesPanel(
    files: List<CodeFile>,
    selectedFileId: Long?,
    onSelectFile: (CodeFile) -> Unit,
    onDeleteFile: (CodeFile) -> Unit,
    modifier: Modifier = Modifier,
    onNewFile: (() -> Unit)? = null,
    onImportFile: (() -> Unit)? = null
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val filteredFiles = remember(files, searchQuery) { filterCodeFiles(files, searchQuery) }
    var sheetFile by remember { mutableStateOf<CodeFile?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(R.string.files_filter_hint),
            clearContentDescription = stringResource(R.string.cd_clear),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("file_filter_input")
        )

        if (filteredFiles.isEmpty()) {
            FilesEmptyState(
                hasQuery = searchQuery.isNotBlank() && files.isNotEmpty(),
                onNewFile = onNewFile,
                onImportFile = onImportFile,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item(key = "files_header", contentType = "header") {
                    SettingsSectionHeader(
                        title = stringResource(R.string.files_my_files, filteredFiles.size)
                    )
                }
                itemsIndexed(
                    filteredFiles,
                    key = { _, file -> file.id },
                    contentType = { _, _ -> "file" }
                ) { index, file ->
                    FileItemRow(
                        file = file,
                        shape = groupedCardShape(index, filteredFiles.size),
                        isSelected = file.id == selectedFileId,
                        onSelect = { onSelectFile(file) },
                        onMenu = { sheetFile = file }
                    )
                }
            }
        }
    }

    sheetFile?.let { file ->
        FileActionsSheet(
            file = file,
            onDismiss = { sheetFile = null },
            onDeleteFile = onDeleteFile
        )
    }
}

@Composable
private fun FilesEmptyState(
    hasQuery: Boolean,
    onNewFile: (() -> Unit)?,
    onImportFile: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (hasQuery) Icons.Default.Search else Icons.Default.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(if (hasQuery) R.string.files_empty_filter else R.string.files_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (!hasQuery) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.files_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (onNewFile != null || onImportFile != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onNewFile != null) {
                        Button(
                            onClick = onNewFile,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("files_empty_new_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.file_new))
                        }
                    }
                    if (onImportFile != null) {
                        OutlinedButton(
                            onClick = onImportFile,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("files_empty_import_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.files_import))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileItemRow(
    file: CodeFile,
    shape: RoundedCornerShape,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMenu: () -> Unit
) {
    val sizeLabel = remember(file.sizeBytes, file.content) {
        val bytes = if (file.sizeBytes > 0L) file.sizeBytes else file.content.toByteArray(Charsets.UTF_8).size.toLong()
        when {
            bytes >= 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024f * 1024f))
            bytes >= 1024 -> "${bytes / 1024} KB"
            else -> "$bytes B"
        }
    }
    val locationBadge = when {
        file.isSample -> stringResource(R.string.storage_label_sample)
        !file.uriString.isNullOrBlank() -> stringResource(R.string.storage_label_external)
        else -> stringResource(R.string.storage_label_internal)
    }
    val icon = when (file.language) {
        SupportedLanguage.BASH -> Icons.Default.Terminal
        SupportedLanguage.JSON, SupportedLanguage.YAML, SupportedLanguage.ENV, SupportedLanguage.INI_TOML -> Icons.Default.Description
        SupportedLanguage.PYTHON -> Icons.Default.Code
        else -> Icons.Default.Description
    }

    SettingsSelectionRow(
        title = file.name,
        subtitle = "${file.language.displayName} • $sizeLabel • $locationBadge",
        icon = icon,
        selected = isSelected,
        onClick = onSelect,
        shape = shape,
        onLongClick = onMenu,
        trailing = {
            IconButton(
                onClick = onMenu,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("menu_file_${file.name}")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.more_options),
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        modifier = Modifier.testTag("file_item_${file.name}")
    )
}

/**
 * Sheet de acciones sobre un archivo de la lista: Compartir, Borrar y Copia contenido (spec 093).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileActionsSheet(
    file: CodeFile,
    onDismiss: () -> Unit,
    onDeleteFile: (CodeFile) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            FileActionRow(
                icon = Icons.Default.Share,
                label = stringResource(R.string.share_script),
                shape = groupedCardShape(0, 3),
                onClick = {
                    compartirArchivoDe(context, scope, file)
                    onDismiss()
                }
            )
            FileActionRow(
                icon = Icons.Default.Delete,
                label = stringResource(R.string.delete),
                shape = groupedCardShape(1, 3),
                onClick = {
                    onDeleteFile(file)
                    onDismiss()
                }
            )
            FileActionRow(
                icon = Icons.Default.ContentCopy,
                label = stringResource(R.string.copy_file_content),
                shape = groupedCardShape(2, 3),
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(
                            ClipEntry(ClipData.newPlainText(file.name, file.content))
                        )
                    }
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun FileActionRow(
    icon: ImageVector,
    label: String,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    SettingsSelectionRow(
        title = label,
        selected = false,
        onClick = onClick,
        icon = icon,
        shape = shape
    )
}

/**
 * Prepara la instantánea del archivo y abre el selector del sistema (misma técnica que
 * `compartirArchivo` de `MarkupEditorApp`, spec 092).
 */
internal fun compartirArchivoDe(
    context: Context,
    scope: CoroutineScope,
    file: CodeFile
) {
    scope.launch {
        val archivo = try {
            withContext(Dispatchers.IO) {
                ShareFile.escribirInstantanea(context.cacheDir, file.name, file.content)
            }
        } catch (e: Exception) {
            Log.e(TAG, "prepare share file failed", e)
            return@launch
        }
        try {
            val intent = ShareFile.intentParaCompartir(context, archivo)
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_chooser)))
        } catch (e: Exception) {
            Log.e(TAG, "launch share chooser failed", e)
        }
    }
}
