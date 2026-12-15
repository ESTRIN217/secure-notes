# Tareas 061 — Lenguaje visual de ajustes en los bloques

Cada tarea se hace de una en una: primero el test en rojo cuando aplique, después el código, y se
marca aquí.

- [x] **T1. Bloque desplegable en edición.** RF-617, RF-618, RF-619, RF-622, RF-623
  - `EditableCollapsibleBlock` sobre `Surface` con `groupedCardShape(0, 1)` y `surfaceContainer`;
    cabecera 18/14 con `IconButton` de 48 dp, chevron de 22 dp y texto en 56 dp; contenido alineado.
  - Hecho cuando: compila y el bloque se expande y colapsa desde el chevron, con el resumen y el
    contenido editables como antes.

- [x] **T2. Bloque desplegable en lectura.** RF-617, RF-620, RF-621, RF-623
  - `renderCollapsibleBlock` con la misma superficie y alineado; cabecera completa pulsable y
    descripción de accesibilidad conservada.
  - Hecho cuando: compila y la vista de lectura alterna el bloque al pulsar la cabecera.

- [x] **T3. Verificación visual.** RNF-331…335
  - Hecho cuando: el usuario revisa el bloque en dispositivo con fuente normal y grande, y
    `MEMORY.md` queda actualizado. ✅ Verificado en dispositivo (2026-12-13).

- [x] **T4. (Enmienda 061a) Ediciones del parser.** RF-625, RNF-336
  - `ParseResult.edits` con el rango oculto y su glifo visible; test de la propiedad en `RichTextParserTest`.
  - Hecho cuando: aplicar las ediciones al texto original da el texto visible en todos los casos de prueba.

- [x] **T5. (Enmienda 061a) Bloque desplegable con TextFieldState.** RF-624, RF-626
  - Resumen y contenido con `TextFieldState`, `OutputTransformation`, teclado y foco sobre el estado; fuera la supresión del archivo.
  - Hecho cuando: compila y se conservan split, foco, cursor y navegación entre bloques.

- [x] **T6. (Enmienda 061a) Invariante y verificación.** RNF-337
  - `TextFieldStateMigrationInvariantsTest` sobre el archivo migrado.
  - Hecho cuando: las pruebas dirigidas y `:app:compileIndependentDebugKotlin` quedan en verde.

- [x] **T7. (Ampliación 061a) Cursor en todos los bloques y deshacer de la barra flotante.** RF-627, RF-629
  - `textCursorBrush` compartido en los bloques editables y `TextFieldUndoController` que enlaza la barra flotante con el campo enfocado; se conservan Ctrl+Z/Ctrl+Y.
  - Hecho cuando: compila sin avisos y la barra deshace en el campo antes que en el historial.

- [x] **T8. (Enmienda 061b) Bloques página y enlace a página.** RF-630, RF-631, RF-635
  - Fila común `Surface` + `groupedCardShape(0, 1)` + `surfaceContainer`, 18/14, icono 22 dp en objetivo de 48 y acción final.
  - Hecho cuando: compila y navegar, abrir la hoja de icono y editar el enlace siguen funcionando.

- [x] **T9. (Enmienda 061b) Hoja de cambio de icono.** RF-632, RF-633, RF-634
  - Cabecera y pestañas con tipografía del tema, sin divisor; rejillas con superficies del tema y 48 dp; subida con `SettingsActionRow` y campo redondeado.
  - Hecho cuando: compila y elegir emoji/icono, subir imagen, aplicar enlace, cancelar y borrar funcionan como antes.

- [x] **T10. (Enmienda 061b) Invariante y verificación.** RNF-338
  - `SheetsSettingsLanguageInvariantsTest` cubre las ramas de página y la hoja.
  - Hecho cuando: `:app:compileIndependentDebugKotlin` y las pruebas dirigidas quedan en verde.

- [x] **T11. (Enmienda 061c) Agrupación pura de bloques.** RNF-339
  - `BlockGrouping.kt` + `BlockGroupingTest`.
  - Hecho cuando: los casos de racha, separación y grupo de uno están en verde.

- [x] **T12. (Enmienda 061c) Esquinas y márgenes del grupo.** RF-636, RF-637, RF-638
  - `BlockEditor` reparte la forma y ajusta 2 dp dentro / 8 dp fuera; el desplegable recibe `shape`.
  - Hecho cuando: compila y tres bloques seguidos se ven como un solo grupo.

- [x] **T13. (Enmienda 061c) Invariante y verificación.** RNF-339
  - Invariante de fuentes y compilación del flavor independent.
  - Hecho cuando: las pruebas dirigidas y `:app:compileIndependentDebugKotlin` quedan en verde.

- [x] **T15. (Enmienda 061d) Lectura, métrica de página y agrupado.** RF-641, RF-642, RNF-341
  - `ReadOnlyTextBlock` con el mismo contenedor e iconos; fila de 48 dp de guía y 2 dp verticales; cita y destacado en los tipos expresivos.
  - Hecho cuando: el bloque se ve igual con foco y sin él, y se agrupa con los demás expresivos.

- [x] **T14. (Enmienda 061d) Destacado y cita.** RF-639, RF-640, RNF-340
  - Contenedor `Surface` agrupado para los dos tipos, icono de 22 dp y fuera las barras laterales.
  - Hecho cuando: compila y los dos bloques se ven como filas de ajustes.

- [x] **T16. (Enmienda 061e) Paleta única y etiquetas.** RF-660, RNF-348, RNF-349
  - `ui/drawing/DrawingPalette.kt` con los siete colores, sus etiquetas y los tokens del papel; cadenas que faltan en los 9 locales; el lienzo lee la misma lista.
  - Hecho cuando: `DrawingPaletteTest` está en verde y no queda ninguna lista de colores duplicada.

- [x] **T17. (Enmienda 061e) Bloque en edición.** RF-653…660, RF-662, RF-663
  - `Surface` agrupada, papel en `controlShape`, «más» de 48 dp, herramientas como filas y paleta `selectable` de 48 dp.
  - Hecho cuando: compila y dibujar, deshacer, limpiar, elegir color y grosor siguen funcionando.

- [x] **T18. (Enmienda 061e) Bloque en lectura.** RF-661, RF-662
  - `renderDrawingBlock` sobre la superficie agrupada y el papel compartido, sin borde ni `Color.LightGray`.
  - Hecho cuando: compila y la leyenda y la navegación al lienzo se conservan.

- [x] **T19. (Enmienda 061e) Invariante y verificación.** RNF-350, RNF-351, RNF-352
  - Casos del dibujo en `SheetsSettingsLanguageInvariantsTest`, pruebas puras dirigidas y compilación independent.
  - Hecho cuando: las pruebas y la compilación quedan en verde y `MEMORY.md` está actualizado. ✅ Verificado en dispositivo (2026-12-14).

- [x] **T20. (Enmienda 061f) Leyenda con TextFieldState.** RF-664, RF-665
  - `rememberTextFieldState`, puente `snapshotFlow` + `rememberUpdatedState`, foco y sincronización externa; fuera la supresión de cabecera.
  - Hecho cuando: compila sin supresión y la leyenda conserva texto, cursor, foco y aviso de cambios.

- [x] **T21. (Enmienda 061f) Dibujo en el grupo expresivo.** RF-666, RF-667
  - `DRAWING` en `expressiveBlockTypes`; `BlockEditor` pasa `groupShape`; el bloque recibe `shape` y pierde su margen propio.
  - Hecho cuando: tres bloques expresivos consecutivos con un dibujo se pintan como un solo grupo.

- [x] **T22. (Enmienda 061f) Invariantes y verificación.** RNF-353, RNF-354
  - Caso del dibujo en `BlockGroupingTest`, invariante de la leyenda migrada y compilación independent.
  - Hecho cuando: las pruebas dirigidas y la compilación quedan en verde y `MEMORY.md` está actualizado.

- [x] **T23. (Enmienda 061g) Bloque imagen en edición.** RF-668…673, RNF-355
  - Superficie agrupada con `shape`, imagen en `controlShape` con ajuste contenido, estados con tokens opacos, acciones de 48 dp y leyenda con `TextFieldState`; fuera el borde activo y la píldora con alfa.
  - Hecho cuando: compila sin supresión y abrir, sustituir, alinear, describir, duplicar, mover y borrar siguen funcionando.

- [x] **T24. (Enmienda 061g) Lectura y overlay compartido.** RF-669, RF-670, RNF-358
  - `renderImageBlock` con la superficie agrupada y el ajuste contenido; overlay de medios con botones de 48 dp y fondo opaco.
  - Hecho cuando: compila y borrar y más funcionan en imagen, vídeo, audio, archivo y dibujo.

- [x] **T25. (Enmienda 061g) Grupo expresivo.** RF-671
  - `IMAGE` en `expressiveBlockTypes`, `BlockEditor` pasa `groupShape` y el bloque lo usa.
  - Hecho cuando: imagen y otro expresivo consecutivos se pintan como un solo grupo.

- [x] **T26. (Enmienda 061g) Invariantes y verificación.** RNF-356, RNF-357
  - Caso de imagen en `BlockGroupingTest`, invariante de superficie y ajuste, y prueba de la leyenda migrada.
  - Hecho cuando: las pruebas dirigidas y la compilación quedan en verde y `MEMORY.md` está actualizado.

- [x] **T27. (Enmienda 061h) Bloque de vídeo en edición.** RF-674…677, RF-679, RF-680
  - Superficie agrupada con `shape`, área 16:9 en `controlShape` con fondo opaco, play opaco, acción de 48 dp y leyenda con `TextFieldState`; fuera el borde activo y los colores con alfa.
  - Hecho cuando: compila sin supresión y abrir, sustituir, alinear, describir, duplicar, mover y borrar siguen funcionando.

- [x] **T28. (Enmienda 061h) Lectura.** RF-674, RF-675, RF-676, RNF-362
  - `renderVideoBlock` con la superficie agrupada, fondo opaco, play opaco y leyenda del tema, conservando 16:9 y el overlay compartido.
  - Hecho cuando: compila y el vídeo se abre en el visor o fuera según la URL.

- [x] **T29. (Enmienda 061h) Grupo expresivo.** RF-678
  - `VIDEO` en `expressiveBlockTypes`, `BlockEditor` pasa `groupShape` y el bloque lo usa.
  - Hecho cuando: vídeo y otro expresivo consecutivos se pintan como un solo grupo.

- [x] **T30. (Enmienda 061h) Invariantes y verificación.** RNF-359, RNF-360, RNF-361
  - Caso de vídeo en `BlockGroupingTest`, invariante de superficie y opacidad, y prueba de la leyenda migrada.
  - Hecho cuando: las pruebas dirigidas y la compilación quedan en verde y `MEMORY.md` está actualizado.

- [x] **T31. (Enmienda 061i) Bloque de audio en edición.** RF-681, RF-682, RF-685
  - Superficie agrupada con `shape`, fila de reproducción dentro con objetivos de 48 dp, hueco como fila y fuera el borde y los fondos con alfa.
  - Hecho cuando: compila y reproducir, pausar, buscar, velocidad, guardar, sustituir y borrar siguen funcionando.

- [x] **T32. (Enmienda 061i) Lectura.** RF-684
  - `renderAudioBlock` sobre la superficie agrupada, con el reproductor compartido y su overlay intactos.
  - Hecho cuando: compila y el audio se reproduce desde la nota.

- [x] **T33. (Enmienda 061i) Grupo expresivo.** RF-683
  - `AUDIO` en `expressiveBlockTypes`, `BlockEditor` pasa `groupShape` y el bloque lo usa.
  - Hecho cuando: audio y otro expresivo consecutivos se pintan como un solo grupo.

- [x] **T34. (Enmienda 061i) Invariantes y verificación.** RNF-363, RNF-364, RNF-365
  - Caso de audio en `BlockGroupingTest` e invariante de superficie y opacidad.
  - Hecho cuando: las pruebas dirigidas y la compilación quedan en verde y `MEMORY.md` está actualizado.

- [x] **T35. (Enmienda 061j) Bloque de código.** RF-686…688, RF-691, RF-692
  - Superficie agrupada con `shape`, cabecera de fila con icono de 22 dp, idioma y más de 48 dp, sin divisor, área de código en forma de control y leyenda con `TextFieldState`.
  - Hecho cuando: compila sin supresión y el idioma, el contenido, la copia, el ajuste y los números de línea siguen funcionando.

- [x] **T36. (Enmienda 061j) Hoja de idioma.** RF-690
  - Filas de selección agrupadas con `groupedCardShape`, 2 dp de separación y estado de seleccionado; fuera la fila propia y el título centrado.
  - Hecho cuando: compila y elegir un idioma lo aplica y cierra la hoja.

- [x] **T37. (Enmienda 061j) Grupo expresivo.** RF-689
  - `CODE_BLOCK` en `expressiveBlockTypes`, `BlockEditor` pasa `groupShape` y el bloque lo usa.
  - Hecho cuando: código y otro expresivo consecutivos se pintan como un solo grupo.

- [x] **T38. (Enmienda 061j) Invariantes y verificación.** RNF-366, RNF-367, RNF-368
  - Caso de código en `BlockGroupingTest`, invariante del bloque y la hoja, y prueba de la leyenda migrada.
  - Hecho cuando: las pruebas dirigidas y la compilación quedan en verde y `MEMORY.md` está actualizado.

- [x] **T39. (Enmienda 061k) Bloque de archivo en edición.** RF-693, RF-694, RF-697, RF-698
  - Superficie agrupada con `shape`, color del usuario en el fondo, chip de icono del tema, «más» de 48 dp y leyenda con `TextFieldState`; fuera el borde activo y la forma literal.
  - Hecho cuando: compila sin supresión y abrir, sustituir, renombrar, cambiar color, describir, duplicar, mover y borrar siguen funcionando.

- [x] **T40. (Enmienda 061k) Lectura con acciones en la fila.** RF-696
  - `renderFileBlock` sobre la superficie agrupada, con «más» y borrar como `IconButton` finales de 48 dp en vez de overlay.
  - Hecho cuando: compila y las dos acciones funcionan sin tapar el nombre.

- [x] **T41. (Enmienda 061k) Grupo expresivo.** RF-695
  - `FILE` en `expressiveBlockTypes`, `BlockEditor` pasa `groupShape` y el bloque lo usa.
  - Hecho cuando: archivo y otro expresivo consecutivos se pintan como un solo grupo.

- [x] **T42. (Enmienda 061k) Invariantes y verificación.** RNF-369, RNF-370, RNF-371
  - Caso de archivo en `BlockGroupingTest`, invariante de superficie y forma, y prueba de la leyenda migrada.
  - Hecho cuando: las pruebas dirigidas y la compilación quedan en verde y `MEMORY.md` está actualizado.

- [x] **T43. (Enmienda 061l) Bloque marcador en edición.** RF-699, RF-700, RF-703, RF-704
  - Superficie agrupada con `shape`, color del usuario en el fondo, contenedor de icono solo activo, tipografía de fila, «más» de 48 dp y leyenda con `TextFieldState`; fuera el borde activo y la forma literal.
  - Hecho cuando: compila sin supresión y abrir, mención, color, describir, sustituir, refrescar, duplicar, mover y borrar siguen funcionando.

- [x] **T44. (Enmienda 061l) Lectura con acciones en la fila.** RF-702
  - `renderBookmarkBlock` sobre la superficie agrupada, con icono desnudo y «más» y borrar como `IconButton` finales de 48 dp.
  - Hecho cuando: compila y las acciones funcionan sin tapar el título y abriendo la URL.

- [x] **T45. (Enmienda 061l) Grupo expresivo.** RF-701
  - `BOOKMARK` en `expressiveBlockTypes`, `BlockEditor` pasa `groupShape` y el bloque lo usa.
  - Hecho cuando: marcador y otro expresivo consecutivos se pintan como un solo grupo.

- [x] **T46. (Enmienda 061l) Invariantes y verificación.** RNF-372, RNF-373, RNF-374
  - Caso de marcador en `BlockGroupingTest`, invariante de superficie y forma, y prueba de la leyenda migrada.
  - Hecho cuando: las pruebas dirigidas y la compilación quedan en verde y `MEMORY.md` está actualizado.
