package com.example.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor

/**
 * Cursor de texto legible en tema claro y oscuro: sigue el color del texto en vez del negro por
 * defecto (RF-627).
 */
@Composable
fun textCursorBrush(): Brush = SolidColor(MaterialTheme.colorScheme.onSurface)
