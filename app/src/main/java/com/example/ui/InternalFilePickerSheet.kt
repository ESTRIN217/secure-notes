@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.estrin217.editormarkup.data.model.CodeFile
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.groupedCardShape

private const val INTERNAL_FILE_ROW = "internal_file_row"

/**
 * Lista los archivos locales activos de Code Files para enlazarlos en un bloque de archivo sin
 * copiarlos (spec 105). Los de papelera y los vinculados solo por SAF no llegan aquí.
 */
@Composable
fun InternalFilePickerSheet(
    files: List<CodeFile>,
    onFileSelected: (CodeFile) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.internal_files_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )
            if (files.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.internal_files_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                    itemsIndexed(
                        items = files,
                        key = { _, file -> file.id },
                        contentType = { _, _ -> INTERNAL_FILE_ROW }
                    ) { index, file ->
                        SettingsActionRow(
                            title = file.name,
                            subtitle = file.language.displayName,
                            icon = fileIconForName(file.name),
                            shape = groupedCardShape(index, files.size),
                            modifier = if (index < files.size - 1) Modifier.padding(bottom = 2.dp) else Modifier,
                            onClick = { onFileSelected(file) }
                        )
                    }
                }
            }
        }
    }
}
