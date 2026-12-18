# Tareas 069 — El lenguaje de ajustes en las hojas de opciones de bloque

- [x] **T1. Las extensiones con valores por defecto.** RF-753
  - Hecho cuando: `SettingsActionRow` admite `enabled`, `titleColor` y `trailingArrow` sin cambiar ninguna llamada existente de ajustes.

- [x] **T2. La hoja compartida usa las filas de ajustes.** RF-753, RF-754, RF-755
  - Hecho cuando: `BlockSheetRow` elige entre selección, interruptor y acción, y desaparece la fila propia.

- [x] **T3. La tabla y el audio se agrupan como ajustes.** RF-756
  - Hecho cuando: el color de la tabla va con cabecera de sección y tarjeta agrupada, y las acciones del audio con `SettingsActionRow`.

- [x] **T4. Sin cambios de comportamiento.** RF-757
  - Hecho cuando: las acciones, el orden y los callbacks de cada hoja son los mismos (las llamadas a `BlockOptionsSheet` no cambian).

- [x] **T5. Invariantes y documentación.** RNF-398, RNF-399, RNF-400, RNF-401
  - Hecho cuando: `SheetsSettingsLanguageInvariantsTest` vigila el nuevo lenguaje y queda en verde, la compilación independent también, y `MEMORY.md` está actualizado.
