package com.example.ui.markdown

import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle

/**
 * Spec 060: el estilo y la familia que comparten las cuatro superficies de Markdown de la app
 * (chat, legal, changelog y actualización). Un solo sitio para cambiarlos; la vista previa del
 * editor no los usa y conserva su tema.
 */
val MarkdownTypeface: Typeface = Typeface.SANS_SERIF

@Composable
fun markdownBodyStyle(): TextStyle = MaterialTheme.typography.bodyMedium
