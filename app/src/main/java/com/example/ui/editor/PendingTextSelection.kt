package com.example.ui.editor

import com.example.data.model.DataBlock
import com.example.ui.table.CellKey

/** Campo de texto de un bloque que puede recibir una selección pendiente (spec 065). */
enum class TextFieldSlot { SUMMARY, CONTENT }

data class PendingTextSelection(
    val noteId: Int,
    val blockIndex: Int,
    val blockSnapshot: DataBlock,
    val range: IntRange,
    val slot: TextFieldSlot = TextFieldSlot.CONTENT,
    /** Celda de tabla que la originó, si la hay: dentro de un bloque puede haber muchas (spec 067). */
    val cell: CellKey? = null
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
 * [slot] y [cell] son el campo que pregunta. Si la selección se publicó para otro campo del mismo
 * bloque (resumen frente a contenido, o otra celda de la tabla) devuelve
 * [PendingSelectionDecision.None] **sin consumirla**: el campo destinado la recogerá. Es lo que
 * evita que el resumen se quede con la selección del contenido o al revés (RNF-383), y que la
 * primera celda de una tabla se quede con la de otra (spec 067).
 */
fun consumePendingTextSelection(
    state: PendingTextSelectionState,
    currentNoteId: Int,
    currentBlockIndex: Int,
    currentBlock: DataBlock,
    slot: TextFieldSlot = TextFieldSlot.CONTENT,
    cell: CellKey? = null
): PendingSelectionConsumption {
    val pending = state.pending ?: return PendingSelectionConsumption(PendingSelectionDecision.None, state)
    if (pending.slot != slot || pending.cell != cell) {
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
