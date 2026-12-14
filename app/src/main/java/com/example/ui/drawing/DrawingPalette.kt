package com.example.ui.drawing

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R

/** Un color de la paleta del dibujo con el nombre que se anuncia a la accesibilidad. */
data class DrawingColor(
    @StringRes val labelRes: Int,
    val color: Color
)

/**
 * Paleta única del dibujo, compartida por el bloque y el lienzo (enmienda 061e).
 * Son colores de contenido (tinta), no cromo de la interfaz: no salen del tema.
 */
val drawingPalette: List<DrawingColor> = listOf(
    DrawingColor(R.string.drawing_color_black, Color.Black),
    DrawingColor(R.string.drawing_color_red, Color(0xFFE53935)),
    DrawingColor(R.string.label_color_blue, Color(0xFF1E88E5)),
    DrawingColor(R.string.label_color_green, Color(0xFF43A047)),
    DrawingColor(R.string.label_color_yellow, Color(0xFFFFB300)),
    DrawingColor(R.string.label_color_purple, Color(0xFF8E24AA)),
    DrawingColor(R.string.drawing_color_cyan, Color(0xFF00ACC1))
)

/**
 * Papel del dibujo: superficie de contenido, no de interfaz. Es claro siempre porque la tinta
 * guardada incluye negro y el dibujo no debe cambiar con el tema (D18).
 */
val drawingPaper = Color(0xFFFDFDFD)

/** Color de lo que vive sobre el papel (pista de dibujo vacío, acción de más opciones). */
val drawingPaperContent = Color(0xFF49454F)
