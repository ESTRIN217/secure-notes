# Tareas 066 — Texto enriquecido en las celdas de tabla

- [x] **T1. Las piezas puras del enriquecido.** RF-730, RF-731, RF-732, RF-733
  - Hecho cuando: `TableRichTextTest` cubre la proyección, la caída al plano, la serialización y la matriz canónica.

- [x] **T2. Las operaciones estructurales.** RF-734
  - Hecho cuando: insertar, borrar y mover fila y columna tienen prueba y la matriz vacía sigue vacía.

- [x] **T3. `TableData` con `richRows`.** RF-730, RF-731, RF-734, RNF-385
  - Hecho cuando: `TableDataTest` comprueba ida y vuelta del JSON, que una tabla sin ricas no escribe `richRows` y que la proyección plana queda sincronizada.

- [x] **T4. `TableBlockState` mantiene las dos representaciones.** RF-734, RF-739
  - Hecho cuando: cada mutador de filas y columnas actualiza la matriz rica y `reloadFrom` compara también el enriquecido.

- [x] **T5. La celda es el campo compartido.** RF-735, RF-736, RF-737, RF-738
  - Hecho cuando: `TableCell` usa `EditableTextBlock`, la cabecera no lleva negrita y `SheetsSettingsLanguageInvariantsTest` lo vigila.

- [x] **T6. La navegación entre celdas se conserva.** RF-739
  - Hecho cuando: Enter, Tab y flechas usan `cellMoveFor` y el foco viaja con `requestFocus`, sin un `FocusRequester` por celda.

- [x] **T7. Cierre.** RNF-384, RNF-388, RNF-389
  - Hecho cuando: la compilación independent y las pruebas puras quedan en verde, la 062 queda enmendada y `MEMORY.md` actualizado.

## Enmienda 066a

- [x] **T8. Exportadores con formato.** RF-747, RNF-394
  - Hecho cuando: Markdown, HTML y PDF convierten cada celda con sus tramos ricos y las pruebas de exportación cubren una celda rica.

- [x] **T9. Las salidas planas no cambian.** RF-748
  - Hecho cuando: TXT/TTS y la vista de lectura siguen leyendo `rows` y sus pruebas siguen en verde.
