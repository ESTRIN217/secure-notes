package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.data.model.NavigationSection
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.SettingsSelectionRow
import com.estrin217.tema.components.groupedCardShape
import com.example.util.fillPackageNameOrScope

/**
 * Rail lateral / drawer de la app principal. Extendido habla el lenguaje de ajustes
 * (`SettingsSelectionRow` agrupadas y `SettingsActionRow`); colapsado muestra solo iconos.
 */
@Composable
fun NavigationRailContent(
    currentSection: NavigationSection,
    onSectionSelected: (NavigationSection) -> Unit,
    isExtended: Boolean,
    onToggleExtend: () -> Unit,
    widthClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onCreateTag: () -> Unit = {},
    onManageTags: () -> Unit = {},
    onNavigateToChatHistory: () -> Unit = {},
    aiEnabled: Boolean = true
) {
    val isLargeScreen = widthClass != WindowWidthSizeClass.Compact
    val navItems = listOf(
        Triple(NavigationSection.HOME, Icons.Default.Home, R.string.nav_home),
        Triple(NavigationSection.FAVORITES, Icons.Default.Favorite, R.string.nav_favorites),
        Triple(NavigationSection.ARCHIVED, Icons.Default.Archive, R.string.nav_archived),
        Triple(NavigationSection.TRASH, Icons.Default.Delete, R.string.nav_trash),
        Triple(NavigationSection.SETTINGS, Icons.Default.Settings, R.string.nav_settings)
    )

    Surface(
        // Color opaco del tema en vez de `surfaceVariant.copy(alpha = 0.25f)`: evita el
        // blending de una capa semitransparente que se repintaba en cada frame de scroll.
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .width(if (isLargeScreen) (if (isExtended) 220.dp else 72.dp) else 280.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp)
                .padding(horizontal = if (isExtended) 12.dp else 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            if (isExtended) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(start = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillPackageNameOrScope()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isExtended) {
                    ExtendedDestinations(
                        navItems = navItems,
                        currentSection = currentSection,
                        onSectionSelected = onSectionSelected,
                        aiEnabled = aiEnabled,
                        onNavigateToChatHistory = onNavigateToChatHistory,
                        onCreateTag = onCreateTag,
                        onManageTags = onManageTags
                    )
                } else {
                    CompactDestinations(
                        navItems = navItems,
                        currentSection = currentSection,
                        onSectionSelected = onSectionSelected,
                        aiEnabled = aiEnabled,
                        onNavigateToChatHistory = onNavigateToChatHistory,
                        onCreateTag = onCreateTag,
                        onManageTags = onManageTags
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/** Destinos del rail extendido con el lenguaje de ajustes: selección agrupada y acciones en fila. */
@Composable
private fun ExtendedDestinations(
    navItems: List<Triple<NavigationSection, ImageVector, Int>>,
    currentSection: NavigationSection,
    onSectionSelected: (NavigationSection) -> Unit,
    aiEnabled: Boolean,
    onNavigateToChatHistory: () -> Unit,
    onCreateTag: () -> Unit,
    onManageTags: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
        navItems.forEachIndexed { index, (section, icon, labelResId) ->
            SettingsSelectionRow(
                title = stringResource(labelResId),
                selected = currentSection == section,
                onClick = { onSectionSelected(section) },
                shape = groupedCardShape(index, navItems.size),
                icon = icon,
                modifier = Modifier.testTag("nav_rail_item_${section.name.lowercase()}")
            )
        }
    }
    if (aiEnabled) {
        Spacer(modifier = Modifier.height(8.dp))
        SettingsActionRow(
            title = stringResource(R.string.nav_chats),
            onClick = onNavigateToChatHistory,
            shape = groupedCardShape(0, 1),
            icon = Icons.AutoMirrored.Filled.Chat,
            modifier = Modifier.testTag("nav_rail_item_chats")
        )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
        SettingsActionRow(
            title = stringResource(R.string.create_tag),
            onClick = onCreateTag,
            shape = groupedCardShape(0, 2),
            icon = Icons.Default.AddCircle
        )
        SettingsActionRow(
            title = stringResource(R.string.manage_tags),
            onClick = onManageTags,
            shape = groupedCardShape(1, 2),
            icon = Icons.Default.Settings
        )
    }
}

/** Rail colapsado (72 dp): solo iconos, con el mismo indicador de selección. */
@Composable
private fun CompactDestinations(
    navItems: List<Triple<NavigationSection, ImageVector, Int>>,
    currentSection: NavigationSection,
    onSectionSelected: (NavigationSection) -> Unit,
    aiEnabled: Boolean,
    onNavigateToChatHistory: () -> Unit,
    onCreateTag: () -> Unit,
    onManageTags: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        navItems.forEach { (section, icon, labelResId) ->
            CompactRailItem(
                icon = icon,
                label = stringResource(labelResId),
                selected = currentSection == section,
                onClick = { onSectionSelected(section) },
                modifier = Modifier.testTag("nav_rail_item_${section.name.lowercase()}")
            )
        }
        if (aiEnabled) {
            CompactRailItem(
                icon = Icons.AutoMirrored.Filled.Chat,
                label = stringResource(R.string.nav_chats),
                selected = false,
                onClick = onNavigateToChatHistory,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("nav_rail_item_chats")
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        IconButton(onClick = onCreateTag) {
            Icon(
                imageVector = Icons.Default.AddCircle,
                contentDescription = stringResource(R.string.create_tag),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(onClick = onManageTags) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = stringResource(R.string.manage_tags),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompactRailItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onSurfaceVariant
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(groupedCardShape(0, 1))
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint)
    }
}
