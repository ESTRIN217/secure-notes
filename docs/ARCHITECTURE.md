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
        NVM["NotesViewModel"]
        TVM["ThemeViewModel"]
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
`:visor-media` (audio/vídeo, Media3), `:editor-de-codigo` (editor de código),
`:markdown` (motor GFM compartido por `:app` y `:editor-de-codigo`), `:tema`
(catálogo de temas compartido) y `:lib` (binding `llama.android`, compilado
desde fuente, solo `arm64-v8a`).

**Flavors** (`distribution`): `full` incluye Drive y el backend on-device
(`:lib`); `independent` los excluye y mantiene Ollama, backup local y exportación.
Ambos comparten `applicationId`, Room y formato de copia. Las piezas que importan
dependencias ausentes en `independent` viven en `app/src/full/` con stubs en
`app/src/independent/` (`AiModelHost`, `GgufModelMetadata`, `DriveTokenRefresher`,
`DriveCloudSection`); `BuildConfig.HAS_ON_DEVICE_AI` / `HAS_GOOGLE_DRIVE` gaten
el resto de la UI. `:lib` se incluye en `settings.gradle.kts` solo para tareas
`full` o sin flavor, para que CI no exija NDK.

## 2. Flujo de datos

1. **Lista**: `NotesViewModel` expone `notesList: StateFlow`; `MainListScreen` la
   consume con `collectAsStateWithLifecycle()`. Búsqueda y filtros se aplican en el
   ViewModel, no en la UI.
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
5. **IA**: `AiViewModel` delega en `AIService` según backend (Ollama en ambos flavors; on-device
   solo en `full`); `OnDeviceService` envuelve
   `LlamaCppEngine` (singleton JNI con aislamiento por recarga) y el motor se materializa
   solo a través de `AiModelHost` (`SecureNotesApplication`); el historial vive en Room.

## 3. Decisiones de estado

* `StateFlow` + `collectAsStateWithLifecycle()` como único mecanismo reactivo.
* Estado de pantalla con clases dedicadas (`AuthState`, `ListState`, `SyncState`),
  no un sellado genérico.
* Sin repositorio (YAGNI): los ViewModels consumen DAOs directamente; interfaces solo
  donde hay sustitución real (`CipherService`, `PreferencesRepository`,
  `CloudSyncManager`, `AIService`).
* DI manual con factorías compartidas en `ui/viewmodel/ViewModelFactories.kt` (las usa también `SettingsActivity`); sin framework.
* Navegación con jerarquía sellada `Screen` + `Navigator` y persistencia de ruta
  (`ScreenSaver`); pestañas de notas con `OpenNoteTabs` (LRU, máx 10).

## 4. Patrones aplicados

* **MVVM** estricto: Composables puros, lógica en ViewModels, datos en DAOs/servicios.
* **SOLID**: ver tabla en `docs/GUIDELINES.md` (§3) con las clases reales.
* **Fuente de verdad única** por dominio: `richTextJson` (editor), `oss-licenses.json`
  (licencias), Room (persistencia).

## 5. Decisiones registradas (ADR)

* [ADR-0001](adr/0001-ia-local-sin-nube.md): IA local frente a APIs cloud.
* [ADR-0002](adr/0002-sin-repository-di-manual.md): sin repository, DI manual.
* [ADR-0003](adr/0003-licencias-centralizadas.md): licencias centralizadas en JSON.
* [ADR-0004](adr/0004-limites-de-constitucion.md): límites de constitución — registro del sistema sin contenido.

## 6. Límites conocidos

* Room usa `.fallbackToDestructiveMigration()`: un cambio de esquema destruye datos.
  Ver roadmap para migraciones reales.
* El binding `llama.android` impone semántica singleton (ver `GUIDELINES.md` §10).
