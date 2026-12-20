# Plan — Spec 074

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `app/src/main/java/com/example/ui/editor/BlockJump.kt` (nuevo, puro) | Decidir destino, borde del campo y borde de la tabla. Sin Android ni Compose. |
| `app/src/test/java/com/example/ui/editor/BlockJumpTest.kt` (nuevo) | Pruebas JVM de la pieza pura. |
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | Capturar el layout vigente y decidir la flecha; aplicar `initialSelection` al enfocar. |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Petición de foco única (toque y salto) y cálculo del destino. |
| `app/src/main/java/com/example/ui/EditableCollapsibleBlock.kt` | Enrutado resumen ↔ contenido y entrada por el campo que toca. |
| `app/src/main/java/com/example/ui/EditableTableBlock.kt` | Entrada por primera/última celda y salida por los bordes. |

`NoteEditorScreen.kt` no cambia: la barra de formato decide con `activeSelection`, que el campo
informa al recibir el foco.

## Funciones puras (`BlockJump.kt`)

```kotlin
enum class JumpDirection { PREVIOUS, NEXT }

/** Tipos que aceptan un cursor: DataBlock.segmentsBlockTypes + TABLE. */
fun acceptsTextCursor(type: BlockType): Boolean

/** Índice del bloque de texto más cercano en la dirección, saltando los demás. null si no hay. */
fun nearestTextBlock(types: List<BlockType>, from: Int, direction: JumpDirection): Int?

/**
 * ¿La flecha sale del campo? Se evalúa con lo que había ANTES de procesar la tecla:
 * sin Shift, con selección colapsada y en la primera/última línea.
 */
fun arrowLeavesBlock(
    up: Boolean,
    wasCollapsed: Boolean,
    lineBefore: Int?,
    lineCount: Int?,
    offsetBefore: Int,
    textLength: Int,
    shiftPressed: Boolean
): Boolean

/** Dirección de salida de la tabla (-1 arriba, 1 abajo) o null si la celda no está en el borde. */
fun tableEdgeExit(row: Int, dRow: Int, rowCount: Int): Int?
```

Enmienda 074a: `tableEdgeExit` se sustituye por una decisión única que también cubre el
movimiento horizontal:

```kotlin
sealed interface TableMove {
    data class ToCell(val row: Int, val col: Int) : TableMove
    data object ExitPrevious : TableMove
    data object ExitNext : TableMove
    data object Stay : TableMove
}
fun tableMove(row: Int, col: Int, dRow: Int, dCol: Int, rowCount: Int, columnCount: Int): TableMove
```

## Algoritmo

### Detección del borde (`EditableTextBlock`)

1. `BasicTextField(..., onTextLayout = { getResult -> layoutRef = getResult() })` guarda el
   `TextLayoutResult` vigente. Se escribe en un estado que **nadie lee en composición**: solo lo
   lee el manejador de teclas.
2. En `onPreviewKeyEvent`, al **KeyDown** de Up/Down (y solo si `onKeyEvent` de la tabla no lo
   consumió antes) se apunta la foto previa: dirección, línea del cursor, nº de líneas,
   offset, si la selección estaba colapsada y si hay Shift.
3. Al **KeyUp** de la misma tecla se decide con `arrowLeavesBlock`. Si sale, se llama a
   `onMoveToPreviousBlock`/`onMoveToNextBlock` y se consume.
4. Sin layout, `lineBefore`/`lineCount` van a null y la decisión cae al extremo lógico.

### Foco real (`BlockEditor`)

`tapFocusIndex`/`tapFocusOffset` se sustituyen por:

```kotlin
data class BlockFocusRequest(
    val blockIndex: Int,
    val offset: Int? = null,     // exacto para bloques de un solo campo
    val fromBelow: Boolean = false // los compuestos deciden campo/celda por su cuenta
)
```

- Un toque crea `BlockFocusRequest(index, offset = tappedOffset)`.
- Un salto crea la petición con `offset = 0` al bajar o longitud del texto al subir
  (excepto tabla/desplegable, que la reciben con `offset = null` y `fromBelow`).
- `requestFocus` de cada rama = `!isDragging && (index == pendingFocusBlockIndex ||
  focusRequest?.blockIndex == index)`; `initialSelection` = offset de la petición.
- `onFocusRequested` limpia la petición (además del `pendingFocusBlockIndex` del menú `/`).

### Desplegable

- Recibe `requestFocus`, `fromBelow` y decide: al subir, contenido al final si está abierto
  (si no, resumen al final); al bajar, resumen al inicio.
- Entre campos: bajar desde el resumen enfoca el contenido (si está abierto); subir desde el
  contenido enfoca el resumen. Luego se delega al salto entre bloques.

### Tabla

- `focusCellRequest: Boolean` + `fromBelow`: al llegar, `state.focusTarget` = `CellKey(0,0)` o
  `CellKey(lastRow,lastCol)` y el offset inicial de la celda (0 o longitud del texto).
- En la celda, `tableMove` decide el movimiento con las flechas: a otra celda (con envoltura
  horizontal entre filas) o la salida al bloque vecino en los extremos; la salida llama a los
  callbacks de bloque. Enter y Tab conservan el recorte de siempre, y con Shift no se sale.
- La decisión usa la **selección viva** del propio campo (`onKeyEvent(event, selection,
  textLength)`), no un espejo compartido entre celdas: arriba/abajo ya funcionaban sin él y
  izquierda/derecha dependían de que el espejo estuviera al día.

## Decisiones

1. **Borde visual mediante el layout** en vez de comparar con 0/longitud: con texto ajustado, el
   extremo lógico no es la primera línea visual. Alternativa descartada: heurística «la tecla no
   movió el cursor», que exige dos pulsaciones cuando el campo mueve primero al inicio de línea.
2. **La foto es la de antes de la tecla**: decidir después del movimiento haría saltar al bajar
   del segundo visual al primero.
3. **Petición de foco única** para toque y salto en vez de dos pares de variables: un solo
   consumidor (`onFocusRequested`) y sin estado colgando cuando el destino no puede enfocar.
4. **Los bloques compuestos deciden su interior**: BlockEditor no sabe si el desplegable está
   abierto ni cuántas filas tiene la tabla; recibe `fromBelow` y cada bloque resuelve.
5. **`KeyUp` como disparador**: mantener la tecla no recorre la nota entera.

## Estrategia de tests

- `BlockJumpTest` (JVM, pura): destino inmediato, saltos de medios, sin destino, tabla como
  destino, origen fuera de rango; borde con layout, sin layout, selección, Shift; movimiento de
  tabla con envoltura horizontal y salida solo en los extremos.
- Aquí: `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.ui.editor.BlockJumpTest"`
  y `./gradlew :app:compileIndependentDebugKotlin`.
- Suite completa de Robolectric/Compose en CI x86_64: en este host aborta por SIGABRT en el
  screenshot test (ya documentado).
- Verificación en dispositivo: pendiente, con teclado físico.
