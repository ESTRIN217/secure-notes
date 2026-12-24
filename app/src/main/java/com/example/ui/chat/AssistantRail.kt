package com.example.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatSessionWithPreview
import com.example.ui.ChatSessionCard
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.SettingsSelectionRow
import com.estrin217.tema.components.groupedCardShape

/**
 * Rail lateral del asistente en Media+ (spec 046 enmienda, RF-370/RF-371/RF-378):
 * destinos Nuevo chat, Búsqueda, Modelos, Ajustes y el resto de secciones, más conversaciones
 * recientes/fijadas y un botón para colapsar/expandir.
 *
 * Es tonto: recibe el destino y el estado de conversaciones, y lanza eventos. No lee ViewModels.
 * El orden de destinos replica el de `NavigationRailContent` de la app para mantener identidad.
 */
@Composable
fun AssistantRail(
    destination: AssistantDestination,
    expanded: Boolean,
    sessions: List<ChatSessionWithPreview>,
    activeSessionId: Int,
    onDestinationChange: (AssistantDestination) -> Unit,
    onToggleExpanded: () -> Unit,
    onNewChat: () -> Unit,
    onNavigateToChat: (Int) -> Unit,
    onTogglePin: (ChatSessionWithPreview) -> Unit,
    onRenameSession: (ChatSessionWithPreview) -> Unit,
    onDeleteSession: (ChatSessionWithPreview) -> Unit,
    onShareSession: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val widthDp = assistantRailWidthDp(expanded)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxHeight()
            .width(widthDp.dp)
    ) {
        RailContent(
            destination = destination,
            expanded = expanded,
            sessions = sessions,
            activeSessionId = activeSessionId,
            onDestinationChange = onDestinationChange,
            onToggleExpanded = onToggleExpanded,
            onNewChat = onNewChat,
            onNavigateToChat = onNavigateToChat,
            onTogglePin = onTogglePin,
            onRenameSession = onRenameSession,
            onDeleteSession = onDeleteSession,
            onShareSession = onShareSession
        )
    }
}

/**
 * Contenido compartido del rail y del drawer (unificación): cabecera + todo lo scrollable.
 * El `toggleIcon`/`toggleContentDescription` difiere: `dock_to_right` en tablet/PC, `X` en móvil (drawer).
 */
@Composable
fun RailContent(
    destination: AssistantDestination,
    expanded: Boolean,
    sessions: List<ChatSessionWithPreview>,
    activeSessionId: Int,
    onDestinationChange: (AssistantDestination) -> Unit,
    onToggleExpanded: () -> Unit,
    onNewChat: () -> Unit,
    onNavigateToChat: (Int) -> Unit,
    onTogglePin: (ChatSessionWithPreview) -> Unit,
    onRenameSession: (ChatSessionWithPreview) -> Unit,
    onDeleteSession: (ChatSessionWithPreview) -> Unit,
    onShareSession: (Int) -> Unit = {},
    toggleIcon: ImageVector = DockToRight,
    toggleContentDescription: String = stringResource(R.string.back),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 12.dp, horizontal = if (expanded) 12.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RailBrand(
            expanded = expanded,
            onToggleExpanded = onToggleExpanded,
            toggleIcon = toggleIcon,
            toggleContentDescription = toggleContentDescription
        )
        Spacer(modifier = Modifier.height(16.dp))
        // Colapsado (solo iconos): se oculta todo lo que va bajo el título.
        if (expanded) {
            RailScrollableContent(
                destination = destination,
                expanded = expanded,
                sessions = sessions,
                activeSessionId = activeSessionId,
                onDestinationChange = onDestinationChange,
                onNewChat = onNewChat,
                onNavigateToChat = onNavigateToChat,
                onTogglePin = onTogglePin,
                onRenameSession = onRenameSession,
                onDeleteSession = onDeleteSession,
                onShareSession = onShareSession,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Todo lo que va debajo del título, scrollable (no solo el historial):
 * destinos + divisor + conversaciones fijadas/recientes en un único `LazyColumn`.
 */
@Composable
private fun RailScrollableContent(
    destination: AssistantDestination,
    expanded: Boolean,
    sessions: List<ChatSessionWithPreview>,
    activeSessionId: Int,
    onDestinationChange: (AssistantDestination) -> Unit,
    onNewChat: () -> Unit,
    onNavigateToChat: (Int) -> Unit,
    onTogglePin: (ChatSessionWithPreview) -> Unit,
    onRenameSession: (ChatSessionWithPreview) -> Unit,
    onDeleteSession: (ChatSessionWithPreview) -> Unit,
    onShareSession: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pinned = sessions.filter { it.isPinned }
    val others = sessions.filterNot { it.isPinned }
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item(key = "rail_destinations") {
            RailDestinations(destination, onDestinationChange, onNewChat)
        }
        if (expanded) {
            item(key = "rail_history_title") {
                SettingsSectionHeader(stringResource(R.string.chat_history_title))
            }
        }
        itemsIndexed(pinned + others, key = { _, session -> "rail_${session.id}" }) { index, session ->
            ChatSessionCard(
                session = session,
                shape = groupedCardShape(index, (pinned + others).size),
                onClick = { onNavigateToChat(session.id) },
                onRename = { onRenameSession(session) },
                onDelete = { onDeleteSession(session) },
                onTogglePin = { onTogglePin(session) },
                onShare = { onShareSession(session.id) },
                selected = session.id == activeSessionId
            )
        }
    }
}

/** Un destino del rail con su icono y su rótulo localizado. */
private data class RailDestination(
    val destination: AssistantDestination,
    val icon: ImageVector,
    val labelRes: Int
)

private val railDestinations = listOf(
    RailDestination(AssistantDestination.SEARCH, Icons.Default.Search, R.string.chat_search_hint),
    RailDestination(AssistantDestination.CHAT, Icons.AutoMirrored.Filled.Chat, R.string.nav_chats),
    RailDestination(AssistantDestination.MODELS, Icons.Default.Memory, R.string.models_panel_title),
    RailDestination(AssistantDestination.SETTINGS, Icons.Default.Settings, R.string.nav_settings)
)

@Composable
private fun RailDestinations(
    destination: AssistantDestination,
    onDestinationChange: (AssistantDestination) -> Unit,
    onNewChat: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SettingsActionRow(
            title = stringResource(R.string.chat_new),
            onClick = onNewChat,
            shape = groupedCardShape(0, 1),
            icon = Icons.Default.Add,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        railDestinations.forEachIndexed { index, item ->
            SettingsSelectionRow(
                title = stringResource(item.labelRes),
                selected = destination == item.destination,
                onClick = { onDestinationChange(item.destination) },
                shape = groupedCardShape(index, railDestinations.size),
                icon = item.icon
            )
        }
    }
}

@Composable
private fun RailBrand(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    toggleIcon: ImageVector,
    toggleContentDescription: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (expanded) 18.dp else 0.dp)
    ) {
        if (expanded) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        IconButton(onClick = onToggleExpanded) {
            Icon(
                imageVector = toggleIcon,
                contentDescription = toggleContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

