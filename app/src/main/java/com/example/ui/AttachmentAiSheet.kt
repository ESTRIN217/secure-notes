package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.chat.ATTACHMENT_FILE_ID
import com.example.ui.chat.ATTACHMENT_NOTE_ID
import com.example.ui.chat.AttachmentSource
import com.example.ui.chat.attachmentSourceFor
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.groupedCardShape

/**
 * Hoja modal de adjuntos del chat: **exactamente cuatro** opciones — «Nota», «Archivo», «System
 * Message» y «Tools», en ese orden — y nada más (RF-300, enmienda a RF-34).
 *
 * Es **dueña de su propia hoja modal** (decisión D-6 de `plan.md`): quien la monta solo le pasa los
 * callbacks y no tiene que saber nada de ella, así que se puede descartar por sí sola.
 *
 * Las opciones de adjunto pasan por L5 (`attachmentSourceFor`): el `id` lo pone la propia hoja desde
 * las constantes, y la fuente que devuelve se reparte con un `when` **sin `else`**. Un `id`
 * desconocido devuelve `null` y ese `null` **no abre nada**, que es mejor que capturar una excepción
 * dentro de un `onClick`.
 *
 * **Orden de RF-35 extendido (RF-301, RF-304):** en las cuatro opciones va `onDismiss()` **antes**
 * del callback, para que la hoja desaparezca antes de abrir el selector, el editor del prompt o el
 * submenú de herramientas. Se escribe así a propósito, en el sitio, y no en una función auxiliar:
 * el orden es parte del requisito y tiene que leerse en el diff.
 *
 * Ni foto ni cámara (decisión D1): los adjuntos llegan al modelo serializados como texto y el motor
 * en el dispositivo es solo de texto, así que ofrecerlas sería ofrecer opciones que no pueden
 * funcionar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentAiSheet(
    onPickNote: () -> Unit,
    onPickFile: () -> Unit,
    onOpenSystemMessage: () -> Unit,
    onOpenTools: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        // Cuatro filas consecutivas: cada una es su tarjeta, separadas 2 dp y sin divisores.
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            NoteTile(
                shape = groupedCardShape(0, 4),
                onDismiss = onDismiss,
                onPickNote = onPickNote
            )
            FileTile(
                shape = groupedCardShape(1, 4),
                onDismiss = onDismiss,
                onPickFile = onPickFile
            )
            SystemMessageTile(
                shape = groupedCardShape(2, 4),
                onDismiss = onDismiss,
                onOpen = onOpenSystemMessage
            )
            ToolsTile(
                shape = groupedCardShape(3, 4),
                onDismiss = onDismiss,
                onOpen = onOpenTools
            )
        }
    }
}

/** Azulejo «Nota» (RF-300): la fuente la decide `attachmentSourceFor` (RF-34, intacto). */
@Composable
private fun NoteTile(
    shape: RoundedCornerShape,
    onDismiss: () -> Unit,
    onPickNote: () -> Unit
) {
    SettingsActionRow(
        title = stringResource(R.string.attach_note),
        subtitle = stringResource(R.string.attach_note_subtitle),
        icon = Icons.AutoMirrored.Filled.Note,
        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        shape = shape,
        onClick = {
            when (attachmentSourceFor(ATTACHMENT_NOTE_ID)) {
                AttachmentSource.NOTE -> {
                    onDismiss()
                    onPickNote()
                }
                // La otra fuente y el `null` de un `id` desconocido no abren nada.
                AttachmentSource.FILE -> Unit
                null -> Unit
            }
        }
    )
}

/** Azulejo «Archivo» (RF-300): la fuente la decide `attachmentSourceFor` (RF-34, intacto). */
@Composable
private fun FileTile(
    shape: RoundedCornerShape,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit
) {
    SettingsActionRow(
        title = stringResource(R.string.attach_file),
        subtitle = stringResource(R.string.attach_file_subtitle),
        icon = Icons.AutoMirrored.Filled.InsertDriveFile,
        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        shape = shape,
        onClick = {
            when (attachmentSourceFor(ATTACHMENT_FILE_ID)) {
                AttachmentSource.FILE -> {
                    onDismiss()
                    onPickFile()
                }
                AttachmentSource.NOTE -> Unit
                null -> Unit
            }
        }
    )
}

/** Azulejo «System Message» (RF-300, RF-301): cierra la hoja antes de abrir el editor del prompt. */
@Composable
private fun SystemMessageTile(
    shape: RoundedCornerShape,
    onDismiss: () -> Unit,
    onOpen: () -> Unit
) {
    SettingsActionRow(
        title = stringResource(R.string.attach_system_message),
        subtitle = stringResource(R.string.attach_system_message_subtitle),
        icon = Icons.Default.EditNote,
        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        shape = shape,
        onClick = {
            onDismiss()
            onOpen()
        }
    )
}

/** Azulejo «Tools» (RF-300, RF-304): cierra la hoja antes de abrir el submenú de herramientas. */
@Composable
private fun ToolsTile(
    shape: RoundedCornerShape,
    onDismiss: () -> Unit,
    onOpen: () -> Unit
) {
    SettingsActionRow(
        title = stringResource(R.string.attach_tools),
        subtitle = stringResource(R.string.attach_tools_subtitle),
        icon = Icons.Default.Build,
        trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        shape = shape,
        onClick = {
            onDismiss()
            onOpen()
        }
    )
}
