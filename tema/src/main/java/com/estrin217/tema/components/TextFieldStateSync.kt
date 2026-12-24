package com.estrin217.tema.components

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow

/**
 * Puente entre el `String` que posee la pantalla y el `TextFieldState` que usa el campo.
 *
 * El campo nuevo escribe directamente en su estado; hacia fuera se avisa una sola vez por cambio
 * real de texto, y la sincronización externa (por ejemplo, un botón de limpiar) reemplaza el
 * contenido sin reenviarlo como edición.
 */
@Composable
fun rememberSyncedTextFieldState(
    value: String,
    onValueChange: (String) -> Unit
): TextFieldState {
    val state = rememberTextFieldState(value)
    val latestValue by rememberUpdatedState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)

    LaunchedEffect(value) {
        if (state.text.toString() != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect { newText ->
            if (newText != latestValue) latestOnValueChange(newText)
        }
    }

    return state
}
