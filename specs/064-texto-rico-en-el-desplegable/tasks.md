# Tareas 064 — Texto enriquecido en el contenido del desplegable

- [x] **T1. El contenido usa el campo compartido.** RF-714, RF-718
  - Hecho cuando: `EditableCollapsibleBlock` recibe segmentos y el contenido se edita con
    `EditableTextBlock` (sin transformación de etiquetas); `CollapsibleRichTextSelectionTest`
    pasa en rojo→verde.

- [x] **T2. El resumen no cambia.** RF-715, RNF-380
  - Hecho cuando: el resumen conserva `TextFieldState`, corte por Enter, navegación y
    deshacer; el bloque sigue guardando `meta["summary"]` como cadena.

- [x] **T3. Segmentos de ida y vuelta sin markup.** RF-719
  - Hecho cuando: `BlockEditor` entrega `ensureSegments()` y guarda los segmentos recibidos.

- [x] **T4. Deshacer/rehacer en el contenido.** RF-720
  - Hecho cuando: `EditableTextBlock` acepta `textUndoController` y aplica `undoRedoKeys`, y
    el contenido del desplegable lo recibe.

- [x] **T5. Invariantes y compilación.** RNF-379
  - Hecho cuando: `TextFieldStateMigrationInvariantsTest`,
    `SheetsSettingsLanguageInvariantsTest` y `:app:compileIndependentDebugKotlin` en verde.

- [x] **T6. Registro.** RNF-379
  - Hecho cuando: la spec queda en `specs/064-…` y `MEMORY.md` actualizado.
