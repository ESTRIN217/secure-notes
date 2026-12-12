package com.example.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChatSessionWithPreview
import com.example.ui.ChatSessionCard
import com.example.ui.settings.groupedCardShape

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
            RailDestinations(destination, expanded, onDestinationChange, onNewChat)
        }
        item(key = "rail_divider") { RailDivider(expanded) }
        if (expanded) {
            item(key = "rail_history_title") { RailHistoryTitle() }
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

@Composable
private fun RailDestinations(
    destination: AssistantDestination,
    expanded: Boolean,
    onDestinationChange: (AssistantDestination) -> Unit,
    onNewChat: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        RailNavItem(icon = Icons.Default.Add, label = stringResource(R.string.chat_new),
            selected = false, expanded = expanded, onClick = onNewChat)
        RailNavItem(icon = Icons.Default.Search, label = stringResource(R.string.chat_search_hint),
            selected = destination == AssistantDestination.SEARCH, expanded = expanded,
            onClick = { onDestinationChange(AssistantDestination.SEARCH) })
        RailNavItem(icon = Icons.AutoMirrored.Filled.Chat, label = stringResource(R.string.nav_chats),
            selected = destination == AssistantDestination.CHAT, expanded = expanded,
            onClick = { onDestinationChange(AssistantDestination.CHAT) })
        RailNavItem(icon = Icons.Default.Memory, label = stringResource(R.string.models_panel_title),
            selected = destination == AssistantDestination.MODELS, expanded = expanded,
            onClick = { onDestinationChange(AssistantDestination.MODELS) })
        RailNavItem(icon = Icons.Default.Settings, label = stringResource(R.string.nav_settings),
            selected = destination == AssistantDestination.SETTINGS, expanded = expanded,
            onClick = { onDestinationChange(AssistantDestination.SETTINGS) })
    }
}

@Composable
private fun RailDivider(expanded: Boolean) {
    Column {
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(if (expanded) 1f else 0.8f)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun RailHistoryTitle() {
    Text(
        text = stringResource(R.string.chat_history_title),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun RailBrand(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    toggleIcon: ImageVector,
    toggleContentDescription: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (expanded) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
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

@Composable
private fun RailNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val targetBg = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    } else Color.Transparent
    val bg by animateColorAsState(targetValue = targetBg, animationSpec = tween(220), label = "railItemBg")
    val border = if (selected) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
    } else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(bg, RoundedCornerShape(12.dp))
            .then(border)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        if (expanded) {
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

