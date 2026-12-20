# Tareas 053 — Lenguaje visual de ajustes en las hojas modales

Orden de dependencia. Cada tarea se hace de una en una: primero el test en rojo, después el
código, después la prueba en verde, y se marca aquí.

- [x] **T1. Agrupación pura de acciones.** RF-475
  - `groupByDivider(items, startsGroup)` en `app/src/main/java/com/example/ui/BlockSheetGrouping.kt`.
  - Hecho cuando: `BlockSheetGroupingTest` está en verde con lista vacía, sin divisores, divisor
    inicial ignorado, divisores consecutivos, varios grupos y grupos de uno.

- [x] **T2. Forma por fila de la cuadrícula.** RF-478
  - `gridCardShape(index, total)` en `MoreFormattingSheet.kt`.
  - Hecho cuando: los casos de `GroupedShapeTest` (fila de 2 izquierda/derecha, última fila impar,
    fila de un solo elemento) están en verde.

- [x] **T3. Hoja de ordenar notas.** RF-473, RF-474, RF-481, RF-482
  - Título `titleLarge`, tres filas agrupadas 2 dp y `SortOptionRow` con `Surface` +
    `groupedCardShape`, icono y check en `primary` solo en la activa.
  - Se conservan `testTag`, `onClick` y la persistencia.
  - Hecho cuando: compila y la revisión visual muestra las tres opciones agrupadas sin bordes.

- [x] **T4. Hoja de opciones de bloque.** RF-475, RF-476, RF-477, RF-482
  - `BlockOptionsSheet` agrupa con `groupByDivider` y pinta cada grupo con
    `groupedCardShape`; fila `Surface(onClick, enabled, shape)` con icono `primary`/`error`,
    alpha si deshabilitada e interruptor cuando toca.
  - `BlockOptionsSheetDivider` sigue público y `contentAfterActions` intacto.
  - Hecho cuando: compila y una acción deshabilitada, una peligrosa y una con interruptor se
    comportan como antes.

- [x] **T5. Menú de insertar bloque.** RF-478, RF-481
  - `SettingsSectionHeader` para las secciones; tarjetas `surfaceContainer` sin borde con
    `gridCardShape` por fila; iconos en `primary`.
  - Hecho cuando: compila y la cuadrícula muestra filas unidas y la última tarjeta impar con su
    forma exterior completa.

- [x] **T6. Hoja de añadir archivo.** RF-479, RF-480, RF-481
  - `SettingsActionRow` para imagen/vídeo/archivo (grupo 2 + grupo 1) y
    `SettingsGroupedCard` para el grabador; fuera `AttachmentOptionCard` y el divisor.
  - Se conservan los `testTag` del grabador y del reproductor.
  - Hecho cuando: compila y grabar, detener, reproducir, adjuntar y descartar siguen funcionando.

- [x] **T7. Invariante de fuentes.** RNF-267
  - `SheetsSettingsLanguageInvariantsTest` vigila `SortOptionRow`, `BlockOptionsSheet`,
    `MoreFormattingSheet` y `NoteEditorVoiceFileSheet`.
  - Retirar `MoreFormattingSheet.kt` de `filesWithoutRows` en `SettingsComponentsInvariantsTest`.
  - Hecho cuando: la invariante falla si se reintroduce `OutlinedCard` en esas filas y pasa con
    el código de T3…T6.

- [x] **T8. (Enmienda) Cuadrícula agrupada por fila y columna.** RF-478
  - `gridCardShape` combina índice de fila y de columna (solo los extremos exteriores), 2 dp en
    ambos ejes y radios compartidos con ajustes.
  - Hecho cuando: `GroupedShapeTest` cubre la cuadrícula 2×2, la fila intermedia totalmente
    interna, la fila impar final y la de uno; la invariante vigila la llamada `shape = gridCardShape(`.

- [x] **T10. (Enmienda 053a) Tarjetas de sesión agrupadas.** RF-483, RF-484, RF-486
  - `ChatSessionCard` gana `shape`; historial (fijadas y resto) y búsqueda con `itemsIndexed` y 2 dp; rail con `itemsIndexed`; la sesión activa pierde el borde.
  - Hecho cuando: las cuatro listas comparten esquinas exteriores solo en los extremos y la activa se distingue por color.

- [x] **T11. (Enmienda 053a) Menú ⋮ con el lenguaje de ajustes.** RF-485
  - `SheetAction` pasa a `SettingsActionRow` con `groupedCardShape(index, 4)`, 2 dp y 16 dp laterales.
  - Hecho cuando: `SheetsSettingsLanguageInvariantsTest` cubre la enmienda y `:app:compileIndependentDebugKotlin` queda en verde.

- [x] **T12. (Enmienda 053b) Forma agrupada local del editor.** RNF-270
  - `GroupedShapes.kt` en `:editor-de-codigo` con los radios 22/6 y su test JVM.
  - Hecho cuando: `GroupedShapesTest` cubre grupo de uno, extremos y unión intermedia.

- [x] **T13. (Enmienda 053b) Hoja de archivos del editor.** RF-487, RF-488, RF-489
  - Buscador redondeado, cabecera de sección, filas agrupadas 2 dp, sin divisor y sin monoespaciada; se conservan filtro, selección, borrado y botones.
  - Hecho cuando: la hoja compila y la lista se ve como un bloque agrupado.

- [x] **T14. (Enmienda 053b) Diálogo de gestionar etiquetas.** RF-490, RF-491, RF-492
  - Superficie redondeada sin borde, etiquetas agrupadas y acciones de editar/borrar de 48 dp.
  - Hecho cuando: compila y el borrado sigue pidiendo confirmación.

- [x] **T16. (Enmienda 053b) Diálogos de crear y editar etiqueta.** RF-493, RF-494, RNF-273
  - `TagDialogParts.kt` con superficie, campo de nombre y selector de color; los dos diálogos dejan el `OutlinedCard` con borde y la lista de colores duplicada.
  - Hecho cuando: `CreateTagDialog.kt` y `EditTagDialog.kt` entran en `SettingsComponentsInvariantsTest` y la app compila.

- [x] **T15. (Enmienda 053b) Invariante y verificación.** RNF-271, RNF-272
  - `ManageTagsDialog.kt` entra en `SettingsComponentsInvariantsTest`.
  - Hecho cuando: las pruebas dirigidas de los dos módulos y `compileIndependentDebugKotlin` quedan en verde.

- [x] **T9. Verificación y cierre.** RNF-268
  - `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.BlockSheetGroupingTest" --tests "com.example.GroupedShapeTest" --tests "com.example.SheetsSettingsLanguageInvariantsTest"`
  - `./gradlew :app:compileIndependentDebugKotlin`
  - Hecho cuando: ambas órdenes terminan en verde, el usuario revisa las hojas en dispositivo y
    `MEMORY.md` queda actualizado.

- [x] **T17. (Enmienda 053c) Hoja de color con el lenguaje de ajustes.** RF-495…RF-500, RNF-274, RNF-275
  - Cabeceras de sección, paleta en tarjeta agrupada con muestras de 48 dp descritas con su hex,
    «Color Picker» y «Use Default» como filas de acción, y selector HSV en tarjeta de contenido
    especial; fuera el divisor y los `OutlinedButton`.
  - Hecho cuando: la hoja compila y conserva la paleta, los textos, los eventos y que elegir un color no la cierre.

- [x] **T18. (Enmienda 053c) Invariante y verificación.** RNF-276
  - `TextBgColorSheet.kt` entra en `SheetsSettingsLanguageInvariantsTest`.
  - Hecho cuando: la prueba dirigida y la compilación del flavor independent quedan en verde.

- [x] **T19. (Enmienda 053d) Hoja de fuente con el lenguaje de ajustes.** RF-501…RF-505, RNF-277, RNF-278
  - `FontSizeSheet` con cabeceras de sección, familias y tamaños como `SettingsActionRow` agrupadas
    a 2 dp, y `titleFontFamily` opcional en la fila compartida para previsualizar la familia; fuera
    el divisor y los `Text` pulsables.
  - Hecho cuando: la hoja compila y elegir familia o tamaño sigue aplicando y cerrando.

- [x] **T20. (Enmienda 053d) Invariante y verificación.** RNF-279
  - `FontSizeSheet.kt` entra en `SheetsSettingsLanguageInvariantsTest`.
  - Hecho cuando: la prueba dirigida y la compilación del flavor independent quedan en verde.

- [x] **T21. (Enmienda 053e) Selector de notas compartido.** RF-506…RF-510, RNF-280, RNF-281
  - `NotePickerSheet.kt` con la UI única y los dos envoltorios; fuera `PageLinkNotePickerSheet.kt`
    y la hoja duplicada de `AiChatScreen.kt`.
  - Hecho cuando: el enlace inline usa buscador y filas agrupadas, y `NotePickerFilterTest` queda en verde.

- [x] **T22. (Enmienda 053e) Invariante y verificación.** RNF-282
  - `SheetsSettingsLanguageInvariantsTest` apunta al archivo nuevo y cubre las dos hojas.
  - Hecho cuando: la prueba dirigida y la compilación del flavor independent quedan en verde.

- [x] **T23. (Enmienda 053f) Shell de diálogo compartido.** RNF-283
  - `TagDialogShell` → `SettingsDialogShell` en las partes de etiqueta y sus dos diálogos.
  - Hecho cuando: etiquetas compilan y el invariante apunta al nombre nuevo.

- [x] **T24. (Enmienda 053f) Diálogo de ecuación con el lenguaje de ajustes.** RF-511…RF-515, RNF-284, RNF-285
  - Campo redondeado, vista previa agrupada, acciones al pie y fuera el `AlertDialog`.
  - Hecho cuando: la prueba dirigida y la compilación del flavor independent quedan en verde.

- [x] **T25. (Enmienda 053g) Diálogo de más opciones con el lenguaje de ajustes.** RF-516…RF-521, RNF-286, RNF-287
  - `SettingsDialogShell`, fecha como texto, cabecera de compartir y borrar como fila de error agrupada; fuera borde, chip y divisor.
  - Hecho cuando: los textos, eventos, testTag y exportaciones se conservan y el diálogo compila.

- [x] **T26. (Enmienda 053g) Invariante y verificación.** RNF-288
  - `MoreOptionsDialog.kt` entra en `SheetsSettingsLanguageInvariantsTest`.
  - Hecho cuando: la prueba dirigida y la compilación del flavor independent quedan en verde.
