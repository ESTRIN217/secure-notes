package com.example.ui.chat

/**
 * Presentación del asistente de IA al pulsar «asistente IA» en el editor (spec 050, RF-405…RF-415).
 *
 * **Pura**: sin `android` ni Compose. Reutiliza el corte de ancho de la spec 046
 * (`isLargeScreenWidth`, ≥600 dp = Media+). La decisión no depende de tener selección cuando la
 * ventana es tablet/PC: con selección, el panel anclado recibe la selección como contexto (RF-408).
 */
enum class EditorAssistantPresentation {
    /** Móvil (<600 dp) sin selección: navegación a `Screen.AiChat` a pantalla completa (hoy). */
    FULLSCREEN_NAV,

    /** Tablet/PC (≥600 dp): asistente compacto anclado a la derecha, sin navegar (RF-405). */
    DOCKED_PANEL,

    /** Móvil (<600 dp) con selección: hoja modal `NoteEditorAiContextSheet` (hoy). */
    CONTEXT_SHEET
}

/**
 * Decide la superficie del asistente.
 *
 * - `isLargeScreen` = `isLargeScreenWidth(screenWidthDp)` (≥600 dp).
 * - Tablet/PC → siempre [EditorAssistantPresentation.DOCKED_PANEL] (selección adjunta, RF-408).
 * - Móvil + selección → [EditorAssistantPresentation.CONTEXT_SHEET] (RF-406).
 * - Móvil sin selección → [EditorAssistantPresentation.FULLSCREEN_NAV] (RF-406).
 */
fun editorAssistantPresentation(
    isLargeScreen: Boolean,
    hasSelection: Boolean
): EditorAssistantPresentation = when {
    isLargeScreen -> EditorAssistantPresentation.DOCKED_PANEL
    hasSelection -> EditorAssistantPresentation.CONTEXT_SHEET
    else -> EditorAssistantPresentation.FULLSCREEN_NAV
}

/** Ancho fijo del panel anclado, en dp (RF-409, RNF-241). */
const val DOCKED_ASSISTANT_WIDTH_DP: Int = 380

/**
 * Texto seleccionado `[start, end)` con límites acotados; "" si la selección está vacía o invertida.
 * Reutiliza el patrón `substring` con `coerceIn` ya usado para las acciones in-place.
 */
fun selectedRangeText(text: String, start: Int, end: Int): String {
    val safeStart = start.coerceIn(0, text.length)
    val safeEnd = end.coerceIn(safeStart, text.length)
    return text.substring(safeStart, safeEnd)
}
