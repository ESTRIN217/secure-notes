# Plan 063 — Bloque de texto con el estado de texto vigente

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | Estado de texto vigente, puentes de contenido y selección, transformación de salida y decisión pura de edición. | RF-705…713 |
| `app/src/test/java/com/example/TextFieldEditDecisionTest.kt` (nuevo) | Corte por salto de línea, herencia de estilo, modo plano y borrado sobre la pieza pura. | RNF-377 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | El archivo migrado no vuelve a la API obsoleta ni a la supresión. | RF-705 |
| `specs/063-…/`, `MEMORY.md` | Registro de la entrega. | RNF-375 |

## Funciones puras

- `decideTextFieldEdit(old: AnnotatedString, newText: String, canSplit: Boolean,
  pendingTypingStyle: TextSegment?, forcePlain: Boolean): TextFieldEditDecision`
  - `NoChange` si el texto no cambia.
  - `Split(at)` si puede partirse y el primer cambio es un salto de línea insertado.
  - `Apply(annotated)` en el resto, reutilizando `applyPlainEdit` (heredado del código actual).

## Algoritmo (puentes)

```
texto:
  snapshotFlow { estado.text }
  decisión = decideTextFieldEdit(anotado, nuevo, puedePartir, estiloPendiente, plano)
  NoChange -> nada
  Split(at) -> estado.edit { reemplazar todo por anotado.text; cursor = at }
               onFocusChange(true); onSplit(antes, después)
  Apply(a)  -> anotado = a; onChange(segmentos(a))

selección:
  último = estado.selection
  snapshotFlow { estado.selection } -> si cambia: onCursorChange(inicio); onSelectionChange(inicio..fin)
```

La sincronización externa y las ediciones programáticas actualizan `anotado` **antes** de
editar el estado, así el puente de texto ve el mismo texto y no reenvía nada (RF-710).

## Decisiones justificadas

- **D1. `rememberTextFieldState` + `anotado` como fuente rica**, no derivar el enriquecido del
  texto plano. Alternativa descartada: reconstruir los spans desde el texto plano, que pierde
  estilos y anotaciones de ecuación/URL.
- **D2. Puente `snapshotFlow` + `rememberUpdatedState`**, el mismo de la 061a (D7).
  Alternativa descartada: `onTextChanged` de `rememberTextFieldState`, que también dispara
  con la sincronización externa y reenviaría el cambio como edición.
- **D3. La decisión de edición se extrae a una función pura** para probar el corte y la
  herencia de estilo sin Robolectric (RNF-377), como pide la regla del proyecto.
- **D4. Estilos por `OutputTransformation.addStyle` con guarda de igualdad de texto**: si el
  buffer y el modelo enriquecido no coinciden (composición del IME), no se pinta nada. Es la
  misma guarda que hoy (`if (text.text == annotatedWithLinks.text)`) y evita que `addStyle`
  reciba rangos fuera del buffer (RNF-376).
- **D5. Los enlaces del campo no se trasladan.** `TextFieldBuffer.addAnnotation` es interno y
  en un campo de texto los `LinkAnnotation` ya eran inertes (`TextLinkScope` solo existe en
  `BasicText`); los parámetros `onUrlClicked`/`onEquationClicked` se conservan por RNF-378.
- **D6. Restauración: gana la nota (RF-712).** `rememberTextFieldState` es `rememberSaveable`
  y `anotado` no; al restaurar se reconcilia a favor de la nota en el primer composition.
  Alternativas descartadas: `remember { TextFieldState(...) }` (pierde el texto restaurado) y
  reconstruir el enriquecido desde el texto restaurado (inventa estilos).

## Estrategia de tests

- `TextFieldEditDecisionTest` (pura, JUnit): mismo texto, inserción normal, salto de línea
  partiendo, salto de línea sin poder partir, estilo pendiente, modo plano, borrado y ecuación
  vecina.
- Invariante en `TextFieldStateMigrationInvariantsTest`: el archivo usa `TextFieldState` y
  `OutputTransformation`, no contiene `TextFieldValue`/`VisualTransformation` ni la cabecera
  de supresión.
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.TextFieldEditDecisionTest"
  --tests "com.example.TextFieldStateMigrationInvariantsTest"` y
  `:app:compileIndependentDebugKotlin`.
- `CodeSyntaxInvariantsTest` y `EditorInvariantsTest` deben seguir verdes.
