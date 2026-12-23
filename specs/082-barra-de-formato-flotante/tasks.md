# Tareas 082 — Barra de formato flotante sobre la nota

- [x] **T1. Hueco flotante compartido y su test de colocación.** RF-962, RF-963, RNF-443
  - Hecho cuando: `FloatingToolbarSlot` vive en `FloatingEditorToolbar.kt` y `FloatingToolbarPlacementTest`
    comprueba centro horizontal, borde inferior y que oculto no se compone.

- [x] **T2. Mover la barra al overlay en el editor de notas.** RF-962…RF-966, RF-968, RF-969
  - Hecho cuando: `NoteEditorScreen` no tiene la barra en `bottomBar`, el contenido aplica `imePadding()`,
    el `Scaffold` usa `contentWindowInsets` explícito y la barra se pinta centrada abajo con la misma
    condición y el mismo aspecto.

- [x] **T3. Reservar el hueco de scroll del último bloque.** RF-967, RNF-442
  - Hecho cuando: `BlockEditor` acepta `bottomContentPadding` (por defecto `0.dp`) y el editor le pasa el
    alto de la barra mientras está visible.

- [x] **T4. Verificación y memoria.** RNF-444
  - Hecho cuando: `FloatingToolbarPlacementTest`/`FloatingToolbarSearchHeightTest` en verde,
    `:app:compileIndependentDebugKotlin` en verde y `MEMORY.md` actualizado.
