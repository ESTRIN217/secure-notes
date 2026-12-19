# Tareas 073 — Arrastre de bloques suave

- [x] **T1. Funciones puras del arrastre.** RF-776, RF-777, RF-783, RF-784
  - Hecho cuando: `dragTargetIndex`, `dropIndicatorOffset`, `autoScrollStep`, `blockTop` y
    `movedHeights` existen en `ui/editor/BlockDrag.kt` sin importar `android`.
- [x] **T2. Pruebas puras (en rojo antes de T1).** RF-776, RF-777, RNF-412
  - Hecho cuando: `BlockDragTest` cubre ambos sentidos, límites, alturas distintas, un solo
    bloque y la coincidencia indicador/posición final; `:app:testIndependentDebugUnitTest` verde.
- [x] **T3. Estado del arrastre y lecturas diferidas.** RF-775, RF-781, RNF-411
  - Hecho cuando: `BlockDragState` sustituye a `DragState` y el offset solo se lee en
    `graphicsLayer`, el `Canvas` y corrutinas (sin lecturas en composición).
- [x] **T4. Alturas reales e indicador overlay.** RF-776, RF-777
  - Hecho cuando: los bloques se miden con `onGloballyPositioned` y el indicador se pinta en un
    `Canvas` superpuesto, sin `HorizontalDivider` dentro del bloque.
- [x] **T5. Háptica al iniciar y al cambiar de destino.** RF-780
  - Hecho cuando: la pulsación larga vibra al empezar el arrastre y al cruzar cada destino.
- [x] **T6. Auto-scroll con compensación del offset.** RF-779
  - Hecho cuando: mantener el dedo cerca del borde desplaza la lista y el bloque sigue bajo el
    dedo; en los extremos de la lista no pasa nada.
- [x] **T7. Soltar y asentar con animación.** RF-778, RF-784, RF-782
  - Hecho cuando: al soltar el bloque queda en el destino del indicador y el offset se anima a 0
    en 150 ms; sin cambio de destino no hay animación; un solo bloque no se mueve.
- [x] **T8. Verificación final.** RNF-413, RNF-414
  - Hecho cuando: `:app:compileIndependentDebugKotlin` y las pruebas dirigidas están en verde y
    `MEMORY.md` queda actualizado.
- [x] **T9. Identidad estable en `DataBlock`.** RF-785, RF-786, RNF-416
  - Hecho cuando: `id` fuera de la igualdad, `copy` lo conserva y `duplicate()` lo renueva.
- [x] **T10. Claves de composición y alturas por identidad.** RF-785
  - Hecho cuando: `key(block.id)`, `blockHeights` por id y el índice del gesto se lee al usarlo.
- [x] **T11. Cierre de teclado, toolbar y selección al arrastrar.** RF-787, RF-788
  - Hecho cuando: el long-press y el tirador de la tabla ocultan la toolbar, quitan foco y
    desactivan el bloque; el toque no activa mientras se arrastra o asienta.
- [x] **T12. Posición inicial del dedo y limpieza del estado.** RF-789
  - Hecho cuando: `start` recibe la Y inicial (o `NaN`) y `stop` la limpia.
- [x] **T13. Pruebas puras de la enmienda.** RNF-415
  - Hecho cuando: `BlockDragTest` y `DataBlockIdentityTest` están en verde.
- [x] **T14. Limpieza de selección al empezar y al soltar.** RF-790, RF-792
  - Hecho cuando: se vacía `pendingSelection`, se limpia la selección activa y se oculta la
    toolbar al iniciar, al soltar y al terminar el asentamiento.
- [x] **T15. Toolbar suprimida mientras dura el arrastre.** RF-791
  - Hecho cuando: un bucle por frame la oculta mientras `isDragging` y se cancela al terminar.
- [x] **T16. Sin foco ni selección inicial durante el arrastre.** RF-793
  - Hecho cuando: `requestFocus` e `initialSelection` se apagan mientras se arrastra.
- [x] **T17. Hueco continuo y bloque opaco.** RF-794, RNF-417
  - Hecho cuando: `gapShift` es pura y probada, se lee en `graphicsLayer` y el bloque sujetado
    se pinta con fondo opaco y sombra.
- [x] **T18. Verificación de la enmienda.** RNF-417
  - Hecho cuando: `:app:compileIndependentDebugKotlin` y las pruebas dirigidas están en verde.
- [x] **T19. Cierre de foco, teclado y selección al arrastrar.** RF-795
  - Hecho cuando: se ocultan toolbar y teclado, se quita el foco y `activeSelection` y la
    selección pendiente quedan vacías.
- [x] **T20. Campos sin selección ni foco durante el arrastre.** RF-796, RNF-418
  - Hecho cuando: `EditableTextBlock` y `EditableCollapsibleBlock` reciben `isDragging` y
    colapsan la selección sin reabrir la toolbar ni pedir foco.
- [x] **T21. Activación del destino al terminar el asentamiento.** RF-797
  - Hecho cuando: `commitBlockDrop` no activa el destino y el efecto de asentamiento lo hace al
    final, ocultando la toolbar otra vez.
- [x] **T22. Debounce en pausa durante el arrastre.** RF-798
  - Hecho cuando: `syncActiveBlock()` del debounce se salta mientras `dragging` está activo.
- [x] **T23. Señal de arrastre conectada al estado del editor.** RF-795, RF-797
  - Hecho cuando: `endTextInteraction` marca `dragging`, y el asentamiento la desmarca antes
    de reactivar el destino.
- [x] **T24. Bloques de solo lectura inertes y sin publicar selección.** RF-799, RF-800
  - Hecho cuando: `ReadOnlyTextBlock` ignora el toque con `isDragging`, y `setContentValue` /
    `publishPendingSelection` no hacen nada mientras `dragging`.
- [x] **T25. Sin restauración de selección durante el arrastre.** RF-797
  - Hecho cuando: `switchActiveBlock` no reenfoca ni restaura `contentValue`/`activeSelection`
    mientras `dragging`.
- [x] **T26. Sin reactivación al terminar el asentamiento.** RF-801 (sustituye a RF-797)
  - Hecho cuando: el efecto de asentamiento sólo detiene el estado, oculta la toolbar y limpia
    la selección; no activa ningún bloque.
- [x] **T27. Campos inertes durante el arrastre.** RF-802
  - Hecho cuando: el bloque corta el foco de todos sus campos (`focusProperties`) y el campo
    de texto principal está en solo lectura mientras se arrastra.
- [x] **T28. El soltar no reactiva el bloque.** RF-803
  - Hecho cuando: el UP se consume si el arrastre empezó y el bloque no pasa a edición al soltar.
- [x] **T29. Long-press por tiempo.** RF-804
  - Hecho cuando: el arrastre arranca a los 500 ms con el dedo quieto, usando el `withTimeout` del
    scope de puntero y capturando su `PointerEventTimeoutCancellationException`.
- [x] **T30. Condición de arrastre corregida.** RF-805
  - Hecho cuando: texto y dibujo se arrastran en modo lectura y no en edición.
- [x] **T31. Manejador blindado durante el gesto.** RF-806
  - Hecho cuando: el `pointerInput` sigue montado mientras `dragState.isDragging`.
