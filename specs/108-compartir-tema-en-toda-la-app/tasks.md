# Tasks — Spec 108 — El tema se comparte en toda la app
- [x] **T1. Pieza compartida del tema.** RF-1, RNF-2
  - Hecho cuando: `rememberSharedThemeViewModel()` obtiene el `ThemeViewModel` del owner del proceso.
- [x] **T2. Adoptarla en las pantallas con tema.** RF-1, RF-2, RF-3, RF-4
  - Hecho cuando: MainActivity, SettingsActivity, SettingsApp, MarkupEditorActivity y CrashReportActivity llaman a la pieza compartida y no crean `ThemeViewModel` local.
- [x] **T3. Invariante de fuentes.** RF-5
  - Hecho cuando: `SharedThemeViewModelTest` vigila los usos y pasa en verde.
- [x] **T4. Verificación y memoria.** RNF-3
  - Hecho cuando: pruebas puras dirigidas y compilación `independentDebug` en verde y `MEMORY.md` actualizado.
