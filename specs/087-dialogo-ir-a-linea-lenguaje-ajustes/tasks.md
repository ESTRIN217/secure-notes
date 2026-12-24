# Tareas 087 — Diálogo «Ir a la línea» con el lenguaje de ajustes

- [x] **T1. Invariante de fuentes del diálogo.** RF-1009…RF-1016, RNF-464
  - Hecho cuando: `JumpToLineDialogInvariantsTest` falla en rojo antes de migrar el diálogo y comprueba
    piezas compartidas, ausencia de `AlertDialog`/`OutlinedTextField`, `testTag`, textos y la cadena
    nueva en todos los locales del editor.
- [x] **T2. Cadenas `jump_line_label` en todos los locales del editor.** RF-1010, RF-1016
  - Hecho cuando: la cadena existe en `values`, `values-es-rES`, `values-es-rVE`,
    `values-b+es+419`, `values-fr`, `values-it`, `values-pt-rBR` y `values-pt-rPT`.
- [x] **T3. Migrar `JumpToLineDialog`.** RF-1009…RF-1015
  - Hecho cuando: el diálogo usa `SettingsDialogShell` y `SettingsTextField`, conserva validación,
    callbacks, ayuda/error y acciones al pie con sus `testTag`.
- [x] **T4. Compilación y pruebas dirigidas.** RNF-465
  - Hecho cuando: `:editor-markup:testDebugUnitTest`, `:tema:testDebugUnitTest`, invariantes dirigidas
    de `:app` y compilación `independent`/`full` quedan en verde.
- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 087 figura implementada y `MEMORY.md` recoge la migración.
