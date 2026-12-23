package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Tag
import com.example.ui.viewmodel.NotesViewModel
import com.estrin217.tema.components.SettingsDialogShell

@Composable
fun EditTagDialog(
    tag: Tag,
    viewModel: NotesViewModel,
    onDismiss: () -> Unit
) {
    var tagName by remember { mutableStateOf(tag.name) }
    var selectedColor by remember { mutableStateOf(tag.colorHex) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(id = R.string.delete_tag_confirm_title)) },
            text = { Text(stringResource(id = R.string.delete_tag_confirm_message, tag.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTag(tag)
                        Toast.makeText(context, context.getString(R.string.toast_tag_deleted), Toast.LENGTH_SHORT).show()
                        showDeleteConfirm = false
                        onDismiss()
                    }
                ) {
                    Text(stringResource(id = R.string.btn_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(id = R.string.btn_cancel))
                }
            }
        )
    }

    SettingsDialogShell(
        title = stringResource(id = R.string.dialog_edit_tag),
        onDismiss = onDismiss,
        headerAction = {
            IconButton(onClick = { showDeleteConfirm = true }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(id = R.string.cd_delete_tag),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    ) {
        TagNameField(
            value = tagName,
            onValueChange = { tagName = it },
            modifier = Modifier.testTag("edit_tag_name_input")
        )
        Spacer(modifier = Modifier.height(16.dp))
        TagColorPicker(
            selectedColor = selectedColor,
            onColorSelected = { selectedColor = it }
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.btn_cancel))
            }
            Button(
                onClick = {
                    if (tagName.isNotBlank()) {
                        viewModel.updateTag(tag, tagName.trim(), selectedColor)
                        Toast.makeText(context, context.getString(R.string.toast_tag_updated), Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_tag_btn")
            ) {
                Text(stringResource(id = R.string.btn_save))
            }
        }
    }
}
