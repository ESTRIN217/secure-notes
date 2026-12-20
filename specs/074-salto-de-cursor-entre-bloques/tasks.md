# Tareas — Spec 074

- [x] **T1. Pieza pura del salto.** RF-807, RF-808, RF-809, RF-810, RF-811, RF-812, RF-813, RNF-412
  - Hecho cuando: `BlockJump.kt` decide destino, borde del campo y borde de la tabla; `BlockJumpTest` en verde.

- [x] **T2. Foco real y posición en bloques de un solo campo.** RF-807, RF-808, RF-816, RF-817
  - Hecho cuando: subir/bajar entre bloques de texto mueve el cursor al final/inicio y conserva el teclado; `BlockEditor` usa la petición de foco única.

- [x] **T3. Desplegable campo a campo.** RF-814, RF-815
  - Hecho cuando: bajar entra al resumen, subir al contenido si está abierto, y resumen ↔ contenido se conectan.

- [x] **T4. Tabla con entrada y salida.** RF-812, RF-813
  - Hecho cuando: bajar entra a la primera celda, subir a la última, y desde los bordes la flecha sale de la tabla.

- [x] **T6. Flechas laterales en la tabla (enmienda 074a).** RF-818, RF-819, RF-820, RF-821
  - Hecho cuando: al final de una fila la flecha derecha envuelve a la siguiente (y la izquierda al principio a la anterior), solo sale al bloque en los extremos de la tabla, y con Shift no sale.

- [x] **T5. Validación y memoria.** RNF-413, RNF-414, RNF-415
  - Hecho cuando: `:app:compileIndependentDebugKotlin` y los tests dirigidos están en verde, y `MEMORY.md` recoge la entrega.
