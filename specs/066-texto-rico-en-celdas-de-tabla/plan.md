# Plan 066 — Texto enriquecido en las celdas de tabla

## Decisiones

### D1. El enriquecido va en una matriz paralela y el plano sigue siendo el contrato

`TableData` gana `richRows: List<List<String>>` (JSON de `TextSegment` por celda, `""` si es
plana). `rows` no cambia de tipo ni de significado: es la proyección y lo que leen búsqueda, TTS,
vista de lectura y exportaciones.

- *Alternativa descartada:* una celda con `texto + rich` en el modelo. Obliga a tocar todos los
  consumidores de `TableData` y sus pruebas sin que ninguno gane nada.
- *Alternativa descartada:* guardar markup en la celda. La app migró de markup a JSON
  (`DataBlock.migrateToSegments`): se perderían estilos y TXT/TTS leerían etiquetas.

### D2. La celda reutiliza `EditableTextBlock`

Es el campo compartido del proyecto (spec 063): conserva estilos al editar, hereda el estilo del
vecino, entiende el estilo pendiente, el deshacer y la selección pendiente. La celda aporta el
borde, el tinte de cabecera y la barra de ancho.

- *Alternativa descartada:* duplicar `TextFieldState + AnnotatedString + decideTextFieldEdit`
  dentro de la tabla, que es justo la duplicación que las specs 063-065 eliminaron.

### D3. El plano manda si el rico no coincide

`tableCellSegments(rich, plain)` solo usa el rico si su proyección es exactamente `plain`. Es la
misma regla que «gana la nota» en `EditableTextBlock`: un estilo desincronizado no puede borrar
texto del usuario.

### D4. La cabecera no impone negrita

`TableCell` pasa a la celda el mismo estilo de cuerpo para cabecera y datos; `isHeader` solo
decide el tinte. Una cabecera en negrita haría imposible pintar un tramo no negrita dentro de
ella. Enmienda la 062 (RF-644).

### D5. Enmienda 066a: el formato sale en las exportaciones con formato

Markdown, HTML y PDF convierten cada celda rica con `segmentsToMarkdown`,
`segmentsToHtml` y `segmentsToSpanned`. La regla de las celdas planas es la de siempre: una
tabla sin ricas exporta exactamente igual que antes (RNF-394). TXT/TTS y la vista de lectura
siguen con `rows`, porque son planas por naturaleza (RF-748).

- *Alternativa descartada:* llevar el enriquecido a TXT. El texto plano no puede representar
  color, tamaño ni fondo, y la 065a ya dejó TXT/TTS fuera por la misma razón.

### D6. Dos ajustes para no perder lo que ya funcionaba

- Una celda plana con URL se sigue tiñendo como enlace: el enlace de verdad ya es un estilo de
  tramo, pero las notas escritas antes no tienen enriquecido (RF-731).
- El campo compartido gana `preserveSelectionOnReload`, opt-in y solo para la tabla: al recargar
  desde fuera se acota la selección al nuevo texto en vez de llevarla al final (RF-739, y el caso
  límite de la 062 sobre deshacer/restaurar).

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `data/model/TableRichText.kt` (nuevo) | Funciones puras: proyección, serialización, matriz canónica y operaciones estructurales de la matriz rica. |
| `data/model/DataBlock.kt` | `TableData.richRows`, lectura/escritura JSON compatible, `cellSegments`, `withCellSegments`, `normalizedRichRows`. |
| `ui/EditableTableBlock.kt` | `TableBlockState` mantiene la matriz rica en cada mutador y `setCellSegments`; la celda pasa a `EditableTextBlock`; foco por `requestFocus`; navegación por `cellMoveFor` en un hook de teclado; param `focusedCells`. |
| `ui/EditableTextBlock.kt` | Hook opcional de teclado antes de su navegación. |
| `ui/table/...` | Sin cambios: la geometría y los altos siguen igual. |
| `test/...` | `TableRichTextTest`, ampliación de `TableDataTest`, invariante de la tabla. |

## Funciones puras

```kotlin
fun richCellPlainText(segments: List<TextSegment>): String
fun hasRichStyles(segments: List<TextSegment>): Boolean
fun tableCellSegments(rich: String?, plain: String): List<TextSegment>
fun serializedRichCell(segments: List<TextSegment>): String
fun canonicalRichRows(matrix, rowCount, columnCount): List<List<String>>
fun richCellWritten(matrix, row, col, rich, rowCount, columnCount): List<List<String>>
fun richRowInserted(matrix, at, columnCount): List<List<String>>
fun richRowRemoved(matrix, at): List<List<String>>
fun richRowMoved(matrix, from, to): List<List<String>>
fun richColumnInserted(matrix, at): List<List<String>>
fun richColumnRemoved(matrix, at): List<List<String>>
fun richColumnMoved(matrix, from, to): List<List<String>>
```

## Algoritmo de una edición

1. La celda emite `segments` por `onChange`.
2. `TableBlockState.setCellSegments` calcula `plain = richCellPlainText(segments)` y
   `rich = serializedRichCell(segments)` (vacío si no hay estilo que el plano no diga).
3. Escribe `rows[row][col] = plain` y `richRows = richCellWritten(...)`.
4. `notifyChange` entrega el `TableData` al editor; al volver, `reloadFrom` compara filas **y**
   enriquecido (un cambio de solo estilo no mueve el texto).

## Estrategia de tests

- `TableRichTextTest`: proyección, caída al plano, serialización, matriz canónica, escritura y las seis operaciones estructurales.
- `TableDataTest`: ida y vuelta del JSON con celdas ricas; sin celdas ricas el JSON no menciona `richRows`; la proyección plana se mantiene.
- `SheetsSettingsLanguageInvariantsTest`: la tabla usa el campo compartido y el grupo inferior; sin barra flotante ni supresión de obsolescencia.
- En dispositivo: lo que las pruebas puras no pueden medir (foco, gestos, teclado).

## Cobertura

| RF | Dónde |
|---|---|
| RF-730, RF-731, RF-732, RF-733 | D1, D3; `TableRichText.kt`, `TableData` |
| RF-734 | D1; operaciones estructurales y `TableBlockState` |
| RF-735, RF-737, RF-738, RF-739 | D2; celda con el campo compartido |
| RF-736 | D4; `TableCell` |
