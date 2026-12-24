# Plan 088 — FilesPanel con los componentes compartidos

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../ui/components/FilesPanel.kt` | Sustituye buscador, cabecera y fila locales por piezas de `:tema/components` y limpia imports. | RF-1017…RF-1025 |
| `editor-markup/src/test/.../FilesPanelInvariantsTest.kt` | Invariante de fuentes de las piezas compartidas, ausencia de duplicados y `testTag`. | RNF-469 |
| `specs/088-filespanel-componentes-compartidos/` | Spec, plan y tareas. | — |

## Algoritmo

```
FilesPanel(files, selectedFileId, onSelectFile, onDeleteFile, modifier, onNewFile, onImportFile):
  searchQuery = rememberSaveable mutableStateOf("")
  filteredFiles = remember(files, searchQuery) { filterCodeFiles(files, searchQuery) }

  Column(modifier.fillMaxWidth):
    SettingsSearchBar(
      query = searchQuery,
      onQueryChange = { searchQuery = it },
      placeholder = files_filter_hint,
      clearContentDescription = cd_clear,
      modifier = padding(horizontal = 16, vertical = 6).testTag("file_filter_input")
    )
    si filteredFiles vacío:
      FilesEmptyState(...)  // sin cambios
    si no:
      LazyColumn(padding(horizontal = 16), spacedBy(2)):
        item(key = "files_header", contentType = "header"):
          SettingsSectionHeader(files_my_files(filteredFiles.size))
        itemsIndexed(filteredFiles, key = id, contentType = "file"):
          FileItemRow(...)

FileItemRow(file, shape, isSelected, onSelect, onDelete):
  sizeLabel = tamaño legible de file.sizeBytes o del contenido
  locationBadge = muestra / SAF / almacenamiento interno
  SettingsSelectionRow(
    title = file.name,
    subtitle = "<lenguaje> • <tamaño> • <origen>",
    icon = icono según file.language,
    selected = isSelected,
    onClick = onSelect,
    shape = shape,
    trailing = IconButton(onDelete, testTag delete_file_<nombre>, icono DeleteOutline en error),
    modifier = testTag("file_item_<nombre>")
  )
```

## Decisiones

- **`SettingsSearchBar` en vez de `FilesFilterField`.** Es la misma píldora de 50 dp sobre
  `surfaceContainerHigh` sin borde; se elimina el `OutlinedTextField` local y su botón de limpiar.
  Alternativa descartada: mantener el campo local ajustando solo colores.
- **`SettingsSectionHeader` en vez del `Text` manual.** Misma posición (12/16/8 dentro del padding
  horizontal de 16 de la lista), tipografía del tema y un solo origen.
- **`SettingsSelectionRow` en vez de la `Surface`/`Row` de archivo.** Reutiliza contenedor, color de
  selección, icono, título, subtítulo y acción final. El subtítulo unificado
  `lenguaje • tamaño • origen` elimina el `Row` de cuatro `Text` con colores por fragmento.
  Alternativa descartada: usar `supporting` con un `Row` propio, que conserva colores pero mantiene
  buena parte de la duplicidad.
- **El borrado sigue en `trailing`.** Conserva la acción independiente de la fila y el `testTag`;
  como `SettingsSelectionRow` solo pinta el check de selección cuando no hay `trailing`, la fila
  seleccionada se distingue por `secondaryContainer` y el título enfatizado.
- **`contentType` y clave en la cabecera.** Cumple la regla de listas de Compose sin cambiar el
  orden ni la agrupación existente.

## Estrategia de tests

- `FilesPanelInvariantsTest` (fuente sin comentarios):
  - `FilesPanel.kt` contiene `SettingsSearchBar(`, `SettingsSectionHeader(`,
    `SettingsSelectionRow(`, `groupedCardShape(`, `contentType`, y los `testTag`
    `file_filter_input`, `file_item_`, `delete_file_`, `files_empty_new_btn` y
    `files_empty_import_btn`.
  - No contiene `OutlinedTextField(`, `OutlinedTextFieldDefaults`, `fun FilesFilterField(`,
    `Surface(` ni `fontSize = 13.5`.
- `:editor-markup:testDebugUnitTest` (incluye `FilesListTest`), `:tema:testDebugUnitTest`,
  invariantes dirigidas de `:app` y compilación `independent`/`full`.
