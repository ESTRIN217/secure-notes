# Tareas 091 — Resaltado sintáctico aplicado al llegar y completo al editar

- [x] **T1. Pruebas primero.** RF-1035, RNF-480
  - Hecho cuando: `HighlightedTextTest` prueba el cambio de resaltado con el mismo texto y la
    invariante exige la clave en `remember`.
- [x] **T2. Memorizar la transformación con el resaltado como clave.** RF-1035, RF-1036
  - Hecho cuando: `MarkupEditorView` usa `remember(resaltado)` para `SyntaxVisualTransformation`.
- [x] **T3. Pruebas y compilación.** RNF-481
  - Hecho cuando: las pruebas puras dirigidas de `:editor-markup` y `compileDebugKotlin` quedan en
    verde.
- [x] **T4. Documentación y memoria.**
  - Hecho cuando: la spec 091 figura implementada y `MEMORY.md` recoge el cambio.
