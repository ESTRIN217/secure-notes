# Secure Notes — Agent Guide

## Build & Run

```bash
./gradlew assembleFullDebug            # debug full (also signs with release config)
./gradlew assembleIndependentDebug     # debug independent (sin :lib/NDK)
./gradlew assembleFullRelease          # release full (needs key.properties + $HOME/llama.cpp)
./gradlew assembleIndependentRelease   # release independent (needs key.properties)
./gradlew clean --no-configuration-cache  # if build acts stale (cache bug)
```

- Secrets Gradle Plugin configured to read `.env` (fallback `.env.example`), but **no secret is currently consumed** — `GEMINI_API_KEY` is a leftover; AI runs via Ollama or on-device llama.cpp, no API key.
- Release signing: copy `key.properties.template` → `key.properties`. Debug builds also sign with release config.
- **Flavors** (`flavorDimensions = "distribution"`): `full` (default, on-device AI + Google Drive) and `independent` (no `:lib`/llama.cpp, no Google Drive/auth). Same `applicationId` (`com.estrin217.securenotes`); `BuildConfig.HAS_ON_DEVICE_AI` / `HAS_GOOGLE_DRIVE` gate the UI. APK names include flavor + build type. `app/google-services.json` (real) is only needed for `full` and lives in `app/src/full/`; `independent` uses a placeholder in `app/src/independent/`.
- **Native AI (llama.cpp)**: uses a **vendored copy** of llama.cpp's official Android binding at the repo root (`lib/`, `com.arm.aichat.AiChat` facade), as Gradle module `:lib`. The copy **is** the source of truth. `:lib` is included in `settings.gradle.kts` only for `full` or flavor-agnostic tasks; independent-only tasks skip it so CI needs no NDK/CMake. `app/build.gradle.kts` declares it with `fullImplementation(project(":lib"))` behind `findProject(":lib")` guard.
  The llama.cpp **engine** (the huge source tree the binding compiles with `add_subdirectory`) is **not** in the repo: `lib/src/main/cpp/CMakeLists.txt` resolves it from `$HOME/llama.cpp` — the host this project is built on. On any other machine, the native build fails by design. CI builds and tests `:app` only in the `independent` flavor, so it does not need that engine.
  Native code compiles from source via `:lib`'s CMake during Gradle sync (no prebuilt `.so` in the repo). Build only supports `arm64-v8a`.
  - **El motor siempre queda fuera del repo; nunca se hace self-contained** (decisión firme del usuario, 2026-11-16). Ni como submódulo, ni copiado total o parcial, ni referenciado con ruta relativa, ni «solo lo necesario»: el binding Android (`lib/`) es lo único que se vendoriza. La build nativa fallando fuera del host del autor es el comportamiento correcto, no un defecto a corregir. No propongas meter el motor en el repo.

## Tests

```bash
./gradlew test                   # unit + Robolectric + Roborazzi
```

- **Unit tests**: `app/src/test/java/` — JUnit 6 (Jupiter) + Robolectric + Roborazzi. Jupiter corre en `useJUnitPlatform()`; los tests Android usan `@ExtendWith(RobolectricExtension::class)` del módulo `org.robolectric:junit-platform`. JUnit 4 solo sobrevive en el adaptador `JUnit4RuleExtension` de las reglas `TestRule` de Compose.
- **Screenshot tests** (Roborazzi) output to `app/src/test/screenshots/` and require `@GraphicsMode(GraphicsMode.Mode.NATIVE)` + `@Config(sdk = [37])` (sdk = targetSdk, not compileSdk).
- Room uses KSP — annotation processing changes require a clean build.
- No instrumented tests (`connectedCheck`) usable without a device/emulator.
- La tarea de pruebas **compila y ejecuta**: `:app:compileDebugUnitTestKotlin --rerun` → `BUILD SUCCESSFUL`
  (la nota que la daba por rota, por `PdfExporterTest` y `WidgetNotesTest`, era falsa: sus llamadas
  coinciden con las firmas reales). ⚠️ **Medición histórica (spec 032)**: en `linux/aarch64`
  `./gradlew test` daba **868 tests, 38 fallos, 0 errores, 0 omitidos**, todos
  `java.lang.AssertionError at DefaultNativeRuntimeLoader.java:212` (Robolectric 4.17 no tenía
  runtime nativo para esa arquitectura). Los antiguos «3 preexistentes» (`HtmlExportMediaTest`,
  `OnDeviceModelSourceTest`, la comparación `huggingface.co`) **ya pasan**. **La suite completa sí está
  verificada en verde, pero en un host `x86_64`** (codespace): la spec 002 cerró `./gradlew test` con
  **842 tests, 0 fallos y 0 omitidos**. **Estado actual (2026-11-30)**: con Robolectric 4.18.1 los
  tests aislados sí corren aquí; la suite completa aborta con SIGABRT en `GreetingScreenshotTest`
  (Roborazzi 1.80, `GraphicsMode.NATIVE`), como se detalla más abajo.
  **CI (`test.yml`) está en verde**: ejecuta `:app:testIndependentDebugUnitTest` junto con los tests de
  los módulos librería, sin NDK ni `google-services.json` real (flavor `independent`).
  Para trabajar aquí, vuelve a las
  **pruebas puras** (las que no dependen de Robolectric): sí corren aquí. Los dos únicos avisos del compilador
  en `src/test` son preexistentes y ajenos: `EquationScreenshotTest.kt:22` y `GreetingScreenshotTest.kt:22`
  (`createComposeRule` v1→v2).
- Robolectric 4.19-beta-1 (4.17/4.18.1 en su día) en **Java 25** necesita que las tareas `Test` reciban
  `--add-exports=java.base/jdk.internal.access=ALL-UNNAMED`; está configurado en `:app`,
  `:editor-markup` y `:visor-pdf`. Sin esto, falla en el arranque del entorno Android antes de entrar al test.
- **Robolectric 4.19-beta-1 + Roborazzi 1.80 (2026-12-01)**: el runtime nativo ya funciona en este host para
  tests aislados (`ExampleRobolectricTest` en verde), pero `GreetingScreenshotTest` (`GraphicsMode.NATIVE`)
  aborta el JVM con SIGABRT y la suite completa no termina en `aarch64`. Ni `--enable-native-access=ALL-UNNAMED`
  ni `forkEvery = 1` lo evitan (probados y revertidos). Aquí se verifican pruebas puras y tests dirigidos;
  la suite completa sigue siendo competencia de CI en x86_64.
- **Por eso, lo que se pueda decidir sin `Context` se decide en una función pura.** Si la alternativa necesita
  un `Context` (o `android`/`androidx`), la regla se queda **sin prueba**, y una regla sin prueba es una regla
  que nadie sabe si funciona. La decisión va a la pieza pura y el `Context` se queda en quien llama: es el
  motivo por el que `CrashStore` recibe una `File`, por el que la poda de pestañas vive en `OpenNoteTabs`
  (`isRemoteMediaSource`) y no en el lambda que necesita el `Context`, y por el que el rótulo de un vídeo web
  vive en `VideoUrlHelper` (`webVideoLabel`) y no dentro del `@Composable` (spec 023).

## Architecture

Single-app Android project (`:app` + library modules). MVVM with Jetpack Compose (MD3 Expresive), Room, `StateFlow`.

| Layer | Path | Key files |
|---|---|---|
| UI / Navigation | `com.example.ui` | `MainListScreen.kt`, `NoteEditorScreen.kt`, `AiChatScreen.kt`, `DrawingCanvasScreen.kt`, `SearchScreen.kt`, `LockScreen.kt` (media viewer vive en `:visor-media`: `com.estrin217.visormedia.ui.MediaViewerScreen`) |
| Settings UI | `com.example.ui.settings` | `SettingsApp.kt`, `SettingsComponents.kt`, `SettingsCategoryCatalog.kt`, `SettingsCategoryDetail.kt`, `SettingsDestination.kt`, `SettingsLauncher.kt`, `SettingsSearchIndex.kt`, `SettingsScreen.kt`, `PrivacySettingsScreen.kt`, `BackupRestoreScreen.kt`, `AiSettingsScreen.kt`, `StorageManagerScreen.kt`, `AboutScreen.kt`, `LegalInfoScreen.kt`, `LicensesScreen.kt`, `ChangelogSheet.kt`, `LanguageOptions.kt`, `ThemePickerDialog.kt` |
| ViewModel | `com.example.ui.viewmodel` | `NotesViewModel.kt`, `ThemeViewModel.kt`, `BackupViewModel.kt`, `UpdaterViewModel.kt`, `AiViewModel.kt`, `StorageViewModel.kt`, `ChatHistoryViewModel.kt` |
| Data (Room) | `com.example.data.local` | `NoteDatabase.kt`, `NoteDao.kt`, `TagDao.kt` |
| Model | `com.example.data.model` | `Note.kt` (incluye `Tag`), `DecryptedNote.kt`, `NoteContentBlock.kt`, `DataBlock.kt`, `UiState.kt`, `Attachment.kt`, `NavigationSection.kt` |
| Encryption | `com.example.data.security` | `CipherService.kt` (interface), `EncryptionServiceImpl.kt` (AES-256/GCM), `KeyDerivation.kt` (PBKDF2, 200K iterations) |
| AI | `com.example.data.ai` | `AIService.kt` (interface), `OllamaService.kt` (OkHttp, default `http://localhost:11434`), `OnDeviceService.kt` (wraps `LlamaCppEngine`, official llama.cpp `llama.android` binding), `OnDeviceModel.kt` (hardcoded `MODEL_CATALOG` + `filterForDevice`/`bestForDevice` + Hugging Face `sourceLabel`/`downloadUrl`/`sourcePageUrl`/`quantLabel`), `ModelDownloader.kt`, `DeviceInfo.kt`, `ToolRegistry.kt`, `MemoryManager.kt`, `tools/` (note tools for AI) |
| Sync | `com.example.data.sync` | `CloudSyncManager.kt` (interface), `GoogleDriveSyncService.kt` (OkHttp impl), `SyncWorker.kt` (WorkManager) |
| Preferences | `com.example.data` | `PreferencesRepository.kt` (interface), `SharedPreferencesRepository.kt` |
| Crash log | `com.example.crash` | `CrashReportText.kt`, `CrashIssueUrl.kt`, `CrashStore.kt` (**puros**, sin `android`), `CrashReporter.kt` (manejador de excepciones), `CrashNotifier.kt`; pantalla en `com.example.ui.crash.CrashReportScreen.kt` + `com.example.CrashReportActivity.kt` (**Activity propia**, fuera del Navigator) |
| Utils | `com.example.util` | `RichTextParser.kt`, `ExportUtils.kt`, `BiometricAuthManager.kt`, `OssLicenses.kt` (lee `assets/oss-licenses.json`), `export/` (Txt, Markdown, Pdf, Html, Json exporters) |
| Library `:editor-markup` | `com.estrin217.editormarkup` | `MarkupEditor.kt` (facade), `ui/MarkupEditorApp.kt`, `ui/MarkupEditorViewModel.kt`, `ui/components/` (VS Code-style tabs, welcome screen, search/replace, quick-symbol bar), `syntax/`, `formatter/`, `utils/FileStorageManager.kt` |
| Library `:visor-pdf` | `com.estrin217.pdfviewer` | `PdfViewerScreen.kt`, `PdfViewerViewModel.kt` |
| Library `:visor-media` | `com.estrin217.visormedia` | `MediaViewerScreen.kt`, `Media3VideoPlayer.kt` |
| Library `:tema` | `com.estrin217.tema` | `SyntaxColors.kt` (`SyntaxTheme` + `SyntaxThemes`), `AppTheme.kt` (`AppTheme` + `AppThemes`), `TerminalPalettes.kt` (esquemas de los temas Material de Terminal, con contraste AA), `TonalScheme.kt` (generador OKLCH), `Contrast.kt` (WCAG), `LocalAppTheme.kt`, `components/` (forma agrupada, tarjeta, cabecera de sección, insignia, shell de diálogo, campo y buscador del lenguaje de ajustes, compartidos por `:app` y `:editor-markup`). **Cero recursos**: los nombres visibles salen de `:app` con `ui/theme/ThemeLabels.kt` |
| Library `:markdown` | `com.estrin217.markdown` | `MarkdownEngine.kt`, `MarkdownText.kt` (motor GFM compartido por `:app` y `:editor-markup`), `LinkPolicy.kt`, `ImageSource.kt`, `LocalFileImageLoader.kt`. Existe como módulo porque la dependencia entre los dos va en un solo sentido (specs 017-019) |
| Rendimiento | `com.example.perf` | `DevicePerformanceProfile.kt` (`LocalPerformanceProfile`), `DisplayRefreshRate.kt` (`requestPeak`/`reapplyPeak`), `FrameMetricsMonitor.kt` (solo DEBUG) |

**Entrypoint**: `com.example.MainActivity` (package `com.example`, applicationId `com.estrin217.securenotes`).

El editor Markup es un módulo librería (`:editor-markup`, paquete `com.estrin217.editormarkup`, ~134 strings en 8 locales) invocado desde `com.example.MarkupEditorActivity` y desde la pestaña `OpenTab.TextFile` de `NoteEditorTabsHost` (`MarkupEditorApp(viewModel, topTabs)`). Su contenido vive en disco (`filesDir/code_files`, SAF opcional) y Room (`code_tools_db`, v2) solo guarda metadatos — el bump de versión usa arranque limpio (`fallbackToDestructiveMigration`).

## Key Conventions

### DI
- No DI framework. `ViewModelProvider.Factory` centralizadas en `ui/viewmodel/ViewModelFactories.kt` y compartidas por `MainActivity` y `SettingsActivity`.
- Dependencies (`NoteDatabase`, `CipherService`, `GoogleDriveSyncService`) created manually and injected through factory.
- `AiViewModel` created with `PreferencesRepository`, `OllamaService`, `AiModelHost`, `ModelDownloader`, `CipherService` y Room DAOs (`conversationDao`, `chatSessionDao`, `noteDao`, `memoryDao`) injected via factory.

### UI / State
- `StateFlow` + `collectAsStateWithLifecycle()` for reactive UI. No additional reactive libraries.
- El tema se obtiene con `rememberSharedThemeViewModel()` (instancia única del proceso en `SecureNotesApplication`); no crear `ThemeViewModel` por Activity o el cambio de tema en Ajustes no llega a las demás pantallas (spec 108, vigilado por `SharedThemeViewModelTest`).
- `UiState` uses small flat data classes (`SyncState`) plus enums (`SyncStage`) rather than sealed Loading/Success/Error.
- Screen navigation via `Navigator` class with `Screen` sealed hierarchy and `AnimatedContent` transitions.

### Conventions
- Functions ≤ 20 lines. Guard clauses over nested `if`/`else`. No nullable chains deeper than 2.
- No repository pattern (yet) — DAOs consumed directly by ViewModels.
- `object` singletons only for companion helpers (`KeyDerivation`, `RichTextParser`). No static access to dependencies.

### Error Handling
- Encryption: `Result<String>` return type from `CipherService`.
- Sync I/O: `Result<T>` from `SyncService` suspend functions.
- `Log.e()` at minimum in `catch` blocks — never silent swallowing.

## Editor Content Format

Editor is a Notion-style **block editor** (Notion-like). Note content is stored as a JSON list of `DataBlock` (`com.example.data.model.DataBlock`) with a `BlockType` enum: `TEXT`, `HEADING1-4`, `BULLET_LIST`, `NUMBERED_LIST`, `CHECKLIST_ITEM`, `QUOTE`, `CODE_BLOCK`, `CALLOUT`, `PAGE`, `PAGE_LINK`, `IMAGE`, `VIDEO`, `AUDIO`, `DRAWING`, `VOICE`, `FILE`, `BOOKMARK`, `TABLE`, `HORIZONTAL_RULE`, `COLLAPSIBLE`. Tables use `TableData` (headers/rows/weights, serialized to JSON in `meta`).

Each block's rich-text body still uses legacy HTML-like tags parsed by `RichTextParser`/`HtmlTagParser`:

| Tag | Effect |
|---|---|
| `<b>`, `<i>`, `<u>`, `<s>` | bold, italic, underline, strikethrough |
| `<color=#RRGGBB>`, `<bg=#RRGGBB>` | text / background color |
| `<url=URL>` | clickable link |
| `<h1>`–`<h3>`, `<normal>` | heading / normal size |
| `<sub>`, `<sup>` | subscript, superscript |
| `<font=family>`, `<size=N>` | font family / size in sp |
| `<item>`, `<ol>`/`<ul>`/`<li>` | checklist / lists |
| `<img>`, `<video>`, `<audio>`, `<hr>`, `<details>` | media / rules / collapsibles |

Markdown syntax also supported: `**bold**`, `*italic*`, `` `code` ``, `~~strikethrough~~`, `[text](url)`, `# headings`, `> quote`, `- [ ]` checklists.

Legacy flat-content notes are migrated to blocks via `DataBlock.migrateLegacyContent` — keep `fromLegacyHtml`/legacy regex handling working when changing `DataBlock`.

## Gotchas

- **Room**: `.fallbackToDestructiveMigration()` — schema changes destroy data silently.
- **Configuration cache**: `org.gradle.configuration-cache=true` in `gradle.properties`. Invalidate with `--no-configuration-cache` if build acts stale.
- **Kotlin**: `kotlin.incremental=true` (y `ksp.incremental=true`) en `gradle.properties` desde 2026-11-18: recompila solo lo cambiado, no todos los ficheros de `:app` (2m39s por edición con incremental apagado). Si KSP/Room deja código generado obsoleto tras cambiar el esquema, haz `clean` puntual; **no** vuelvas a desactivar el incremental. `systemProp.TMPDIR` apunta a `/tmp/opencode` (el valor antiguo, `com.nullij.androidcodestudio`, no existe en este dispositivo).
- **Robolectric**: Unit tests use `@Config(sdk = [37])` (targetSdk). Screenshot tests require `@GraphicsMode(GraphicsMode.Mode.NATIVE)`.
- **llama.android binding semantics** (`com.arm.aichat.internal.InferenceEngineImpl`):
  - Singleton JNI engine. `setSystemPrompt()` is allowed **once per model load** and clears KV cache + chat history.
  - Conversation context accumulates across requests sharing the same system prompt — there is no public
    per-request reset without reloading the model (weights re-read from disk).
  - `LlamaCppEngine` handles isolation: reloads on system-prompt change or non-`ModelReady` state; fast path otherwise.
  - **Never call `destroy()`** — its companion caches the singleton, so destroying poisons it for the rest of the process.
    `unload()`/`cleanUp()` is the only safe teardown.
  - Context size (8192) and sampling temp (0.3) are hardcoded upstream; sampling params in `AiRequest` are ignored.
  - **`LLAMA_CPP_CONTEXT_TOKENS = 8192`** (`ui/chat/ContextUsage.kt`) is the denominator of the chat context ring and detail card (specs 034/037, RF-253) and must stay hardcoded: reading `context_length` from the GGUF would lie about what the engine actually allocates (models advertise more). The GGUF `context_length` is still what the models panel shows for every row (spec 033, RF-241) — different thing; the **loaded** on-device row is the only exception: it shows both as `motor / modelo` (`8.19k / 32.77k`, RF-314), the engine half still read from this constant. If the upstream binding changes the context size, update the constant and spec 034/037; never derive it at runtime.
  - **El binding vendorizado en `lib/` lleva también el patch de spec 041** — `last_prompt_entry_position` (snapshot de `current_position` al entrar en `processUserPrompt`, **después** de `reset_short_term_states()`); reset del global a `-1` en `reset_short_term_states()`; export JNI `nativeLastPromptEntryPosition` (`-1` sin modelo/contexto) junto a los de 039; interfaz `InferenceEngine`/`LlamaCppEngine` gana `lastPromptEntryPosition()`; `OnDeviceService.currentPromptEntryPosition(): Int?` (`-1`/null = sin dato; Ollama null); Room: columna `promptCachedTokens` (MIGRATION_10_11, v10→v11). **`lib/` es la fuente de verdad**; el espejo externo `$HOME/llama.cpp` lleva el mismo patch (host de build, nunca commiteado).
  - **El binding vendorizado en `lib/` lleva el patch de spec 039** — globals `last_prompt_tokens`, `last_prompt_eval_us`, `generation_start_us`, `last_generation_us`, `generated_token_count`, `last_metrics_csv`; `finalize_metrics()` (CSV `"promptTokens,promptEvalNs,generatedTokens,generationNs"`, µs×1000); reset en `reset_short_term_states()`; llamada en STOP y EOG; tres exports en `ai_chat.cpp` + `InferenceEngineImpl`: `nativeNkvPosition`, `nativeLastRequestMetrics`, `nativeClearRequestMetrics` (nkvPosition, lastRequestMetrics, clearRequestMetrics en la interfaz Kotlin). `unload()` anula `g_context`/`g_model`. **`lib/` es la fuente de verdad**: los cambios del binding se hacen en ese árbol; `$HOME/llama.cpp` es solo el **motor** que parte la build del binding (`add_subdirectory($ENV{HOME}/llama.cpp build-llama)`), externo al repo a propósito. El stop position de línea 447 no aplica a las nuevas llamadas a `finalize_metrics()` (no dependen de él).
  - Known limitation (documented-only): `maxTokens` can overshoot by up to ~user-prompt-length tokens —
    stop position double-counts user tokens (`ai_chat.cpp:447`).
- **Secrets**: Secrets plugin reads `.env` (gitignored) with fallback to `.env.example`.
- **Crash log** (`com.example.crash`, spec 020) — reglas permanentes:
  - **Un `REASON_CRASH` del sistema no pisa el informe del manejador del mismo fallo** (spec 103): `ApplicationExitInfo` de un crash Java no conserva la traza; `SystemExitReports` conserva el informe pendiente si su última modificación está dentro de `TOLERANCIA_MISMO_FALLO_MS` (10 s). El manejador se instala en `SecureNotesApplication.attachBaseContext`, no en `onCreate`, para cubrir `ContentProvider` e inicialización temprana.
  - **La delegación va fuera de todo `try`.** El manejador se registra y **después** llama al manejador que
    hubiera; delegar dentro de un `try`, o en un `finally`, deja de delegar si falla la escritura. Y la
    escritura es `try/catch (Throwable)`, **no** `runCatching`: `OutOfMemoryError` no es `Exception`.
  - **`CrashStore` recibe la `File`, no un `Context`.** Es lo que hace que escribir/leer/consumir se prueben
    con `TemporaryFolder` **sin Robolectric**, que aquí no se ejecuta. Quien sabe de `filesDir` es
    `CrashReporter`. Los tres ficheros puros **no** pueden importar `android` ni `androidx.compose`.
  - **El aviso de dentro de la app es el canal que siempre funciona.** Sin `POST_NOTIFICATIONS`, `notify()`
    es un **no-op silencioso** en Android 13+: avisar y no avisar serían lo mismo. Por eso `anunciar`
    comprueba el permiso, y el canal se crea **antes** de notificar (`notify()` sobre un canal inexistente no
    suena, no rompe). **Nunca** se pide el permiso al arrancar.
  - **Se consume lo que se lleva el informe, no lo que se mira.** Copiar y cerrar **no** consumen; compartir,
    enviar y descartar **sí**; y «Ver informe» **no** consume, porque la pantalla lee el fichero al abrirse.
  - **El informe no lleva datos del usuario, así que la pantalla vive FUERA del flujo de bloqueo** y es una
    `Activity` propia: no toca `NoteDatabase` ni `NotesViewModel` por construcción.
  - El aviso de privacidad va **siempre**, sin mirar el informe: el mensaje de la excepción es el único campo
    que la app no controla, y mirar para decidir si hay que avisar es mirar justo lo que no se debe.
- **Pestañas del editor** (`OpenTab`, `OpenNoteTabs`, `NoteEditorTabsHost`) — reglas permanentes:
  - **Abrir algo en una pestaña obliga a mirar quién más mira esa pestaña.** La poda (`PruneMissingTabs` →
    `pruneMissing` → «¿existe el archivo?»), el rótulo (`tabTitle`) y el guardado se escribieron cuando una
    pestaña de medio solo podía apuntar a un **fichero local**. Una fuente que **no** es un fichero —una URL
    web— necesita regla propia en cada uno: en la poda va **antes** del disco (`isRemoteMediaSource`, pura) y el
    rótulo pregunta primero a la pieza compartida (`webVideoLabel`, pura). Spec 023.
  - **Una pestaña de medio con fuente web no se cierra por la poda**, y esa comprobación **no** hace red: se da
    por viva sin consultarla, porque la poda corre en cada cambio de pestañas o de notas. Los ficheros locales
    cuya ruta ya no está **sí** se siguen cerrando (RF-150, RNF-89, RNF-90).
  - El rótulo de una fuente web es el **identificador** del vídeo si es de YouTube —así las cuatro formas del
    enlace dan el mismo— y, si no, el último tramo de la ruta **sin consulta ni fragmento**: `v.mp4?token=…` →
    `v.mp4`. **Sin normalizar la caja**: el rótulo **enseña** la dirección; la caja solo se normaliza donde se
    **compara** (`isDirectVideoFileUrl`), nunca donde se **enseña** ni al extraer el identificador —
    `extractYouTubeId` **no** puede pasar a minúsculas: el id distingue caja y con él se arma la miniatura
    (`youTubeThumbnail`). `null` para lo local, que conserva la regla de siempre (RF-151).
- **La nota nueva vacía se descarta** (`ui/DraftEmptiness.kt`, spec 032) — reglas permanentes:
  - **«Vacía» es una pieza pura y nadie la reescribe.** `content.isNotBlank()` con `"[]"` —la serialización
    de la lista vacía— daba `true` para una nota nueva sin nada dentro, y por eso atrás insertaba una fila
    vacía y el guard preguntaba por nada. La regla vive en `isNoteEmpty` (título en blanco + sin adjuntos
    + sin bloques con contenido: tabla por celdas, dibujo por trazos, `HORIZONTAL_RULE` nunca, bloques con
    solo formato no, datos rotos pero con migas sí) y la consultan atrás, autoguardado, `ON_STOP` y el guard
    a través de `hasContentToSave()`.
  - **Borrar solo al salir, nunca a mitad de sesión.** El autoguardado y `ON_STOP` desisten de persistir la
    nota vacía; la fila que la sesión creó se borra **definitivo** (`noteDao.deleteNote`) al salir por atrás
    o con «Descartar», nunca antes (RNF-137, RNF-138). El id lo lleva `DraftWriteGate.createdRowId` (`0` para
    notas existentes y para escritura en vuelo).
  - **Lo que no se descarta:** las notas existentes vaciadas (`id > 0`, se persisten como hasta hoy) y las
    creadas a propósito fuera del borrador —/page, Markdown del editor, lista (imagen/import), «Nuevo
    dibujo»—. Y las notas históricas vacías en BD se dejan quietas.
- **La nota nueva (`noteId == 0`)** (`ui/DraftWrite.kt`, spec 027) — reglas permanentes:
  - **`noteId == 0` son dos hechos, no uno**: «no hay nota todavía» y «la nota es esta pero ya tiene fila». Quien
    escriba con `id = noteId` inserta **una nota por cada escritura** — fue el duplicado reportado— y quien deduzca
    «sin guardar» de `noteId == 0` preguntará por contenido que ya está en la base de datos. Las dos reglas están
    en `draftWriteId(noteId, estado)` e `isDraftUnsaved(noteId, estado, hayContenido)`, y el editor **no** las
    reescribe (lo vigila un invariante de fuentes).
  - **El editor recuerda el id que le devolvió su propia escritura** (`DraftWriteGate`, en `remember(noteId)`), no
    la barra de pestañas: promover la pestaña en cuanto hay fila recrearía el editor a mitad de uso y con ella se
    pierden el cursor y el historial de deshacer. El candado (`Mutex`) va **dentro** de la puerta y el id se lee
    **dentro** del candado: dos escrituras seguidas —adjuntar un fichero y pulsar atrás— leen las dos que no hay
    fila si se lee antes.
  - **Una escritura lanzada apaga el aviso de «descartar» en el acto**, no en el `LaunchedEffect`: el botón de
    atrás lee `hasUnsaved` en la línea siguiente, y un efecto llega un fotograma más tarde. Y el autoguardado
    decide con `draftWriteId(...) != 0`, no con `noteId != 0`: así lo que se escribe **después** de adjuntar algo a
    una nota nueva también se guarda.
  - **Atrás guarda y sale sin preguntar** (decidido en la spec 027): el aviso «¿guardar o descartar?» es de
    **cerrar la pestaña** del borrador con la ✕, que es donde perder el contenido sí es una pérdida.
- **Los ajustes de la copia de seguridad** (`data/backup/BackupSettings.kt`, spec 028) — reglas permanentes:
  - **La lista de ajustes que viajan está en un solo sitio.** `BACKUP_SETTINGS`: quien añade una preferencia a
    la copia añade **una línea** ahí y nadie más. Los **tres** que crean la copia —local que se comparte, Drive a
    mano y Drive automático— y los **dos** que la restauran pasan por la pieza, y ninguno escribe un
    `put(AppConstants.<CLAVE>_KEY, …)`. La lista estaba replicada en cinco sitios y por eso el tema elegido se
    quedó fuera de las cinco: no fue un descuido al añadir el tema, fue el precio de no tener un sitio único.
    Dos invariantes de fuentes lo vigilan (`BackupSettingsInvariantsTest`), porque volver a escribir la lista
    **no cambia ninguna salida** y ninguna prueba de comportamiento lo notaría.
  - **La copia es un formato aparte del de la copia de Android.** `backup_rules.xml` y
    `data_extraction_rules.xml` excluyen preferencias, base de datos y ficheros: la copia de la app es la única
    que restaura alguien, así que no hay una segunda red que la compense.
  - **Al copiar, el tema se resuelve; al restaurar, se valida.** Son dos mitades distintas y van en dos
    funciones. **Resolver** al copiar (con `resolveStoredTheme`, de la 025) es lo que hace que la copia describa
    la app **como se ve**: quien nunca abrió el selector tiene el interruptor antiguo apagado y ningún
    `theme_id`, y copiando el identificador en crudo su copia no llevaría tema — el caso al que esta spec vino.
    **Validar** al restaurar es lo otro: un tema que esta versión no tiene **no se escribe** y se conserva el
    que hay, y se pregunta al **catálogo** (`AppThemes.all.any`), no a `AppThemes.byId`, que cae al dinámico:
    `byId` sirve para pintar, y aquí lo que se quiere es saber si el tema existe.
  - **El tema restaurado se ve al abrir la app**, como el modo oscuro y el idioma que la copia ya restaura. Sin
    puente en caliente: `ThemeViewModel` se crea por `Activity`, así que hacerlo en vivo convertiría al tema en
    el único ajuste que se ve al instante mientras los otros trece no.
  - **Las dos adaptadoras de `SharedPreferences` son fontantería y se prueban con un doble escrito a mano**
    (`PrefsFalso`, sin Robolectric). La decisión —qué viaja y qué se aplica— vive en las dos funciones puras;
    donde un error de tipos se colaría sin que ninguna prueba de arriba lo notase es justo en las adaptadoras.
- **Archivos del editor y almacenamiento** (`StorageAnalyzer`, `MarkupEditor`, `FileImportExportHelper`) — reglas permanentes:
  - **El administrador de almacenamiento solo borra lo que no referencian ni las notas ni el índice de recientes
    del editor.** «Huérfano» sigue siendo «no referenciado»; lo único que cambia es **qué** cuenta como
    referenciado, y los recientes se leen por la fachada del editor (`MarkupEditor.recentLocalFilePaths`), nunca
    abriendo `AppDatabase` desde `:app`. Quien añada otro módulo que guarde archivos propios en `filesDir`
    hereda la obligación de sumar su índice aquí (spec 024).
  - **`filesDir/code_files` cae en `OTHER`, y `OTHER` sí entra en las categorías borrables**: cualquier archivo
    nuevo que se deje en `filesDir` sin referenciarlo desde una nota **ni** desde su índice se ofrece para
    borrado —también desde la limpieza automática— así que un fichero nuevo necesita su índice o no dura.
  - **Quien consulte el índice del editor comprueba antes que la base existe** (`AppDatabase.databaseExists`):
    abrir Room **crea** el fichero, y un escaneo de almacenamiento no debe estrenar datos (RF-152, RNF-94).
  - **Toda URI del almacenamiento compartido que el editor reciba se persiste antes de leerla**, dentro de los
    propios lectores (`readExternalFile`/`readExternalFolder`) y no en cada llamante: así el selector del sistema
    y el `Intent` de otra app quedan cubiertos de una vez. Permiso de **lectura y escritura** con caída a lectura;
    si no se concede, se registra sin datos y la importación sigue. Solo `content://` (decisión **pura** en
    `PersistablePermission`), porque una ruta local no tiene permiso que persistir (RF-155…RF-158).
- **Compose BOM 2026.11.01**: `BasicTextField(value, onValueChange)`, `PasswordVisualTransformation`
  y `VisualTransformation`/`OffsetMapping` están deprecados. La migración real es a `TextFieldState`,
  `SecureTextField` y `OutputTransformation`, pero toca 17 ficheros (casi todo el editor de bloques,
  con selección y resaltado propios) y no se ha hecho: esos ficheros llevan `@file:Suppress("DEPRECATION")`
  con la razón. **No añadir campos nuevos con la API legacy**; al migrar, quitar el suppress del fichero.
  Sí se corrigieron lo simple: `GoogleIdTokenCredential.id` → `email` (con caída a `uniqueId`) y
  `createComposeRule` v2 en los screenshot tests. Después de esto, cero avisos de Kotlin en el build.
  Queda un aviso de Gradle por `android.enableResourceOptimizations=false` fijado en la config global
  del host (`/root/.gradle/gradle.properties`); se conserva por el bug histórico de aapt2.
- **MD3 Expressive opt-ins** (material3 `1.5.0`):
  - `LoadingIndicator` requires `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` — `@ExperimentalMaterial3Api` alone is NOT enough.
  - Its signature is `LoadingIndicator(modifier, color, polygons)` — there is **no `strokeWidth` param** (that is `CircularProgressIndicator`'s).
  - `LinearWavyProgressIndicator(progress = { f }, modifier = …)` works for determinate download progress.
  - `Surface(onClick = …)` and `ElevatedCard`/`CardDefaults.elevatedCardColors()` are `ExperimentalMaterial3Api`.
- **AAPT2 rejects raw apostrophes** in `strings.xml` with `Invalid unicode escape sequence`. Always write `\'`
  (e.g. `l\'application`). This fails at `mergeDebugResources`, i.e. *after* Kotlin compiles cleanly — don't
  assume a green `compileDebugKotlin` means the resources are valid.
- **New string keys must be added to all 9 locales** at once — a missing translation is not a build error, it
  just falls back to `values/` at runtime.
- **Localizations**: `values/` (en), `values-es-rVE/` (es-VE), `values-pt-rBR/` (pt-BR), `values-fr/` (fr), `values-it/` (it), `values-en-rGB/`, `values-es-rES/`, `values-pt-rPT/`, `values-b+es+419/`.
- `compileSdk 37.2` (`release(37) { minorApiLevel = 2 }` en los 7 módulos), `targetSdk = 37`, `minSdk = 28`.
- Gradle 9.9.3, AGP 9.5.1, Kotlin 2.4.21.

## Temas (`:tema`, spec 025) — reglas permanentes
- **Un catálogo que comparten dos módulos va en un módulo propio**, no en la carpeta `theme/` de `:app`: la
  dependencia va en **un solo sentido** (`:app` → `:editor-markup` → `:tema`), así que un catálogo en `:app`
  dejaría al editor sin él. Precedente: `:markdown` (spec 019).
- **Un `CompositionLocal` lleva el dato, no lo derivado.** `LocalAppTheme` lleva el `AppTheme` entero porque el
  editor y el bloque de nota derivan cosas distintas de él; llevar una sola paleta ya derivada obligaría a
  elegir una y perder la otra. Añadir una tercera superficie que pinte con el tema no obliga a tocar las otras.
- **El tema `dynamic` no tiene paleta propia y sus dos caídas son distintas a propósito**: el editor cae a
  `SyntaxThemes.VSCodeDark` y el bloque de nota a `SyntaxThemes.Standard`. Es lo que mantiene el aspecto de quien
  ya usaba la app (RF-164, HU-4): si el dinámico trajera paleta, el editor cambiaría de color al instalar.
- **El tono de Material 3 es un `L*` de CIELAB, no OKLab L.** Tomarlos por la misma escala dejó las superficies
  oscuras en `#000101` en vez de `#121316`. La traducción está en `ligereza(tone)` de `TonalScheme.kt`; con el
  error, **todos los tonos bajos** salen casi negros.
- **Un acento tiene que cumplir dos contrastes**, no uno: 3:1 contra la superficie (es color, no texto) y 4.5:1 con
  `onPrimary`/`onSecondary`/`onTertiary`, que en claro es blanco. Un azul claro a tono 40 se ve bien sobre el
  blanco y el blanco encima queda justo.
- **`ColorScheme` tiene tres constructores y tres `copy`** por compatibilidad con las paletas que Material fue
  añadiendo. Pasar los **48** roles con nombre es lo único no ambiguo, y es la única forma de que no queden
  morados de la línea base sin pintar. Sus cachés de colores de botón en `null` son seguros: `ButtonDefaults`
  comprueba el caso sin valor y lo calcula.
- **Los nombres visibles de los temas están en `:app`**, en `ui/theme/ThemeLabels.kt`, no en el catálogo: son
  palabras de la interfaz, y `:tema` no tiene ni un recurso.
- **Un tema fijo tiene un solo esquema; `default` es adaptativo y `dynamic` el único sin colores propios** (spec 101; spec 111): `AppTheme` admite tres formas validadas en el constructor: fija (`isDark` + `scheme` + `syntax`), adaptativa (`isDark` nulo + `scheme` claro + `darkScheme` oscuro + `syntax`, solo `default`) y dinámica (`isDynamic`, todo nulo). `AppThemes.schemeFor(theme, dark)` elige el lado según `dark` para la adaptativa e ignora `dark` en las fijas. `AppTheme.resolvedIsDark(...)` deja seguir `DarkModeOption`/sistema a todo tema con `followsSystem` (`isDark == null`): `default` y `dynamic`. No dar dos esquemas a ningún otro tema fijo ni dejar de validar las tres formas.
- **`dynamic` solo existe desde Android 12 (API 31)** (spec 111): `supportsDynamicColors(sdkInt)` (puro) decide; `visibleThemes()` lo oculta del selector y `resolveStoredTheme(..., dynamicColorSupported)`/`usableTheme()` lo resuelven a `default` en dispositivos no compatibles. Repositorio, fábrica de `ThemeViewModel`, respaldo y cualquier lector de preferencias deben pasar la disponibilidad; no guardar `dynamic` como tema efectivo en esos dispositivos.
- **Para un `isDark` de UI derivado, usa `currentThemeIsDark()`**, que respeta el `isDark` de un tema fijo y, en el adaptativo/dinámico, la superficie de la esquema que el tema material ya puso; no mezcles `isSystemInDarkTheme()`.
- **Fondos puros solo en `black_amoled` (`#000000`) y `light` (`#FFFFFF`)**; los demás temas de Terminal conservan el fondo de su familia en `TerminalPalettes.kt`. Allí se copian solo los roles Material de Terminal (no sus paletas de terminal de 16 colores) y se ajusta únicamente lo que no llega a WCAG AA, con las pruebas de contraste como límite.
- **La fila «Modo oscuro» de Ajustes se muestra con `default` y `dynamic`** (`appTheme.followsSystem`); para un tema fijo no tiene efecto. El selector de temas es una lista desplazable; cada vista previa usa `surface`/`onSurface`/`primary`/`secondary` del esquema real de cada tema (`ThemePickerDialog`), con el lado que corresponde al modo activo para `default`.
- **Una paleta que cambia de módulo no cambia de valor**: `ThemeCatalogPalettesTest` escribe los 22 colores de las
  cuatro paletas históricas del editor. El campo `name` se eliminó cuando el editor perdió su selector, porque los nombres
  salen de `strings.xml` y dejarlo era código muerto.

## Memoria 
- Al empezar, lee `MEMORY.md` para conocer el estado del proyecto y las decisiones 
tomadas. 
- Al terminar una tarea, actualízalo: estado actual, decisiones importantes (con su 
porqué), aprendizajes/errores a evitar y próximos pasos.
- Mantenlo en este formato y breve (máximo ~50 líneas): resume o elimina lo que ya no 
aporte.

```markdown
# MEMORY.md — Nombre del proyecto
Memoria del proyecto entre sesiones. Máximo ~50 líneas: resume o elimina lo que ya no aporte.
## Estado actual
-
## Decisiones (y por qué)
-
## Aprendizajes y errores a evitar
-
## Próximos pasos
-
```

- Si algo se convierte en una regla permanente, propón moverlo a `AGENTS.md` en lugar de 
dejarlo en la memoria. 
- No guardes nunca datos sensibles (claves, tokens, datos personales). 

## Rendimiento (reglas permanentes)
- **El motor de IA solo se materializa a través de `AiModelHost`** (`data/ai/AiModelHost.kt`,
  propiedad de `SecureNotesApplication`). Prohibido instanciar `LlamaCppEngine` /
  `OnDeviceService` en otro sitio: el host crea el grafo en el primer `acquire()` y solo
  lee los pesos en `ensureReady()`. `AiViewModel` no debe volver a llamar a `loadModel()` en su
  `init` (eso fue el bug de arranque eager que se eliminó).
- Puntos de entrada del modelo: `onAiSurfaceOpened()` / `onAiSurfaceClosed()` (los llama
  `Screen.render` vía `AiSurfaceLifecycle`) y `ensureOnDeviceReady()` desde `execute` /
  `executeInPlace`. Descarga: `releaseAll()` en background, `onCleared`, "Unload" manual.
- `onAppBackgrounded()` usa rebote de 1,5 s + `SecureNotesApplication.hasVisibleActivity()`:
  una rotación pasa por `onStop` y NO debe tirar los pesos.
- **Tasa de refresco**: pedir siempre con `perf/DisplayRefreshRate.requestPeak(activity)` en
  `onCreate` y `reapplyPeak` en `onStart`. La hora de pantalla no se comparte entre Activities.
- **Decisiones de rendering según hardware**: leer `LocalPerformanceProfile.current` ( CompositionLocal
  `static`, `perf/DevicePerformanceProfile.kt`). No llamar a `ActivityManager`/`DisplayManager`
  dentro de un `@Composable`.
- **Cero allocations en la fase de dibujo**: reutilizar `Path`/`Stroke`/`Paint` con
  `ui/drawing/StrokeGeometryCache.kt`; no escribir estado dentro del lambda de `Canvas`
  (medir con `onSizeChanged`); no crear `SimpleDateFormat` en composición
  (`util/CachedDateFormatters`).
- **Listas**: toda `LazyColumn`/`LazyRow`/grid de notas lleva `key` estable **y** `contentType`;
  sin `key`, Compose reutiliza posiciones y el scroll reordena mal.
  - Única **excepción consciente** a esa regla: la fila de fichas de adjuntos del chat
    (`FloatingChatInputField.kt`) usa `chipKey(index, name)` —clave **posicional + nombre**— porque
    `FileAttachment` no tiene id estable y `removePendingAttachment` borra por índice; con dos adjuntos
    homónimos una clave por nombre lanzaría `IllegalArgumentException: Key was already used`. ⚠️ El
    mecanismo se suele decir al revés: **al cambiar la clave, Compose destruye y recompone el nodo, no lo
    reutiliza**; aquí no se pierde nada porque las fichas no tienen estado interno.
- **I/O**: nunca en el hilo principal: lecturas/escrituras en `Dispatchers.IO`, rasterizado de
  bitmaps en `Dispatchers.Default`. Estado derivado del disco → `StateFlow` en el ViewModel, no
  lectura directa desde la composición.
- **Imágenes**: el `ImageLoader` singleton (`SecureNotesApplication`) fija tamaño de caché de
  memoria/disco y `Precision` según el perfil; no crear `ImageLoader` por pantalla.
  Si se le pasa una factory `diskCache` a Coil, `.directory(...)` es **obligatorio**
  (`DiskCache.Builder.build()` hace `checkNotNull(directory)` y Coil solo aplica su directorio
  por defecto si NO le pasas factory). Como la caché se resuelve en un `Lazy`, el fallo sale en
  la primera petición: **no hay crash, las imágenes simplemente no cargan**.
- Jank: `perf/FrameMetricsMonitor` solo registra en DEBUG; para overdraw usar
  `adb shell setprop debug.hwui.overdraw show` + GPU Profiler.
- **Markdown (cinco superficies, no solo el chat)**: el motor vive en el módulo **`:markdown`**
  (`MarkdownEngine.kt` + `MarkdownText.kt`), no en `:app`, porque lo necesitan `:app` y `:editor-markup` y entre
  ellos la dependencia va **en un solo sentido**. Se construye **una vez por pantalla** y se reparte con
  `CompositionLocal` (`ProvidesMarkdownEngine`, **por encima** de la `LazyColumn`, nunca dentro de cada elemento).
  Las cinco superficies: chat, texto legal, changelog, pantalla de actualización y **vista previa del editor de
  código**. El `TextView` **no** lleva `movementMethod` ni texto seleccionable: es lo que deja el menú de pulsación
  larga y el deslizamiento en la burbuja y lo que impide que el motor abra enlaces por su cuenta. Quien abre un
  enlace devuelve `true` solo si abre de verdad y solo si es web (`isWebLink`, tras `direccionParaAbrir`, que quita
  la puntuación de la frase y **conserva** los paréntesis pareados). El `AndroidView` **no** va envuelto en un
  `key(texto.hashCode())`. El texto legal y las notas de una release se entregan **literales**; solo la burbuja
  adapta el markup heredado (specs 017, 018 y 019).
- **Las imágenes solo las pinta quien pide una ruta, y el cargador no tiene red.** `ProvidesMarkdownEngine` recibe
  `imagenesLocalesDe: String?` —la ruta del **archivo**—, **no** un cargador. Consecuencia: **ninguna** superficie de
  `:app` lo pasa, así que el chat no puede mostrar ninguna imagen (RNF-50), y **ninguna** puede darle un cargador de
  red aunque quiera. El único cargador (`LocalFileImageLoader`) decodifica con `BitmapFactory` y **no** usa Coil:
  por eso la regla del `ImageLoader` único de arriba no le aplica, porque no hay ningún `ImageLoader`. La ruta se
  normaliza **antes** de comparar contra la carpeta, así que `../fuera.png` se marca como bloqueada.
- **Ningún recorrido por código fuente busca en el texto completo**: primero quita comentarios, o acabará
  comprobando el KDoc que explica por qué algo **no** está.
- **Una dependencia `runtime` no llega al classpath de compilación.** Markwon venía así por
  `compose-markdown` (librería **retirada** en la 018) y hubo que declararlo aparte; **cero jars nuevos** era
  cierto y no se notó hasta que se intentó importar (spec 017).


## Limites
- ✅ Siempre: actualizar `MEMORY.md` al terminar cada tarea.

## Reglas 
- Lee `docs/constitution.md` y la spec activa (`specs/NNN-*/`) antes de tocar código.
