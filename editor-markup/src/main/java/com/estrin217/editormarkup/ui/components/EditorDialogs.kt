package com.estrin217.editormarkup.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.estrin217.editormarkup.R
import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.tema.components.SettingsBadge
import com.estrin217.tema.components.SettingsDialogShell
import com.estrin217.tema.components.SettingsGroupedCard
import com.estrin217.tema.components.SettingsTextField

@Composable
fun JumpToLineDialog(
    totalLines: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit
) {
    val invalidLineMessage = stringResource(R.string.jump_line_invalid, totalLines)
    var lineInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.menu_jump_line)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.jump_line_hint, totalLines),
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = lineInput,
                    onValueChange = {
                        lineInput = it.filter { char -> char.isDigit() }
                        error = null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jump_line_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val num = lineInput.toIntOrNull()
                    if (num != null && num in 1..totalLines) {
                        onJump(num)
                        onDismiss()
                    } else {
                        error = invalidLineMessage
                    }
                },
                modifier = Modifier.testTag("jump_line_confirm_btn")
            ) {
                Text(stringResource(R.string.go))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun NewFileDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, language: SupportedLanguage) -> Unit
) {
    val invalidNameMessage = stringResource(R.string.new_file_invalid_name)
    var fileName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val trimmed = fileName.trim()
    val illegalChars = listOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')
    val hasIllegalChars = trimmed.any { it in illegalChars }

    val detectedLang = remember(trimmed) {
        if (trimmed.isNotBlank() && !hasIllegalChars) {
            SupportedLanguage.fromFileName(trimmed)
        } else {
            null
        }
    }

    val submitFile: () -> Unit = {
        when {
            trimmed.isBlank() -> {
                errorMessage = invalidNameMessage
            }
            hasIllegalChars -> {
                errorMessage = invalidNameMessage
            }
            else -> {
                val finalName = if (!trimmed.contains('.') &&
                    !trimmed.equals("dockerfile", ignoreCase = true) &&
                    !trimmed.equals("gemfile", ignoreCase = true)
                ) {
                    "$trimmed.txt"
                } else {
                    trimmed
                }
                val lang = SupportedLanguage.fromFileName(finalName)
                onCreate(finalName, lang)
                onDismiss()
            }
        }
    }

    SettingsDialogShell(
        title = stringResource(R.string.menu_new_file),
        onDismiss = onDismiss
    ) {
        SettingsTextField(
            value = fileName,
            onValueChange = {
                fileName = it
                errorMessage = null
            },
            label = stringResource(R.string.new_file_name_label),
            placeholder = stringResource(R.string.new_file_name_hint),
            isError = errorMessage != null,
            supportingText = errorMessage,
            trailingIcon = if (fileName.isNotBlank()) {
                {
                    IconButton(onClick = {
                        fileName = ""
                        errorMessage = null
                    }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = stringResource(R.string.cd_clear)
                        )
                    }
                }
            } else null,
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Done,
                keyboardType = KeyboardType.Text
            ),
            keyboardActions = KeyboardActions(onDone = { submitFile() }),
            modifier = Modifier.testTag("new_file_name_input")
        )

        if (errorMessage == null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.new_file_name_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (trimmed.isNotBlank() && !hasIllegalChars && detectedLang != null) {
            Spacer(modifier = Modifier.height(16.dp))
            if (detectedLang != SupportedLanguage.PLAIN_TEXT) {
                SettingsGroupedCard(index = 0, count = 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = detectedLang.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(
                                    R.string.new_file_detected_type,
                                    detectedLang.displayName,
                                    detectedLang.fileExtension
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingsBadge(text = ".${detectedLang.fileExtension}")
                    }
                }
            } else if (!trimmed.contains('.')) {
                SettingsGroupedCard(index = 0, count = 1) {
                    Text(
                        text = stringResource(R.string.new_file_extension_tip),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { submitFile() },
                enabled = fileName.isNotBlank(),
                modifier = Modifier.testTag("new_file_create_btn")
            ) {
                Text(stringResource(R.string.create))
            }
        }
    }
}

@Composable
fun LanguageSelectorDialog(
    currentLanguage: SupportedLanguage,
    onDismiss: () -> Unit,
    onSelectLanguage: (SupportedLanguage) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredLanguages = remember(searchQuery) {
        if (searchQuery.isBlank()) SupportedLanguage.entries
        else SupportedLanguage.entries.filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
                    it.fileExtension.contains(searchQuery, ignoreCase = true) ||
                    it.extensions.any { ext -> ext.contains(searchQuery, ignoreCase = true) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.syntax_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.syntax_search_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_language_input")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                ) {
                    items(filteredLanguages) { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelectLanguage(lang)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp, horizontal = 12.dp)
                                .testTag("lang_item_${lang.fileExtension}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = ".${lang.fileExtension} (${lang.extensions.joinToString(", ") { ".$it" }})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (lang == currentLanguage) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.selected_cd),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}
