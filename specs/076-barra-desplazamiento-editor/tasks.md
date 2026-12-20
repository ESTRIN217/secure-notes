# Tareas — Spec 076

- [x] **T1. Geometría pura de la barra.** RF-826, RF-830, RF-831, RNF-418
  - Hecho cuando: `EditorScrollbarGeometry.kt` calcula thumb y arrastre, y `EditorScrollbarGeometryTest` está en verde.

- [x] **T2. Detección de entrada de precisión.** RF-826, RF-827
  - Hecho cuando: `InputSignals`/`hasPreciseInput` con test, y `rememberPrecisionInput` escanea dispositivos y escucha eventos sin consumirlos.

- [x] **T3. Componente y cableado.** RF-828, RF-829, RF-832, RNF-419, RNF-420
  - Hecho cuando: `EditorScrollbar` pinta, se arrastra y se auto-oculta, y `BlockEditor` lo superpone al borde; `:app:compileIndependentDebugKotlin` en verde.

- [x] **T4. Verificación y memoria.**
  - Hecho cuando: prueba en dispositivo (teclado/ratón lo muestran; táctil puro no) y `MEMORY.md` actualizado.
