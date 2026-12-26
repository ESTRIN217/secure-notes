# Tareas 099 — Migración de duplicados a los componentes compartidos
Estado: implementada

- [x] **T1. Diálogo Manage Tags con `SettingsDialogShell`.** RF-99.1, RNF-99.1
  - Hecho cuando: `ManageTagsDialog` usa `SettingsDialogShell`, conserva el título, la acción de cerrar y el contenido (lista de etiquetas + botón OK), y no queda el `Dialog` manual con `RoundedCornerShape(28.dp)`.
- [x] **T2. Búsquedas de las tarjetas flotantes con `SettingsSearchBar`.** RF-99.2, RNF-99.1
  - Hecho cuando: `FloatingNoteCard` (pestaña Recientes) usa `SettingsSearchBar`; el contador de coincidencias y los botones prev/siguiente se conservan fuera de la barra. (`InlineSearchBar` queda fuera del alcance: mantiene su diseño de fila única.)
- [x] **T3. Filas con `SettingsSelectionRow`.** RF-99.3
  - Hecho cuando: `ModelOptionRow`, el selector de instalador y los puntos de color de `EditableDrawingBlock` usan `SettingsSelectionRow` con sus slots; el selector de instalador pasa la forma de grupo (`groupedCardShape(index, count)`).
- [x] **T4. Campos con `SettingsTextField`.** RF-99.4, RNF-99.1
  - Hecho cuando: el campo de enlace de `PageBlockSheet` y el campo LaTeX de `NoteEditorDialogs` usan `SettingsTextField`, sin estados manuales ni configuraciones de shape/colores.
- [x] **T5. Sincronización con `rememberSyncedTextFieldState`.** RF-99.5, RNF-99.3
  - Hecho cuando: `MeetingField` y el puente de `PdfViewerScreen` usan `rememberSyncedTextFieldState`; `:visor-pdf` depende de `:tema`.
- [x] **T6. Invariantes de fuente.** RNF-99.2
  - Hecho cuando: `SharedComponentsDuplicatesInvariantsTest` vigila cada migración.
- [x] **T7. Verificación y memoria.** RNF-99.4
  - Hecho cuando: la compilación `independent` y las pruebas dirigidas pasan; `MEMORY.md` actualizado.
