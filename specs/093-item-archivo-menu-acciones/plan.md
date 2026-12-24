# Plan 093 — «Menú de archivo» en la lista del Editor Markup y eliminación del ítem del FAB

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/MainListScreen.kt` | Quita el ítem `fabActions.markupEditor` del menú del FAB y el parámetro `onNavigateToMarkupEditor`. | RF-1041 |
| `app/src/main/java/com/example/ui/Screen.kt` | Quita el cableado del parámetro `onNavigateToMarkupEditor`. | RF-1041 |
| `app/src/main/java/com/example/ui/MainContentView.kt` | Quita el campo `markupEditor` de `MainFabActions` y sus asignaciones. | RF-1041 |
| `app/src/test/java/com/example/MainFabActionsTest.kt` | Quita las aserciones de `markupEditor`. | RF-1041 |
| `tema/src/main/java/com/estrin217/tema/components/SettingsSelectionRow.kt` | Gana parámetro opcional `onLongClick`; cuando está presente, el clic largo se detecta sin perder el clic. | RF-1049 |
| `editor-markup/src/main/java/com/estrin217/editormarkup/ui/components/FilesPanel.kt` | Fila: icono de menú (`MoreVert`) en vez de papelera; longpress sobre la fila; `ModalBottomSheet` con Compartir, Borrar y Copia contenido; helpers de compartir y copiar. | RF-1042, RF-1043, RF-1044, RF-1045, RF-1046, RF-1047, RF-1048 |
| `editor-markup/src/main/res/values*/strings.xml` (9 locales) | Nueva clave para «Copia contenido» (`copy_file_content`); el resto ya existe (`share_script`, `delete`, `more_options`). | RNF-486 |
| `editor-markup/src/test/java/com/estrin217/editormarkup/FilesPanelInvariantsTest.kt` | El invariante pasa de exigir `delete_file_` a exigir el nuevo testTag del icono de menú. | RF-1042 |

- El ítem del FAB se elimina como bloque `if (fabActions.markupEditor) { ... }`; el resto de los
  ítems del FAB no cambia.
- `SettingsSelectionRow` conserva su comportamiento actual (`selectable` con rol radio) cuando no
  se pasa `onLongClick`; con `onLongClick` se añade detección de pulsación larga manteniendo el
  clic.
- La fila de archivo pasa `onLongClick = { abrir el sheet del archivo }` a `SettingsSelectionRow`
  y su icono de menú llama lo mismo; el toque sobre la fila sigue llamando a `onSelect`.
- El sheet se compone en `FilesPanel` (compartida): guarda el `CodeFile` objetivo en estado
  (`var sheetFile by remember { mutableStateOf<CodeFile?>(null) }`) y se muestra cuando no es null.
- «Compartir» usa `ShareFile.escribirInstantanea` con `file.name` y `file.content`, luego
  `ShareFile.intentParaCompartir` y `startActivity` con chooser (mismo patrón que
  `compartirArchivo` de `MarkupEditorApp`); los fallos se registran con `Log.e` y no tumban.
- «Copia contenido» usa `LocalClipboard` y `ClipData.newPlainText`; el texto es `file.content`.
- «Borrar» llama a `onDeleteFile(file)` y el sheet se cierra.
- Verificación: `MainFabActionsTest`, `FilesPanelInvariantsTest`, pruebas dirigidas y
  `:editor-markup:compileDebugKotlin` / `:app:compileDebugKotlin`.
