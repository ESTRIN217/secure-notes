package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.viewmodel.AiViewModel

/**
 * Mantiene el modelo de IA vivo mientras el asistente está en pantalla y suelta la referencia al
 * salir (spec 050 RF-411; mismo patrón que usaba `Screen.AiChat`).
 *
 * Combinado con el temporizador de inactividad del host, los pesos no se quedan en RAM "por si
 * acaso" cuando el usuario ya no está chateando. Reutilizable tanto para `Screen.AiChat*` como
 * para el asistente anclado en el editor. No requiere `ScreenContext`.
 */
@Composable
fun AiSurfaceLifecycle(aiViewModel: AiViewModel) {
    LaunchedEffect(Unit) { aiViewModel.onAiSurfaceOpened() }
    DisposableEffect(Unit) {
        onDispose { aiViewModel.onAiSurfaceClosed() }
    }
}
