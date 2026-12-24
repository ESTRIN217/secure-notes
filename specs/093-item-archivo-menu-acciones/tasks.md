# Tareas 093 — «Menú de archivo» en la lista del Editor Markup y eliminación del ítem del FAB

- [x] **T1. Pruebas primero.** RF-1041, RF-1042
  - Hecho cuando: `MainFabActionsTest` deja de afirmar `markupEditor` y el invariante de
    `FilesPanel` exige el testTag del icono de menú en vez de `delete_file_`.
- [x] **T2. Eliminación del ítem del FAB.** RF-1041
  - Hecho cuando: el bloque `if (fabActions.markupEditor)` no existe en `MainListScreen.kt`, el
    campo `markupEditor` no existe en `MainContentView.kt` y el parámetro
    `onNavigateToMarkupEditor` se quitó de `MainListScreen` y de `Screen.kt`.
- [x] **T3. `SettingsSelectionRow` con `onLongClick`.** RF-1049
  - Hecho cuando: la pieza acepta `onLongClick: (() -> Unit)? = null` y lo usa solo cuando se
    pasa, manteniendo el comportamiento actual sin él.
- [x] **T4. Fila de archivo: icono de menú y longpress.** RF-1042, RF-1043, RF-1044
  - Hecho cuando: la fila usa `Icons.Default.MoreVert` (testTag `menu_file_<name>`) en vez de
    `Icons.Default.DeleteOutline`, y pasa `onLongClick` a `SettingsSelectionRow`.
- [x] **T5. Sheet con Compartir, Borrar y Copia contenido.** RF-1045, RF-1046, RF-1047, RF-1048
  - Hecho cuando: el longpress o el icono de menú abren el `ModalBottomSheet`; Compartir escribe
    la instantánea con `ShareFile` y lanza el chooser; Borrar llama a `onDeleteFile`; Copia
    contenido copia `file.content` al portapapeles.
- [x] **T6. Strings y locales.** RNF-486
  - Hecho cuando: la clave `copy_file_content` existe en los locales del módulo `:editor-markup` (el
  módulo no tiene `values-en-rGB`, laguna preexistente).
- [x] **T7. Pruebas y compilación.** RF-1041…RF-1049, RNF-485…RNF-487
  - Hecho cuando: `MainFabActionsTest`, `FilesPanelInvariantsTest` y las pruebas dirigidas en
    verde; `:editor-markup:compileDebugKotlin` y `:app:compileDebugKotlin` sin errores.
- [x] **T8. Documentación y memoria.**
  - Hecho cuando: la spec 093 figura implementada y `MEMORY.md` recoge el cambio.
