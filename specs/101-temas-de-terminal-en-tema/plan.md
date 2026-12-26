# Plan — Spec 101 — Temas de Terminal en `:tema`

## Mapa de ficheros

| Fichero | Cambio |
|---|---|
| `tema/.../AppTheme.kt` | `AppTheme(id, isDynamic, isDark, scheme, syntax)`; un solo esquema por tema fijo; catálogo de 13 temas; `schemeFor(theme)` sin parámetro de modo. |
| `tema/.../TerminalPalettes.kt` (nuevo) | Copia pura de los colores Material de los siete temas nuevos y constructor de `ColorScheme` completo con contraste AA, mezclas al estilo de Terminal y derivación de roles restantes. |
| `tema/.../SyntaxColors.kt` | Siete `SyntaxTheme` nuevos (`Light`, `TokyoNight`, `Dracula`, `Nord`, `SolarizedDark`, `GitHubDark`, `BlackAmoled`) y `all` ampliado. |
| `app/.../ui/theme/DarkMode.kt` | `AppTheme.resolvedIsDark(darkModeOption, systemInDarkTheme)` puro. |
| `app/.../ui/theme/Theme.kt` | El esquema fijo ignora `darkTheme`; el dinámico sigue usando `dynamicScheme`. |
| `app/.../ui/theme/ThemeLabels.kt` | Siete claves nuevas. |
| `app/.../ui/settings/ThemePickerDialog.kt` | Lista desplazable; vista previa con `scheme` real. |
| `app/.../ui/settings/SettingsCategoryDetail.kt` | Fila de modo oculta si el tema es fijo. |
| Actividades y servicios | Usan `resolvedIsDark` para el lado real del tema. |
| `app/.../ui/NoteEditorScreen.kt`, `SearchScreen.kt`, `MainListUtils.kt` | Fondos de nota según el lado real del tema. |
| `app/src/main/res/values*/strings.xml` (9) | Nombres nuevos de tema. |
| Tests de `:tema` y `:app` | Catálogo de 13, un esquema por tema, fondos puros, contraste, paletas nuevas, etiquetas y modo. |

## Decisiones

- `default` queda claro con sus morados M3 originales; conserva `Standard` para el editor/bloque.
- Los temas nuevos copian la paleta Material de Terminal y ajustan solo los colores que no llegan a
  AA; los fondos de familia no se tocan y `black_amoled`/`light` usan negro/blanco puros.
- No se copian las paletas de 16 colores de Terminal; la sintaxis se deriva de cada familia.
- La fila de modo oscuro se oculta para temas fijos porque no tiene efecto en ellos.
