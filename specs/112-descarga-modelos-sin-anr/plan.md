# Plan — Spec 112: Descarga de modelos sin ANR ni archivos parciales

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/data/ai/DownloadProgress.kt` (nuevo) | `DownloadProgressThrottle`, `isCompleteDownload`, `partialFileFor` (puras) | RF-1, RF-3, RNF-1 |
| `app/src/main/java/com/example/data/ai/ModelDownloader.kt` | Escribir en `.part`, validar `Content-Length`, throttling de progreso, cancelación, rename final | RF-1…RF-4 |
| `app/src/main/java/com/example/SecureNotesApplication.kt` | `modelDownloader` singleton por proceso (RF-5) | RF-5 |
| `app/src/main/java/com/example/ui/viewmodel/ViewModelFactories.kt` | Usar el `ModelDownloader` compartido | RF-5 |
| `app/src/main/java/com/example/ui/settings/AiSettingsScreen.kt` | `downloadState` se recolecta solo en `DownloadStatusBlock`/`DownloadButtons` | RF-2 |
| `app/src/main/java/com/example/ui/viewmodel/AiViewModel.kt` | `onCleared` solo libera la referencia propia | RF-6 |
| `app/src/test/java/com/example/DownloadProgressTest.kt` (nuevo) | Pruebas de throttling, completitud y temporal `.part` | RNF-1 |

## Decisiones

- Throttle de 200 ms (`DownloadProgressThrottle.shouldEmit(now)`), primera emisión siempre.
- Sin `Content-Length`: la descarga completa cuando el bucle llega a EOF.
- `.part` junto al destino; el renombrado a `.gguf` solo tras validar cabecera.
- Cancelar: `cancel()` cancela la `Call` HTTP, marca `cancelRequested` y borra el `.part`; el bucle aborta y el estado vuelve a `Idle`.
- El ViewModel de IA no suelta el modelo cuando otro ViewModel (Main) lo mantiene (`holdsModelRef` propio).

## Estrategia de pruebas

1. `DownloadProgressTest`: throttling (primer emit + intervalo), completitud con/sin `Content-Length`, temporal `.part`.
2. `:app:compileIndependentDebugKotlin` y `:app:compileFullDebugKotlin`.
3. `:app:testIndependentDebugUnitTest --tests com.example.DownloadProgressTest --tests com.example.ModelImporterTest`.
