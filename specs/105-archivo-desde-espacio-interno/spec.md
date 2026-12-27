# Spec 105 — Archivo desde el espacio interno (Code Files)

Estado: aprobada

## Contexto y objetivo

Al añadir un bloque de archivo, el editor abre directamente el selector de almacenamiento compartido.
El usuario quiere poder adjuntar también archivos del espacio privado de la app (`code_files`, los que
lista la vista Archivos de Main), sin copiarlos: el bloque apunta a la ruta real del archivo interno.

## Usuarios

- Usuario de Secure Notes que guarda archivos en Code Files y quiere enlazarlos desde una nota.

## Historias de usuario

- HU-1. Como usuario, quiero elegir entre almacenamiento compartido y espacio interno al añadir un
  archivo a una nota, para poder usar los archivos que ya tengo en Code Files sin duplicarlos.

## Definiciones

- **Espacio interno**: archivos locales del editor de código en `filesDir/code_files`.
- **Archivo vinculado por SAF**: fila de `code_files` cuyo contenido vive en una URI `content://`; no
  tiene ruta local que referenciar.

## Requisitos funcionales

- RF-105.1: CUANDO el usuario añade o reemplaza un bloque de archivo, EL SISTEMA muestra un diálogo con
  dos opciones: almacenamiento compartido y espacio interno.
- RF-105.2: CUANDO el usuario elige almacenamiento compartido, EL SISTEMA abre el selector del sistema
  con el comportamiento actual (copia local del archivo elegido).
- RF-105.3: CUANDO el usuario elige espacio interno, EL SISTEMA muestra los archivos locales activos de
  `code_files` (excluye los de papelera y los vinculados solo por `content://`).
- RF-105.4: CUANDO el usuario elige un archivo interno, EL SISTEMA inserta o reemplaza el bloque de
  archivo con la ruta local de `code_files` y el nombre del archivo, sin copiar el contenido.
- RF-105.5: SI la ruta del archivo interno ya no existe al adjuntar, ENTONCES EL SISTEMA avisa de error
  y no modifica el bloque.
- RF-105.6: SI el espacio interno no tiene archivos elegibles, ENTONCES EL SISTEMA muestra la lista con
  un mensaje de vacío.

## Requisitos no funcionales

- RNF-105.1: La resolución de la ruta local de un archivo interno es una función pura con test JUnit.
- RNF-105.2: El almacén del editor de código solo se abre al elegir la opción interna, nunca al
  componer la pantalla del editor.
- RNF-105.3: Todos los textos nuevos están en los 9 locales.

## Casos límite

- Archivo interno movido a la papelera: no aparece en la lista.
- Archivo vinculado por SAF: no aparece y no se puede resolver como ruta local.
- Bloque en modo reemplazo: el archivo elegido sustituye al existente en el mismo índice.

## Fuera de alcance

- Adjuntar archivos internos como bloques de imagen, vídeo, audio o voz.
- Editar el contenido del archivo interno desde la nota.

## Criterios de finalización

- Diálogo de origen en los tres puntos de entrada y lista de Code Files operativa.
- Tests puros de resolución de ruta en verde y compilación `independentDebug` en verde.
- `MEMORY.md` actualizado.
