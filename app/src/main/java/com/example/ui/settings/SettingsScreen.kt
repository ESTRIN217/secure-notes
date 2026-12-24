package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.DarkModeOption
import com.example.R
import com.example.data.ai.AiBackend
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.SettingsSelectionRow

// ---------------------------------------------------------------------------
// Theme Dialog
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeDialog(
    currentTheme: DarkModeOption,
    onDismiss: () -> Unit,
    onThemeSelected: (DarkModeOption) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 48.dp)
        ) {
            Text(
                text = stringResource(R.string.toggle_dark_theme),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val options = listOf(
                Triple(DarkModeOption.SYSTEM, stringResource(R.string.settings_dark_mode_system), Icons.Default.BrightnessAuto),
                Triple(DarkModeOption.OFF, stringResource(R.string.settings_dark_mode_off), Icons.Default.LightMode),
                Triple(DarkModeOption.ON, stringResource(R.string.settings_dark_mode_on), Icons.Default.DarkMode)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { index, (mode, label, icon) ->
                    ThemeOptionRow(
                        icon = icon,
                        label = label,
                        isSelected = mode == currentTheme,
                        shape = groupedCardShape(index, options.size),
                        onClick = {
                            onThemeSelected(mode)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

/** Fila de selección: el check marca la opción elegida, sin flecha de navegación (spec 048, RF-391). */
@Composable
private fun ThemeOptionRow(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    SettingsSelectionRow(
        title = label,
        selected = isSelected,
        onClick = onClick,
        shape = shape,
        icon = icon
    )
}

// ---------------------------------------------------------------------------
// Language Bottom Sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageBottomSheet(
    currentLanguage: String,
    onDismiss: () -> Unit,
    onLocaleSelected: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 48.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_language),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            LanguageOptionsColumn(currentLanguage) { locale ->
                onLocaleSelected(locale)
                onDismiss()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiBackendBottomSheet(
    currentBackend: AiBackend,
    onDismiss: () -> Unit,
    onBackendSelected: (AiBackend) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 48.dp)
        ) {
            Text(
                text = stringResource(R.string.ai_backend),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val count = if (BuildConfig.HAS_ON_DEVICE_AI) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BackendOption(
                    icon = Icons.Default.Wifi,
                    title = stringResource(R.string.ai_ollama),
                    subtitle = stringResource(R.string.ai_ollama_desc),
                    isSelected = currentBackend == AiBackend.OLLAMA,
                    shape = groupedCardShape(0, count),
                    onClick = { onBackendSelected(AiBackend.OLLAMA) }
                )
                if (BuildConfig.HAS_ON_DEVICE_AI) {
                    BackendOption(
                        icon = Icons.Default.PhoneAndroid,
                        title = stringResource(R.string.ai_ondevice),
                        subtitle = stringResource(R.string.ai_ondevice_desc),
                        isSelected = currentBackend == AiBackend.ON_DEVICE,
                        shape = groupedCardShape(1, count),
                        onClick = { onBackendSelected(AiBackend.ON_DEVICE) }
                    )
                }
            }
        }
    }
}

/** Fila de selección de backend: conserva el check de la opción activa (spec 048, RF-391). */
@Composable
private fun BackendOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit
) {
    SettingsSelectionRow(
        title = title,
        subtitle = subtitle,
        selected = isSelected,
        onClick = onClick,
        shape = shape,
        icon = icon
    )
}
