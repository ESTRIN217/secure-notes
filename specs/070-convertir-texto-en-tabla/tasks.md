# Tareas 070 — Convertir texto en tabla

- [x] **T1. La detección pura.** RF-758, RF-759, RF-760, RF-761, RF-762
  - Hecho cuando: `TextToTableTest` cubre los cinco separadores, la prioridad, la cabecera automática, el relleno, CRLF y la conservación de estilos.

- [x] **T2. La conversión del bloque.** RF-764
  - Hecho cuando: `convertBlockToTable` vacía el texto, guarda la meta y no toca los demás bloques, con sus pruebas en `EditorLogicTest`.

- [x] **T3. El comando en «Convertir en».** RF-763, RNF-405
  - Hecho cuando: el comando no está en `BLOCK_COMMANDS`, la hoja lo recibe solo cuando la detección funciona y el enrutado lo atiende.

- [x] **T4. Cadenas y documentación.** RNF-402, RNF-403, RNF-404
  - Hecho cuando: las dos cadenas existen en los 9 locales, la compilación independent está en verde y `MEMORY.md` actualizado.
