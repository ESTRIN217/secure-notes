package com.example.ui

import androidx.compose.foundation.text.input.UndoState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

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
