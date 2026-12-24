# Tareas 088 — FilesPanel con los componentes compartidos

- [x] **T1. Invariante de fuentes de FilesPanel.** RF-1017…RF-1025, RNF-469
  - Hecho cuando: `FilesPanelInvariantsTest` falla en rojo antes de migrar el panel y comprueba las
    piezas compartidas, la ausencia de duplicados locales y los `testTag`.
- [x] **T2. Sustituir buscador y cabecera.** RF-1017, RF-1018, RF-1025
  - Hecho cuando: `FilesPanel.kt` llama a `SettingsSearchBar` y `SettingsSectionHeader`, elimina
    `FilesFilterField` y usa clave + `contentType` en la lista.
- [x] **T3. Migrar la fila de archivo.** RF-1019…RF-1023
  - Hecho cuando: `FileItemRow` usa `SettingsSelectionRow` con subtítulo unificado, borrado en
    `trailing`, misma selección/callbacks y conserva los `testTag`; el estado vacío queda intacto.
- [x] **T4. Compilación y pruebas dirigidas.** RNF-470
  - Hecho cuando: `:editor-markup:testDebugUnitTest`, `:tema:testDebugUnitTest`, invariantes
    dirigidas de `:app` y compilación `independent`/`full` quedan en verde.
- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 088 figura implementada y `MEMORY.md` recoge la deduplicación.
