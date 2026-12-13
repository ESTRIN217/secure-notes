package com.example.ui

import androidx.compose.foundation.text.input.UndoState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Deshacer/rehacer del campo de texto que tiene el foco: la barra flotante del editor manda sobre
 * el campo antes que sobre el historial de bloques (RF-628).
 *
 * El bloque se registra al enfocarse y se da de baja al perder el foco, así que la barra solo actúa
 * sobre un campo vivo.
 */
class TextFieldUndoController {
    var focused: UndoState? by mutableStateOf(null)
        private set

    val canUndo: Boolean get() = focused?.canUndo == true
    val canRedo: Boolean get() = focused?.canRedo == true

    fun attach(state: UndoState) {
        focused = state
    }

    fun detach(state: UndoState) {
        if (focused === state) focused = null
    }

    fun undo(): Boolean {
        val state = focused ?: return false
        if (!state.canUndo) return false
        state.undo()
        return true
    }

    fun redo(): Boolean {
        val state = focused ?: return false
        if (!state.canRedo) return false
        state.redo()
        return true
    }
}

val LocalTextFieldUndoController = staticCompositionLocalOf<TextFieldUndoController?> { null }

/**
 * Deshacer y rehacer con teclado físico: el mapeo de teclas de Android no trae estos atajos y el
 * campo con estado no los cablea por sí solo (RF-628, RF-652).
 */
internal fun Modifier.undoRedoKeys(state: androidx.compose.foundation.text.input.TextFieldState): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown || !event.isCtrlPressed) return@onPreviewKeyEvent false
        when (event.key) {
            Key.Z -> {
                if (event.isShiftPressed) state.undoState.redo() else state.undoState.undo()
                true
            }
            Key.Y -> {
                state.undoState.redo()
                true
            }
            else -> false
        }
    }
