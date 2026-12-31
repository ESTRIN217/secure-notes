# Guía de principios de programación — Secure Notes

> Este documento es la referencia en español de los principios de ingeniería del
> proyecto. La descripción operativa (rutas, capas, gotchas de build) vive en
> `AGENTS.md`. Si ambos discrepan, manda `AGENTS.md` y debe corregirse aquí.

## 1. Stack tecnológico

* **Lenguaje y build:** Kotlin 2.4.21, Gradle 9.9.3, AGP 9.5.1; `compileSdk 37.2`,
  `targetSdk 37`, `minSdk 28` (con guardas para APIs superiores).
* **UI:** Jetpack Compose (BOM 2026.11.01) con Material Design 3 Expressive
  (material3 1.5.0). Cristal Haze 2.3.0 opt-in solo en `:tema` para el tema Fluent 2.
* **Estado:** MVVM + `StateFlow` y `collectAsStateWithLifecycle()`. Sin otras librerías reactivas.
* **Persistencia:** Room 2.8.5 (única fuente local), base de datos en versión 13 con
  migraciones reales de la 4 a la 13 registradas en `NoteDatabase.kt`. KSP solo para Room.
* **Seguridad:** AES-256-GCM + PBKDF2-HMAC-SHA256 (200 000 iteraciones). Salt e IV
  aleatorios por nota (`SecureRandom`). La contraseña maestra solo vive en memoria
  durante la sesión; los respaldos se cifran en el dispositivo **antes** de subir a Drive
  (flavor `full`) o de exportar la copia local (ambos flavors).
* **Red:** OkHttp 5.5.1, tanto para Ollama / LM Studio en la LAN como para Google Drive REST v3 (solo flavor `full`).
* **IA local:** llama.cpp nativo (JNI/NDK, solo `arm64-v8a`) vía binding `llama.android`
  (`:lib`, fachada `com.arm.aichat.AiChat`); `OnDeviceService` envuelve `LlamaCppEngine`.
  Solo en el flavor `full`; `independent` mantiene Ollama/LM Studio sin motor nativo.
  El motor on-device solo se materializa a través de `AiModelHost`.
* **Temas:** catálogo de 14 temas en `:tema` (`AppThemes.all`): `dynamic` (solo API 31,
  sin colores propios), `default` adaptativo (esquema claro y oscuro propios, sigue
  `DarkModeOption`/sistema), temas fijos (históricos, siete paletas de Terminal y
  `windows_11_fluent`). `:tema` no tiene recursos; los nombres visibles están en
  `:app` (`ui/theme/ThemeLabels.kt`).
* **Testing:** JUnit 6 (Jupiter) sobre JUnit Platform en todos los módulos,
  Robolectric 4.19-beta-1 y Roborazzi 1.80.0.
* **Licencias runtime:** ver `THIRD-PARTY-NOTICES` (raíz) y su fuente de verdad en app,
  `app/src/main/assets/oss-licenses.json` (pantalla Ajustes > Legal > Licencias).

## 2. DRY (No te repitas)

* Los componentes compartidos entre `:app` y `:editor-markup` viven en
  `:tema` (`com.estrin217.tema.components`): `SettingsSectionHeader`,
  `SettingsGroupedCard`, `SettingsSwitchRow`, `SettingsActionRow`, `SettingsBadge`,
  `SettingsDialogShell`, `SettingsSearchBar`, `SettingsSelectionRow`,
  `SettingsTextField`, `SettingsSecureField`, `rememberSyncedTextFieldState`,
  `groupedCardShape`/`groupedRowShape` y el cristal `FluentGlass*`. En
  `ui/settings/SettingsComponents.kt` quedan solo los patrones específicos de Ajustes.
* El sistema de etiquetas ricas tiene una única fuente de verdad: `RichTextParser`
  (etiquetas `<b>`, `<color=…>`, `<url=…>`, etc.) más `HtmlTagParser` y los conversores
  (`RichTextConverter`, `MarkdownConverter`, `NoteContentBlockConverter`).
* El motor Markdown (GFM) vive en `:markdown` y se construye una vez por pantalla con
  `ProvidesMarkdownEngine`; las cinco superficies (chat, legal, changelog, actualización
  y vista previa del editor) lo comparten.
* La lista de ajustes que viajan en la copia de seguridad está solo en
  `BACKUP_SETTINGS` (`data/backup/BackupSettings.kt`); las cinco rutas de copia y las
  dos de restauración pasan por esa pieza.
* La lista de librerías OSS tiene una única fuente de verdad: `oss-licenses.json`.
  Ni `THIRD-PARTY-NOTICES` ni `LicensesScreen` deben inventariar por su cuenta.
* El catálogo de temas tiene una única fuente de verdad, `AppThemes.all`; el orden del
  selector y los ids los consumen `:app` y `:editor-markup`.

## 3. SOLID (aplicado a este código, no a ejemplos genéricos)

| Principio | Aplicación real |
|---|---|
| **SRP** | Cada ViewModel atiende una pantalla (`NotesViewModel`, `AiViewModel`, `BackupViewModel`, `ThemeViewModel`…); cada DAO su tabla (`NoteDao`, `TagDao`); el cifrado vive en `CipherService` / `EncryptionServiceImpl` + `KeyDerivation`; los Composables son UI pura. |
| **OCP** | Nuevos `BlockType` o exportadores (`export/Txt, Markdown, Pdf, Html, Json`) se añaden extendiendo parámetros/tipos, sin reescribir el editor; nuevos temas se añaden al catálogo de `:tema` sin tocar las pantallas. |
| **LSP** | Las implementaciones sustituyen a sus interfaces sin romper llamadas (`PreferencesRepository` → `SharedPreferencesRepository`; `CloudSyncManager` → `GoogleDriveSyncService`; `AIService` → `OllamaService` / `OnDeviceService`). |
| **ISP** | Parámetros finos en Composables y callbacks de un solo método con lambdas Kotlin, en vez de interfaces anchas. |
| **DIP** | Inyección por constructor mediante `ViewModelProvider.Factory` en `MainActivity` (sin framework DI). Los DAO, `CipherService` y servicios de sync entran por constructor para poder testearse. |

## 4. Código limpio

* Funciones de **≤ 20 líneas** con una sola responsabilidad.
* Nombres que revelan intención (`encryptContent`, `toggleDarkMode`, `searchNotes`).
* **Guard clauses** antes que `if`/`else` anidados.
* Cadenas de nulables de **máximo 2 niveles** (`a?.b?.c` como tope).
* Comentarios que explican el **porqué** (casos borde, trade-offs, semántica nativa),
  nunca el qué.
* Singletons `object` solo para ayudantes sin dependencias (`KeyDerivation`,
  `RichTextParser`). Nada de acceso estático a dependencias.
* **Lo que se pueda decidir sin `Context` se decide en una función pura** y se prueba
  con JUnit normal; el `Context` se queda en quien llama (regla de testabilidad).

## 5. KISS (simple antes que inteligente)

* App de un solo módulo (`:app` más módulos propios `:visor-pdf`, `:visor-media`,
  `:editor-markup`, `:markdown`, `:tema` y el binding `:lib`); DI manual, sin framework.
* `StateFlow` + `collectAsStateWithLifecycle()`; Room como única persistencia
  (sin caché separada ni ORM adicional).
* Navegación con la jerarquía sellada `Screen` + `Navigator` y transiciones
  `AnimatedContent`; sin rutas especulativas.
* Tema: un esquema por tema fijo; `default` es la única forma adaptativa con dos
  esquemas; `dynamic` delega en Android. No dar dos esquemas a un tema fijo ni
  duplicar la lógica de resolución en cada pantalla.

## 6. YAGNI (no lo vas a necesitar)

* Sin abstracción `repository` mientras los DAO basten; las interfaces existen solo
  donde hay sustitución real (tests u otra implementación: `CipherService`,
  `PreferencesRepository`, `CloudSyncManager`, `AIService`).
* Sin feature flags, código muerto ni navegación especulativa.
* Sin dependencias nuevas si la plataforma ya las trae (`org.json` del framework,
  `JSONObject` para `oss-licenses.json` en vez de añadir un parser).

## 7. Manejo de errores y robustez

* Cifrado: `CipherService` devuelve `Result<String>`; sync/E-S: `Result<T>`.
  El estado de pantalla usa clases dedicadas (`AuthState`, `ListState`, `SyncState`),
  no un sellado genérico Loading/Success/Error.
* Validar en el borde de la UI; los fallos de cifrado se muestran explícitos,
  nunca tumban la UI.
* **Nunca tragar excepciones en silencio:** todo `catch` lleva al menos `Log.e()`
  o reenvuelve el error.
* Room, ficheros y red van en `Dispatchers.IO`; el loader de licencias
  (`loadOssLicenses`) lee `assets` en `Dispatchers.IO` y cae a una lista mínima
  si el JSON falta.

## 8. Testing

* Unitarios + Robolectric + Roborazzi con `./gradlew test`; los tests usan JUnit 6
  (Jupiter) sobre JUnit Platform, y JUnit 4 solo sobrevive como dependencia
  transitiva de Robolectric para reglas de Compose.
* En este host `aarch64` la suite completa aborta con SIGABRT en
  `GreetingScreenshotTest` (`GraphicsMode.NATIVE`); aquí se verifican pruebas puras
  y suites dirigidas. La suite completa es competencia de CI en `x86_64`.
* Robolectric con `@Config(sdk = [37])` (= `targetSdk`, no `compileSdk`).
  Con JDK 25 las tareas `Test` necesitan
  `--add-exports=java.base/jdk.internal.access=ALL-UNNAMED` (ya configurado en `:app`,
  `:editor-markup` y `:visor-pdf`).
* Screenshots Roborazzi con `@GraphicsMode(NATIVE)`; salidas en `app/src/test/screenshots/`.
* Room usa KSP: tras cambiar anotaciones, build limpio
  (`clean --no-configuration-cache` solo ante síntomas de caché/KSP obsoleta; la configuration cache funciona).
* Sin tests instrumentados (`connectedCheck`) sin dispositivo/emulador.

## 9. Seguridad y datos (no negociable)

* Todo el cifrado/descifrado ocurre **solo** en el dispositivo.
* Sin la contraseña maestra es matemáticamente imposible descifrar.
* Ni desarrollador, ni Google, ni terceros pueden leer notas cifradas.
* **Gotcha Room:** `.fallbackToDestructiveMigration(true)` sigue activo como última
  red para versiones sin migración, así que un cambio de esquema sin migración
  destruye datos en silencio. Room está en versión 13 con migraciones reales de la
  4 a la 13; toda migración nueva es crítica y debe probarse.

## 10. IA nativa (semántica del binding, obligatoria)

* El motor on-device solo se materializa a través de `AiModelHost`
  (`SecureNotesApplication`); nunca se instancia `LlamaCppEngine`/`OnDeviceService`
  fuera de él. El host crea el grafo en el primer `acquire()` y solo lee los pesos en
  `ensureReady()`; `AiViewModel` no carga el modelo en su `init`.
* El motor JNI es singleton: `setSystemPrompt()` solo **una vez por carga** (limpia
  KV + historial); el contexto se acumula entre peticiones con el mismo prompt.
* `LlamaCppEngine` aísla: recarga si cambia el system prompt o el estado no es
  `ModelReady`; vía rápida en caso contrario.
* **Jamás llamar `destroy()`** (envenena el singleton del proceso);
  solo `unload()`/`cleanUp()`.
* `maxTokens` puede excederse hasta ~longitud del prompt (doble conteo aguas arriba).
* Temperatura (0.3) y contexto (8192) los fija el upstream; los `sampling params`
  de `AiRequest` se ignoran. El contexto que muestra el chat es el del motor
  (`LLAMA_CPP_CONTEXT_TOKENS = 8192` en `ContextUsage.kt`), no el que anuncia el GGUF.

## 11. Temas, UI compartida y rendimiento

* Un catálogo que comparten dos módulos va en un módulo propio (`:tema` o
  `:markdown`); la dependencia entre módulos va en un solo sentido
  (`:app` → `:editor-markup` → `:tema`).
* `LocalAppTheme` lleva el `AppTheme` entero, no una paleta ya derivada.
* El `ThemeViewModel` es único por proceso en el `ViewModelStore` de
  `SecureNotesApplication` y se obtiene con `rememberSharedThemeViewModel()`; no crear
  instancias por Activity.
* `dynamic` solo existe desde Android 12 (API 31): cualquier lector de preferencias
  (repositorio, respaldo, ViewModel) pasa `supportsDynamicColors(Build.VERSION.SDK_INT)`
  a `resolveStoredTheme`/`usableTheme`.
* Para un `isDark` derivado de UI se usa `currentThemeIsDark()`, no
  `isSystemInDarkTheme()`.
* Un acento tiene que cumplir 3:1 contra la superficie y 4.5:1 con
  `onPrimary`/`onSecondary`/`onTertiary`; los fondos puros solo están en
  `black_amoled` (`#000000`) y `light` (`#FFFFFF`).
* Rendimiento: pedir la tasa de refresco con `DisplayRefreshRate.requestPeak`/
  `reapplyPeak`; leer `LocalPerformanceProfile.current` en composición; nada de
  `ActivityManager`/`DisplayManager` dentro de un `@Composable`; listas perezosas
  con `key` y `contentType`; cero allocations en la fase de dibujo; I/O en
  `Dispatchers.IO`.

## 12. Cómo contribuir (checklist)

1. ¿Cabe en ≤ 20 líneas con guard clauses? Si no, dividir.
2. ¿Nueva dependencia runtime? Añadirla a `oss-licenses.json` **y** a
   `THIRD-PARTY-NOTICES` (nombre, versión, SPDX, titular, URL, uso). Alcance:
   solo lo que viaje en el APK.
3. ¿Cambio en `DataBlock`/migración legacy? Mantener `fromLegacyHtml` y las regex
   legacy funcionando.
4. ¿Strings nuevos? Añadirlos en los 9 locales (`values`, `es-rVE/rES`, `pt-rBR/rPT`,
   `fr`, `it`, `en-rGB`, `b+es+419`).
5. ¿KSP/Room tocados? Añadir la migración real correspondiente, `clean --no-configuration-cache`
   y `./gradlew test`.
