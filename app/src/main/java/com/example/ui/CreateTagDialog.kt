package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.viewmodel.NotesViewModel
import com.estrin217.tema.components.SettingsDialogShell

@Composable
fun CreateTagDialog(viewModel: NotesViewModel, onDismiss: () -> Unit) {
    var tagName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(TAG_COLORS[0]) }

    SettingsDialogShell(
        title = stringResource(id = R.string.dialog_create_tag),
        onDismiss = onDismiss
    ) {
        TagNameField(value = tagName, onValueChange = { tagName = it })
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
                        viewModel.createTag(tagName.trim(), selectedColor)
                        onDismiss()
                    }
                }
            ) {
                Text(stringResource(id = R.string.btn_add))
            }
        }
    }
}
