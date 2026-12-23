@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DecryptedNote
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.groupedCardShape
import com.example.ui.viewmodel.AiViewModel
import com.example.util.RichTextConverter
import com.estrin217.tema.components.SettingsSearchBar

/**
 * Selector de notas compartido por el enlace inline del editor y por el adjunto de nota del
 * asistente IA. La interfaz es una sola; cada envoltorio conserva su flujo de datos.
 */
@Composable
fun NotePickerSheet(
    title: String,
    notes: List<DecryptedNote>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onNoteSelected: (DecryptedNote) -> Unit,
    onDismiss: () -> Unit,
    sheetState: SheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )
            SettingsSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                clearContentDescription = stringResource(R.string.clear_search),
                placeholder = stringResource(R.string.search_placeholder)
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (notes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_notes_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    itemsIndexed(
                        items = notes,
                        key = { _, item -> "note_${item.note.id}" },
                        contentType = { _, _ -> NOTE_PICKER_ROW }
                    ) { index, decryptedNote ->
                        NotePickerRow(
                            decryptedNote = decryptedNote,
                            shape = groupedCardShape(index, notes.size),
                            modifier = if (index < notes.size - 1) Modifier.padding(bottom = 2.dp) else Modifier,
                            onClick = { onNoteSelected(decryptedNote) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotePickerRow(
    decryptedNote: DecryptedNote,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val locked = !decryptedNote.isDecryptionSuccessful
    val preview = if (!locked && decryptedNote.content.isNotBlank()) {
        RichTextConverter.contentToPlainText(decryptedNote.content, context)
            .take(80)
            .replace("\n", " ")
    } else {
        null
    }
    val favorite = decryptedNote.note.isFavorite
    SettingsActionRow(
        title = decryptedNote.title.ifBlank { stringResource(R.string.untitled_note) },
        onClick = onClick,
        shape = shape,
        modifier = modifier,
        subtitle = preview ?: if (locked) stringResource(R.string.encrypted_note_locked) else null,
        subtitleColor = if (locked) MaterialTheme.colorScheme.error
                       else MaterialTheme.colorScheme.onSurfaceVariant,
        icon = if (favorite) Icons.Default.Star else Icons.Default.Description,
        iconTint = if (favorite) MaterialTheme.colorScheme.primary
                   else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Selector de una nota para el enlace inline, el enlace de bloque y mover bloque. */
@Composable
fun PageLinkNotePickerSheet(
    notes: List<DecryptedNote>,
    currentNoteId: Int,
    onNoteSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredNotes = remember(notes, searchQuery, currentNoteId) {
        filterPickerNotes(notes, searchQuery, currentNoteId)
    }
    NotePickerSheet(
        title = stringResource(R.string.block_page_link_pick),
        notes = filteredNotes,
        searchQuery = searchQuery,
        onSearchQueryChange = { searchQuery = it },
        onNoteSelected = { onNoteSelected(it.note.id) },
        onDismiss = onDismiss
    )
}

/** Adjuntar una nota al asistente IA: la búsqueda y la lista las gobierna el ViewModel. */
@Composable
fun NoteAttachmentSheet(
    viewModel: AiViewModel,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onNoteSelected: (DecryptedNote) -> Unit
) {
    val notes by viewModel.availableNotes.collectAsStateWithLifecycle()
    NotePickerSheet(
        title = stringResource(R.string.select_note_to_attach),
        notes = notes,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        onNoteSelected = onNoteSelected,
        onDismiss = onDismiss
    )
}

/**
 * Filtra las notas que puede elegir el selector de enlace: fuera la nota actual y las borradas,
 * y coincidencia por título o contenido cuando hay búsqueda. Puro para probarse sin Android.
 */
internal fun filterPickerNotes(
    notes: List<DecryptedNote>,
    query: String,
    currentNoteId: Int
): List<DecryptedNote> = notes
    .filter { it.note.id != currentNoteId && !it.note.isDeleted }
    .filter {
        query.isBlank() ||
            it.title.contains(query, ignoreCase = true) ||
            it.content.contains(query, ignoreCase = true)
    }

private const val NOTE_PICKER_ROW = 4_000
