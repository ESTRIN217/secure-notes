# Plan — Spec 102 — Papelera de archivos del editor

## Archivos previstos

- `editor-markup/src/main/java/com/estrin217/editormarkup/data/model/CodeFile.kt`: campos
  `isDeleted: Boolean = false` y `deletedAt: Long = 0`.
- `editor-markup/src/main/java/com/estrin217/editormarkup/data/db/AppDatabase.kt`: migración
  v2→v3 con `ALTER TABLE code_files ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0` y
  `ALTER TABLE code_files ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0`.
- `editor-markup/src/main/java/com/estrin217/editormarkup/data/db/CodeFileDao.kt`: `getAllFiles()`
  y `getAllFilesOnce()`/`getFileByName()` excluyen la papelera; consultas de listado de
  papelera, restaurar, borrado por id y purge.
- `editor-markup/src/main/java/com/estrin217/editormarkup/data/repository/CodeFileRepository.kt`
  y `.../CodeFileStore.kt`: `moveToTrash`, `restoreFromTrash`,
  `deletePermanentlyFromTrash`, `purgeOldTrashedFiles`.
- Pieza pura nueva (sin Android ni Room): reglas de papelera.
- `app/src/main/java/com/example/ui/MainListScreen.kt`: el diálogo de borrado pasa a
  `moveToTrash`; cierre de pestañas de los archivos enviados a la papelera; la sección Trash
  renderiza los archivos en papelera con Restaurar / Eliminar permanentemente.
- `app/src/main/res/values*/strings.xml` (9): texto del diálogo de borrado y de las acciones de
  la papelera de archivos.
- Tests de `:editor-markup` y `:app`.

## Decisiones

- El estado de papelera vive en `CodeFile` (`isDeleted`, `deletedAt`): `CodeFile` ya es la
  entidad de archivos y las consultas por id/nombre ya existen.
- La migración es real (`ALTER TABLE`), no `fallbackToDestructiveMigration`, porque ese modo
  borraría la metadata de `code_files`.
- Al entrar en la papelera no se borra el fichero físico; solo al eliminar permanentemente o al
  pasar los 90 días, y solo si es local (`filePath != null` y sin `uriString`).
- Restaurar falla si el fichero físico no existe; el archivo permanece en la papelera.
- Un archivo en la papelera no bloquea el nombre de un archivo nuevo (las consultas de listado y
  de nombre consideran solo archivos no en papelera).
- Las pestañas de un archivo al enviarlo a la papelera se cierran; al restaurar no se recrean.
- El purge de archivos se ejecuta al arrancar la app (misma política que las notas).

## Algoritmo de envío a la papelera

1. Confirmar en el diálogo: se llama a `moveToTrash(file)`.
2. `moveToTrash` marca `isDeleted = true`, `deletedAt = now` en la fila (Room, Dispatchers.IO).
3. El diálogo cierra; el archivo desaparece de la lista de archivos (la consulta de lista
   excluye la papelera).
4. Se cierran las pestañas abiertas del archivo.
5. El fichero físico y la fila quedan intactos.

## Algoritmo de restaurar

1. Consultar el `CodeFile` por id entre los de la papelera.
2. Comprobar que el fichero físico existe (solo si el archivo no tiene `uriString`).
3. Si no existe: fallar, el archivo permanece en la papelera.
4. Si existe: marcar `isDeleted = false`, `deletedAt = 0`; el archivo reaparece en la lista;
   no se recrean sus pestañas.

## Algoritmo de purge y de «Vaciar papelera»

- Purge: borrar las filas con `isDeleted = 1` y `deletedAt < now - 90 días`; para cada una con
  fichero físico local, borrar el fichero.
- «Vaciar papelera»: borrar todas las filas de papelera (notas ya se borran por su acción) y
  todos los ficheros locales de archivos en papelera.

## Interfaz de dominio

- `CodeFile.isInTrash: Boolean`
- `CodeFile.pastRetention(now): Boolean`
- `CodeFile.hasLocalPhysicalFile(): Boolean`
- `CodeFileRepository.moveToTrash(file): Result<Unit>`
- `CodeFileRepository.restoreFromTrash(file): Result<Unit>`
- `CodeFileRepository.deletePermanentlyFromTrash(file): Result<Unit>`
- `CodeFileRepository.purgeOldTrashedFiles(now): Int`
- `CodeFileStore` expone lo mismo a la UI de `:app`.

## Datos persistidos

- Migración SQL:
  - `ALTER TABLE code_files ADD COLUMN isDeleted INTEGER NOT NULL DEFAULT 0`
  - `ALTER TABLE code_files ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0`

## Estrategia de tests

- Tests puros de `pastRetention`, `hasLocalPhysicalFile`, decisión de bloqueo de nombre y reglas
  de papelera.
- Tests de migración sobre una base SQLite Room desde versión 2, verificando que los datos de
  `code_files` se conservan.
- Tests de repositorio con fakes de DAO/Store para moveToTrash, restore, eliminar permanentemente
  y purge (ficheros simulados).
- Pruebas dirigidas de la UI: el diálogo de borrado llama a `moveToTrash`; la sección Trash
  muestra los archivos en papelera con sus acciones; «Vaciar papelera» incluye los archivos.

## Cobertura RF

- Modelo/migración/pure functions: RF-1, RF-2, RF-9, RF-11, RF-10 (parte), RNF-1, RNF-2.
- Envío a la papelera: RF-1, RF-8, RF-10.
- Listado en sección Trash: RF-3.
- Restaurar: RF-4, RF-11.
- Eliminar permanentemente: RF-5.
- Purge: RF-6, RF-5.
- Vaciar: RF-7.
