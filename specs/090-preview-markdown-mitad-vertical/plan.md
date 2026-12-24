# Plan 090 — Vista previa Markdown en mitad y mitad

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../ui/EditorViewMode.kt` | `SplitOrientation` y `splitOrientationFor(screenWidthDp)` puros. | RF-1033 |
| `editor-markup/.../ui/MarkdownPreviewPane.kt` | Aplica el `modifier` recibido al `Box` raíz también con contenido. | RF-1032, RF-1034 |
| `editor-markup/.../ui/MarkupEditorApp.kt` | En `SPLIT` elige `Row` + `VerticalDivider` o `Column` + `HorizontalDivider` según la orientación. | RF-1032, RF-1033 |
| `editor-markup/src/test/.../PreviewLayoutTest.kt` | Prueba pura de `splitOrientationFor`. | RNF-477 |
| `editor-markup/src/test/.../MarkdownPreviewInvariantsTest.kt` | Invariante de que la vista previa aplica `modifier` en su raíz. | RF-1032 |

- Umbral único de 600 dp, el mismo que usa la top bar (`TOP_BAR_EXPANDED_MIN_WIDTH_DP`).
- `splitOrientationFor` devuelve `VERTICAL` por debajo del umbral y `HORIZONTAL` desde él.
- Verificación: pruebas puras dirigidas de `:editor-markup` y `compileDebugKotlin`.
