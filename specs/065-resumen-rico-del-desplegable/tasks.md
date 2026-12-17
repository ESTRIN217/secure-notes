# Tareas 065 — Texto enriquecido en el resumen del desplegable

- [x] **T1. Resumen enriquecido en los datos.** RF-722, RF-727
  - Hecho cuando: `CollapsibleSummary.kt` lee `summaryRich` con fallback a `summary`, y escribe
    ambos; `CollapsibleSummaryTest` en verde.

- [x] **T2. Selección pendiente por campo.** RNF-383
  - Hecho cuando: `TextFieldSlot` viaja en `PendingTextSelection`, el consumo ajeno no la
    gasta y `PendingTextSelectionTest` lo fija.

- [x] **T3. Enrutado de la barra.** RF-723, RF-724
  - Hecho cuando: `activeField` decide `activeSegments`, `commitSegments` y la publicación de
    la selección; el resumen no escribe `contentValue`.

- [x] **T4. Los dos campos del desplegable.** RF-721, RF-728
  - Hecho cuando: resumen y contenido son `EditableTextBlock`, el resumen usa el slot
    `SUMMARY` y conserva corte, navegación y deshacer.

- [x] **T5. Corte del resumen en segmentos.** RF-725
  - Hecho cuando: Enter en el resumen parte el bloque en dos desplegables con su resumen
    enriquecido y su proyección.

- [x] **T6. Lectura enriquecida.** RF-726
  - Hecho cuando: `NoteContentBlock.CollapsibleBlock.summary` es `AnnotatedString` y el
    renderizador lo pinta.

- [x] **T7. Invariantes y compilación.** RNF-381
  - Hecho cuando: `CollapsibleRichTextSelectionTest`, `TextFieldStateMigrationInvariantsTest`,
    `SheetsSettingsLanguageInvariantsTest` y `:app:compileIndependentDebugKotlin` en verde.

- [x] **T8. Registro.** RNF-381
  - Hecho cuando: la spec queda en `specs/065-…` y `MEMORY.md` actualizado.

## Enmienda 065a

- [x] **T9. Exportadores con formato.** RF-729
  - Hecho cuando: Markdown usa `segmentsToMarkdown`, HTML usa `segmentsToHtml` y el PDF pinta el resumen con spans; `CollapsibleExportTest` en verde.

- [x] **T10. Pieza pura en `data.model`.** RF-729
  - Hecho cuando: `CollapsibleSummary.kt` vive en `data.model` y `util` (exportadores) puede usarla sin depender de `ui`.
