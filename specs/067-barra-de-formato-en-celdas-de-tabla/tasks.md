# Tareas 067 — La barra de formato sobre la celda de tabla

- [x] **T1. La selección pendiente sabe de qué celda es.** RF-740, RNF-391
  - Hecho cuando: `PendingTextSelectionTest` comprueba que otra celda no la consume y la propia sí.

- [x] **T2. El puente puro entre bloque y celda.** RF-740, RNF-390
  - Hecho cuando: `TableEditorBridgeTest` cubre leer, escribir, edición sin cambios y tabla ilegible.

- [x] **T3. La celda activa es un estado más del editor.** RF-742, RF-746
  - Hecho cuando: `activeTableCell` vive en `NoteEditorInteractionState`, la tabla la anuncia al enfocar y `switchActiveBlock` la limpia al cambiar de bloque.

- [x] **T4. La barra escribe en la celda.** RF-740, RF-743
  - Hecho cuando: `activeSegments`, `commitSegments` y `commitSegmentsWithSelection` tienen su rama TABLE y la selección vuelve al rango formateado.

- [x] **T5. Inserción, ecuación y títulos.** RF-741, RF-744, RF-745
  - Hecho cuando: la inserción pendiente llega a la celda, la ecuación se edita en ella y un tag de título no convierte la tabla.

- [x] **T6. Cierre.** RNF-392, RNF-393
  - Hecho cuando: compilación independent y pruebas puras en verde, `MAX_LINEAS` actualizado y `MEMORY.md` al día.
