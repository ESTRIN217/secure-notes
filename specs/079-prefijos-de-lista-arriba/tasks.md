# Tareas 079 — Prefijo de lista alineado arriba

- [x] **T1. Prefijo arriba en el campo editable.** RF-856, RF-858, RF-859, RF-860
  - `EditableTextBlock.kt`: `rowAlignment` devuelve `Top` para viñeta y numerada; cita y llamada siguen centradas.
  - Hecho cuando: la compilación independent pasa.

- [x] **T2. Prefijo arriba en el bloque de solo lectura.** RF-858
  - `ReadOnlyTextBlock.kt`: misma regla que el campo editable.
  - Hecho cuando: la compilación independent pasa.

- [x] **T3. Casilla arriba en tarea y vista de solo lectura.** RF-857, RF-858
  - `EditableChecklistBlock.kt` y `NoteContentBlockRenderer.kt`: `Row` con alineación superior.
  - Hecho cuando: la compilación independent pasa.

- [x] **T4. Cierre.**
  - `EditorInvariantsTest` en verde, spec marcada como implementada y `MEMORY.md` actualizado.
  - Revisión en dispositivo de viñeta, numerada y tarea con dos o más líneas (verificada por el usuario).
