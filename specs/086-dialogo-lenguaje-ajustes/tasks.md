# Tareas 086 — Diálogo de resaltado de sintaxis con el lenguaje de ajustes

- [x] **T1. Mover `SettingsSelectionRow` a `:tema/components` y actualizar `:app`.** RF-1001, RF-1002, RNF-459
  - Hecho cuando: la única definición vive en `tema/.../components/SettingsSelectionRow.kt`, `:app` la
    importa desde allí en todos sus usos y ya no queda en `SettingsComponents.kt`.
- [x] **T2. Tests de invariantes del diálogo.** RF-1003…RF-1008, RNF-460
  - Hecho cuando: `LanguageSelectorDialogInvariantsTest` falla en rojo antes de migrar el diálogo y
    comprueba piezas compartidas, ausencia de `AlertDialog`/`OutlinedTextField` y `testTag`.
- [x] **T3. Migrar `LanguageSelectorDialog`.** RF-1003…RF-1008
  - Hecho cuando: el diálogo usa `SettingsDialogShell`, `SettingsSearchBar` y `SettingsSelectionRow`
    agrupadas con clave/`contentType`, conserva búsqueda, selección, callbacks y no añade cadenas.
- [x] **T4. Compilación y pruebas dirigidas.** RNF-461
  - Hecho cuando: `:tema:test`, `:editor-markup:testDebugUnitTest`, invariantes dirigidas de `:app` y
    compilación de los flavors disponibles en el host quedan en verde.
- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 086 figura implementada y `MEMORY.md` recoge el movimiento y la migración.
