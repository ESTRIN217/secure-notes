# Spec 102 — Papelera de archivos del editor

Estado: implementada

## Contexto y objetivo

Los archivos del editor (metadatos de documentos en la tabla `code_files`) se eliminaban de forma
inmediata desde el diálogo de borrado del almacén del editor: confirmar borraba la fila en Room y
el fichero físico en el almacenamiento. La papelera existente solo cubría notas. El usuario quiere
que al confirmar el borrado de un archivo este se envíe a la papelera, de modo que pueda
restaurarse después; la papelera de archivos vive en la misma sección Trash que la de notas.

## Usuarios

- Quien usa el editor de archivos (pantalla de Archivos de Main) y confirma el borrado de un
  archivo.
- Quien revisa la sección Trash y quiere restaurar un archivo o eliminarlo permanentemente.

## Historias de usuario

- HU-1. Como usuario del editor, quiero que al confirmar el borrado de un archivo este se envíe a
  la papelera, para poder recuperarlo después.
- HU-2. Como usuario de la sección Trash, quiero restaurar un archivo desde la papelera o
  eliminarlo permanentemente.

## Definiciones

- **Archivo del editor**: documento del almacén del editor, representado por la entidad `CodeFile`
  (tabla `code_files`).
- **Papelera de archivos**: conjunto de `CodeFile` con `isDeleted = true` y `deletedAt > 0`.
- **Fichero físico**: archivo local asociado al `CodeFile` por `filePath`; solo existe si el
  `CodeFile` no tiene `uriString` (un documento abierto en sitio vive fuera del almacenamiento de
  la app).
- **Restaurar**: sacar un archivo de la papelera (`isDeleted = false`, `deletedAt = 0`) y volver
  a mostrarlo en la lista de archivos del editor.
- **Eliminar permanentemente**: borrar la fila y el fichero físico si es local.

## Requisitos funcionales

- RF-1: CUANDO el usuario confirma el borrado de un archivo del editor, EL SISTEMA marcará el
  archivo como eliminado (`isDeleted = true`, `deletedAt = now`) sin borrar la fila ni el
  fichero físico.
- RF-2: Mientras un archivo está en la papelera, EL SISTEMA no lo mostrará en la lista de archivos
  del editor.
- RF-3: CUANDO un archivo está en la papelera, EL SISTEMA lo mostrará en la sección Trash junto a
  las notas, con acciones Restaurar y Eliminar permanentemente.
- RF-4: CUANDO el usuario restaura un archivo desde la papelera, EL SISTEMA lo sacará de la
  papelera (`isDeleted = false`, `deletedAt = 0`) y reaparecerá en la lista de archivos del
  editor.
- RF-5: CUANDO el usuario elimina permanentemente un archivo en la papelera, EL SISTEMA borrará
  la fila y el fichero físico si es local.
- RF-6: CUANDO un archivo lleva más de 90 días en la papelera, EL SISTEMA lo borrará (fila y
  fichero físico si es local).
- RF-7: CUANDO el usuario usa «Vaciar papelera», EL SISTEMA borrará todas las notas y archivos
  en papelera.
- RF-8: EL diálogo de borrado de archivo comunica que el archivo se enviará a la papelera.
- RF-9: Mientras un archivo está en la papelera, EL SISTEMA no lo bloquea como nombre de un
  archivo nuevo.
- RF-10: CUANDO un archivo en la papelera tiene pestañas abiertas en el editor, EL SISTEMA cerrará
  esas pestañas al enviarlo a la papelera; al restaurar, el archivo reaparece en la lista pero sus
  pestañas no se recrean.
- RF-11: CUANDO el fichero físico de un archivo en la papelera no existe, EL SISTEMA no
  permitirá restaurar ese archivo; seguirá en la papelera.

## Requisitos no funcionales

- RNF-1: La lógica de papelera (estado, retención, existencia del fichero físico y decisión de
  bloqueo de nombre) será pura y se probará sin `Context` ni Robolectric.
- RNF-2: El cambio de esquema de `code_files` se hará con una migración Room real
  (`ALTER TABLE`), sin `fallbackToDestructiveMigration` para este cambio.
- RNF-3: Todo texto visible saldrá de `strings.xml` en los nueve locales.
- RNF-4: Cero dependencias nuevas.
- RNF-5: `./gradlew test` en verde, con la limitación conocida del host aarch64 para
  Robolectric/Roborazzi; aquí se verifican las pruebas puras y dirigidas.

## Casos límite

- Archivo con `uriString` (abierto en sitio): al entrar en la papelera no se borra el documento
  externo; al eliminar permanentemente solo se borra la fila.
- Archivo en la papelera cuyo fichero físico ya no existe: no se puede restaurar; sigue en la
  papelera.
- Archivo en la papelera cuyo nombre coincide con un archivo existente: no bloquea la creación de
  un nuevo archivo con ese nombre.
- Archivo en la papelera con pestañas abiertas: se cierran al enviarlo a la papelera y no se
  recrean al restaurar.
- Vaciar la papelera con archivos cuyo fichero físico ya no existe: no falla.
- Archivo restaurado reaparece en la lista de archivos del editor.

## Fuera de alcance

- Archivos de almacenamiento (StorageManager: huérfanos, archivos grandes, autolimpieza, cache).
- Adjuntos/recortes de notas, grabaciones temporales, editor de bloques.
- Cambiar la papelera de notas.

## Criterios de finalización

- Confirmar el borrado de un archivo del editor mueve el archivo a la papelera (fila y fichero
  intactos).
- La sección Trash muestra los archivos en papelera con Restaurar y Eliminar permanentemente.
- Restaurar recupera el archivo en la lista; eliminar permanentemente borra la fila y el fichero
  local.
- Tras 90 días en la papelera se borra la fila y el fichero local.
- «Vaciar papelera» borra también los archivos.
- Migración Room v2→v3 verificada sin destruir los datos de `code_files`.
- Tests en verde y `MEMORY.md` actualizado.

## Dudas abiertas

Ninguna.
