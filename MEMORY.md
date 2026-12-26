# MEMORY.md — secure-notes
Memoria del proyecto entre sesiones. Máximo ~50 líneas: resume o elimina lo que ya no aporte.

## Estado actual
- App Android (`:app`) + módulos `:tema`, `:editor-markup`, `:markdown`, `:visor-pdf`, `:visor-media` y `:lib` (binding llama.cpp); flavors `full` e `independent`.
- Spec 100 implementada y verificada en dispositivo (26-12-2026): jerarquía `parentId`/`sortOrder`, migración Room 12→13, reglas puras de subárbol y operaciones básicas de movimiento/papelera/duplicado; la purga definitiva con confirmación explícita sigue abierta.
- Spec 099 implementada: duplicados de UI migrados a las piezas de `:tema` — `ManageTagsDialog` → `SettingsDialogShell`; búsqueda de `FloatingNoteCard` → `SettingsSearchBar`; `ModelOptionRow`, filas del selector de instalador (con forma de grupo) y puntos de color → `SettingsSelectionRow`; campo de enlace de `PageBlockSheet` y campo LaTeX de `NoteEditorDialogs` → `SettingsTextField`; `MeetingField` y el puente de `PdfViewerScreen` → `rememberSyncedTextFieldState` (`:visor-pdf` depende de `:tema`).
- Specs 096–098: Privacidad/Seguridad, Backup/Restauración y `LockScreen` usan el lenguaje de ajustes compartido; el motor llama.cpp queda fuera del repo (solo se vendoriza el binding `lib/`).
- Editor de notas: se eliminó `InlineSearchBar` (y el modo `SEARCH` del toolbar); la lupa abre `SearchReplaceBar` de `:editor-markup` debajo del `TopAppBar`, con búsqueda literal sin mayúsculas/palabra completa y reemplazo funcional (uno/todos) sobre toda la nota (`NoteSearchReplace.kt`: texto, resumen/contenido de desplegables y celdas de tabla).

## Decisiones (y por qué)
- Spec 100 usa preorden iterativo y IDs estables `stableId` en `DataBlock`; `PAGE` reescribe referencias internas al duplicar y `PAGE_LINK` conserva referencias libres.
- Los componentes compartidos viven en `:tema` (o `:markdown`): la dependencia entre módulos va en un solo sentido (`:app` → `:editor-markup` → `:tema`; `:visor-pdf` → `:tema`).
- Un duplicado de UI se migra a la pieza compartida; quedan fuera (sin migrar): unificación de radios (G), patrón `padding(18,14)` (H), vocabulario local de ajustes (I) y bridges custom de `Editable*`/`WysiwygCodeBlock`.
- `SearchReplaceBar` recibe un `searchPlaceholder` opcional para que `:app` no muestre «Search in code…»; los `testTag` y la apertura animada se conservan. El reemplazo usa rangos con final exclusivo (convenio de `buildMatchRanges`).
- `SettingsSelectionRow` se usa con sus slots (`leading`, `supporting`, `trailing`); el `RadioButton` inline se elimina porque la fila se anuncia como radio con check cuando está seleccionada. El campo custom de `MeetingField` se conserva; solo cambia su lógica de estado.
- La lógica decidible sin `Context` va a una función pura con test JUnit; las reglas sin test tienden a romperse.

## Aprendizajes y errores a evitar
- Las invariantes de fuente leen el código sin comentarios ni textos (escáner lineal, no regex): un KDoc que explica por qué algo NO está no debe contar.
- Al migrar un campo a `SettingsTextField`, el label pasa de `{ Text(...) }` a `label = <string>`; al migrar a `SettingsSearchBar`, el placeholder y el `clearContentDescription` salen de strings existentes.
- Robolectric/Roborazzi aborta la suite completa en aarch64 (host de trabajo); aquí se verifican pruebas puras y suites dirigidas.
- El motor de IA solo se materializa a través de `AiModelHost`; nunca se instancia `LlamaCppEngine`/`OnDeviceService` fuera de él.
- `RichTextConverter.splitSegmentsAt` perdía los segmentos posteriores al corte y `replaceTextRange` perdía el estilo al reemplazar un tramo entero; corregidos al implementar el reemplazo (el texto nuevo hereda el estilo del primer tramo afectado).

## Próximos pasos
- Verificación visual en dispositivo de las pantallas tocadas cuando haya dispositivo.
- Mantener la suite completa (Robolectric/Roborazzi) en CI x86_64.
