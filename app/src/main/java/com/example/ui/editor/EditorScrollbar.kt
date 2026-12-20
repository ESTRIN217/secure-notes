package com.example.ui.editor

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Tiempo que la barra sigue visible tras la última interacción. */
private const val AUTO_HIDE_MS = 1500L

private val BarWidth = 14.dp
private val ThumbWidth = 6.dp
private val MinThumb = 32.dp

/**
 * Barra de desplazamiento del editor de notas (spec 076).
 *
 * Es un overlay pegado al borde derecho: no reserva ancho, así que aparecer no re-mide los
 * bloques. Solo se pinta y se arrastra cuando hay entrada de precisión ([visible]); se apaga
 * sola a los [AUTO_HIDE_MS] de la última interacción y vuelve al desplazar o al pasar el puntero.
 *
 * La geometría del thumb se calcula en fase de dibujo leyendo el [ScrollState]: desplazarse no
 * recompone el editor.
 */
@Composable
fun EditorScrollbar(
    scrollState: ScrollState,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var dragging by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(false) }

    // Visible mientras se desplaza, se arrastra o el puntero está encima; cada cambio de
    // scroll reinicia la espera del apagado.
    LaunchedEffect(visible, scrollState.value, hovered, dragging) {
        if (!visible) {
            active = false
            return@LaunchedEffect
        }
        active = true
        if (!hovered && !dragging) {
            delay(AUTO_HIDE_MS)
            active = false
        }
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible && active) 1f else 0f,
        animationSpec = tween(durationMillis = if (active) 120 else 400),
        label = "ScrollbarAlpha"
    )
    val minThumbPx = with(density) { MinThumb.toPx() }
    val thumbWidthPx = with(density) { ThumbWidth.toPx() }

    fun thumbFor(track: Float): ScrollbarThumb? = scrollbarThumb(
        viewport = scrollState.viewportSize.toFloat(),
        maxValue = scrollState.maxValue,
        value = scrollState.value,
        track = track,
        minThumb = minThumbPx
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(BarWidth)
            .hoverable(interactionSource)
            .then(
                if (!active) Modifier else Modifier.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { change, dragAmount ->
                        change.consume()
                        val track = size.height.toFloat()
                        val thumb = thumbFor(track) ?: return@detectDragGestures
                        val travel = track - thumb.size
                        if (travel > 0f) {
                            scrollState.dispatchRawDelta(dragAmount.y / travel * scrollState.maxValue)
                        }
                    }
                }
            )
            .drawBehind {
                if (alpha <= 0.01f) return@drawBehind
                val thumb = thumbFor(size.height) ?: return@drawBehind
                drawRoundRect(
                    color = color.copy(alpha = 0.6f * alpha),
                    topLeft = Offset(size.width - thumbWidthPx, thumb.offset),
                    size = Size(thumbWidthPx, thumb.size),
                    cornerRadius = CornerRadius(thumbWidthPx / 2f)
                )
            }
    )
}
