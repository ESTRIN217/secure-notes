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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.estrin217.tema.components.SettingsSelectionRow
import com.estrin217.tema.components.groupedCardShape
import com.example.util.CodeSyntax

/**
 * Selector de idioma de un bloque de código. Las opciones salen del catálogo compartido con el editor
 * (`CodeSyntax`), no de una lista propia (spec 022, RF-132). La etiqueta visible se resuelve aquí, porque
 * solo dos idiomas (texto plano y shell) tienen traducción; el resto son nombres propios literales (RF-139).
 */
@Composable
fun codeLanguageLabel(storedId: String?): String {
    val option = CodeSyntax.options().firstOrNull { it.storedId == storedId.orEmpty() }
        ?: return stringResource(R.string.code_lang_plain)
    return option.labelRes?.let { stringResource(it) } ?: option.labelLiteral
}

/** Hoja de idioma con las filas de selección del lenguaje de ajustes (enmienda 061j). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeLanguageSheet(
    current: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = CodeSyntax.options()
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
            Text(
                text = stringResource(R.string.block_code_language),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                options.forEachIndexed { index, language ->
                    SettingsSelectionRow(
                        title = language.labelRes?.let { stringResource(it) } ?: language.labelLiteral,
                        selected = language.storedId == current,
                        onClick = {
                            onSelected(language.storedId)
                            onDismiss()
                        },
                        shape = groupedCardShape(index, options.size)
                    )
                }
            }
        }
    }
}
