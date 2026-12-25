# MEMORY.md — secure-notes
Memoria del proyecto entre sesiones. Máximo ~50 líneas: resume o elimina lo que ya no aporte.

## Estado actual
- App Android (`:app`) + módulos `:tema`, `:editor-markup`, `:markdown`, `:visor-pdf`, `:visor-media` y `:lib` (binding llama.cpp); flavors `full` e `independent`.
- Spec 098 implementada: `LockScreen` usa `SettingsGroupedCard`, `SettingsBadge` y `SettingsSecureField`, con errores y límite de intentos en el `supportingText`; conserva `testTag` y flujo de biometría.
- Spec 097 implementada: `BackupRestoreScreen` usa `SettingsDialogShell`, `SettingsSecureField`, `SettingsActionRow` + `SettingsSelectionRow` para el intervalo; `DriveCloudSection` usa `ButtonGroup` para subir/restaurar y títulos con roles tipográficos; sin cadenas nuevas.
- Spec 096 implementada: la pantalla de Privacidad y Seguridad usa el lenguaje de ajustes compartido (`SettingsGroupedCard`, `SettingsSelectionRow`, `SettingsActionRow`, `SettingsDialogShell`, `SettingsSecureField` en `:tema/components`) y pide confirmación antes de quitar la protección; validaciones de contraseña puras en `PrivacyPasswordRules.kt` con `PrivacyPasswordRulesTest`.
- Spec 095 implementada: el diálogo More del editor añade «Usar con la IA» (`use_with_ai_btn`), que cierra More y abre `UseWithAiSheet` con dos opciones: guardar la nota como System Prompt del chat (con confirmación si ya había otro) o registrar la nota actual como formato de resumen de reuniones (etiqueta `Formato`, entrada en `MeetingFormatStore` y aviso de nota de formato). Lógica pura en `NoteInstructions.kt` y `MeetingFormatRegistration.kt`, probada en `UseWithAiTest`.
- Spec 094 implementada: el FAB de Notas gana «Lista de tareas» (`fab_task_list`, icono `Checklist`), que abre una nota nueva con un `CHECKLIST_ITEM` pendiente; el botón `+` (`BlockAddButton`) añade otro checklist solo en esa creación (`NoteCreationMode.TASK_LIST`).
- Spec 093 implementada: se elimina el ítem «Editor Markup» del FAB (y el campo `markupEditor` de `MainFabActions`) y en la lista de archivos del Editor Markup cada fila muestra icono de menú (`MoreVert`) en vez de papelera; el longpress sobre la fila o el icono abren un `ModalBottomSheet` con Compartir (instantánea `ShareFile`), Borrar (`onDeleteFile`) y Copia contenido (`file.content` al portapapeles). `SettingsSelectionRow` gana `onLongClick` opcional.
- Spec 092 implementada: «Compartir» en el editor envía el archivo como adjunto con `FileProvider` y una instantánea en `cacheDir/share/` con el contenido en memoria, sin `EXTRA_TEXT`.
- Spec 091 implementada: la transformación visual del editor se memoriza con el resaltado como clave para que `BasicTextField` repinte el resultado al llegar, sin esperar a un toque.
- Spec 090 implementada: la vista previa Markdown del editor aplica su `modifier` en la raíz y el modo mitad y mitad se reparte vertical en <600 dp (móvil) y horizontal desde 600 dp.
- Specs 083–089 completadas: el chrome del editor Markup (top bar, barra inferior, diálogos, FilesPanel y `SearchReplaceBar`) usa Material 3 Expressive y las piezas compartidas de `:tema/components` (`SettingsSearchBar`, `SettingsTextField`, `SettingsSelectionRow`, `SettingsBadge`, `SettingsSectionHeader`, `SettingsDialogShell`, `groupedCardShape`); `SearchReplaceBar` verificada en dispositivo (commit `27385ba`).
- CI en verde con `:app:testIndependentDebugUnitTest` en x86_64; en este host aarch64 Robolectric/Roborazzi aborta la suite completa con SIGABRT, así que aquí se ejecutan pruebas puras y suites dirigidas.
- El motor llama.cpp (`$HOME/llama.cpp`) queda fuera del repo por decisión firme; solo se vendoriza el binding `lib/`.
- Migración de campos Compose completada: `TextFieldState`/`OutlinedSecureTextField`/`OutputTransformation`; el editor Markup usa `EditorTextState` y ya no contiene `TextFieldValue`, `VisualTransformation` ni suppressions legacy.

## Decisiones (y por qué)
- `SettingsSecureField` vive en `:tema/components` y lo usan Privacidad y Seguridad, la restauración de copias y el desbloqueo (specs 096–098).
- El intervalo de copia automática se elige con fila de acción + diálogo de selección, no con desplegable (spec 097); `ButtonGroup` agrupa las acciones de nube igual que las locales.
- Quitar la protección pide confirmación con `SettingsDialogShell` (error + Cancelar/Quitar) porque la eliminación de credenciales no es reversible (spec 096).
- «Usar como instrucción de la IA para reuniones» registra la nota actual como formato (no crea una copia), porque las instrucciones de formato ya viven en notas (spec 080).
- El modo de lista de tareas es explícito (pestaña `OpenTab.Note.creationMode` + `Screen.NoteEditor`), no se infiere del contenido: las notas existentes con checklist conservan su `+` normal.
- Catálogos y piezas compartidas van en `:tema` (o `:markdown`) porque la dependencia es unidireccional `:app` → `:editor-markup` → `:tema`.
- El chrome del editor usa roles semánticos de `MaterialTheme`; la paleta de sintaxis se reserva al lienzo de código.
- La lógica decidible sin `Context` va a una función pura con test JUnit; las reglas sin test tienden a romperse.
- Cada cambio sigue una spec en `specs/NNN-*/` (spec, plan, tareas) y conserva los `testTag` existentes.
- Los ajustes compartidos por `:app` y el editor no se duplican: si falta una variante, se amplía la pieza de `:tema`.

## Aprendizajes y errores a evitar
- Las invariantes de fuentes deben quitar comentarios antes de buscar y usar coincidencias precisas (`.sp` también aparece en `.spacedBy`; `ButtonDefaults` en `IconButtonDefaults`).
- No añadir campos nuevos con `BasicTextField`/`VisualTransformation` legacy; las piezas compartidas encapsulan su `@file:Suppress("DEPRECATION")`.
- No tocar worktrees/ficheros no relacionados del usuario (p. ej. specs 056/057 sin seguimiento en git).
- Mantener este archivo en este formato y ≤50 líneas; las reglas permanentes van a `AGENTS.md`.
- No confundir `BasicTextField(state = ...)` con la API legacy `BasicTextField(value, onValueChange)`: solo la segunda mantiene `TextFieldValue`; el resaltado moderno usa `OutputTransformation`.
- El módulo `:editor-markup` tiene 8 locales (no `values-en-rGB`); una nueva clave de string va a los 8 que tiene.
- Para compartir un archivo desde el editor, escribir una instantánea en `cacheDir` y usar el `FileProvider` existente (`${context.packageName}.fileprovider`): cubre SAF, cambios sin guardar y no necesita manifiesto.
- `VisualTransformation` memorizada con `remember { }` sin clave no invalida `BasicTextField`: si el resaltado cambia con el mismo texto, hay que crear una instancia nueva keyed al resultado.
- Una pantalla con `modifier` pesado en un `Row`/`Column` debe aplicar ese `modifier` al contenedor raíz también cuando su estado no es nulo; si no, pierde el peso y ocupa todo.

## Próximos pasos
- Verificación visual en dispositivo de las pantallas tocadas en las specs recientes cuando haya dispositivo disponible.
- Mantener la suite completa (Robolectric/Roborazzi) en CI x86_64 y no intentar correrla entera en aarch64.
