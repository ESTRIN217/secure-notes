# Plan 082 — Barra de formato flotante sobre la nota

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/.../ui/FloatingEditorToolbar.kt` | `FloatingToolbarSlot` (hueco flotante centrado abajo) y `ToolbarOverlaySpace` (alto reservado). | RF-962…965, RF-967, RNF-443 |
| `app/.../ui/NoteEditorScreen.kt` | Quitar la barra del `bottomBar`; overlay en el `Box` del contenido; `imePadding`; `contentWindowInsets` explícito; pasar el hueco a `BlockEditor`. | RF-962…969 |
| `app/.../ui/BlockEditor.kt` | Parámetro `bottomContentPadding: Dp = 0.dp` con `Spacer` al final del contenido desplazable. | RF-967, RNF-442 |
| `app/src/test/java/com/example/FloatingToolbarPlacementTest.kt` | Límites del hueco: centro horizontal y borde inferior. | RNF-443 |

## Algoritmo

```
Box de contenido (padding innerPadding, imePadding):
  Column de la nota (título, etiquetas, BlockEditor con weight 1)
  FloatingToolbarSlot(visible = !isLargeScreen && isKeyboardVisible):
    Box(align BottomCenter, fillMaxWidth, contentAlignment BottomCenter):
      NoteEditorToolbar(inTopBar = false)
```

- `contentWindowInsets = WindowInsets(0, 0, 0, 0)`: el `Scaffold` ya lleva `statusBarsPadding()` y
  `navigationBarsPadding()` en su modificador, así que no debe volver a sumar los insets de sistema al
  `innerPadding`. Con la barra fuera del `bottomBar`, el borde inferior lo pone `imePadding()`.
- `BlockEditor.bottomContentPadding = ToolbarOverlaySpace` mientras la barra está visible.

## Decisiones

- **Overlay dentro del `Box` del contenido, no `bottomBar`.** Alternativa descartada: seguir en `bottomBar` con
  elevación, que reserva altura y no flota.
- **`imePadding()` en el contenedor y no insets en la barra.** Si los insets se aplican dos veces (contenedor y
  barra) el hueco del teclado se duplica; con un único punto se puede razonar y probar.
- **Hueco de scroll como parámetro de `BlockEditor`.** Alternativa descartada: `padding(bottom)` en el `Box`
  que lo aloja; encogería el viewport en vez de dejar que el contenido pase por debajo.

## Estrategia de tests

- `FloatingToolbarPlacementTest` (Compose + Robolectric): el contenido del hueco está centrado y pegado al
  borde inferior; con `visible = false` no se compone.
- `FloatingToolbarSearchHeightTest` sigue cubriendo la altura máxima.
- `EditorInvariantsTest` actualiza `MAX_LINEAS` de `NoteEditorScreen.kt`.
- En dispositivo: teclado abierto/cerrado, modo SEARCH, scroll del último bloque, rotación.
