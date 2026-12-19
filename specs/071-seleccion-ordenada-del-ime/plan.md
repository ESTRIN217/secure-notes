# Plan 071 — La selección del IME llega ordenada

## Decisiones

### D1. Se ordena al salir del campo, no dentro

El campo necesita `start` y `end` tal cual para moverse y extender la selección. Lo que consume el
editor (barra, asistente, TTS) solo quiere el rango. Se ordena en los dos puntos que informan
(`snapshotFlow` y `onFocusChanged`) y no se toca `textState.selection`.

- *Alternativa descartada:* normalizar en cada consumidor. Son varios y el siguiente volvería a
  olvidarlo.

### D2. El colapso por pérdida de foco se decide un frame después

El IME puede colapsar la selección antes de que Compose avise de que el campo perdió el foco. La
supresión existente mira `isFocused`, que en ese orden todavía es verdadero. Se espera un frame
con `withFrameNanos` y se vuelve a mirar: si el foco se perdió, el colapso no se reenvía; si no, se
reenvía como siempre.

- *Alternativa descartada:* recordar la última selección no colapsada y reutilizarla en el
  asistente. Adjuntaría un rango viejo aunque el usuario hubiera colapsado a propósito.

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `ui/editor/SelectionRange.kt` (nuevo) | `orderedSelection(start, end)`, pura. |
| `ui/EditableTextBlock.kt` | Informa el rango ordenado y difiere un frame la decisión del colapso. |
| `test/.../SelectionRangeTest.kt` | Los cuatro casos del rango. |

## Algoritmo

```
orderedSelection(start, end) = min(start, end)..max(start, end)

al cambiar la selección:
    si antes había selección y ahora está colapsada:
        espera un frame
        si el campo no tiene foco: no informes
    informa cursor = selection.start
    informa rango = orderedSelection(selection.start, selection.end)
```

## Estrategia de tests

- `SelectionRangeTest`: ordenado, invertido, colapsado y negativos.
- `EditorAssistantPresentationTest` sigue en verde (`selectedRangeText` ya acota).
- En dispositivo: lo que no se puede simular aquí (GBoard real).

## Cobertura

| RF | Dónde |
|---|---|
| RF-769 | D1; `orderedSelection` |
| RF-770 | D2; puente de selección |
| RF-771 | Los dos anteriores juntos; adjunto de la enmienda 050a |
