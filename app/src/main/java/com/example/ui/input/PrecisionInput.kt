package com.example.ui.input

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext

/** Detección viva de entrada de precisión y el modificador que la alimenta. */
data class PrecisionInput(val detected: Boolean, val modifier: Modifier)

/**
 * Detecta ratón, touchpad o teclado para decidir si el editor enseña la barra de
 * desplazamiento (spec 076).
 *
 * Al arrancar se miran los dispositivos conectados; después basta con ver un evento real de
 * ratón o una tecla. El modificador no consume nada: la detección es un observador más.
 */
@Composable
fun rememberPrecisionInput(): PrecisionInput {
    val context = LocalContext.current
    val signals = remember { mutableStateOf(deviceSignals(context)) }
    val modifier = Modifier
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val fromMouse = event.changes.any { it.type == PointerType.Mouse }
                    if (fromMouse && !signals.value.sawMouseEvent) {
                        signals.value = signals.value.copy(sawMouseEvent = true)
                    }
                }
            }
        }
        .onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && !signals.value.sawKeyEvent) {
                signals.value = signals.value.copy(sawKeyEvent = true)
            }
            false
        }
    return PrecisionInput(hasPreciseInput(signals.value), modifier)
}

/**
 * Lo que declaran los dispositivos conectados.
 *
 * Un `SOURCE_KEYBOARD` a secas no basta: los botones del teléfono o del auricular se anuncian
 * como teclado sin serlo. Se exige teclado alfanumérico, o ratón/touchpad.
 */
private fun deviceSignals(context: Context): InputSignals {
    val manager = context.getSystemService(InputManager::class.java) ?: return InputSignals()
    var mouse = false
    var touchpad = false
    var keyboard = false
    for (id in manager.inputDeviceIds) {
        val device = manager.getInputDevice(id) ?: continue
        // El dispositivo «Virtual» del IME existe siempre y se declara teclado alfabético:
        // contarlo haría aparecer la barra en un móvil táctil.
        if (device.isVirtual) continue
        val sources = device.sources
        if (sources and InputDevice.SOURCE_MOUSE == InputDevice.SOURCE_MOUSE) mouse = true
        if (sources and InputDevice.SOURCE_TOUCHPAD == InputDevice.SOURCE_TOUCHPAD) touchpad = true
        if (sources and InputDevice.SOURCE_KEYBOARD == InputDevice.SOURCE_KEYBOARD &&
            device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
        ) {
            keyboard = true
        }
    }
    return InputSignals(mouse = mouse, touchpad = touchpad, alphabeticKeyboard = keyboard)
}
