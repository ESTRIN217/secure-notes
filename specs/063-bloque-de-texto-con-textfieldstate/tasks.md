# Tareas 063 — Bloque de texto con el estado de texto vigente

- [x] **T1. Decisión pura de edición con tests.** RNF-377
  - Hecho cuando: `decideTextFieldEdit` existe y `TextFieldEditDecisionTest` pasa en rojo→verde
    con corte, herencia, estilo pendiente, modo plano, borrado y ecuación vecina.

- [x] **T2. El campo usa el estado de texto vigente.** RF-705, RF-706, RF-707, RF-709, RF-711
  - Hecho cuando: el bloque se edita con `rememberTextFieldState`, los puentes de contenido y
    selección informan al editor, la selección pendiente y la inserción se aplican, y el
    archivo no lleva supresión ni `TextFieldValue`/`VisualTransformation`.

- [x] **T3. Transformación de salida con guarda.** RF-706, RNF-376
  - Hecho cuando: los estilos del texto enriquecido y del resaltado salen por
    `OutputTransformation.addStyle` solo si el buffer coincide con el modelo.

- [x] **T4. Corte por salto de línea y sincronización externa.** RF-708, RF-710, RF-712, RF-713
  - Hecho cuando: pegar un salto de línea parte el bloque, la recarga desde la nota no se
    reenvía como edición y la restauración prioriza la nota.

- [x] **T5. Invariante, compilación y registro.** RF-705, RNF-375
  - Hecho cuando: `TextFieldStateMigrationInvariantsTest`, `CodeSyntaxInvariantsTest` y
    `EditorInvariantsTest` pasan, `:app:compileIndependentDebugKotlin` está en verde y
    `MEMORY.md` queda actualizado.
