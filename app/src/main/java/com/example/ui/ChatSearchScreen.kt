package com.example.ui
import kotlinx.coroutines.launch

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.settings.groupedCardShape
import com.example.ui.chat.isLargeScreenWidth
import com.example.ui.viewmodel.ChatHistoryViewModel

/**
 * Búsqueda de conversaciones (spec 046 enmienda: `AssistantDestination.SEARCH`, como Modelos).
 * La barra de búsqueda + `X` (`close`) van **arriba** en tablet/PC y **abajo** en móvil;
 * `compact=true` (móvil / `forceCompact`) fuerza `bottomBar`. `onClose` cierra la búsqueda.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatSearchScreen(
    viewModel: ChatHistoryViewModel,
    onNavigateToChat: (Int) -> Unit,
    onClose: () -> Unit,
    compact: Boolean = false
) {
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val configuration = LocalConfiguration.current
    val shareScope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    fun shareSession(sessionId: Int) {
        shareScope.launch {
            startConversationShare(context, shareScope, viewModel.exportConversation(context, sessionId))
        }
    }
    val bottomPlacement = compact || !isLargeScreenWidth(configuration.screenWidthDp)

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    DisposableEffect(Unit) {
        onDispose { viewModel.setSearchQuery("") }
    }

    val onQueryChange: (String) -> Unit = {
        query = it
        viewModel.setSearchQuery(it)
    }
    val onClear: () -> Unit = {
        query = ""
        viewModel.setSearchQuery("")
    }
    val baseModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp)

    Scaffold(
        topBar = {
            if (!bottomPlacement) {
                SearchBarRow(
                    query = query,
                    onQueryChange = onQueryChange,
                    onClear = onClear,
                    onClose = onClose,
                    focusRequester = focusRequester,
                    modifier = Modifier.statusBarsPadding().then(baseModifier)
                )
            }
        },
        bottomBar = {
            if (bottomPlacement) {
                SearchBarRow(
                    query = query,
                    onQueryChange = onQueryChange,
                    onClear = onClear,
                    onClose = onClose,
                    focusRequester = focusRequester,
                    // Sube y se coloca encima del teclado (IME).
                    modifier = Modifier.imePadding().then(baseModifier)
                )
            }
        }
    ) { paddingValues ->
        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(if (query.isBlank()) R.string.chat_empty_title else R.string.search_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(sessions, key = { _, session -> session.id }) { index, session ->
                    ChatSessionCard(
                        session = session,
                        shape = groupedCardShape(index, sessions.size),
                        onClick = { onNavigateToChat(session.id) },
                        onRename = {},
                        onDelete = {},
                        onTogglePin = {},
                        onShare = { shareSession(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBarRow(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.chat_search_hint)) },
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            shape = RoundedCornerShape(24.dp),
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            }
        )
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close))
        }
    }
}
