# Plan — Spec 107 — Nuevo tema Windows 11 Fluent 2
## Mapa de ficheros
| Fichero | Cambio |
|---|---|
| `tema/.../Fluent2Palettes.kt` (nuevo) | Esquema explícito claro de Windows 11 Fluent 2 con superficies Mica/tarjeta, acentos y contenedores, y roles fijos tomados de `TonalScheme` como respaldo. |
| `tema/.../SyntaxColors.kt` | Añade `SyntaxThemes.Fluent2` (clara) y la incluye al final de `SyntaxThemes.all`. |
| `tema/.../AppTheme.kt` | Añade `AppThemes.windows11Fluent` con `Fluent2Palettes.light()`, `isDark = false` y `SyntaxThemes.Fluent2`; lo añade al final de `AppThemes.all`. |
| `app/.../ui/theme/ThemeLabels.kt` | Mapea `windows_11_fluent` a `R.string.theme_windows_11_fluent` y actualiza los comentarios de trece a catorce. |
| Nueve `app/src/main/res/values*/strings.xml` | Añade `theme_windows_11_fluent` con «Windows 11 Fluent 2». |
| `tema/src/test/.../ThemeCatalogTest.kt` | Fija el catálogo de catorce temas, la paleta del tema y los valores explícitos de su esquema. |
| `tema/src/test/.../ThemeCatalogPalettesTest.kt` | Añade la prueba de los 22 valores de `Fluent2` y actualiza la lista de temas claros. |
| `tema/src/test/.../ThemeFallbackTest.kt` | Comprueba que el editor de `windows_11_fluent` usa `SyntaxThemes.Fluent2`. |
| `app/src/test/java/com/example/ThemeLabelsTest.kt` | Añade `theme_windows_11_fluent` a las claves de los nueve locales. |
| `MEMORY.md` | Estado y decisiones de la spec 107. |
## Decisiones
- **Tema fijo claro, no dinámico.** Windows 11 por defecto es claro y el catálogo ya tiene más temas
  oscuros; un tema fijo garantiza el aspecto Fluent 2 aunque el sistema esté en oscuro.
- **Esquema explícito en vez de semillas.** `fixed(...)` con `TonalScheme` no reproduce el fondo Mica
  `#F3F3F3` separado de la tarjeta `#FFFFFF` ni los contenedores neutros exactos. Se usa un objeto
  de paleta explícito, como `VSCodePalettes` y `TerminalPalettes`.
- **Acento azul `#005FB8`.** Es el acento por defecto de Windows 11 claro y pasa AA sobre blanco
  (6.31:1) y sobre Mica (5.68:1); `#4CC2FF` se conserva como `inversePrimary` para el acento claro
  del lado oscuro.
- **Secundario teal `#038387` y terciario morado `#8764B8`.** Son colores de la paleta de acentos de
  Windows 11; ambos superan 4.5:1 con texto blanco. Los contenedores se aclaran para que los acentos
  principales sigan pasando los pares que vigila la app.
- **Paleta de sintaxis propia de 22 campos.** Se derivan colores de la paleta Fluent (azul, verde,
  morado, teal, rojo de error) sobre fondo blanco, sin añadir roles ni tocar resaltadores.
- **El tema se añade al final del catálogo.** No altera el orden de los trece temas actuales ni los
  identificadores guardados.
## Estrategia de tests
- `ThemeCatalogTest`: catálogo de catorce ids, `syntax` del tema, y valores de esquema y paleta.
- `ThemeCatalogPalettesTest`: 22 valores de `SyntaxThemes.Fluent2`, orden de paletas y lista de temas
  claros (`github_light`, `light`, `windows_11_fluent`).
- `ThemeFallbackTest`: `editorPalette` del tema nuevo.
- `ThemeLabelsTest`: clave nueva en los nueve locales.
- `TonalSchemeContrastTest` y `SettingsContrastTest`: validan AA del tema nuevo sin cambios.
- Comandos: `./gradlew :tema:testDebugUnitTest` y pruebas puras dirigidas de `:app`.
