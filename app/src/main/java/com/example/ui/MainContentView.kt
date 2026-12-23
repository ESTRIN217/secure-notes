package com.example.ui

/** Vista del contenido central de Main (spec 081): lista de notas o lista de archivos del editor. */
enum class MainContentView { NOTES, FILES }

/** Tipos MIME del selector de documentos de la vista de Archivos (Abrir e Importar), en un solo sitio. */
val FILES_PICKER_MIME_TYPES = arrayOf("*/*")

/** Qué acciones ofrece el FAB en una vista de Main (spec 081, RF-941…RF-944). */
data class MainFabActions(
    val aiAssistant: Boolean,
    val image: Boolean,
    val drawing: Boolean,
    val audio: Boolean,
    val text: Boolean,
    val markupEditor: Boolean,
    val open: Boolean,
    val newFile: Boolean,
    val importFile: Boolean,
    val floatingMode: Boolean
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
        markupEditor = true,
        open = false,
        newFile = false,
        importFile = true,
        floatingMode = true
    )

    MainContentView.FILES -> MainFabActions(
        aiAssistant = aiEnabled,
        image = false,
        drawing = false,
        audio = false,
        text = false,
        markupEditor = true,
        open = true,
        newFile = true,
        importFile = true,
        floatingMode = true
    )
}
