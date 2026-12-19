# Tareas 071 — La selección del IME llega ordenada

- [x] **T1. La ordenación pura del rango.** RF-769, RNF-407, RNF-408
  - Hecho cuando: `SelectionRangeTest` cubre rango ordenado, invertido, colapsado y negativos.

- [x] **T2. El campo informa el rango ordenado.** RF-769
  - Hecho cuando: el puente y `onFocusChanged` emiten `orderedSelection(...)` y el campo no cambia su dirección interna.

- [x] **T3. El colapso por pérdida de foco no se reenvía.** RF-770
  - Hecho cuando: la decisión se toma un frame después, con el foco ya actualizado, sin importar el orden de los avisos.

- [x] **T4. Cierre.** RF-771, RNF-407, RNF-408
  - Hecho cuando: compilación independent y pruebas puras en verde, spec 071 y `MEMORY.md` actualizados.
