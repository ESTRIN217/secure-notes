# Tasks — Spec 107 — Nuevo tema Windows 11 Fluent 2
- [x] **T1. Pruebas del catálogo y de la paleta nueva.** RF-8
  - Hecho cuando: las pruebas de catálogo, paletas y fallback esperan `windows_11_fluent`, sus valores y su paleta `Fluent2`.
- [x] **T2. Esquema explícito y paleta de sintaxis.** RF-1, RF-2, RF-3, RF-4, RF-5
  - Hecho cuando: `Fluent2Palettes.light()` y `SyntaxThemes.Fluent2` existen, el tema está en `AppThemes.all` y pasan catálogo y contraste.
- [x] **T3. Etiqueta visible en los nueve locales y mapeo.** RF-6
  - Hecho cuando: `ThemeLabels.kt` y los nueve `strings.xml` incluyen `theme_windows_11_fluent` y `ThemeLabelsTest` pasa.
- [x] **T4. Verificación y memoria.** RNF-4
  - Hecho cuando: `./gradlew :tema:testDebugUnitTest` y las pruebas puras dirigidas de `:app` pasan y `MEMORY.md` recoge la spec 107.
