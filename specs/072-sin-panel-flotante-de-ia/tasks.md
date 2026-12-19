# Tareas 072 — Sin el panel flotante de IA

- [x] **T1. Fuera el overlay y su botón.** RF-772
  - Hecho cuando: la barra no tiene `showAiPanel`/`onToggleAiPanel` y el editor no tiene el `if (showAiPanel)`.

- [x] **T2. Fuera la maquinaria in-place.** RF-774
  - Hecho cuando: no quedan `executeInPlace`, `clearInPlaceResult` ni los flujos `inPlace*`, ni el efecto y el diálogo que los consumían.

- [x] **T3. Fuera la superficie y las cadenas.** RF-774
  - Hecho cuando: `NoteEditorAiSurfaces.kt` no existe y las ocho cadenas sin uso no están en ningún locale.

- [x] **T4. El asistente sigue igual.** RF-773, RNF-410
  - Hecho cuando: `EditorAssistantPresentationTest` y la compilación independent quedan en verde y el panel anclado conserva sus llamadas.

- [x] **T5. Cierre.** RNF-409
  - Hecho cuando: inventario y presupuesto de `EditorInvariantsTest` actualizados, `MEMORY.md` al día.
