package com.example.widget

/** Clave del extra que identifica la acción de un botón del widget rápido. */
const val QUICK_WIDGET_ACTION_EXTRA = "quick_widget_action"

/**
 * Acción de cada botón del widget rápido (decisión pura, sin Android ni Glance).
 *
 * El `+` y la bombilla siguen usando el intent heredado `new_note`; estas son las cuatro
 * acciones que antes apuntaban a él por error.
 */
enum class QuickWidgetAction(val key: String) {
    TASK_LIST("task_list"),
    AUDIO("audio"),
    DRAWING("drawing"),
    CAMERA("camera");

    companion object {
        fun fromKey(key: String?): QuickWidgetAction? = entries.firstOrNull { it.key == key }
    }
}

sealed interface QuickWidgetDecision {
    data class Ejecutar(val action: QuickWidgetAction) : QuickWidgetDecision
    data class Pendiente(val action: QuickWidgetAction) : QuickWidgetDecision
    data object Ignorar : QuickWidgetDecision
}

/** Única acción de widget en espera mientras la bóveda está bloqueada. */
class QuickWidgetPending {
    var action: QuickWidgetAction? = null
        private set

    fun registra(nueva: QuickWidgetAction) {
        action = nueva
    }

    fun drena(): QuickWidgetAction? = action.also { action = null }
}

fun decidirAccionWidget(
    key: String?,
    abierta: Boolean,
    pendiente: QuickWidgetPending
): QuickWidgetDecision {
    val action = QuickWidgetAction.fromKey(key) ?: return QuickWidgetDecision.Ignorar
    if (abierta) return QuickWidgetDecision.Ejecutar(action)
    pendiente.registra(action)
    return QuickWidgetDecision.Pendiente(action)
}
