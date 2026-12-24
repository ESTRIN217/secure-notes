# Tareas 090 — Vista previa Markdown en mitad y mitad

- [x] **T1. Pruebas primero.** RF-1032, RF-1033, RNF-477
  - Hecho cuando: `PreviewLayoutTest` prueba `splitOrientationFor` y la invariante de la vista
    previa exige el `modifier` en la raíz; fallan antes del cambio.
- [x] **T2. Aplicar el modifier en la vista previa.** RF-1032, RF-1034
  - Hecho cuando: `MarkdownPreviewPane` usa `modifier` en el `Box` raíz con y sin contenido.
- [x] **T3. Mitad y mitad vertical en móvil.** RF-1033
  - Hecho cuando: `MarkupEditorApp` usa `Column` + `HorizontalDivider` bajo 600 dp y `Row` +
    `VerticalDivider` desde 600 dp.
- [x] **T4. Pruebas y compilación.** RNF-478
  - Hecho cuando: las pruebas puras dirigidas de `:editor-markup` y `compileDebugKotlin` quedan en
    verde.
- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 090 figura implementada y `MEMORY.md` recoge el cambio.
