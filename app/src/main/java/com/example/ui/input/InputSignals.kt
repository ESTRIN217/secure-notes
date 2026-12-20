package com.example.ui.input

/**
 * Señales de entrada de precisión que deciden si el editor enseña la barra de desplazamiento
 * (spec 076). Las de dispositivo se leen al arrancar; las de evento llegan al usarlo.
 */
data class InputSignals(
    val mouse: Boolean = false,
    val touchpad: Boolean = false,
    val alphabeticKeyboard: Boolean = false,
    val sawMouseEvent: Boolean = false,
    val sawKeyEvent: Boolean = false
)

/**
 * ¿Hay ratón, touchpad o teclado? Puro: sin Android ni Compose.
 *
 * La barra solo tiene sentido con un puntero preciso o un teclado; en táctil puro no aparece.
 */
fun hasPreciseInput(signals: InputSignals): Boolean =
    signals.mouse || signals.touchpad || signals.alphabeticKeyboard ||
        signals.sawMouseEvent || signals.sawKeyEvent
