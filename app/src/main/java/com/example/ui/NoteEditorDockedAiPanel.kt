package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.chat.DOCKED_ASSISTANT_WIDTH_DP
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.ChatHistoryViewModel

/**
 * Asistente de IA **anclado** al editor (spec 050, RF-405…RF-415): `AiChatScreen` en **modo
 * Compacto** (`forceCompact`, RF-409) en un panel lateral de **ancho fijo**, sin navegar a pantalla
 * completa. Reutiliza `AiSurfaceLifecycle` (RF-411). **No declara estado**; lo que hace el usuario
 * sale por callbacks. Sin strings nuevos (`R.string.ai_assistant`, `R.string.close`).
 *
 * El `if (showDockedAssistant)` queda **en el punto de llamada**, como con `NoteEditorAiPanel`.
 */
@Composable
fun NoteEditorDockedAiPanel(
    modifier: Modifier = Modifier,
    aiViewModel: AiViewModel,
    chatHistoryViewModel: ChatHistoryViewModel,
    noteId: Int,
    selectedText: String,
    onClose: () -> Unit,
    onInsert: (String) -> Unit,
    onNavigateToSettings: () -> Unit = {}
) {
    // Mantiene el modelo de IA vivo mientras el panel está visible y lo suelta al cerrar (RF-411).
    AiSurfaceLifecycle(aiViewModel)
    Surface(
        modifier = modifier
            .width(DOCKED_ASSISTANT_WIDTH_DP.dp)
            .fillMaxHeight(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // `AiChatScreen` no expone `modifier`: va en un `Box` con peso para ocupar el resto.
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AiChatScreen(
                    viewModel = aiViewModel,
                    chatHistoryViewModel = chatHistoryViewModel,
                    sessionId = 0,
                    noteId = noteId,
                    fullContent = "",
                    selectedText = selectedText,
                    onBack = onClose,
                    onInsert = onInsert,
                    onNavigateToChatSearch = {},
                    onNavigateToSettings = onNavigateToSettings,
                    onNavigateToMain = {},
                    forceCompact = true
                )
            }
        }
    }
}

/**
 * Cabecera del panel anclado / `topBar` del asistente embebido (spec 050). Reemplaza la `TopAppBar`
 * interna en `forceCompact`: titulo + **historial** + **compartir** + **cerrar**.
 */
@Composable
fun DockedAiPanelHeader(
    title: String,
    onClose: () -> Unit,
    onHistory: () -> Unit = {},
    historyEnabled: Boolean = false,
    onShare: () -> Unit = {},
    shareEnabled: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (historyEnabled) {
            IconButton(onClick = onHistory, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Menu, contentDescription = stringResource(R.string.chat_history_title), modifier = Modifier.size(18.dp))
            }
        }
        if (shareEnabled) {
            IconButton(onClick = onShare, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Share, contentDescription = stringResource(R.string.chat_export), modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close), modifier = Modifier.size(18.dp))
        }
    }
}
