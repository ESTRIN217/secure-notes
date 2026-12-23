@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.settings.SettingsActionRow
import com.estrin217.tema.components.SettingsSectionHeader
import com.estrin217.tema.components.groupedCardShape

private val fontOptions = listOf("default", "serif", "monospace", "sans-serif", "cursive")
private val sizeOptions = listOf("default", "12", "14", "16", "18", "20", "24", "28")

@Composable
fun FontSizeSheet(
    onDismiss: () -> Unit,
    onFontSelected: (String) -> Unit,
    onSizeSelected: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            FontFamilySection { font ->
                onFontSelected(font)
                onDismiss()
            }
            FontSizeSection { size ->
                onSizeSelected(size)
                onDismiss()
            }
        }
    }
}

@Composable
private fun FontFamilySection(onSelect: (String) -> Unit) {
    SettingsSectionHeader(title = stringResource(R.string.rich_font_family))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        fontOptions.forEachIndexed { index, font ->
            SettingsActionRow(
                title = fontLabel(font),
                onClick = { onSelect(font) },
                shape = groupedCardShape(index, fontOptions.size),
                titleFontFamily = fontFamilyOf(font),
                trailingArrow = false
            )
        }
    }
}

@Composable
private fun FontSizeSection(onSelect: (String) -> Unit) {
    SettingsSectionHeader(title = stringResource(R.string.rich_font_size))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        sizeOptions.forEachIndexed { index, size ->
            SettingsActionRow(
                title = sizeLabel(size),
                onClick = { onSelect(size) },
                shape = groupedCardShape(index, sizeOptions.size),
                trailingArrow = false
            )
        }
    }
}

@Composable
private fun fontLabel(font: String): String = if (font == "default") {
    stringResource(R.string.text_default)
} else {
    font.replaceFirstChar { it.titlecase() }
}

@Composable
private fun sizeLabel(size: String): String = if (size == "default") {
    stringResource(R.string.text_default)
} else {
    "${size}sp"
}

private fun fontFamilyOf(font: String): FontFamily = when (font) {
    "serif" -> FontFamily.Serif
    "monospace" -> FontFamily.Monospace
    "sans-serif" -> FontFamily.SansSerif
    "cursive" -> FontFamily.Cursive
    else -> FontFamily.Default
}
