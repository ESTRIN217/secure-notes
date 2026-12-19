# Plan 073 — Arrastre de bloques suave

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `app/src/main/java/com/example/ui/editor/BlockDrag.kt` (nuevo) | Estado del arrastre (`BlockDragState`) y funciones puras de destino, indicador y auto-scroll. Sin `android`. |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Mide alturas, aplica el desplazamiento en fase de dibujo, dibuja el indicador como overlay, ejecuta el auto-scroll y la háptica, y asienta el bloque al soltar. |
| `app/src/test/java/com/example/ui/editor/BlockDragTest.kt` (nuevo) | Pruebas puras de `dragTargetIndex`, `dropIndicatorOffset`, `autoScrollStep`, `movedHeights` y `blockTop`. |

## Funciones puras

- `dragTargetIndex(from: Int, offset: Float, heights: List<Float>): Int` — índice final del bloque
  si se suelta con ese desplazamiento. Cruza un bloque cuando el centro del sujetado pasa el centro
  del otro. RF-776, RF-783.
- `dropIndicatorOffset(from: Int, target: Int, heights: List<Float>): Float?` — borde donde pintar
  el indicador, en coordenadas del contenido; `null` si no hay cambio. RF-777.
- `autoScrollStep(fingerY: Float, viewportHeight: Float, edge: Float, maxStep: Float): Float` —
  píxeles a desplazar por frame según la cercanía del dedo al borde (0 fuera de la zona).
  RF-779.
- `blockTop(index: Int, heights: List<Float>): Float` y `movedHeights(heights, from, to)` —
  posiciones para el indicador y para el asentamiento. RF-784.

## Algoritmo

```
dragTargetIndex(from, offset, heights):
  center = blockTop(from) + heights[from]/2 + offset
  target = from
  para j = from+1 .. n-1: si center > center(j) → target++ si no, parar
  para j = from-1 .. 0:   si center < center(j) → target-- si no, parar
  devolver target acotado a [0, n-1]

dropIndicatorOffset(from, target):
  si target == from → null
  si target > from → blockTop(target+1)   (borde inferior del bloque target)
  si target < from → blockTop(target)     (borde superior del bloque target)
```

## Interfaz

```kotlin
@Stable
class BlockDragState {
    val draggedIndex: Int   // -1 si no hay arrastre
    val targetIndex: Int
    val offset: Float
    val isDragging: Boolean
    fun start(index: Int)
    fun dragBy(deltaY: Float, heights: List<Float>)
    fun scrolledBy(delta: Float, heights: List<Float>)
    fun settleTarget(): Int?
    fun stop()
}
```

`offset`, `targetIndex` y `fingerY` solo se leen desde `graphicsLayer {}`, `Canvas` y corrutinas;
nunca desde la composición. `draggedIndex` sí se lee en composición para el `zIndex`, porque solo
cambia al empezar y al terminar (RNF-411).

## Decisiones

- **El desplazamiento se lee en fase de dibujo.** `Modifier.graphicsLayer { translationY = … }` con
  la lectura dentro del lambda evita recomponer la lista por cada evento del dedo. Alternativa
  descartada: `derivedStateOf` por bloque, que sigue recomponiendo cada bloque que lo lee.
- **El indicador es un overlay.** Se pinta en un `Canvas` sobre la columna con el offset absoluto
  calculado de las alturas reales, así que no participa del layout y no puede mover al sujetado.
  Alternativa descartada: el `HorizontalDivider` dentro del bloque (el salto de 2 dp que se ve hoy).
- **Alturas reales medidas con `onGloballyPositioned`.** Se guardan en un `SnapshotStateMap` que
  solo se escribe cuando cambia el valor. Alternativa descartada: alto fijo por tipo de bloque,
  que seguiría fallando con imágenes y tablas.
- **Auto-scroll en un `LaunchedEffect` con `withFrameNanos`.** El gesto solo publica la posición
  del dedo; el bucle desplaza con `ScrollState.dispatchRawDelta` y compensa el offset con lo
  consumido para que el bloque siga bajo el dedo. Alternativa descartada: desplazar dentro del
  bucle de eventos, que solo avanza cuando el dedo se mueve.
- **Asentamiento animado tras el commit.** Se conserva el índice de destino y un offset inicial
  `visualTop - newTop`; una corrutina del ámbito del composable lo anima a 0 y después limpia el
  estado. Alternativa descartada: animar antes del commit, que cancela la animación al recomponer.
- **Un solo cálculo para bloques y tabla.** El tirador de la tabla usa el mismo `BlockDragState`,
  así que ambos gestos se sienten igual.

## Estrategia de tests

`./gradlew :app:testIndependentDebugUnitTest --tests "com.example.ui.editor.BlockDragTest"`:

- Destino hacia abajo y hacia arriba con alturas iguales y distintas.
- Límites: primer y último bloque, offset enorme, un solo bloque.
- El indicador coincide con la posición final de `movedHeights` en ambos sentidos.
- Auto-scroll: fuera de la zona da 0, arriba negativo, abajo positivo, profundidad acotada.

Comprobación manual en dispositivo: nota larga con H1, texto y tabla; arrastrar en ambos sentidos,
mantener el dedo en el borde y soltar.
