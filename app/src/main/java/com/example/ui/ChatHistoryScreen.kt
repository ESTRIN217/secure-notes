package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*

import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import com.example.R
import com.example.ui.settings.SettingsActionRow
import com.example.ui.settings.groupedCardShape
import com.example.data.local.ChatSessionWithPreview
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.ChatHistoryViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatHistoryScreen(
    viewModel: ChatHistoryViewModel,
    aiViewModel: AiViewModel,
    onNavigateToChat: (Int) -> Unit,
    onBack: () -> Unit
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val shareScope = rememberCoroutineScope()
    val latestSessionId by viewModel.latestSessionId.collectAsStateWithLifecycle()
  val aiBackend by aiViewModel.backend.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    fun shareSession(sessionId: Int) {
        shareScope.launch {
            startConversationShare(context, shareScope, viewModel.exportConversation(context, sessionId))
        }
    }

    var showDeleteDialog by remember { mutableStateOf<ChatSessionWithPreview?>(null) }
    var showRenameDialog by remember { mutableStateOf<ChatSessionWithPreview?>(null) }
    var renameText by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredSessions = remember(sessions, searchQuery) {
        if (searchQuery.isBlank()) sessions
        else sessions.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.previewText?.contains(searchQuery, ignoreCase = true) == true
        }
    }

    BackHandler(onBack = onBack)

    LaunchedEffect(latestSessionId) {
        latestSessionId?.let { id ->
            viewModel.clearLatestSessionId()
            onNavigateToChat(id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {                     
                  OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.chat_search_hint)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ),
                    trailingIcon = {
                      if (searchQuery.isNotEmpty()) {
                      IconButton(onClick = {
                        searchQuery = ""
                      }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
                      } }
                    }
                    ) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
              actions = {
                FilledIconButton(
                        onClick = { 
                          viewModel.createSession(backend = aiBackend) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.chat_new))
                    }
              }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (filteredSessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.chat_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.chat_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                val pinnedSessions = filteredSessions.filter { it.isPinned }
                val otherSessions = filteredSessions.filter { !it.isPinned }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (pinnedSessions.isNotEmpty()) {
                        item(key = "pinned_header") {
                            Text(
                                stringResource(R.string.chat_pinned_section),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                            )
                        }
                        itemsIndexed(pinnedSessions, key = { _, session -> session.id }) { index, session ->
                            ChatSessionCard(
                                session = session,
                                shape = groupedCardShape(index, pinnedSessions.size),
                                onClick = { onNavigateToChat(session.id) },
                                onRename = {
                                    renameText = session.title
                                    showRenameDialog = session
                                },
                                onDelete = { showDeleteDialog = session },
                                onTogglePin = { viewModel.togglePin(session.id, session.isPinned) },
                                onShare = { shareSession(session.id) }
                            )
                        }
                    }

                    if (otherSessions.isNotEmpty()) {
                        if (pinnedSessions.isNotEmpty()) {
                            item(key = "other_header") {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                        itemsIndexed(otherSessions, key = { _, session -> session.id }) { index, session ->
                            ChatSessionCard(
                                session = session,
                                shape = groupedCardShape(index, otherSessions.size),
                                onClick = { onNavigateToChat(session.id) },
                                onRename = {
                                    renameText = session.title
                                    showRenameDialog = session
                                },
                                onDelete = { showDeleteDialog = session },
                                onTogglePin = { viewModel.togglePin(session.id, session.isPinned) },
                                onShare = { shareSession(session.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    showDeleteDialog?.let { session ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text(stringResource(R.string.chat_delete_confirm)) },
            text = { Text(session.title) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSession(session.id)
                    showDeleteDialog = null
                }) { Text(stringResource(R.string.btn_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }

    showRenameDialog?.let { session ->
        AlertDialog(
            onDismissRequest = { showRenameDialog = null },
            title = { Text(stringResource(R.string.chat_rename_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(stringResource(R.string.chat_title_hint)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (renameText.isNotBlank()) {
                        viewModel.renameSession(session.id, renameText)
                    }
                    showRenameDialog = null
                }) { Text(stringResource(R.string.chat_rename)) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = null }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatSessionCard(
    session: ChatSessionWithPreview,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onShare: () -> Unit = {},
    selected: Boolean = false,
    shape: RoundedCornerShape = groupedCardShape(0, 1)
) {
    var showMenu by remember { mutableStateOf(false) }

    // Estilo `SettingsComponents` + resaltado de sesión activa (`selected`).
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            )
            .semantics { this.selected = selected },
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (session.isPinned) Icons.Default.PushPin else Icons.AutoMirrored.Filled.Chat,
                contentDescription = if (session.isPinned) stringResource(R.string.chat_pinned_status) else null,
                modifier = Modifier.size(22.dp),
                tint = if (session.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dateFormat = remember { SimpleDateFormat("dd/MM/yy, hh:mm a", Locale.getDefault()).format(Date(System.currentTimeMillis())) }
                    Text(
                        text = dateFormat.format(Date(session.updatedAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    if (session.modelName != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = session.modelName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    if (session.noteTitle != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = session.noteTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.more_options),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Menú "More" -> ModalBottomSheet (en vez de DropdownMenu).
    if (showMenu) {
        ModalBottomSheet(onDismissRequest = { showMenu = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SheetAction(
                    icon = Icons.Default.PushPin,
                    text = stringResource(if (session.isPinned) R.string.chat_unpin else R.string.chat_pin),
                    shape = groupedCardShape(0, 4),
                    onClick = { showMenu = false; onTogglePin() }
                )
                SheetAction(
                    icon = Icons.Default.Share,
                    text = stringResource(R.string.chat_share_conversation),
                    shape = groupedCardShape(1, 4),
                    onClick = { showMenu = false; onShare() }
                )
                SheetAction(
                    icon = Icons.Default.Edit,
                    text = stringResource(R.string.chat_rename),
                    shape = groupedCardShape(2, 4),
                    onClick = { showMenu = false; onRename() }
                )
                SheetAction(
                    icon = Icons.Default.Delete,
                    text = stringResource(R.string.chat_delete),
                    shape = groupedCardShape(3, 4),
                    error = true,
                    onClick = { showMenu = false; onDelete() }
                )
            }
        }
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    text: String,
    shape: RoundedCornerShape,
    error: Boolean = false,
    onClick: () -> Unit
) {
    SettingsActionRow(
        title = text,
        icon = icon,
        iconTint = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        shape = shape,
        onClick = onClick
    )
}
