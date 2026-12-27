package com.example.ui

import com.example.data.model.NavigationSection

/** Vista del contenido central de Main (spec 081): lista de notas o lista de archivos del editor. */
enum class MainContentView { NOTES, FILES }

/** Tipos MIME del selector de documentos de la vista de Archivos (Abrir e Importar), en un solo sitio. */
val FILES_PICKER_MIME_TYPES = arrayOf("*/*")

/**
 * Decisión pura de si se pinta la píldora flotante de vistas de Main (spec 081, spec 104).
 *
 * Se oculta en la sección Papelera y mientras haya selección múltiple activa.
 */
fun mainViewSwitcherVisible(selectionActive: Boolean, section: NavigationSection): Boolean =
    !selectionActive && section != NavigationSection.TRASH

/** Qué acciones ofrece el FAB en una vista de Main (spec 081, RF-941…RF-944). */
data class MainFabActions(
    val aiAssistant: Boolean,
    val image: Boolean,
    val drawing: Boolean,
    val audio: Boolean,
    val text: Boolean,
    val open: Boolean,
    val newFile: Boolean,
    val importFile: Boolean,
    val floatingMode: Boolean,
    val taskList: Boolean
)

/**
 * Decisión pura de qué botones pinta el FAB según la vista activa.
 *
 * En Notas se conservan las acciones de siempre; en Archivos se ocultan texto, audio, dibujo e imagen y
 * aparecen Abrir y Nuevo. El asistente IA sigue dependiendo de `aiEnabled`.
 */
fun mainFabActions(view: MainContentView, aiEnabled: Boolean): MainFabActions = when (view) {
    MainContentView.NOTES -> MainFabActions(
        aiAssistant = aiEnabled,
        image = true,
        drawing = true,
        audio = true,
        text = true,
        open = false,
        newFile = false,
        importFile = true,
        floatingMode = true,
        taskList = true
    )

    MainContentView.FILES -> MainFabActions(
        aiAssistant = aiEnabled,
        image = false,
        drawing = false,
        audio = false,
        text = false,
        open = true,
        newFile = true,
        importFile = true,
        floatingMode = true,
        taskList = false
    )
}
