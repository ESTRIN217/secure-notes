# Plan 064 — Texto enriquecido en el contenido del desplegable

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableCollapsibleBlock.kt` | Contenido con el campo compartido; resumen plano intacto. | RF-714…718 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | La rama del desplegable entrega segmentos y recibe segmentos, sin markup. | RF-719 |
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | `textUndoController` opcional y atajos de deshacer/rehacer. | RF-720 |
| `app/src/test/java/com/example/CollapsibleRichTextSelectionTest.kt` (nuevo) | La selección del contenido llega a la barra. | RF-718 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | El archivo migrado no vuelve al markup ni a la API legacy. | RNF-379 |

## Decisiones justificadas

- **D1. El contenido se edita con `EditableTextBlock`**, no se reimplementa el campo.
  Alternativa descartada: mantener `TextFieldState` + transformación de salida y añadir los
  spans por encima, que sería duplicar el editor de texto enriquecido.
- **D2. El resumen sigue plano** (`TextFieldState`): su dato es una cadena en
  `meta["summary"]` y se pinta plano en lectura, búsqueda, Markdown y PDF. Hacerlo rico
  obligaría a cambiar el formato guardado y todos sus consumidores.
- **D3. Se elimina el round-trip a markup**: el bloque guarda segmentos directamente, así que
  no se pierde nada por el camino.
- **D4. `EditableTextBlock` gana `textUndoController` opcional y `undoRedoKeys`** para que el
  contenido del desplegable no pierda el deshacer/rehacer que tenía con su campo propio.
- **D5. La selección pendiente la consume solo el contenido**; el resumen no la recibe. Hay una
  sola por bloque y el resumen es texto plano (no hay formato que le aplique).

## Estrategia de tests

- `CollapsibleRichTextSelectionTest` (Compose UI, Robolectric): expandir, seleccionar en el
  contenido y comprobar que `onSelectionChange` recibe el rango. Visto rojo sin el reenvío.
- `TextFieldStateMigrationInvariantsTest`: el resumen sigue con `TextFieldState` y el
  contenido usa `EditableTextBlock`; sin `OutputTransformation` ni API legacy.
- `SheetsSettingsLanguageInvariantsTest`: el desplegable conserva su forma agrupada.
- `./gradlew :app:compileIndependentDebugKotlin` y
  `:app:testIndependentDebugUnitTest --tests "com.example.CollapsibleRichTextSelectionTest"
  --tests "com.example.TextFieldStateMigrationInvariantsTest"
  --tests "com.example.SheetsSettingsLanguageInvariantsTest"`.
