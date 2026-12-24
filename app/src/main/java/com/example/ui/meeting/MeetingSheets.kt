package com.example.ui.meeting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MeetingFormats
import com.example.data.model.MeetingNote
import com.example.data.model.MeetingPhase
import com.example.ui.settings.LanguageOptionsColumn
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.SettingsSelectionRow
import com.example.ui.settings.SettingsSwitchRow
import com.estrin217.tema.components.groupedCardShape

/** Icono de un formato: los de fábrica tienen el suyo y los personalizados, el genérico. */
internal fun meetingFormatIcon(id: String): ImageVector = when (id) {
    MeetingFormats.INTERVIEW -> Icons.AutoMirrored.Filled.Notes
    MeetingFormats.CLIENT_CALL -> Icons.Default.HeadsetMic
    MeetingFormats.STANDUP -> Icons.Default.Groups
    MeetingFormats.AUTO -> Icons.Default.AutoAwesome
    else -> Icons.AutoMirrored.Filled.Notes
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeetingActionsSheet(
    meeting: MeetingNote,
    formatName: String,
    languageLabel: String,
    canUploadAudio: Boolean,
    onUploadAudio: () -> Unit,
    onResumeTranscription: () -> Unit,
    onRegenerateSummary: () -> Unit,
    onDeleteTranscript: () -> Unit,
    onLanguage: () -> Unit,
    onFormat: () -> Unit,
    onConsent: () -> Unit,
    onMoveTo: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val afterRecording = meeting.hasContent &&
        (meeting.phase == MeetingPhase.COMPLETED || meeting.phase == MeetingPhase.ERROR ||
            meeting.phase == MeetingPhase.IDLE)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.meeting_actions),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 2.dp)
            )
            if (!afterRecording && canUploadAudio) {
                SettingsActionRow(
                    title = stringResource(R.string.meeting_upload_audio),
                    icon = Icons.Default.UploadFile,
                    shape = groupedCardShape(0, 1),
                    trailingArrow = false,
                    onClick = onUploadAudio
                )
            }
            if (afterRecording) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingsActionRow(
                        title = stringResource(R.string.meeting_resume_transcription),
                        icon = Icons.Default.PlayArrow,
                        shape = groupedCardShape(0, 2),
                        trailingArrow = false,
                        onClick = onResumeTranscription
                    )
                    SettingsActionRow(
                        title = stringResource(R.string.meeting_regenerate_summary),
                        icon = Icons.Default.AutoAwesome,
                        shape = groupedCardShape(1, 2),
                        trailingArrow = false,
                        onClick = onRegenerateSummary
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsActionRow(
                    title = stringResource(R.string.meeting_language),
                    icon = Icons.Default.Language,
                    shape = groupedCardShape(0, 3),
                    trailingBadge = languageLabel,
                    onClick = onLanguage
                )
                SettingsActionRow(
                    title = stringResource(R.string.meeting_format),
                    icon = Icons.Default.AutoAwesome,
                    shape = groupedCardShape(1, 3),
                    trailingBadge = formatName,
                    onClick = onFormat
                )
                SettingsActionRow(
                    title = stringResource(R.string.meeting_consent),
                    icon = Icons.Default.VerifiedUser,
                    shape = groupedCardShape(2, 3),
                    onClick = onConsent
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (afterRecording) {
                    SettingsActionRow(
                        title = stringResource(R.string.meeting_delete_transcript),
                        icon = Icons.AutoMirrored.Filled.Backspace,
                        iconTint = MaterialTheme.colorScheme.error,
                        titleColor = MaterialTheme.colorScheme.error,
                        shape = groupedCardShape(0, 2),
                        trailingArrow = false,
                        onClick = onDeleteTranscript
                    )
                    SettingsActionRow(
                        title = stringResource(R.string.meeting_move_to),
                        icon = Icons.AutoMirrored.Filled.DriveFileMove,
                        shape = groupedCardShape(1, 2),
                        onClick = onMoveTo
                    )
                } else {
                    SettingsActionRow(
                        title = stringResource(R.string.meeting_move_to),
                        icon = Icons.AutoMirrored.Filled.DriveFileMove,
                        shape = groupedCardShape(0, 2),
                        onClick = onMoveTo
                    )
                }
                SettingsActionRow(
                    title = stringResource(R.string.btn_delete),
                    icon = Icons.Default.Delete,
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    shape = groupedCardShape(1, 2),
                    trailingArrow = false,
                    onClick = onDelete
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeetingFormatSheet(
    formatUi: MeetingFormatUi,
    selectedId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var menuFor by remember { mutableStateOf<String?>(null) }
    val formats = formatUi.formats
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            MeetingSheetHeader(stringResource(R.string.meeting_format), onDismiss)
            formats.forEachIndexed { index, format ->
                val isDefault = format.id == formatUi.defaultId
                SettingsSelectionRow(
                    title = format.name,
                    subtitle = if (isDefault) stringResource(R.string.meeting_default_badge) else null,
                    selected = format.id == selectedId,
                    icon = meetingFormatIcon(format.id),
                    shape = groupedCardShape(index, formats.size + 1),
                    onClick = { onSelect(format.id) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (format.id == selectedId) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                            androidx.compose.foundation.layout.Box {
                                IconButton(
                                    onClick = { menuFor = format.id },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.cd_meeting_more_format),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuFor == format.id,
                                    onDismissRequest = { menuFor = null }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.meeting_set_default)) },
                                        onClick = {
                                            menuFor = null
                                            formatUi.onSetDefault(format.id)
                                        }
                                    )
                                }
                            }
                            if (format.id != MeetingFormats.AUTO) {
                                IconButton(
                                    onClick = { formatUi.onOpen(format) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = stringResource(R.string.cd_meeting_open_format),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }
            SettingsActionRow(
                title = stringResource(R.string.meeting_add_format),
                icon = Icons.Default.AddCircle,
                shape = groupedCardShape(formats.size, formats.size + 1),
                trailingArrow = false,
                onClick = formatUi.onAdd
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeetingConsentSheet(
    autoPlay: Boolean,
    onToggleAutoPlay: (Boolean) -> Unit,
    onPlayMessage: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MeetingSheetHeader(stringResource(R.string.meeting_consent), onDismiss)
            SettingsSwitchRow(
                title = stringResource(R.string.meeting_consent_auto_play),
                checked = autoPlay,
                onCheckedChange = onToggleAutoPlay,
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                shape = groupedCardShape(0, 1)
            )
            SettingsActionRow(
                title = stringResource(R.string.meeting_speak_consent),
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                shape = groupedCardShape(0, 1),
                trailingArrow = false,
                onClick = onPlayMessage
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeetingLanguageSheet(
    currentTag: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            MeetingSheetHeader(stringResource(R.string.meeting_language_title), onDismiss)
            LanguageOptionsColumn(currentLanguage = currentTag, onSelect = onSelect)
        }
    }
}
