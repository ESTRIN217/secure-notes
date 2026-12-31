# Arquitectura — Secure Notes

> Complementa `AGENTS.md` (mapa operativo de capas y ficheros) y `docs/GUIDELINES.md`
> (principios). Este documento explica el **flujo de datos**, las **decisiones de estado**
> y los **módulos**.

## 1. Vista general

```mermaid
flowchart TB
    subgraph UI["UI — Jetpack Compose (MD3 Expressive)"]
        NAV["Navigator + Screen (sellada)"]
        MAIN["MainListScreen"]
        EDIT["NoteEditorScreen + BlockEditor"]
        AI["AiChatScreen"]
    end
    SETTINGS["SettingsActivity (launchSettings)"]
    subgraph VM["ViewModels — StateFlow"]
        NVM["NotesViewModel (compartido)"]
        TVM["ThemeViewModel (compartido)"]
        BVM["BackupViewModel"]
        UVM["UpdaterViewModel"]
        AVM["AiViewModel"]
        SVM["StorageViewModel"]
        CVM["ChatHistoryViewModel"]
    end
    subgraph DATA["Datos"]
        DAO[("Room DAOs<br/>Note / Tag / Chat / Memory")]
        CIP["CipherService<br/>AES-256-GCM + PBKDF2"]
        DRIVE["GoogleDriveSyncService (solo full)<br/>(OkHttp, Drive REST v3)"]
        AIS["AIService<br/>OllamaService / OnDeviceService (solo full)"]
    end
    UI --> VM
    SETTINGS --> VM
    VM --> DAO
    VM --> CIP
    VM --> DRIVE
    VM --> AIS
```

Un solo módulo de app (`:app`) más módulos propios: `:visor-pdf` (PDF),
`:visor-media` (audio/vídeo, Media3), `:editor-markup` (editor Markup),
`:markdown` (motor GFM compartido por `:app` y `:editor-markup`), `:tema`
(catálogo de 14 temas, generador tonal OKLCH y componentes compartidos de UI y
cristal Haze) y `:lib` (binding `llama.android`, compilado desde fuente, solo
`arm64-v8a`; el motor llama.cpp vive fuera del repo, en `$HOME/llama.cpp`).

**Flavors** (`distribution`): `full` incluye Drive y el backend on-device
(`:lib`); `independent` los excluye y mantiene Ollama/LM Studio, backup local y
exportación. Ambos comparten `applicationId`, Room y formato de copia. Las piezas
que importan dependencias ausentes en `independent` viven en `app/src/full/` con
stubs en `app/src/independent/` (`AiModelHost`, `GgufModelMetadata`,
`DriveTokenRefresher`, `DriveCloudSection`); `BuildConfig.HAS_ON_DEVICE_AI` /
`HAS_GOOGLE_DRIVE` gaten el resto de la UI. `:lib` se incluye en
`settings.gradle.kts` solo para tareas `full` o sin flavor, para que CI no exija
NDK/CMake.

## 2. Flujo de datos

1. **Lista**: `NotesViewModel` expone `notesList: StateFlow`; `MainListScreen` la
   consume con `collectAsStateWithLifecycle()`. Búsqueda y filtros se aplican en el
   ViewModel, no en la UI. `MainActivity` y `SettingsActivity` comparten la misma
   instancia a través de `SecureNotesApplication` como `ViewModelStoreOwner`.
2. **Editor**: `NoteEditorScreen` mantiene `blocks: MutableList<DataBlock>` como estado
   local; `BlockEditor` es presentacional (controlado) y reporta cambios hacia arriba
   (`onBlocksChange`). El guardado persiste vía `NotesViewModel` → DAO → Room.
   Detalle del editor: `docs/EDITOR_DEV.md`.
3. **Cifrado**: al guardar una nota cifrada, el contenido (JSON de bloques) pasa por
   `CipherService` (salt + IV aleatorios por nota) antes de Room. Al leer, el
   descifrado ocurre solo con la sesión desbloqueada (contraseña en memoria).
4. **Sync** (solo flavor `full`; en `independent` queda la copia local): `BackupViewModel` →
   `GoogleDriveSyncService` (REST v3 sobre OkHttp, carpeta `appDataFolder`); `SyncWorker`
   (WorkManager) ejecuta la sincronía periódica. Los respaldos se cifran **antes** de transmitirse.
5. **IA**: `AiViewModel` delega en `AIService` según backend (Ollama/LM Studio en ambos
   flavors; on-device solo en `full`). `OnDeviceService` envuelve `LlamaCppEngine`
   (singleton JNI con aislamiento por recarga) y el motor se materializa de forma
   perezosa solo a través de `AiModelHost` (`SecureNotesApplication`); el historial
   vive en Room.
6. **Temas**: la preferencia se resuelve con `resolveStoredTheme(...,
   supportsDynamicColors)` (`dynamic` solo se ofrece desde API 31 y cae a `default`
   en dispositivos sin colores dinámicos). `ThemeViewModel` vive en el
   `ViewModelStore` de `SecureNotesApplication` y se comparte con
   `rememberSharedThemeViewModel()` en Main, Ajustes, editor Markup y CrashReport.
   `default` es adaptativo (esquema claro y oscuro propios según el modo);
   `dynamic` no tiene colores propios; los temas fijos usan un único esquema. El
   cristal Haze solo se activa cuando `AppTheme.glass != null`
   (`windows_11_fluent`); el resto de temas usa el fallback plano.

## 3. Decisiones de estado

* `StateFlow` + `collectAsStateWithLifecycle()` como único mecanismo reactivo.
* Estado de pantalla con clases dedicadas (`AuthState`, `ListState`, `SyncState`),
  no un sellado genérico.
* Sin repositorio (YAGNI): los ViewModels consumen DAOs directamente; interfaces solo
  donde hay sustitución real (`CipherService`, `PreferencesRepository`,
  `CloudSyncManager`, `AIService`).
* DI manual con factorías compartidas en `ui/viewmodel/ViewModelFactories.kt` (las usa también `SettingsActivity`); sin framework.
* Estado compartido en el proceso: `NotesViewModel` y `ThemeViewModel` se guardan en
  el `ViewModelStore` de `SecureNotesApplication` para que Main y Ajustes no
  dupliquen desbloqueo ni tema; el tema cambiado en Ajustes llega al instante al
  resto de pantallas (spec 108).
* Tema fijado en datos, no derivado de `isSystemInDarkTheme()`: un tema fijo ignora
  `DarkModeOption`, `default` y `dynamic` siguen `followsSystem`; para saber si la
  UI está en oscuro se usa `currentThemeIsDark()`.
* Navegación con jerarquía sellada `Screen` + `Navigator` y persistencia de ruta
  (`ScreenSaver`); pestañas de notas con `OpenNoteTabs` (LRU, máx 10).

## 4. Patrones aplicados

* **MVVM** estricto: Composables puros, lógica en ViewModels, datos en DAOs/servicios.
* **SOLID**: ver tabla en `docs/GUIDELINES.md` (§3) con las clases reales.
* **Fuente de verdad única** por dominio: `richTextJson` (editor), `oss-licenses.json`
  (licencias), `AppThemes.all` (`:tema`, catálogo de temas), `BACKUP_SETTINGS`
  (`BackupSettings`, ajustes que viajan en la copia), Room (persistencia).

## 5. Decisiones registradas (ADR)

* [ADR-0001](adr/0001-ia-local-sin-nube.md): IA local frente a APIs cloud.
* [ADR-0002](adr/0002-sin-repository-di-manual.md): sin repository, DI manual.
* [ADR-0003](adr/0003-licencias-centralizadas.md): licencias centralizadas en JSON.
* [ADR-0004](adr/0004-limites-de-constitucion.md): límites de constitución — registro del sistema sin contenido.

## 6. Límites conocidos

* Room está en versión 13 con migraciones reales registradas de la 4 a la 13;
  `.fallbackToDestructiveMigration(true)` sigue como última red para versiones sin
  migración. Todo cambio de esquema debe añadir su migración (ver
  `NoteDatabase.kt`), nunca confiar en el fallback.
* El binding `llama.android` impone semántica singleton (ver `GUIDELINES.md` §10):
  no se instancia fuera de `AiModelHost` y nunca se llama a `destroy()`.
* `:tema` no tiene recursos propios: los nombres visibles de los temas viven en
  `:app` (`ui/theme/ThemeLabels.kt`).
* El motor llama.cpp no se vendoriza: `:lib` solo contiene el binding y la build
  nativa falla a propósito fuera del host que tiene `$HOME/llama.cpp`.
* En hosts `aarch64` la suite completa de Robolectric/Roborazzi no termina
  (SIGABRT en `GraphicsMode.NATIVE`); CI corre en `x86_64` y aquí se usan pruebas
  puras y dirigidas.
