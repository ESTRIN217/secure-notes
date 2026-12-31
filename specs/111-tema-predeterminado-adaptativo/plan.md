# Plan — Spec 111: Tema predeterminado adaptativo y dinámico condicional

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `tema/src/main/java/com/estrin217/tema/AppTheme.kt` | Validar tres formas de `AppTheme` (fija, adaptativa, dinámica), añadir `darkScheme`, `followsSystem`, los dos esquemas de `default` y `schemeFor(theme, dark)`. | RF-1, RF-2, RF-6, RF-7 |
| `app/src/main/java/com/example/data/theme/DynamicColorSupport.kt` (nuevo) | Funciones puras `supportsDynamicColors(sdkInt)`, `visibleThemes(...)` y `usableTheme(...)`. | RF-4, RF-5 |
| `app/src/main/java/com/example/data/theme/ThemePreference.kt` | Resolver `dynamic` a `default` cuando no está soportado, conservando la precedencia del tema guardado. | RF-5 |
| `app/src/main/java/com/example/data/SharedPreferencesRepository.kt` | Pasar la disponibilidad del SDK al resolver el tema guardado. | RF-5 |
| `app/src/main/java/com/example/data/backup/BackupSettings.kt` y llamadores | Pasar la disponibilidad al tema que se incluye en la copia. | RF-5 |
| `app/src/main/java/com/example/ui/viewmodel/ThemeViewModel.kt` y `ViewModelFactories.kt` | Exponer `supportsDynamicColors` y bloquear la aplicación de `dynamic` cuando no está disponible. | RF-4, RF-5 |
| `app/src/main/java/com/example/ui/theme/Theme.kt` | Pasar `darkTheme` a `schemeFor` para elegir el lado adaptativo. | RF-2 |
| `app/src/main/java/com/example/ui/settings/SettingsCategoryDetail.kt` | Mostrar «Modo oscuro» con `followsSystem` y pasar disponibilidad/modo al selector. | RF-3, RF-7 |
| `app/src/main/java/com/example/ui/settings/ThemePickerDialog.kt` | Filtrar temas con `visibleThemes` y previsualizar el lado adaptativo. | RF-4, RF-7 |
| `tema/src/test/java/...`, `app/src/test/java/...` | Pruebas puras del modelo, resolución, contraste, disponibilidad y respaldo. | RNF-1, RF-1 a RF-7 |

## Decisiones

- **Tres formas explícitas en `AppTheme`** en vez de un booleano: el constructor sigue rechazando temas a medias y distingue fijo, adaptativo y dinámico.
- **Disponibilidad por API 31**: es la versión que introduce los colores dinámicos del sistema; no se añade Material Components solo para consultar capacidades.
- **`dynamic` guardado no se reescribe al leerlo**: se resuelve a `default` mientras el dispositivo no lo soporte; así no se pierde la preferencia si el respaldo o el dispositivo cambian.
- **La opción inicial sigue siendo `dynamic`** donde está disponible; en API < 31 la resolución la convierte en `default`.

## Estrategia de pruebas

1. `./gradlew :tema:testDebugUnitTest` para catálogo, validación, fallback y contraste de ambos lados de `default`.
2. `./gradlew :app:testIndependentDebugUnitTest --tests ...` para `DynamicColorSupportTest`, `ThemePreferenceTest`, `DarkModeTest`, `SettingsContrastTest` y `BackupSettingsTest`.
3. `./gradlew :app:compileIndependentDebugUnitTestKotlin` y `:app:assembleIndependentDebug` para comprobar la app sin NDK.
4. No se ejecuta la suite completa con Robolectric/Roborazzi en este host aarch64 por el SIGABRT conocido.
