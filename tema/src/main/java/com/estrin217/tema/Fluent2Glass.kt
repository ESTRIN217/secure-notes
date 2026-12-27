package com.estrin217.tema

import androidx.compose.ui.graphics.Color

/** Tokens puros del cristal Fluent 2 (spec 109). */
data class GlassTokens(
    val mica: Color,
    val surfaceTint: Color,
    val border: Color,
    val highlight: Color,
    val blueHalo: Color,
    val tealHalo: Color,
    val purpleHalo: Color,
    val blurRadiusDp: Float,
)

object Fluent2Glass {
    val tokens = GlassTokens(
        mica = Color(0xFFF3F3F3),
        surfaceTint = Color(0x66FFFFFF),
        border = Color(0x4DFFFFFF),
        highlight = Color(0x80FFFFFF),
        blueHalo = Color(0x1A005FB8),
        tealHalo = Color(0x18038387),
        purpleHalo = Color(0x188764B8),
        blurRadiusDp = 20f,
    )
}

/** Compone un color translúcido sobre un fondo opaco. */
fun compositeOver(foreground: Color, background: Color): Color {
    val alpha = foreground.alpha
    val inverse = 1f - alpha
    return Color(
        red = foreground.red * alpha + background.red * inverse,
        green = foreground.green * alpha + background.green * inverse,
        blue = foreground.blue * alpha + background.blue * inverse,
        alpha = 1f,
    )
}
