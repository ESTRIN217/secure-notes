# Tareas 083 — Lenguaje de ajustes compartido y diálogo «Nuevo archivo»

- [x] **T1. Mover las piezas base del lenguaje de ajustes a `:tema/components`.** RF-970, RF-971, RF-972
  - Hecho cuando: `GroupedShapes.kt`, `SettingsDialogShell.kt`, `SettingsCards.kt` y
    `SettingsTextField.kt` viven en `:tema`; `:app` importa las piezas y no conserva definiciones
    duplicadas; `GroupedShapes.kt` del editor se elimina.

- [x] **T2. Mover el test de formas agrupadas y actualizar los consumidores.** RNF-446, RNF-447
  - Hecho cuando: `GroupedShapesTest` vive en `:tema`, `GroupedShapeTest` importa desde `:tema`,
    `FilesPanel` usa la forma compartida y `:tema:test` queda en verde.

- [x] **T3. Delegar `TagNameField` en `SettingsTextField`.** RF-975
  - Hecho cuando: `TagNameField` no configura su propio `OutlinedTextField` y conserva etiqueta y
    comportamiento.

- [x] **T4. Aplicar el lenguaje de ajustes a `NewFileDialog`.** RF-976…RF-979, RNF-449
  - Hecho cuando: el diálogo usa `SettingsDialogShell`, `SettingsTextField`, `SettingsGroupedCard` y
    `SettingsBadge`, conserva textos, validación, callbacks, `testTag` y acciones, y compila
    `:editor-markup`.

- [x] **T5. Actualizar CI, documentación y memoria.** RF-980, RNF-448
  - Hecho cuando: `test.yml` ejecuta `:tema:test` y `:editor-markup:test`, `AGENTS.md` refleja
    `:tema/components`, la spec 083 queda escrita y `MEMORY.md` se actualiza.

- [x] **T6. Verificación en dispositivo.**
  - Hecho cuando: se comprueba visualmente el diálogo desde el editor y desde la vista Archivos de Main y
    la creación de archivos sigue funcionando.
