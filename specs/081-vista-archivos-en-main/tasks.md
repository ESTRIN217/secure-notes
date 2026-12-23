# Tareas 081 — Vista de Archivos en Main con barra flotante

- [x] **T1. Piezas puras del almacén de archivos.** RF-955, RF-954, RF-953
  - Hecho cuando: `FilesListTest` (rojo → verde) cubre `filterCodeFiles` y `uniqueCodeFileName`, y
    `NewFileTemplateTest` cubre `NewFileTemplate.initialContent`.

- [x] **T2. `CodeFileStore` y fachada `MarkupEditor.fileStore`.** RF-945…954, RF-957, RNF-437, RNF-438
  - Hecho cuando: `CodeFileRepository.allFilesOnce()` existe, `CodeFileStore` expone `files`, `create`, `delete`,
    `openInPlace`, `importCopy` con `ExternalFileOutcome`, y `MarkupEditor.fileStore(context)` los construye.

- [x] **T3. `FilesPanel` compartido y `FilesDrawerSheet` como contenedor.** RF-955, RF-958, RF-960, RNF-436
  - Hecho cuando: el panel vive en `FilesPanel.kt` con buscador, filas, encabezado y estado vacío; la hoja modal
    lo reutiliza y conserva Abrir/Nuevo; `:editor-markup` compila.

- [x] **T4. Abrir un archivo concreto en el editor.** RF-956, RF-961
  - Hecho cuando: `MarkupEditorActivity.EXTRA_OPEN_FILE_ID`, `MarkupEditorViewModel.openFileById`,
    `launchMarkupEditor(context, fileId)` y `Screen.MainList` pasan `onOpenMarkupFile`.

- [x] **T5. Pieza pura de acciones del FAB.** RF-941…944, RNF-439
  - Hecho cuando: `MainFabActionsTest` en verde para Notas y Archivos, con IA activada y desactivada.

- [x] **T6. Cadenas en los locales.** RNF-440
  - Hecho cuando: `:app` tiene las cadenas nuevas en los 9 locales y `:editor-markup` en los 8.

- [x] **T7. Barra flotante y conmutación de contenido en Main.** RF-932…940
  - Hecho cuando: `MainViewSwitcher.kt` existe, `MainListScreen` conserva `contentView` con `rememberSaveable`,
    atrás vuelve a Notas, la navegación lateral resetea a Notas, la barra superior y las acciones responden a la
    vista y la barra se oculta con selección múltiple.

- [x] **T8. FAB contextual, panel de archivos y flujos Abrir/Nuevo/Importar/Borrar en Main.** RF-941…958
  - Hecho cuando: el FAB muestra/oculta según `mainFabActions`, `FilesPanel` pinta la lista real de
    `CodeFileStore`, los selectores SAF de Abrir/Importar llaman a `openInPlace`/`importCopy`, el diálogo Nuevo
    crea y abre en el editor, el borrado pide confirmación, y `:app:compileIndependentDebugKotlin` está en verde.

- [x] **T9. Verificación y memoria.** RNF-441
  - Hecho cuando: tests puros dirigidos en verde, compilación independent en verde, `MEMORY.md` actualizado.
