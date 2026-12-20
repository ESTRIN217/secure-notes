# Plan 078 — Atajos Markdown al escribir

## Archivos y responsabilidades

| Archivo | Responsabilidad | Requisitos |
|---|---|---|
| `app/src/main/java/com/example/ui/editor/MarkdownShortcuts.kt` (nuevo, puro) | Decidir qué marca completa el rango insertado y devolver el texto y el cursor ya convertidos. Sin `android` ni Compose. | RF-839…849, RF-854, RNF-424 |
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | Nuevo parámetro `onMarkdownBlock`; aplicar el atajo en el puente de texto solo tras una inserción y con las guardas. | RF-850…853, RF-855, RNF-426 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Cablear el callback a una única actualización del bloque y re-pedir foco si cambia el composable del campo. | RF-853 |
| `app/src/test/java/com/example/ui/editor/MarkdownShortcutsTest.kt` (nuevo) | Casos de cada marca y de los límites GFM. | RNF-424 |
| `app/src/test/java/com/example/TextFieldEditDecisionTest.kt` | Rango insertado de la decisión. | RNF-424 |

## Funciones puras

```kotlin
sealed interface MarkdownShortcut {
    data object None
    data class Inline(val segments: List<TextSegment>, val cursor: Int)
    data class Block(
        val type: BlockType,
        val segments: List<TextSegment>,
        val cursor: Int,
        val meta: Map<String, String> = emptyMap()
    )
}

fun markdownShortcutAfterEdit(
    segments: List<TextSegment>,
    cursor: Int,
    inserted: IntRange,
    blockType: BlockType,
    canConvertBlock: Boolean
): MarkdownShortcut
```

Auxiliares privadas, todas puras y con prueba a través de la de arriba:

- `blockMarkerFor(type, text): BlockMarker?` — tabla de marcas de bloque.
- `inlineMatchEndingAt(text, limit): InlineMatch?` — la marca inline más cercana que termina antes del límite.
- `escaped(text, index): Boolean` — barra invertida en número impar.
- `applyInline(segments, match): InlineResult` — consume marcas y aplica el estilo.

## Algoritmo

```
markdownShortcutAfterEdit:
  si inserted está vacío → None
  si ningún carácter disparador (' ', '*', '_', '~', '`', ')') está en inserted → None
  segs, cur, límite = segments, cursor, inserted.last+1
  repetir:
      m = inlineMatchEndingAt(texto de segs, mín(límite, cur))
      si m == null → salir
      segs, cur = applyInline(segs, m)
      límite -= m.longitudConsumida
  si canConvertBlock:
      b = blockMarker encadenado (título/lista/cita y luego checklist sobre viñeta)
           exigiendo que el espacio de la marca esté dentro de inserted
      si b != null → Block(b.type, segs, cur, b.meta)
  si segs cambió → Inline(segs, cur) si no → None
```

`inlineMatchEndingAt` recorre hacia atrás desde el límite y, en cada posición, prueba en este
orden: `**`/`__`, `~~`, tirada de acentos graves, `*`/`_` y `)` de enlace. Para decidir si un
delimitador abre o cierra reutiliza `GfmMarkup.emphasisDelimiterAppliesAt/ClosesAt`; el par
se busca en la misma línea y sin barras invertidas de escape.

## Interfaz

- `EditableTextBlock(..., onMarkdownBlock: ((MarkdownShortcut.Block) -> Unit)? = null)`.
- En `BlockEditor`, `BlockRow` lo conecta así para los bloques de texto de la nota:

```kotlin
onMarkdownBlock = { atajo ->
    onChange(
        block.copy(
            type = atajo.type,
            content = "",
            richTextJson = TextSegment.serialize(atajo.segments),
            meta = block.meta + atajo.meta
        )
    )
    if (atajo.type == BlockType.CHECKLIST_ITEM) {
        focusRequest = BlockFocusRequest(index, offset = atajo.cursor)
        onActiveBlockChange(index)
    }
}
```

## Decisiones

- **D1. La conversión consume las marcas** y escribe el formato nativo, en vez de ocultarlas
  solo al pintar. Alternativa descartada: una `OutputTransformation` que esconda `**`; el
  modelo seguiría mintiendo y al guardar el texto volverían las marcas.
- **D2. La lógica va a una función pura** con pruebas JVM, y el composable solo la invoca
  (constitución 3 y 4). Alternativa descartada: decidir dentro del `snapshotFlow`.
- **D3. Título = tipo de bloque** (`HEADING1…4`), no un estilo inline. Alternativa
  descartada: tamaño y negrita sobre un bloque TEXT; no heredaría el comportamiento de
  Enter ni el modelo de la barra.
- **D4. Estilo inline directo** (negrita, cursiva, tachado, código, url) en vez de
  reinterpretar todo el contenido con `markupToSegments`. Así `**a *b* c**` no convierte la
  cursiva antes de tiempo: cada marca se convierte al completarse.
- **D5. El disparo se decide por el rango insertado**, no solo por el cursor. Un IME puede
  insertar `# hola` de una vez; mirando solo el cursor la marca se perdería.
- **D6. Sin conversiones al borrar ni durante la composición del IME**, para no pelear con
  el teclado.
- **D7. `##### `, `2. `, `---` y setext quedan literales**: no hay tipo de bloque H5/H6 ni
  número inicial, y las otras formas no estaban en el alcance acordado.
- **D8. Tras una conversión de bloque se limpia el historial del campo**, para que el
  deshacer del editor restaure tipo y texto juntos en vez de dejar un `# ` dentro de un
  título (mismo criterio que la recarga externa, spec 077 RF-837).

## Estrategia de tests

`./gradlew test --tests "com.example.ui.editor.MarkdownShortcutsTest"` y
`--tests "com.example.TextFieldEditDecisionTest"`, con JUnit puro en JVM:

- Bloque: `# `→H1, `#### `→H4, `##### ` literal, `#palabra` no, `- `/`* `/`+ `→viñeta,
  `1. `→numerada, `2. ` literal, `> `→cita, `[ ] ` en viñeta→tarea sin marcar, `[x] ` marcada.
- Inline: `**hola**`, `__hola__`, `*hola*`, `_hola_`, `~~hola~~`, `` `hola` ``,
  `[hola](https://x)`; y los negativos `2 * 3 * 4`, `a*b*c`, `\*hola\*`, `**hola`.
- Cursor y tramos resultantes en cada caso.
- Se descarta sin marcas disparadoras.
- `TextFieldEditDecisionTest`: el rango insertado apunta a lo tecleado y queda vacío al
  borrar.

La suite completa no corre en este host por el SIGABRT conocido de Roborazzi; CI en x86_64
la ejecuta.
