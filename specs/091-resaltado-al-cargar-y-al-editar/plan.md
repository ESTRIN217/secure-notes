# Plan 091 — Resaltado sintáctico aplicado al llegar y completo al editar

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../ui/components/MarkupEditorView.kt` | Lee el resaltado y memoriza `SyntaxVisualTransformation` con ese resaltado como clave. | RF-1035, RF-1036 |
| `editor-markup/src/test/.../HighlightedTextTest.kt` | Prueba pura de que un resaltado nuevo invalida el memo con el mismo texto. | RNF-480 |
| `editor-markup/src/test/.../MarkupEditorHighlightInvariantsTest.kt` | Invariante de fuentes de la clave en `remember`. | RNF-480 |

- La transformación conserva el memo interno: solo se recrea cuando llega un resaltado nuevo.
- Mientras el nuevo resaltado está en vuelo, el texto sigue editándose con el anterior recortado.
- Verificación: `HighlightedTextTest`, `MarkupEditorHighlightInvariantsTest` y
  `:editor-markup:compileDebugKotlin`.
