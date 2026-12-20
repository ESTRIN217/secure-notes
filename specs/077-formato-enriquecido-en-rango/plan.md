# Plan — Spec 077

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `app/src/main/java/com/example/ui/editor/ToolbarStyleState.kt` | Tri-estado `ToolbarStyleState(active, mixed)` calculado sobre el rango. |
| `app/src/main/java/com/example/ui/editor/TagApplication.kt` | Sin cambios: ya conmuta sobre todo el rango y ya delega el recorte en `applySpanStyle`. |
| `app/src/main/java/com/example/ui/NoteEditorScreen.kt` | Pasar la selección completa, conservarla tras aplicar y repartir el tri-estado. |
| `app/src/main/java/com/example/ui/FloatingEditorToolbar.kt` | Indicador parcial en los botones conmutables. |
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | Limpiar el historial del campo en una recarga externa. |
| `app/src/test/java/com/example/FormattingToggleTest.kt` (nuevo) | Pruebas puras del rango y del tri-estado. |
| `app/src/test/java/com/example/EditorLogicTest.kt` | Adaptar las pruebas del estado de la barra. |
| `app/src/test/java/com/example/EditorInvariantsTest.kt` | Poner `MAX_LINEAS` al valor real (ya estaba desfasado desde la 073). |

## Funciones puras

```kotlin
data class ToolbarStyleState(val active: Set<String>, val mixed: Set<String>)
fun computeToolbarStyle(
    blockType: BlockType?,
    segments: List<TextSegment>,
    selection: IntRange,
    pending: TextSegment?
): ToolbarStyleState
```

## Algoritmo

1. Con `selection.first == selection.last` (cursor suelto): tramo bajo el cursor + pendiente,
   como hasta hoy.
2. Con selección: `rangeSegments(segments, first, last)` (fin exclusivo), descartando ecuaciones
   y tramos vacíos. Para cada etiqueta conmutable (b, i, u, s, code, sub, sup) se cuenta cuántos
   tramos la tienen: todos → `active`, alguno → `mixed`, ninguno → nada.
3. La barra pinta `checked = active` y el indicador parcial con `mixed`.
4. `commitSegmentsWithSelection(newSegs, selection)` escribe el rango en `contentValue`,
   `activeSelection` y `pendingSelection` en vez de colapsarlo. La sobrecarga con `Int` conserva
   las llamadas de cursor suelto.
5. En la recarga externa del campo se llama a `textState.undoState.clearHistory()`: la edición
   programática ya está en el historial de bloques.

## Decisiones

1. **MIXED no se enciende**: el botón encendido promete «quítalo» y la pulsación sobre un rango
   mixto aplica el formato a todo. Alternativa descartada: pintarlo encendido y quitar solo lo
   que lo tenía, que dejaría el resto sin cambio y otro comportamiento más que explicar.
2. **Conservar la selección** en vez de colapsar: es lo que hace que el segundo toque limpie el
   rango, el flujo que pide la spec.
3. **Historial único**: limpiar el del campo tras una edición externa evita dos deshaceres que se
   pisan. Alternativa descartada: intentar registrar el cambio de la barra en el historial del
   campo, que no conoce el modelo de bloques.

## Estrategia de tests

- `FormattingToggleTest`: selección exacta, parcial, rango mixto (dos toques), tramos contiguos,
  negrita + cursiva, normalización, serialización y tri-estado (incluido rango que empieza fuera y
  ecuación dentro).
- `EditorLogicTests`: adaptación de las pruebas del estado de la barra.
- `:app:compileIndependentDebugKotlin`.
- En dispositivo: handles, doble toque y undo/redo (pendiente).
