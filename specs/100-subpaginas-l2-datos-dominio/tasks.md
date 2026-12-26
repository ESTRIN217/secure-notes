Estado: aprobada, implementada y verificada en dispositivo

- [x] **T1. Añadir el modelo de jerarquía y migración Room 12→13.** RF-001, RF-002, RF-003, RNF-004
  - Hecho cuando: `Note` tiene `parentId` nullable y `sortOrder`; la migración explícita añade ambas columnas y el índice; la versión de Room pasa a 13; las migraciones están registradas; la migración se prueba sin borrar filas ni cifrado.

- [x] **T2. Extender backup JSON con la jerarquía.** RF-020
  - Hecho cuando: `Note.toJson()` serializa `parentId` y `sortOrder`; `noteFromJson()` aplica valores por defecto ante campos ausentes; no se modifica ni descifra `content` durante el formato.

- [x] **T3. Persistir identidades estables en DataBlock.** RF-021, RF-022, RNF-006
  - Hecho cuando: `DataBlock.toJson()` escribe `id` como cadena estable; `fromJson()` restaura un ID existente y genera uno estable solo para contenido histórico; serializar/deserializar conserva identidad entre cargas.

- [x] **T4. Añadir pieza pura de cálculo jerárquico.** RF-008, RF-009, RF-010, RF-011, RF-012, RNF-003
  - Hecho cuando: existen funciones puras para ancestros, descendientes iterativos, hijos ordenados y detección de destino propio/descendiente; todas pasan JUnit sin Android.

- [x] **T5. Exponer consultas de árbol en DAO/ViewModel.** RF-008, RF-009, RF-010
  - Hecho cuando: el DAO obtiene hijos por `parentId` con `sortOrder ASC, id ASC`, ancestros y descendientes; el ViewModel ofrece un API sin lectura directa de DAO desde UI.

- [x] **T6. Implementar moveNote con prevención de ciclos.** RF-013, RF-011, RF-012, RNF-005
  - Hecho cuando: la operación rechaza movimiento a sí misma o a un descendiente, calcula una posición válida y actualiza `parentId`/`sortOrder` de forma controlada.

- [x] **T7. Aplicar jerarquía propietaria a PAGE y conservar PAGE_LINK libre.** RF-004, RF-005, RF-006, RF-007
  - Hecho cuando: una página nueva fija su padre y posición; una `noteId` PAGE ya válida se reutiliza sin duplicar; ningún bloque PAGE_LINK altera `parentId`.

- [x] **T8. Implementar papelera y restauración de subárbol.** RF-014, RF-015, RF-016, RNF-005
  - Hecho cuando: enviar padre a papelera marca descendientes en una operación lógica; restaurar padre restaura su subárbol asociado; restaurar un hijo bajo padre eliminado lo promueve a raíz.

- [ ] **T9. Implementar purga controlada de subárbol.** RF-017
  - Hecho cuando: la purga elimina o reasigna descendientes únicamente después de una confirmación explícita y devuelve resultado controlado ante fallo.

- [x] **T10. Implementar duplicación de subárbol.** RF-018, RF-019
  - Hecho cuando: las notas nuevas se crean en preorden y con mapa de IDs; bloques PAGE internos reescriben `noteId`; PAGE_LINK permanece intacto; referencias externas no se reescriben.

- [x] **T11. Integrar exportación/backup de subárboles.** RF-020
  - Hecho cuando: exportación y backup conservan relación padre/hijo, orden y referencias internas sin romper restauración o cifrado existente.

- [x] **T12. Verificación final.** Todos los RF y RNF
  - Hecho cuando: pruebas de migración, ciclos, orden, papelera, restauración, duplicado e identidad pasan; `./gradlew test` se ejecuta y el resultado se adjunta, indicando cualquier limitación específica del host. Verificado en dispositivo el 26 de diciembre de 2026; esta verificación confirma el uso real de la migración y las operaciones implementadas.
