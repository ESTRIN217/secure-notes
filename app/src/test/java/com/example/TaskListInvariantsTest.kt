package com.example

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariantes de la spec 094 (FAB «Lista de tareas»): lo que une las piezas puras con la UI.
 *
 * Sin esto, quitar el `if (fabActions.taskList)` o dejar de pasar `creationMode` al editor
 * compilaría igual y las pruebas puras seguirían en verde sin que la acción existiera.
 */
class TaskListInvariantsTest {

    private val raiz = "src/main"

    private fun leer(ruta: String): String {
        val f = File("$raiz/$ruta")
        assertTrue(f.exists(), "Falta $ruta")
        return f.readText()
    }

    @Test
    fun `el menu del FAB ofrece Lista de tareas solo cuando la vista lo permite`() {
        val pantalla = leer("java/com/example/ui/MainListScreen.kt")
        assertTrue(pantalla.contains("if (fabActions.taskList)"))
        assertTrue(pantalla.contains("onNavigateToTaskList()"))
        assertTrue(pantalla.contains("R.string.fab_task_list"))
        assertTrue(pantalla.contains("Icons.Default.Checklist"))
    }

    @Test
    fun `la accion navega a una nota nueva con modo lista de tareas`() {
        val screen = leer("java/com/example/ui/Screen.kt")
        assertTrue(screen.contains("Screen.NoteEditor(0, NoteCreationMode.TASK_LIST)"))
        assertTrue(screen.contains("\"creationMode\" to screen.creationMode.name"))
        assertTrue(screen.contains("noteCreationModeFromName(map[\"creationMode\"] as? String)"))
    }

    @Test
    fun `el editor siembra el modo y lo entrega al boton de anadir bloque`() {
        val editor = leer("java/com/example/ui/NoteEditorScreen.kt")
        assertTrue(editor.contains("mutableStateOf(initialBlocksFor(noteId, creationMode))"))
        assertTrue(editor.contains("creationMode = creationMode,"))
        val blocks = leer("java/com/example/ui/BlockEditor.kt")
        assertTrue(blocks.contains("blockAddedByPlus(noteId, creationMode)"))
        assertTrue(blocks.contains("isTaskListCreation(noteId, creationMode)"))
    }

    @Test
    fun `fab_task_list existe en los nueve locales`() {
        val locales = listOf(
            "values", "values-es-rVE", "values-pt-rBR", "values-fr", "values-it",
            "values-en-rGB", "values-es-rES", "values-pt-rPT", "values-b+es+419"
        )
        locales.forEach { locale ->
            val xml = leer("res/$locale/strings.xml")
            val value = Regex("name=\"fab_task_list\">([^<]*)</string>").find(xml)?.groupValues?.get(1)
            assertFalse(value.isNullOrBlank(), "fab_task_list falta o está vacío en $locale")
        }
    }
}
