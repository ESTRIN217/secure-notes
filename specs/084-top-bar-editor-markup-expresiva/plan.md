# Plan 084 — Top bar del editor Markup con Material 3 Expressive

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `tema/.../tema/components/SettingsSearchBar.kt` | Buscador compartido movido de `:app`; `placeholder` y `clearContentDescription` obligatorios; `onClick` opcional para modo solo lectura. | RF-981, RNF-450 |
| `tema/build.gradle.kts` | Declara `material-icons-core` (ya presente en el APK) para los iconos del buscador. | RNF-450 |
| `app/.../ui/settings/SettingsComponents.kt` | Elimina `SettingsSearchBar` y sus imports exclusivos. | RF-981 |
| Llamadas de `SettingsSearchBar` en `:app` (7 ficheros) | Pasan `placeholder` y `clearContentDescription`. | RF-981 |
| `editor-markup/.../ui/components/MarkupEditorTopBar.kt` | `MarkupEditorTopBar`, `ModeSelector`, `topBarLayoutFor` (puro) y acciones adaptativas. | RF-982…RF-989, RNF-451 |
| `editor-markup/.../ui/MarkupEditorApp.kt` | Sustituye la top bar inline por el componente nuevo, le pasa estado/callbacks y conserva el menú de desbordamiento. | RF-983…RF-989 |
| `editor-markup/src/test/.../MarkupTopBarInvariantsTest.kt` | Test puro de la decisión compacto/expandido e invariantes de fuentes. | RNF-451 |
| `specs/084-top-bar-editor-markup-expresiva/` | Spec, plan y tareas. | — |

## Algoritmo

```
screenWidthDp = LocalConfiguration.current.screenWidthDp
layout = topBarLayoutFor(screenWidthDp)   // <600 COMPACT, >=600 EXPANDED

Column:
  topTabs()
  TopAppBar(windowInsets = WindowInsets(0), container = surfaceContainerLow):
    navigationIcon: IconButton(Folder, tag=appbar_files_btn)
    title:
      COMPACT:
        IconButton(Search, tag=topbar_command_center, onClick=toggleSearch)
        if (file != null) Text(file, titleMediumEmphasized, 1 line, ellipsis)
      EXPANDED:
        if (file != null) Text(file, titleMediumEmphasized, weight(1f))
        SettingsSearchBar(readOnly, placeholder=searchLabel, onClick=toggleSearch,
                          modifier=weight(...).testTag("topbar_command_center"))
    actions:
      ModeSelector (FilledTonalButton, tag=toggle_mode_chip)
      if (EXPANDED) Undo IconButton + Redo IconButton (enabled = canUndo/canRedo)
      Save IconButton (tonal/primary + dot si modificado)
      Overflow Box:
        IconButton(MoreVert, tag=appbar_overflow_btn)
        DropdownMenu:
          if (COMPACT) Deshacer/Rehacer + HorizontalDivider (enabled)
          overflowContent()
```

`searchLabel` reutiliza `topbar_search_query` / `topbar_search_file` / `topbar_search_command` según el
estado actual. `SettingsSearchBar` en modo `onClick != null` pinta un `Text` en lugar de `BasicTextField`,
hace clicable la superficie y conserva la semántica de descripción del placeholder.

## Decisiones

- **Mover `SettingsSearchBar` a `:tema/components`.** Reutilizar el buscador compartido evita otro componer
  parecido (precedente spec 083). `:tema` no tiene recursos: los textos los pasan los llamantes de `:app`
  (mismo `stringResource` que ya usaban) y los de `:editor-markup`.
- **Compacto sin píldora en línea.** El ancho de 360 dp no alcanza para búsqueda + modo + historial +
  guardar + menú. En compacto la búsqueda es un icono y Deshacer/Rehacer pasan al menú; todas las
  acciones siguen disponibles.
- **Un solo selector de modo.** Un `FilledTonalButton` con menú cuando hay más de dos modos conserva el
  gesto actual y evita una barra segmentada de cuatro botones que desbordaría.
- **Retirar el teñido manual.** `IconButton(enabled = ...)` ya pinta el estado deshabilitado del tema;
  mantener alfa manual duplicaba la regla y rompía el contraste.
- **`windowInsets = WindowInsets(0)`.** El `Scaffold` ya aplica `statusBarsPadding()`; sumar los insets de
  la barra otra vez duplica el hueco superior.

## Estrategia de tests

- `MarkupTopBarInvariantsTest`: `topBarLayoutFor(599) == COMPACT`, `topBarLayoutFor(600) == EXPANDED`;
  el fuente de `MarkupEditorTopBar.kt` no usa `theme.gutterBackground`, `theme.lineNumber`,
  `theme.comment`, `theme.activeLineBackground` ni `.sp`; conserva todos los `testTag` de la barra;
  `MarkupEditorApp.kt` llama a `MarkupEditorTopBar(` y no contiene el `TopAppBar(` inline.
- `:tema:test`, `:editor-markup` compile y pruebas dirigidas.
- Invariantes y pruebas dirigidas de `:app` por el movimiento de `SettingsSearchBar`.
- En dispositivo: `MarkupEditorActivity` y pestaña del editor en `NoteEditorTabsHost`; claro/oscuro;
  compacto (360-412 dp) y expandido (tablet/PC/vertical); búsqueda, modo, deshacer/rehacer, guardar y más.
