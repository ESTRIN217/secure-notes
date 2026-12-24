# Tareas 089 — Barra de búsqueda y reemplazo con los componentes compartidos

- [x] **T1. Pruebas primero.** RF-1026…RF-1031, RNF-474
  - Hecho cuando: `SearchReplaceBarInvariantsTest` define el contador puro y las invariantes; falla
    antes de migrar la barra.
- [x] **T2. Migrar los campos.** RF-1026…RF-1028
  - Hecho cuando: búsqueda usa `SettingsSearchBar` + `SettingsBadge` y reemplazo usa
    `SettingsTextField`, conservando `testTag` y callbacks.
- [x] **T3. Roles semánticos y quitar `theme`.** RF-1029…RF-1031
  - Hecho cuando: `SearchReplaceBar` no usa `SyntaxTheme` ni colores/tamaños de sintaxis y
    `MarkupEditorApp` no pasa `theme`.
- [x] **T4. Pruebas y compilaciones dirigidas.** RNF-475
  - Hecho cuando: `:editor-markup:testDebugUnitTest`, `:tema:testDebugUnitTest`, invariantes
    dirigidas de `:app` y compilación `independent`/`full` quedan en verde.
- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 089 figura implementada y `MEMORY.md` recoge el cambio.
