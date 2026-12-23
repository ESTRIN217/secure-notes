package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DecryptedNote
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.SettingsGroupedCard
import com.estrin217.tema.components.groupedCardShape
import com.example.util.exportMultipleToHtmlAsync
import com.example.util.exportMultipleToJson
import com.example.util.exportMultipleToMarkdown
import com.example.util.exportMultipleToPdf
import com.example.util.exportMultipleToTxt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareFormatSheet(
    selectedNotes: List<DecryptedNote>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(id = R.string.share_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            @Suppress("DEPRECATION")
            val articleIcon = Icons.Default.Article

            var exportingHtml by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            // Cinco elementos consecutivos: cada fila es su tarjeta y el progreso es contenido especial.
            val formatCount = 5
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsActionRow(
                    title = stringResource(id = R.string.share_format_txt),
                    icon = Icons.Default.Description,
                    modifier = Modifier.testTag("share_format_txt_btn"),
                    shape = groupedCardShape(0, formatCount),
                    onClick = {
                        exportMultipleToTxt(context, selectedNotes)
                        onDismiss()
                    }
                )
                SettingsActionRow(
                    title = stringResource(id = R.string.share_format_md),
                    icon = Icons.Default.Code,
                    modifier = Modifier.testTag("share_format_md_btn"),
                    shape = groupedCardShape(1, formatCount),
                    onClick = {
                        exportMultipleToMarkdown(context, selectedNotes)
                        onDismiss()
                    }
                )
                SettingsActionRow(
                    title = stringResource(id = R.string.share_format_pdf),
                    icon = articleIcon,
                    modifier = Modifier.testTag("share_format_pdf_btn"),
                    shape = groupedCardShape(2, formatCount),
                    onClick = {
                        exportMultipleToPdf(context, selectedNotes)
                        onDismiss()
                    }
                )
                if (exportingHtml) {
                    SettingsGroupedCard(index = 3, count = formatCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = stringResource(id = R.string.share_format_html),
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                } else {
                    SettingsActionRow(
                        title = stringResource(id = R.string.share_format_html),
                        icon = Icons.Default.Web,
                        modifier = Modifier.testTag("share_format_html_btn"),
                        shape = groupedCardShape(3, formatCount),
                        onClick = {
                            exportingHtml = true
                            scope.launch {
                                try {
                                    exportMultipleToHtmlAsync(context, selectedNotes)
                                } finally {
                                    exportingHtml = false
                                }
                                onDismiss()
                            }
                        }
                    )
                }
                SettingsActionRow(
                    title = stringResource(id = R.string.share_format_json),
                    icon = Icons.Default.Settings,
                    modifier = Modifier.testTag("share_format_json_btn"),
                    shape = groupedCardShape(4, formatCount),
                    onClick = {
                        exportMultipleToJson(context, selectedNotes)
                        onDismiss()
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
