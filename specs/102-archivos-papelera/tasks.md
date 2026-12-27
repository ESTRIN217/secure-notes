# Tasks — Spec 102 — Papelera de archivos del editor

- [x] **T1. Modelo y migración.** RF-1, RNF-2
  - Hecho cuando: `CodeFile` tiene `isDeleted`/`deletedAt` con valores por defecto y la base
    `code_tools_db` pasa de versión 2 a 3 con una migración `ALTER TABLE` que conserva los datos.
- [x] **T2. Funciones puras de papelera.** RF-1, RF-2, RF-9, RF-11, RNF-1
  - Hecho cuando: `isInTrash`, `pastRetention` (90 días), `hasLocalPhysicalFile` y la decisión
    de bloqueo de nombre tienen tests en verde sin `Context`.
- [x] **T3. Consultas DAO.** RF-2, RF-4, RF-11
  - Hecho cuando: el listado excluye la papelera; el listado de papelera, restaurar, borrado por
    id y purge devuelven los resultados esperados.
- [x] **T4. `CodeFileRepository`/`CodeFileStore`.** RF-1, RF-4, RF-5, RF-6
  - Hecho cuando: `moveToTrash` solo marca la fila; `restoreFromTrash` falla si el fichero
    físico no existe; `deletePermanentlyFromTrash` y `purgeOldTrashedFiles` borran también el
    fichero físico local.
- [x] **T5. MainListScreen: diálogo de borrado, cierre de pestañas y texto.** RF-1, RF-8, RF-10
  - Hecho cuando: confirmar el diálogo de borrado llama a `moveToTrash`, el mensaje del diálogo
    dice que el archivo se enviará a la papelera, y las pestañas de un archivo enviado a la
    papelera se cierran.
- [x] **T6. Sección Trash: archivos en papelera.** RF-3
  - Hecho cuando: la sección Trash muestra los archivos en papelera junto a las notas, con
    acciones Restaurar y Eliminar permanentemente.
- [x] **T7. «Vaciar papelera» incluye los archivos.** RF-7, RF-5
  - Hecho cuando: vaciar la papelera borra las notas y los archivos en papelera, incluidos los
    ficheros físicos locales.
- [x] **T8. Strings en los nueve locales.** RF-3, RF-8
  - Hecho cuando: los nuevos textos del diálogo y de la papelera de archivos están en los
    nueve `strings.xml`.
- [ ] **T9. Verificación final completa (pendiente: suite CI/dispositivo).**** RF-1…RF-11, RNF-1…RNF-5
  - Hecho cuando: `./gradlew test` termina en verde (con las limitaciones del host para
    Robolectric/Roborazzi) y `MEMORY.md` está actualizado.
