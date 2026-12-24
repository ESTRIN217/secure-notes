# Plan 085 — Zona inferior del editor Markup con Material 3 Expressive

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../ui/components/MarkupEditorStatusBar.kt` | Barra de estado semántica con `MarkupEditorStatusBar`, `statusBarLayoutFor` (puro), umbral 600 dp, chip de lenguaje y zoom. | RF-991, RF-992, RF-995…RF-998, RNF-455 |
| `editor-markup/.../ui/components/QuickSymbolBar.kt` | Barra de símbolos semántica sin `SyntaxTheme`: chips de acciones, teclas compactas, objetivos táctiles de 48 dp y `testTag` intactos. | RF-991…RF-994, RF-1000 |
| `editor-markup/.../ui/MarkupEditorApp.kt` | Sustituye la barra de estado inline por `MarkupEditorStatusBar` y llama a `QuickSymbolBar` sin tema; limpia imports. | RF-991, RF-999 |
| `editor-markup/src/test/.../MarkupBottomBarInvariantsTest.kt` | Test puro de `statusBarLayoutFor` e invariantes de fuentes de ambas tiras. | RF-992…RF-998, RNF-455 |
| `specs/085-barra-inferior-editor-markup-expresiva/` | Spec, plan y tareas. | — |
| `MEMORY.md` (y `AGENTS.md` si procede) | Registro de decisiones y regla de la zona inferior. | — |

## Algoritmo

```
// Barra de símbolos (solo edición con archivo abierto)
QuickSymbolBar(onInsertSymbol, onInsertIndent, onToggleComment, onDuplicateLine, onDeleteLine):
  Surface(surfaceContainer):
    Row(horizontalScroll, padding horizontal 8):
      AssistChip(TAB, icono KeyboardTab, tag=symbol_tab, secondaryContainer)
      AssistChip(Comment, icono Comment, tag=action_toggle_comment, secondaryContainer)
      AssistChip(Duplicate, icono ContentCopy, tag=action_duplicate_line, secondaryContainer)
      AssistChip(Delete line, icono Delete, tag=action_delete_line, secondaryContainer)
      para cada símbolo:
        IconButton(tag=symbol_key_<símbolo>, onClick=insertSymbol):   // 48 dp de objetivo
          Surface(shapes.small, surfaceContainerHighest, 40 dp):
            Text(símbolo, labelLarge, monoespaciada, onSurface)

// Barra de estado (archivo abierto)
statusBarLayoutFor(screenWidthDp): COMPACT si <600, EXPANDED si >=600
MarkupEditorStatusBar(cursorLine, cursorCol, totalLines, language, fontSizeSp, callbacks):
  Surface(surfaceContainerLow):
    Row(SpaceBetween, padding horizontal 12):
      izquierda: Text(status_cursor, labelSmall, monoespaciada, onSurfaceVariant)
                 si EXPANDED: Text(status_lines, labelSmall, monoespaciada)
      derecha:
        AssistChip(language.displayName, shape=badgeShape, secondaryContainer,
                   maxLines=1, ellipsis, tag=status_lang_badge)
        IconButton(ZoomOut, tag=zoom_out_btn)
        si EXPANDED: Text(status_font_size, labelMedium, monoespaciada)
        IconButton(ZoomIn, tag=zoom_in_btn)
```

`MarkupEditorApp` conserva las dos tiras dentro de la `Column` del `Scaffold`, después del área de
edición, sin tocar `statusBarsPadding`/`navigationBarsPadding`/`imePadding`.

## Decisiones

- **Una barra de estado propia en `:editor-markup`.** La tira estaba inline en `MarkupEditorApp` y
  mezclaba lectura de estado con acciones; extraerla permite probar invariantes de fuentes y deja a
  `MarkupEditorApp` solo orquestando, como hizo la spec 084 con `MarkupEditorTopBar`.
- **Chips M3 en vez de `Surface` artesanales.** `AssistChip` aporta forma, color y objetivo táctil
  de 48 dp por el sistema; el `FilledTonalButton` de la top bar no se usa para inserciones de teclado
  porque los chips son más densos y encajan con la fila desplazable.
- **Teclas de símbolos con `IconButton` envolviendo una `Surface` de 40 dp.** Conserva el aspecto
  compacto de la tecla y amplía el objetivo táctil a 48 dp sin agrandar los espacios entre símbolos.
- **Compacto sin número de líneas ni valor de tamaño.** En 360 dp con iconos de 48 dp y texto grande
  los dos grupos no caben; el cursor, lenguaje y zoom son lo accionable y se conservan en ambos
  repartos. El número de líneas y el valor de zoom vuelven en expandido.
- **`surfaceContainer` arriba y `surfaceContainerLow` abajo.** La barra de símbolos es superficie de
  herramientas; la de estado comparte el rol de la top bar, cerrando la chrome por arriba y por abajo.
- **Sin `sp` fijos y monoespaciada solo para código/valores.** Las etiquetas de acción usan la
  tipografía del tema; los símbolos y cifras conservan monoespaciada como contenido técnico.
- **Mantener la posición en la `Column`.** Mover las tiras al slot `bottomBar` del `Scaffold`
  cambiaría la interacción con `imePadding`/`navigationBarsPadding` y no es necesario para el objetivo.

## Estrategia de tests

- `MarkupBottomBarInvariantsTest`:
  - `statusBarLayoutFor(360/599) == COMPACT`, `statusBarLayoutFor(600/840) == EXPANDED`.
  - `QuickSymbolBar.kt` y `MarkupEditorStatusBar.kt` sin comentarios no contienen tokens de
    `SyntaxTheme` (`gutterBackground`, `lineNumber`, `activeLineBackground`, `theme.comment`,
    `theme.keyword`, `theme.function`, `theme.background`, `theme.text`) ni `.sp`.
  - Conservan los `testTag`: `symbol_tab`, `action_toggle_comment`, `action_duplicate_line`,
    `action_delete_line`, `symbol_key_`, `status_lang_badge`, `zoom_out_btn`, `zoom_in_btn`.
  - `MarkupEditorStatusBar.kt` contiene `AssistChip(`, `IconButton(` y `MaterialTheme.typography`;
    no contiene `.size(24.dp)`.
  - `MarkupEditorApp.kt` llama a `MarkupEditorStatusBar(` y a `QuickSymbolBar(`, y no conserva la
    barra de estado inline (`status_cursor`, `status_lang_badge`, `zoom_out_btn`).
- `:editor-markup:test`, `:app` invariantes dirigidas y compilación `independent`/`full` según host.
- En dispositivo (cuando esté disponible): edición con archivo abierto, modo vista, compacto 360-412
  dp y expandido, tema claro/oscuro/dinámico, zoom mínimo/máximo, inserción de símbolos y acciones.
