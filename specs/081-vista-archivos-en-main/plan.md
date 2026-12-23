# Plan 081 — Vista de Archivos en Main con barra flotante

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../ui/FilesList.kt` | Piezas puras `filterCodeFiles` y `uniqueCodeFileName`. | RF-955, RF-954, RNF-439 |
| `editor-markup/.../ui/NewFileTemplate.kt` | Contenido inicial de un archivo nuevo por lenguaje (extraído de `MarkupEditorViewModel.createNewFile`). | RF-949, RF-950 |
| `editor-markup/.../data/CodeFileStore.kt` | Fachada de almacén para listar, crear, borrar, abrir en sitio e importar copia. `ExternalFileOutcome`. | RF-945…954, RF-957, RNF-438 |
| `editor-markup/.../data/repository/CodeFileRepository.kt` | `allFilesOnce()` para calcular nombres únicos. | RF-954 |
| `editor-markup/.../MarkupEditor.kt` | `fileStore(context)` (única puerta de `:app` al almacén del editor). | RNF-436, RNF-437 |
| `editor-markup/.../ui/components/FilesPanel.kt` | Panel compartido: buscador, encabezado, filas, estado vacío. | RF-955, RF-958, RF-960, RNF-436 |
| `editor-markup/.../ui/components/FilesDrawerSheet.kt` | Contenedor modal que reenvía a `FilesPanel` y conserva Abrir/Nuevo de la cabecera. | RF-960 |
| `editor-markup/.../ui/MarkupEditorViewModel.kt` | `openFileById(id)`; `createNewFile` usa `NewFileTemplate`. | RF-956, RF-961 |
| `editor-markup/.../MarkupEditorActivity.kt` | `EXTRA_OPEN_FILE_ID`: abre un archivo concreto. | RF-961 |
| `app/.../ui/MainContentView.kt` | Piezas puras `MainContentView` y `mainFabActions(view, aiEnabled)`. | RF-941…944, RNF-439 |
| `app/.../ui/MainViewSwitcher.kt` | Píldora flotante Notas/Archivos, abajo y centrada. | RF-932…935, RF-939 |
| `app/.../ui/MainListScreen.kt` | Estado `contentView`, barra superior, FAB condicional, panel de archivos, diálogos de Nuevo/Borrar, selectores SAF. | RF-932…958 |
| `app/.../ui/Screen.kt` | `launchMarkupEditor(context, fileId)` y cableado `onOpenMarkupFile`. | RF-956, RF-961 |
| `app/src/main/res/values*/strings.xml` | 7 cadenas nuevas en los 9 locales. | RNF-440 |
| `editor-markup/src/main/res/values*/strings.xml` | 4 cadenas nuevas en los 8 locales. | RNF-440 |

## Funciones puras

- `filterCodeFiles(files: List<CodeFile>, query: String): List<CodeFile>` — recorta la consulta; vacía
  devuelve la lista tal cual; el resto filtra por `name` sin distinguir caja.
- `uniqueCodeFileName(name: String, existingNames: Set<String>): String` — si no colisiona devuelve `name`;
  si no, genera `"$base ($n)$ext"` con `n = 1, 2, …` hasta uno libre. Un punto inicial (`.env`) no cuenta
  como extensión (`base = ".env"`, `ext = ""`).
- `mainFabActions(view: MainContentView, aiEnabled: Boolean): MainFabActions` — tabla de visibilidad del FAB
  por vista.
- `NewFileTemplate.initialContent(language: SupportedLanguage): String` — plantillas ya existentes.

## Algoritmo de `mainFabActions`

```
NOTES:
  aiAssistant = aiEnabled; image = drawing = audio = text = markupEditor = importFile = floatingMode = true
  open = newFile = false
FILES:
  aiAssistant = aiEnabled; markupEditor = importFile = floatingMode = true
  open = newFile = true
  image = drawing = audio = text = false
```

## Interfaz de `:editor-markup` hacia `:app`

- `MarkupEditor.fileStore(context): CodeFileStore` — crea la base solo cuando se llama (al abrir la vista).
- `CodeFileStore.files: Flow<List<CodeFile>>`
- `suspend fun create(name, language): CodeFile`
- `suspend fun delete(file)`
- `suspend fun openInPlace(uri): ExternalFileOutcome`
- `suspend fun importCopy(uri): ExternalFileOutcome`
- `FilesPanel(files, selectedFileId, onSelectFile, onDeleteFile, modifier, onNewFile, onImportFile)`
- `NewFileDialog(onDismiss, onCreate)`
- `MarkupEditorActivity.EXTRA_OPEN_FILE_ID` (Long) y `MarkupEditorActivity.NO_FILE_ID = -1L`.

## Decisiones

- **Un solo `FilesPanel` para Main y la hoja del editor.** Alternativa descartada: copiar la lista en `:app`;
  violaría RNF-436 y las dos listas divergirían.
- **`CodeFileStore` separado del `MarkupEditorViewModel`.** El ViewModel del editor tiene efectos propios
  (auto-crear `script.sh` al borrar el último, abrir pestañas, seleccionar el último archivo) que no aplican a
  una lista de Main y que no deberían dispararse solo por mirar archivos. El ViewModel sigue siendo el dueño del
  editor.
- **Abrir = SAF en sitio; Importar = copia a `code_files`.** El repositorio escribe por `uriString` cuando existe
  (SAF) y crea fichero físico en `code_files` cuando no hay URI. Así «Abrir» conserva el vínculo al documento
  original y «Importar» se independiza de él.
- **La base del editor no se toca al arrancar Main.** El `CodeFileStore` solo se instancia cuando
  `contentView == FILES` (RNF-437).
- **Abrir un archivo concreto con un extra de `Intent`.** Alternativa descartada: usar la hoja `TextFile` de
  `NoteEditorTabsHost`; abriría una pestaña sintética dentro de un flujo pensado para notas y no es lo que se
  pidió.
- **El borrado en Main pide confirmación; en la hoja del editor se conserva el borrado inmediato de hoy**
  (RF-957).

## Estrategia de tests

- `:editor-markup` `FilesListTest` (JUnit 5): `filterCodeFiles` y `uniqueCodeFileName`.
- `:editor-markup` `NewFileTemplateTest`: plantillas no vacías por lenguaje.
- `:app` `MainFabActionsTest`: FAB en Notas y en Archivos, con `aiEnabled` verdadero y falso.
- `:app` `:app:compileIndependentDebugKotlin` y tests puros dirigidos con `./gradlew`.
- Verificación en dispositivo (no automatizable aquí): píldora, FAB, selector SAF, diálogo Nuevo, borrado,
  apertura en la Activity del editor.
