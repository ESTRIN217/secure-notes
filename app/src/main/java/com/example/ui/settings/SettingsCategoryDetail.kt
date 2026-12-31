package com.example.ui.settings

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.estrin217.tema.AppTheme
import com.example.DarkModeOption
import com.example.R
import com.example.ui.floating.FloatingPermissionDialog
import com.example.ui.theme.isDark
import com.example.ui.theme.labelRes
import com.example.ui.viewmodel.ThemeViewModel
import com.example.util.FloatingBubbleManager
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.SettingsSectionHeader

/**
 * Spec 044 enmienda, RF-330…RF-333. Capa que solo recoge estado de los ViewModels y delega en
 * [SettingsCategoryContent], que no sabe nada de Android y se puede enseñar en un `@Preview`.
 */
@Composable
fun SettingsCategoryDetail(
    category: SettingsDestination,
    themeViewModel: ThemeViewModel,
    onOpenMarkupEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appTheme by themeViewModel.appTheme.collectAsStateWithLifecycle()
    val darkMode by themeViewModel.darkModeOption.collectAsStateWithLifecycle()
    val language by themeViewModel.language.collectAsStateWithLifecycle()
    val floatingActive by FloatingBubbleManager.isRunningFlow().collectAsStateWithLifecycle()

    SettingsCategoryContent(
        category = category,
        appTheme = appTheme,
        darkMode = darkMode,
        supportsDynamicColors = themeViewModel.supportsDynamicColors,
        language = language,
        floatingActive = floatingActive,
        canUseOverlay = FloatingBubbleManager.isOverlayPermissionGranted(context),
        onLanguageSelected = { locale -> aplicarIdioma(themeViewModel, context, locale) },
        onFloatingToggle = { enable ->
            if (enable) FloatingBubbleManager.startService(context)
            else FloatingBubbleManager.stopService(context)
        },
        onOpenMarkupEditor = onOpenMarkupEditor,
        onThemeSelected = { themeViewModel.setAppTheme(it) },
        onDarkModeSelected = { themeViewModel.setDarkModeOption(it) },
        onOpenOverlaySettings = { FloatingBubbleManager.openOverlaySettings(context) },
        modifier = modifier
    )
}

private fun aplicarIdioma(themeViewModel: ThemeViewModel, context: Context, locale: String) {
    themeViewModel.setLanguage(locale)
    Toast.makeText(context, context.getString(R.string.toast_language_changed), Toast.LENGTH_SHORT).show()
    (context as? android.app.Activity)?.recreate()
}

/**
 * Contenido puro de cada categoría: recibe estado y lanza eventos. Usado por la pantalla real y
 * por las previews, así que ambas muestran exactamente lo mismo.
 */
@Composable
internal fun SettingsCategoryContent(
    category: SettingsDestination,
    appTheme: AppTheme,
    darkMode: DarkModeOption,
    supportsDynamicColors: Boolean,
    language: String,
    floatingActive: Boolean,
    canUseOverlay: Boolean,
    onLanguageSelected: (String) -> Unit,
    onFloatingToggle: (Boolean) -> Unit,
    onOpenMarkupEditor: () -> Unit,
    onThemeSelected: (AppTheme) -> Unit,
    onDarkModeSelected: (DarkModeOption) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showThemePicker by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFloatingPermissionDialog by remember { mutableStateOf(false) }
    val previewDark = darkMode.isDark(isSystemInDarkTheme())

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            when (category) {
                SettingsDestination.APPEARANCE -> AppearanceSections(appTheme, darkMode) {
                    if (it == 0) showThemePicker = true else showThemeDialog = true
                }
                SettingsDestination.LANGUAGE -> LanguageSection(language, onLanguageSelected)
                SettingsDestination.TOOLS -> ToolsSections(
                    floatingActive,
                    canUseOverlay,
                    { showFloatingPermissionDialog = true },
                    onFloatingToggle,
                    onOpenMarkupEditor
                )
                else -> SettingsEmptyCategoryState()
            }
        }
    }

    CategoryDialogs(
        appTheme, darkMode, supportsDynamicColors, previewDark,
        showThemePicker, { showThemePicker = false }, onThemeSelected,
        showThemeDialog, { showThemeDialog = false }, onDarkModeSelected,
        showFloatingPermissionDialog, { showFloatingPermissionDialog = false },
        onOpenOverlaySettings
    )
}

/** Cabecera compartida y filas agrupadas, separadas 2 dp y sin divisores (spec 048, RF-390 y RF-392). */
@Composable
private fun SectionRows(
    title: String,
    rows: @Composable ColumnScope.() -> Unit
) {
    SettingsSectionHeader(title = title)
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = rows
    )
}

@Composable
private fun AppearanceSections(appTheme: AppTheme, darkMode: DarkModeOption, onOpen: (Int) -> Unit) {
    val currentThemeLabel = when (darkMode) {
        DarkModeOption.SYSTEM -> stringResource(R.string.settings_dark_mode_system)
        DarkModeOption.ON -> stringResource(R.string.settings_dark_mode_on)
        DarkModeOption.OFF -> stringResource(R.string.settings_dark_mode_off)
    }
    SectionRows(title = stringResource(R.string.settings_theme)) {
        SettingsActionRow(
            title = stringResource(R.string.settings_theme),
            subtitle = stringResource(labelRes(appTheme)),
            icon = Icons.Default.Palette,
            shape = groupedCardShape(0, if (appTheme.followsSystem) 2 else 1),
            onClick = { onOpen(0) }
        )
        if (appTheme.followsSystem) {
            SettingsActionRow(
                title = stringResource(R.string.toggle_dark_theme),
                subtitle = currentThemeLabel,
                icon = Icons.Default.DarkMode,
                shape = groupedCardShape(1, 2),
                onClick = { onOpen(1) }
            )
        }
    }
}

/** RF-332: el contenido del selector de idioma se pinta en el detalle, sin modal. */
@Composable
private fun LanguageSection(language: String, onSelect: (String) -> Unit) {
    SettingsSectionHeader(title = stringResource(R.string.settings_language))
    LanguageOptionsColumn(language, onSelect)
}

/** RF-593: una categoría sin contenido explica su estado; nunca deja el panel en blanco. */
@Composable
private fun SettingsEmptyCategoryState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.settings_empty_category),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ToolsSections(
    floatingActive: Boolean,
    canUseOverlay: Boolean,
    onPermission: () -> Unit,
    onFloatingToggle: (Boolean) -> Unit,
    onOpenMarkupEditor: () -> Unit
) {
    SectionRows(title = stringResource(R.string.floating_mode_title)) {
        SettingsSwitchRow(
            title = stringResource(R.string.floating_mode_title),
            subtitle = stringResource(R.string.floating_mode_desc),
            icon = Icons.Default.Layers,
            checked = floatingActive,
            onCheckedChange = { enable ->
                if (enable && !canUseOverlay) onPermission() else onFloatingToggle(enable)
            }
        )
    }
    SectionRows(title = stringResource(R.string.code_editor)) {
        SettingsActionRow(
            title = stringResource(R.string.code_editor),
            subtitle = stringResource(R.string.code_editor_desc),
            icon = Icons.Default.Code,
            onClick = onOpenMarkupEditor
        )
    }
}

@Composable
private fun CategoryDialogs(
    appTheme: AppTheme,
    darkMode: DarkModeOption,
    supportsDynamicColors: Boolean,
    previewDark: Boolean,
    showThemePicker: Boolean,
    onDismissThemePicker: () -> Unit,
    onThemeSelected: (AppTheme) -> Unit,
    showThemeDialog: Boolean,
    onDismissThemeDialog: () -> Unit,
    onDarkModeSelected: (DarkModeOption) -> Unit,
    showFloatingPermissionDialog: Boolean,
    onDismissFloatingPermission: () -> Unit,
    onOpenOverlaySettings: () -> Unit
) {
    if (showThemePicker) {
        ThemePickerDialog(
            currentTheme = appTheme,
            supportsDynamicColors = supportsDynamicColors,
            previewDark = previewDark,
            onDismiss = onDismissThemePicker,
            onSelectTheme = onThemeSelected
        )
    }
    if (showThemeDialog) {
        ThemeDialog(
            currentTheme = darkMode,
            onDismiss = onDismissThemeDialog,
            onThemeSelected = onDarkModeSelected
        )
    }
    if (showFloatingPermissionDialog) {
        FloatingPermissionDialog(
            onConfirm = {
                onDismissFloatingPermission()
                onOpenOverlaySettings()
            },
            onDismiss = onDismissFloatingPermission
        )
    }
}
