# Plan — Spec 109 — Glassmorphism Windows 11 Fluent 2
Estado: implementado
## Mapa de ficheros
| Fichero | Cambio |
|---|---|
| `specs/109-.../spec.md` | Spec aprobada de alcance, Haze y RF/RNF. |
| `gradle/libs.versions.toml` | Versión `haze = 2.3.0`, alias y declaración en catálogo. |
| `tema/build.gradle.kts` | Dependencias `haze` y `haze-blur`. |
| `tema/src/main/.../AppTheme.kt` | Añade `GlassTokens?` opcional y lo asigna solo a Fluent 2. |
| `tema/src/main/.../Fluent2Glass.kt` | Datos puros de fondo, halo, tint, borde, blur y radios. |
| `tema/src/main/.../components/FluentGlass.kt` | Host, CompositionLocal, fuente y superficies para Haze. |
| `app/.../MainActivity.kt` | Envolver `MyApplicationTheme` con el host Fluent cuando corresponda. |
| `app/.../MainListScreen.kt` | Fondo, fuente, barras, búsqueda, rail y FAB en modo vidrio. |
| `app/.../ui/settings/*.kt` | Superficies, grupos y diálogos con modo vidrio. |
| `app/.../NoteEditorScreen.kt` | Barra superior con cristal. |
| `app/src/main/assets/oss-licenses.json` | Registro Apache-2.0 de Haze. |
| `tema/src/test/.../GlassTest.kt` | Tests puros de tokens, contraste compuesto y opt-in. |
| `app/src/test/.../ThemeCatalogGlassTest.kt` | Solo Fluent 2 tiene cristal y el resto conserva `null`. |
## Decisiones justificadas
- **Haze 2.3.0 y artefactos modulares.** Es la versión estable actual, separa `haze-blur` y ofrece `HazeInput.Backdrop/Sources`. La alternativa era `RenderEffect` nativo, que no difumina por sí solo el contenido detrás.
- **La configuración vive derivada del catálogo.** `AppTheme.glass` se construye una vez y no se guarda en preferencias ni respaldo. No hay estado duplicado ni migraciones nuevas.
- **El `ColorScheme` no cambia.** El tinte/transparencia se aplica como capa visual de Haze fuera de los roles semánticos, preservando los contrastes ya probados.
- **Acrílico por opt-in.** Cada componente lee `glass == null` y no cambia otros temas. Evita ramas con contexto o Haze en el 90 % de temas.
- **Diálogos con `Sources`.** Como el backdrop nativo no cruza ventanas, los diálogos usan las fuentes registradas en su ventana; no se promete el blur nativo en ese caso.
- **Sin glass en Marquee fuera de alcance.** El plan no introduce dependencias ni ramas en chat, dibujo, visores, bloqueo ni editor Markup.
## Datos y funciones puras
- `GlassTokens` conserva `mica`, `blueHalo`, `tealHalo`, `purpleHalo`, `surfaceTint`, `border`, `highlight`, `blurRadius`, y niveles por tipo de superficie.
- `glassFor(theme): GlassTokens?` devuelve la configuración solo si el ID es `windows_11_fluent`.
- `compositeOver(foreground, background): Color` calcula el color compuesto para pruebas y verifica contraste.
- `glassSurfaceLevel(level): HazeBlurStyle` vive en UI, no en el objeto puro.
## Algoritmo
1. Tests puros esperan `glassFor(fluent) != null`, los otros 13 `null`, y verifican los colores/tintes.
2. Se añaden Haze y datos de vidrio al modelo.
3. Se implementa `FluentGlassHost` y la API de composables/modifiers sin tocar el `ColorScheme`.
4. Main marca el contenido desplazable como fuente y aplica vidrio a app bar, búsqueda, rail y FAB.
5. Ajustes aplica vidrio a barra, grupos y diálogos; el editor aplica vidrio solo a su top bar.
6. Se ejecutan tests dirigidos y compila el flavor independent.
## Estrategia de tests
- `FluentGlassTest`: valores del Mica/halos/tintes, composición alfa y opt-in por tema.
- `ThemeCatalogGlassTest`: solo Fluent 2 tiene glass; los 13 temas conservan `null` y sus esquemas.
- `TonalSchemeContrastTest` / `SettingsContrastTest`: siguen pasando sin modificar roles.
- Verificación visual manual: scroll, app bar y diálogo sobre lista; cambio directo entre Fluent 2 y otro tema.
- Comandos: `./gradlew :tema:testDebugUnitTest`, pruebas puras de `:app`, `./gradlew assembleIndependentDebug`.
