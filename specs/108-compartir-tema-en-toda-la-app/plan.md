# Plan — Spec 108 — El tema se comparte en toda la app
## Mapa de ficheros
| Fichero | Cambio |
|---|---|
| `app/.../ui/theme/SharedThemeViewModel.kt` (nuevo) | `rememberSharedThemeViewModel()`: obtiene el `ThemeViewModel` desde `SecureNotesApplication` como `ViewModelStoreOwner`. |
| `app/.../MainActivity.kt` | Usa `rememberSharedThemeViewModel()`. |
| `app/.../SettingsActivity.kt` | Usa `rememberSharedThemeViewModel()`. |
| `app/.../ui/settings/SettingsApp.kt` | Usa `rememberSharedThemeViewModel()` en lugar de crear otro con el owner de la Activity. |
| `app/.../MarkupEditorActivity.kt` | Usa `rememberSharedThemeViewModel()`. |
| `app/.../CrashReportActivity.kt` | Usa `rememberSharedThemeViewModel()`. |
| `app/src/test/.../SharedThemeViewModelTest.kt` (nuevo) | Invariante de fuentes: las pantallas con tema llaman a la pieza compartida y no construyen `ThemeViewModel` local. |
| `MEMORY.md` | Estado y decisión de la spec 108. |
## Decisiones
- **Compartir el `ViewModel` del proceso, no añadir listeners de preferencias.** Es el mecanismo que
  ya usa `NotesViewModel` (spec 044): una única fuente de verdad con `StateFlow`, sin duplicar
  observadores por Activity ni acoplar el `ViewModel` a Android.
- **Pieza Compose única.** `rememberSharedThemeViewModel()` evita que cada Activity vuelva a
  escribir su factoría y centraliza el owner compartido.
- **PdfViewer y SingleNoteConfig se quedan como están.** Leen la preferencia al abrirse y no cambian
  el tema; convertirlas en observadoras no es necesario para el arreglo.
## Estrategia de tests
- Prueba pura de fuentes `SharedThemeViewModelTest` (sin Robolectric) comprobando los cinco puntos
  de uso y la construcción única en `ViewModelFactories.kt`.
- Compilación `:app:compileIndependentDebugKotlin` y pruebas puras dirigidas relacionadas.
- Comandos: `./gradlew :app:testIndependentDebugUnitTest --tests com.example.SharedThemeViewModelTest`.
