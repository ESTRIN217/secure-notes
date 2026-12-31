# Tareas — Spec 112: Descarga de modelos sin ANR ni archivos parciales

- [x] **T1. Progreso limitado (RF-1, RNF-1).**
  - `DownloadProgressThrottle.shouldEmit(now)`: primer emisión siempre, luego cada intervalo.
  - `DownloadProgressTest` en verde (4 tests).

- [x] **T2. Descarga atómica y completitud (RF-3).** Escribir en `<archivo>.part`, renombrar a `.gguf` solo si `isGgufFile(partial)`; sin `Content-Length` se completa al EOF.
  - `isCompleteDownload(bytesRead, contentLength)` y `partialFileFor(target)` puros con tests.

- [x] **T3. Cancelación (RF-4).** `cancel()` marca `cancelRequested`, cancela la `Call`, borra el `.part`; la corrutina IO aborta y el estado vuelve a `Idle`; nunca borra un `.gguf` completo.

- [x] **T4. Descarga única por proceso (RF-5).** `ModelDownloader` singleton en `SecureNotesApplication.modelDownloader`; `ViewModelFactories` lo usan; `busy` serializa descargas.
  - Ajustado en `ViewModelFactories.kt`.

- [x] **T5. Recolección localizada (RF-2).** En `AiSettingsScreen`, `downloadState` se recolecta solo dentro de `DownloadStatusBlock` y `DownloadButtons`; el item de modelos ya no se recompone por cada emisión de progreso.
  - `SelectedModelPanel` y `DownloadButtons` reciben `StateFlow<DownloadState>`.

- [x] **T6. `onCleared` no libera lo ajeno (RF-6).** Sólo se suelta la referencia propia (`holdsModelRef`).

- [x] **T7. Compilación y pruebas dirigidas.**
  - `:app:compileIndependentDebugKotlin`, `:app:compileFullDebugKotlin` y las pruebas dirigidas en verde.
