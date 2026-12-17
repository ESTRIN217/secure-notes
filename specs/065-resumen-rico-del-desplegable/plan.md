# Plan 065 — Texto enriquecido en el resumen del desplegable

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/editor/CollapsibleSummary.kt` (nuevo) | Leer/escribir el resumen enriquecido y su proyección plana. | RF-722, RF-727 |
| `app/src/main/java/com/example/ui/editor/PendingTextSelection.kt` | `TextFieldSlot` y slot en la selección pendiente. | RNF-383 |
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | `selectionSlot` del campo compartido. | RNF-383 |
| `app/src/main/java/com/example/ui/NoteEditorInteractionState.kt` | `activeField` por bloque. | RF-723, RF-724 |
| `app/src/main/java/com/example/ui/NoteEditorScreen.kt` | Enrutado de la barra al campo activo. | RF-723, RF-724 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Resumen como segmentos, campo activo y corte. | RF-725 |
| `app/src/main/java/com/example/ui/EditableCollapsibleBlock.kt` | Dos campos compartidos, resumen con slot propio. | RF-721, RF-728 |
| `app/src/main/java/com/example/data/model/NoteContentBlock.kt`, `NoteContentBlockRenderer.kt`, `NoteEditorUtils.kt` | Resumen de lectura como `AnnotatedString`. | RF-726 |
| Tests: `CollapsibleSummaryTest`, `PendingTextSelectionTest`, `CollapsibleRichTextSelectionTest`, `TextFieldStateMigrationInvariantsTest` | Datos, enrutado, selección del resumen e invariante de fuentes. | RNF-381 |

## Decisiones justificadas

- **D1. `summaryRich` en `meta` y `summary` como proyección plana**, no migrar los nueve consumidores de texto plano a segmentos. Alternativa descartada: cambiar búsqueda, Markdown, HTML, PDF, TTS e importación a la vez.
- **D2. Enrutado por `TextFieldSlot`**, no por foco. Alternativa descartada: que el campo enfocado consuma la selección pendiente; en tablet la barra le roba el foco justo al pulsar (ver el arreglo de `collapseSelectionToMax`).
- **D3. El resumen no toca `contentValue`**, que es la sombra del contenido: si la escribiera, `syncActiveBlock` llevaría el título al cuerpo.
- **D4. La inserción de la barra se enruta por foco** (solo consume el campo enfocado), así que no necesita slot.
- **D5. La lectura recibe el resumen como `AnnotatedString`**; las exportaciones y TTS siguen leyendo la proyección plana.

## Estrategia de tests

- `CollapsibleSummaryTest`: fallback para notas sin enriquecido, el enriquecido gana, proyección sincronizada y limpieza al vaciar.
- `PendingTextSelectionTest`: un campo ajeno no consume la selección; el propio sí.
- `CollapsibleRichTextSelectionTest`: la selección del resumen llega a la barra (visto rojo sin el reenvío).
- `TextFieldStateMigrationInvariantsTest`: los dos campos del desplegable usan `EditableTextBlock` y no vuelve la API legacy.
- `./gradlew :app:compileIndependentDebugKotlin` y las suites dirigidas.

## Enmienda 065a — resumen enriquecido en los exportadores (2026-12-17)

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/util/RichTextConverter.kt` | Markdown y HTML del resumen desde sus segmentos. | RF-729 |
| `app/src/main/java/com/example/util/export/PdfBlockRenderer.kt` | Resumen del desplegable con los spans del contenido y negrita de título. | RF-729 |
| `app/src/main/java/com/example/data/model/CollapsibleSummary.kt` | La pieza pura pasa a `data.model` para que `util` no dependa de `ui`. | RF-729 |
| `app/src/test/java/com/example/CollapsibleExportTest.kt` (nuevo) | Markdown y HTML conservan el formato del resumen. | RF-729 |

Decisión: **D6.** El resumen se convierte con los mismos conversores que el contenido
(`segmentsToMarkdown`, `segmentsToHtml`, `segmentsToSpanned`), y TXT/TTS siguen con la
proyección. Alternativa descartada: exportar el texto plano del resumen, que es lo que hacía
antes y lo que el usuario vio como defecto.
