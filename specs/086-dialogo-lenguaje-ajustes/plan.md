# Plan 086 — Diálogo de resaltado de sintaxis con el lenguaje de ajustes

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `tema/.../tema/components/SettingsSelectionRow.kt` | Fila de selección exclusiva compartida, movida de `:app`, con semántica de opción de radio. | RF-1001, RNF-459 |
| `app/.../ui/settings/SettingsComponents.kt` | Elimina la definición de `SettingsSelectionRow` y sus imports exclusivos. | RF-1001, RF-1002 |
| Usos de `SettingsSelectionRow` en `:app` (9 ficheros) | Importan la fila desde `com.estrin217.tema.components`. | RF-1002, RNF-459 |
| `editor-markup/.../ui/components/EditorDialogs.kt` | `LanguageSelectorDialog` pasa a `SettingsDialogShell` + `SettingsSearchBar` + `SettingsSelectionRow` agrupadas. | RF-1003…RF-1008 |
| `editor-markup/src/test/.../LanguageSelectorDialogInvariantsTest.kt` | Invariantes de fuentes del diálogo y de sus `testTag`. | RNF-460 |
| `specs/086-dialogo-lenguaje-ajustes/` | Spec, plan y tareas. | — |

## Algoritmo

```
LanguageSelectorDialog(currentLanguage, onDismiss, onSelectLanguage):
  searchQuery = remember mutableStateOf("")
  filtered = remember(searchQuery):
     si blank -> SupportedLanguage.entries
     si no -> filtra por displayName, fileExtension o extensions

  SettingsDialogShell(title = syntax_title, onDismiss):
    SettingsSearchBar(query = searchQuery, onQueryChange, placeholder = syntax_search_hint,
                      clearContentDescription = cd_clear,
                      modifier = testTag("search_language_input"))
    LazyColumn(height = 320dp, spacedBy(2dp)):
      itemsIndexed(filtered, key = lang.name, contentType = "language"):
        SettingsSelectionRow(
          title = lang.displayName,
          subtitle = ".ext ( extensiones )",
          selected = lang == currentLanguage,
          shape = groupedCardShape(index, filtered.size),
          onClick = { onSelectLanguage(lang); onDismiss() },
          modifier = testTag("lang_item_${lang.fileExtension}")
        )
    Row(End):
      TextButton(close) { Text(close) }
```

`SettingsSelectionRow` se mueve tal cual a `:tema/components`; `:app` solo cambia el import.

## Decisiones

- **Mover `SettingsSelectionRow` en vez de copiarla o simplificarla.** Es la pieza del lenguaje de
  ajustes para opciones exclusivas y ya tiene contrato de accesibilidad (`Role.RadioButton`),
  colores de selección y check; duplicarla en el editor rompería la spec 083. Solo se mueve la fila
  de selección porque es la que este diálogo necesita.
- **`SettingsDialogShell` en vez de `AlertDialog`.** Aporta la superficie de 28 dp, el título
  `titleLarge` y la consistencia con `NewFileDialog`; el cierre pasa al pie como en el resto de
  diálogos del editor.
- **`SettingsSearchBar` con `cd_clear`.** Reutiliza la píldora compartida (spec 083/084) y conserva
  el `testTag` de búsqueda; no se añaden cadenas.
- **Filas agrupadas con `groupedCardShape(index, total)` y clave estable.** Mantienen la forma
  agrupada al filtrar y cumplen la regla de listas de Compose (`key` + `contentType`).
- **Se mantiene el alto de 320 dp de la lista.** Evita cambiar el tamaño del diálogo y conserva el
  desplazamiento existente.

## Estrategia de tests

- `LanguageSelectorDialogInvariantsTest` (fuente sin comentarios):
  - El bloque de `LanguageSelectorDialog` contiene `SettingsDialogShell(`, `SettingsSearchBar(`,
    `SettingsSelectionRow(` y `groupedCardShape(`, y no `AlertDialog(` ni `OutlinedTextField(`.
  - Conserva `search_language_input` y `lang_item_`.
  - `SettingsSelectionRow.kt` existe en `:tema` y `SettingsComponents.kt` de `:app` ya no define
    `fun SettingsSelectionRow(`.
- `:tema:test`, `:editor-markup:testDebugUnitTest`, invariantes dirigidas de `:app`
  (`SettingsComponentsInvariantsTest`, `SheetsSettingsLanguageInvariantsTest`) y compilación
  `independent`/`full` según host.
