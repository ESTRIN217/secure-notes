package com.example.ui

import com.example.data.model.BlockType
import com.example.data.model.DataBlock

/**
 * Cómo se crea una nota desde el FAB de Main (spec 094).
 *
 * Es un modo **explícito** de la sesión de creación, no una propiedad inferida del contenido: una
 * nota que ya existe conserva su comportamiento aunque contenga listas de tareas (RF-94.5).
 */
enum class NoteCreationMode { NORMAL, TASK_LIST }

/** Nombre guardado del modo; un valor desconocido o ausente cae a [NoteCreationMode.NORMAL]. */
fun noteCreationModeFromName(name: String?): NoteCreationMode =
    NoteCreationMode.entries.firstOrNull { it.name == name } ?: NoteCreationMode.NORMAL

/**
 * ¿Esta sesión está creando una nota de lista de tareas? Solo una nota nueva (`noteId == 0`)
 * abierta desde la acción «Lista de tareas» del FAB (spec 094, RF-94.2 y RF-94.5).
 */
fun isTaskListCreation(noteId: Int, mode: NoteCreationMode): Boolean =
    noteId == 0 && mode == NoteCreationMode.TASK_LIST

/** Bloque de tarea pendiente con el que nace la nota y que añade el botón «+» (RF-94.2 y RF-94.3). */
fun taskListItemBlock(): DataBlock = DataBlock(
    type = BlockType.CHECKLIST_ITEM,
    content = "",
    meta = mapOf("checked" to "false")
)

/** Bloques iniciales de una nota nueva según su modo de creación (RF-94.2). */
fun initialBlocksFor(noteId: Int, mode: NoteCreationMode): List<DataBlock> =
    if (isTaskListCreation(noteId, mode)) listOf(taskListItemBlock()) else emptyList()

/**
 * Bloque que añade el botón «+» del editor (RF-94.3 y RF-94.4): una tarea en modo lista de tareas,
 * y el bloque de texto de siempre en cualquier otra nota.
 */
fun blockAddedByPlus(noteId: Int, mode: NoteCreationMode): DataBlock =
    if (isTaskListCreation(noteId, mode)) taskListItemBlock() else DataBlock(type = BlockType.TEXT)
