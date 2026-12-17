package com.example.ui.editor

import com.example.data.model.DataBlock

/** Campo de texto de un bloque que puede recibir una selección pendiente (spec 065). */
enum class TextFieldSlot { SUMMARY, CONTENT }

data class PendingTextSelection(
    val noteId: Int,
    val blockIndex: Int,
    val blockSnapshot: DataBlock,
    val range: IntRange,
    val slot: TextFieldSlot = TextFieldSlot.CONTENT
)

data class PendingTextSelectionState(
    val pending: PendingTextSelection? = null
)

sealed interface PendingSelectionDecision {
    data class Apply(val range: IntRange) : PendingSelectionDecision
    data object Discard : PendingSelectionDecision
    data object None : PendingSelectionDecision
}

data class PendingSelectionConsumption(
    val decision: PendingSelectionDecision,
    val state: PendingTextSelectionState
)

/**
 * Consumo de la selección pendiente.
 *
 * [slot] es el campo que pregunta. Si la selección se publicó para otro campo del mismo bloque
 * (resumen frente a contenido) devuelve [PendingSelectionDecision.None] **sin consumirla**: el
 * otro campo la recogerá. Es lo que evita que el resumen se quede con la selección del contenido
 * o al revés (RNF-383).
 */
fun consumePendingTextSelection(
    state: PendingTextSelectionState,
    currentNoteId: Int,
    currentBlockIndex: Int,
    currentBlock: DataBlock,
    slot: TextFieldSlot = TextFieldSlot.CONTENT
): PendingSelectionConsumption {
    val pending = state.pending ?: return PendingSelectionConsumption(PendingSelectionDecision.None, state)
    if (pending.slot != slot) {
        return PendingSelectionConsumption(PendingSelectionDecision.None, state)
    }
    val nextState = PendingTextSelectionState()
    if (pending.noteId != currentNoteId ||
        pending.blockIndex != currentBlockIndex ||
        pending.blockSnapshot != currentBlock
    ) {
        return PendingSelectionConsumption(PendingSelectionDecision.Discard, nextState)
    }
    return PendingSelectionConsumption(PendingSelectionDecision.Apply(pending.range), nextState)
}
