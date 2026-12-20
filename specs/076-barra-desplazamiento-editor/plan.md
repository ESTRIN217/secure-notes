# Plan — Spec 076

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `app/src/main/java/com/example/ui/editor/EditorScrollbarGeometry.kt` (nuevo, puro) | Geometría del thumb y conversión arrastre ↔ scroll. |
| `app/src/test/java/com/example/ui/editor/EditorScrollbarGeometryTest.kt` (nuevo) | Pruebas JVM de la geometría. |
| `app/src/main/java/com/example/ui/input/InputSignals.kt` (nuevo, puro) | Señales de entrada y decisión de mostrar la barra. |
| `app/src/test/java/com/example/ui/input/InputSignalsTest.kt` (nuevo) | Pruebas JVM de la decisión. |
| `app/src/main/java/com/example/ui/input/PrecisionInput.kt` (nuevo) | Detección Android: dispositivos conectados + eventos reales. |
| `app/src/main/java/com/example/ui/editor/EditorScrollbar.kt` (nuevo) | Componente: pintado, auto-ocultado y arrastre. |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Cablear la detección y el overlay sobre el `Box` del scroll. |

## Funciones puras

```kotlin
data class ScrollbarThumb(val offset: Float, val size: Float)
fun scrollbarThumb(viewport: Float, maxValue: Int, value: Int, track: Float, minThumb: Float): ScrollbarThumb?
fun scrollForThumbOffset(offset: Float, track: Float, thumbSize: Float, maxValue: Int): Int

data class InputSignals(mouse, touchpad, alphabeticKeyboard, sawMouseEvent, sawKeyEvent)
fun hasPreciseInput(signals: InputSignals): Boolean
```

## Algoritmo

1. **Detección** (`rememberPrecisionInput`): al componer se escanean los `InputDevice` con
   `InputManager` (ratón, touchpad o teclado `KEYBOARD_TYPE_ALPHABETIC`); después un
   `pointerInput` no consumidor marca ratón al ver `PointerType.Mouse` y un
   `onPreviewKeyEvent` no consumidor marca teclado al ver cualquier tecla.
2. **Visibilidad**: `visible = hasPreciseInput(...)`. La barra se pinta si hay desbordamiento
   (`maxValue > 0`) y entrada precisa.
3. **Auto-ocultado**: un `LaunchedEffect` con claves `(visible, scrollState.value, hover, drag)`
   activa la barra y, si no se está arrastrando ni hover, espera 1500 ms y la apaga. La opacidad
   va con `animateFloatAsState` (120 ms al entrar, 400 ms al salir).
4. **Pintado**: `drawBehind` calcula el thumb con la geometría pura leyendo `ScrollState` en la
   fase de dibujo y pinta un rectángulo redondeado de 6 dp junto al borde.
5. **Arrastre**: `detectDragGestures` convierte el desplazamiento del dedo en delta de scroll con
   `scrollForThumbOffset` y lo aplica con `dispatchRawDelta` (sin corrutina).

## Decisiones

1. **Overlay y no columna reservada**: reservar 14 dp re-mediría todos los bloques al aparecer y
   el texto cambiaría de ancho al conectar un ratón. Alternativa descartada: carril fijo siempre.
2. **Detección mixta (dispositivos + eventos)**: el escaneo hace que en PC salga de inmediato y
   los eventos cubren lo que se conecta después. Alternativa descartada: solo eventos, que
   dejaría la barra oculta hasta la primera interacción.
3. **Filtrar el teclado por alfanumérico**: `SOURCE_KEYBOARD` a secas lo cumplen los botones del
   teléfono y el auricular, y la barra aparecería en táctil puro.
4. **Cálculo en fase de dibujo**: leer `ScrollState` dentro de `drawBehind` evita recomponer
   mientras se desplaza (RNF-420).

## Estrategia de tests

- `EditorScrollbarGeometryTest`: sin desbordamiento, proporción, thumb mínimo, recorte de valor,
  extremos e ida y vuelta arrastre ↔ scroll.
- `InputSignalsTest`: sin señales, cada dispositivo y cada evento.
- `:app:compileIndependentDebugKotlin`.
- Verificación en dispositivo (pendiente).
