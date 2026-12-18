# Plan 067 — La barra de formato sobre la celda de tabla

## Decisiones

### D1. La celda activa vive en `NoteEditorInteractionState`

Junto a `activeField`, que ya es «el campo del bloque activo que tiene la barra». Se fija al
enfocar una celda y **no se limpia al perder el foco**: pulsar un botón de la barra se lleva el
foco, y la acción tiene que seguir sabiendo a qué celda va (RF-746). Se limpia al activar otro
bloque.

- *Alternativa descartada:* derivarla en cada momento de la celda enfocada. La barra se lleva el
  foco y no habría celda enfocada justo cuando hace falta.

### D2. La selección pendiente lleva la identidad de la celda

`PendingTextSelection` gana `cell: CellKey?` y `consumePendingTextSelection` compara celda además
de campo. Sin eso, todas las celdas de la tabla comparten `noteId`, índice y snapshot del bloque:
la primera consumiría la selección de otra (RNF-391).

### D3. El puente es una pieza pura

`ui/editor/TableEditorBridge.kt` traduce «tramos del bloque activo» ↔ «tramos de la celda» de una
`TableData`. `NoteEditorScreen` solo pone tres ramas de tres líneas y así no crece de más (su
presupuesto de líneas es un invariante exacto).

### D4. Un título no convierte una tabla

`convertBlockToHeading` sale si el bloque activo es una tabla. Con una celda enfocada, el botón
H1 habría destruido la tabla entera (RF-744).

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `ui/editor/PendingTextSelection.kt` | Identidad de celda en la selección pendiente y en su consumo. |
| `ui/editor/TableEditorBridge.kt` (nuevo) | Leer y escribir los tramos de la celda activa de un bloque TABLE. |
| `ui/EditableTextBlock.kt` | Recibe `selectionCell` y lo pasa al consumo. |
| `ui/EditableTableBlock.kt` | Recibe pendientes y datos de selección; informa celda, cursor y selección; los reparte a las celdas. |
| `ui/BlockEditor.kt` | Reenvía la celda activa y los pendientes a la tabla. |
| `ui/NoteEditorInteractionState.kt` | `activeTableCell` y la celda en `publishPendingSelection`. |
| `ui/NoteEditorScreen.kt` | Ramas TABLE de `activeSegments`, `commitSegments`, `commitSegmentsWithSelection` y `applyEquationEdit`; guarda de título; no pisar la selección de la celda. |

## Funciones puras

```kotlin
fun tableActiveSegments(block: DataBlock, cell: CellKey?): List<TextSegment>
fun tableBlockWithCellSegments(block: DataBlock, cell: CellKey, segments: List<TextSegment>): DataBlock?
fun consumePendingTextSelection(state, noteId, blockIndex, block, slot, cell): PendingSelectionConsumption
```

## Algoritmo de una pulsación de negrita

1. La barra lee `activeSegments()`: rama TABLE → `tableActiveSegments(block, activeTableCell)`.
2. `applyTag` calcula los nuevos tramos con la selección de la celda y llama a `commitSegments`.
3. `commitSegments` escribe la celda con `tableBlockWithCellSegments` y actualiza `blocks`.
4. `commitSegmentsWithSelection` publica la selección pendiente con `cell = activeTableCell`.
5. Solo la celda destinada la consume; las demás devuelven `None` sin consumirla.

## Estrategia de tests

- `PendingTextSelectionTest`: otra celda no consume; la propia aplica.
- `TableEditorBridgeTest`: leer, escribir, edición sin cambios y tabla ilegible.
- `TagApplication` y `EditorInvariantsTest` siguen en verde (con el presupuesto de líneas actualizado).
- En dispositivo: formato de una selección, inserción, ecuación y título.

## Cobertura

| RF | Dónde |
|---|---|
| RF-740, RF-742, RF-743 | D1, D3; ramas TABLE de `NoteEditorScreen` |
| RF-741 | Pendientes repartidos a la celda |
| RF-744 | D4 |
| RF-745 | Rama TABLE de `applyEquationEdit` |
| RF-746 | D1 |
