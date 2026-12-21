package com.example.ui.editor

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.example.data.model.DataBlock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Borra un bloque y ofrece deshacer en un Snackbar (spec 080, RF-885).
 *
 * Vive fuera de la pantalla porque la lógica no es suya: borra, avisa y, si se pulsa «Deshacer»,
 * reinserta el bloque en su sitio. La lista se lee por [blocks] dentro de la corrutina: mientras
 * el aviso está visible el usuario puede haber editado la nota.
 */
fun CoroutineScope.deleteBlockWithUndo(
    blocks: () -> List<DataBlock>,
    onBlocksChange: (List<DataBlock>) -> Unit,
    index: Int,
    message: String,
    actionLabel: String,
    snackbarHostState: SnackbarHostState,
    onChanged: () -> Unit = {}
) {
    val removed = blocks().getOrNull(index) ?: return
    onBlocksChange(blocks().toMutableList().apply { removeAt(index) })
    onChanged()
    launch {
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            val restored = blocks().toMutableList().apply { add(index.coerceIn(0, size), removed) }
            onBlocksChange(restored)
            onChanged()
        }
    }
}
