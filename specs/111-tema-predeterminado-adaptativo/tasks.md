# Tareas — Spec 111: Tema predeterminado adaptativo y dinámico condicional

- [x] **T1. Modelo de tema adaptativo.** RF-1, RF-2, RF-6, RF-7.
  - Añadir `darkScheme`, `followsSystem`, validación de las tres formas y `schemeFor(theme, dark)` en `:tema`.
  - Dar a `default` su lado oscuro y actualizar pruebas de catálogo/contraste/fallback.
  - Hecho cuando: `:tema:testDebugUnitTest` pasa.

- [x] **T2. Disponibilidad de colores dinámicos.** RF-4, RF-5.
  - Añadir `supportsDynamicColors`, `visibleThemes` y `usableTheme` puras; aplicar resolución en repositorio, respaldo y ViewModel.
  - Hecho cuando: `DynamicColorSupportTest`, `ThemePreferenceTest` y `BackupSettingsTest` pasan, incluidos los casos API < 31.

- [x] **T3. Ajustes y selector.** RF-3, RF-4, RF-7.
  - Mostrar «Modo oscuro» con `followsSystem`, ocultar `dynamic` sin soporte y previsualizar el lado de `default` según el modo.
  - Hecho cuando: compila `:app:compileIndependentDebugUnitTestKotlin` y pasan `DarkModeTest` y `SettingsContrastTest`.

- [x] **T4. Cierre y documentación.** RNF-1 a RNF-3.
  - Actualizar `AGENTS.md` y `MEMORY.md`; ejecutar pruebas dirigidas y `assembleIndependentDebug`.
  - Hecho cuando: build y pruebas dirigidas quedan verdes y la spec figura implementada.
