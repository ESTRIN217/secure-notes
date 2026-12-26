# Plan 099 — Migración de duplicados a los componentes compartidos
Estado: implementada

## Archivos y responsabilidades
- `app/src/main/java/com/example/ui/ManageTagsDialog.kt`: diálogo de gestión de etiquetas pasa a `SettingsDialogShell` (RF-99.1).
- `app/src/main/java/com/example/ui/floating/FloatingNoteCard.kt`: la búsqueda de la pestaña Recientes pasa a `SettingsSearchBar` (RF-99.2).
- `app/src/main/java/com/example/ui/settings/AiSettingsScreen.kt`: `ModelOptionRow` se reescribe con `SettingsSelectionRow` (RF-99.3).
- `app/src/main/java/com/example/ui/settings/UpdateOverviewScreen.kt`: las filas del selector de instalador usan `SettingsSelectionRow` (RF-99.3).
- `app/src/main/java/com/example/ui/EditableDrawingBlock.kt`: los puntos de color usan `SettingsSelectionRow` con `leading` = muestra de color (RF-99.3).
- `app/src/main/java/com/example/ui/PageBlockSheet.kt`: el campo de enlace pasa a `SettingsTextField` (RF-99.4).
- `app/src/main/java/com/example/ui/NoteEditorDialogs.kt`: el campo LaTeX pasa a `SettingsTextField` (RF-99.4).
- `app/src/main/java/com/example/ui/meeting/MeetingText.kt`: `MeetingField` usa `rememberSyncedTextFieldState`; el campo custom (overlay de placeholder, `textStyle`, `singleLine`) se conserva (RF-99.5).
- `visor-pdf/src/main/java/com/example/ui/PdfViewerScreen.kt`: el puente local `rememberSyncedPageState` se elimina y se usa `rememberSyncedTextFieldState` de `:tema` (RF-99.5).
- `visor-pdf/build.gradle.kts`: gana `implementation(project(":tema"))` (RNF-99.3).
- `app/src/test/java/com/example/SharedComponentsDuplicatesInvariantsTest.kt`: invariantes de fuente para cada migración (RNF-99.2).

## Algoritmo
1. **RF-99.1** (`ManageTagsDialog`): sustituir `Dialog` + `Surface(shape = RoundedCornerShape(28.dp), color = surfaceContainerLow)` + `Column(padding 24)` + `Row(título + IconButton(Close))` por `SettingsDialogShell(title, onDismiss, headerAction = { IconButton(Close) })`; el contenido (lista de `TagRow` con `groupedCardShape`, `Spacer(16.dp)`, botón OK con `align(Alignment.End)`) pasa a la lambda `content` de `ColumnScope`.
2. **RF-99.2** (`FloatingNoteCard.FloatingRecentNotesTab`): el `OutlinedTextField` con `leadingIcon` de búsqueda se sustituye por `SettingsSearchBar(query = searchQuery, onQueryChange = { searchQuery = it }, placeholder = stringResource(R.string.search_placeholder), clearContentDescription = stringResource(R.string.clear_search))`; el `searchState` manual deja de usarse porque `SettingsSearchBar` crea su estado interno con `rememberSyncedTextFieldState`.
3. **RF-99.3** (`ModelOptionRow`): reescrita con `SettingsSelectionRow(title = model.displayName, selected = isSelected, onClick = onSelect, shape = shape, supporting = { Column con el texto de RAM mínima, `CapabilityBadges`, y el texto de recomendación si `isRecommended` }, trailing = { check de descarga si `isDownloaded`; warning de RAM si `isRamRisk` })`; se elimina el `RadioButton` inline y el `Surface(onClick)` manual.
4. **RF-99.3** (`InstallerMethodSheet`): cada método con `SettingsSelectionRow(title = stringResource(installMethodLabel(method)), selected = method == current, onClick = { onSelect(method) }, shape = groupedCardShape(index, installMethods.size), supporting = { Text(stringResource(installMethodDescription(method))) })`; se conserva el título del sheet y las filas forman un grupo conectado (uniones a 6 dp entre filas adyacentes).
5. **RF-99.3** (puntos de color de `EditableDrawingBlock`): cada punto con `SettingsSelectionRow(title = label, selected = isSelected, onClick = { onColorSelected(entry.color) }, leading = { Box de 32.dp con `clip(CircleShape)`, `background(entry.color)` y el borde de selección })`.
6. **RF-99.4** (`PageBlockSheet` campo de enlace): se elimina `linkState = rememberSyncedTextFieldState(...)` y el `OutlinedTextField` con `shape = RoundedCornerShape(16.dp)` y colores manuales; se usa `SettingsTextField(value = linkInput, onValueChange = onLinkInputChange, label = stringResource(R.string.page_block_paste_link), placeholder = stringResource(R.string.page_block_link_hint))`.
7. **RF-99.4** (`NoteEditorDialogs` campo LaTeX): se elimina `latexState = rememberSyncedTextFieldState(...)` y el `OutlinedTextField` con `shape = RoundedCornerShape(16.dp)` y colores manuales; se usa `SettingsTextField(value = latex, onValueChange = onLatexChange, label = stringResource(id = R.string.label_equation_latex))`.
8. **RF-99.5** (`MeetingField`): `val state = rememberSyncedTextFieldState(value, onValueChange)` reemplaza al `rememberTextFieldState` + `LaunchedEffect(value)` + `LaunchedEffect(state)` con `snapshotFlow`; el `Box` con overlay de placeholder y the `BasicTextField` con `textStyle`/`singleLine` se conservan.
9. **RF-99.5** (`PdfViewerScreen`): se elimina la función local `rememberSyncedPageState` y sus imports de sincronización; los call sites usan `rememberSyncedTextFieldState` importado de `com.estrin217.tema.components`.

## Decisiones y alternativas
- **`SettingsSearchBar` en las búsquedas de las tarjetas flotantes**: adopta el diseño compartido (píldora, altura mínima 52 dp, icono de búsqueda, botón de limpiar) aunque cambie la apariencia de esos campos inline; alternativa descartada: mantener los `OutlinedTextField` manuales.
- **`InlineSearchBar` queda fuera del alcance**: el diseño de la barra inline de `FloatingEditorToolbar` es una fila única (icono + campo + contador + controles); migrarlo a `SettingsSearchBar` rompió el layout porque la píldora ocupa el ancho completo. El fichero queda fuera del spec.
- **`SettingsSelectionRow` para `ModelOptionRow`, el selector de instalador y los puntos de color**: se usan los slots `supporting` (RAM mínima, insignias de capacidades, texto de recomendación, descripción) y `trailing` (check de descarga, warning de RAM) y `leading` (muestra de color); se elimina el `RadioButton` inline porque la fila se anuncia como opción de radio con check cuando está seleccionada; la negrita condicional del nombre se pierde porque la fila compartida decide el estilo por `selected`.
- **`SettingsTextField` con label como `String`**: el label de `PageBlockSheet` y `NoteEditorDialogs` pasa de `{ Text(...) }` a `label = <string>`; alternativa descartada: construir el `Text` manual.
- **`MeetingField` conserva su campo custom**: solo cambia la lógica de estado; alternativa descartada: sustituir el campo por `SettingsTextField` (perdería `textStyle` configurable y el overlay de placeholder).
- **`:visor-pdf` depende de `:tema`**: necesario para reutilizar `rememberSyncedTextFieldState`; alternativa descartada: duplicar el puente (lo que este spec elimina).

## Estrategia de tests
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.SharedComponentsDuplicatesInvariantsTest"` para las invariantes de fuente.
- `./gradlew :app:compileIndependentDebugKotlin --rerun` y, de ser posible, `./gradlew :visor-pdf:compileDebugKotlin` para el módulo visor-pdf con la nueva dependencia.
- La suite completa Robolectric/Roborazzi sigue siendo competencia de CI en x86_64 (en este host aarch64 aborta).
