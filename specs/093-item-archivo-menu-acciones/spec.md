# Spec 093 — «Menú de archivo» en la lista del Editor Markup y eliminación del ítem del FAB

Estado: implementada

## Contexto y objetivo

El FAB del menú de Main incluía el ítem «Editor Markup» (etiqueta `code_editor`) que abría el
editor Markup como nueva nota. Ese ítem se elimina: el FAB solo ofrece las acciones de la vista
activa. El editor Markup sigue siendo alcanzable por Ajustes, por accesos rápidos y abriendo un
archivo.

En la lista de archivos del Editor Markup (la `FilesPanel`, compartida por la vista de Archivos de
Main y la hoja modal del editor) cada fila tenía un icono de papelera (`DeleteOutline`) que borraba
el archivo directamente. Ahora la fila gana longpress, el icono pasa a ser de menú (`MoreVert`),
y el longpress sobre la fila o el icono de menú abren un `ModalBottomSheet` con las acciones
«Compartir», «Borrar» y «Copia contenido».

## Usuarios

- Usuario de la app en la vista de Archivos de Main (lista de archivos del editor).
- Usuario dentro del editor Markup (hoja de archivos).

## Historias de usuario

- HU-1. Como usuario de la vista de Archivos, quiero que el ítem «Editor Markup» del FAB ya no
  aparezca, para que el FAB solo ofrezca las acciones de esa vista.
- HU-2. Como usuario, quiero hacer longpress sobre una fila de archivo o pulsar su icono de menú,
  para acceder a las acciones sobre ese archivo.
- HU-3. Quiero en el sheet acciones sobre el archivo: «Compartir» (lo comparte como adjunto),
  «Borrar» (lo elimina con el flujo existente) y «Copia contenido» (copia su contenido al
  portapapeles).

## Definiciones

- «ModalBotonSheet» se traduce como `ModalBottomSheet` de Material 3.
- «ítem del Editor Markup» es la fila de archivo en la `FilesPanel` (tanto en la vista de Archivos
  de Main como en la hoja del editor).
- «copia contenido» copia el contenido (texto) del archivo al portapapeles.

## Requisitos funcionales

- RF-1041. EL SISTEMA no ofrece el ítem «Editor Markup» en el menú del FAB; el campo
  `markupEditor` de `MainFabActions` deja de existir.
- RF-1042. En la lista de archivos, cada fila muestra un icono de menú (`MoreVert`) en lugar del
  icono de papelera (`DeleteOutline`).
- RF-1043. CUANDO el usuario hace longpress sobre una fila, EL SISTEMA muestra un `ModalBottomSheet`
  para ese archivo; el toque sobre la fila sigue seleccionando el archivo.
- RF-1044. CUANDO el usuario pulsa el icono de menú de una fila, EL SISTEMA muestra el mismo
  `ModalBottomSheet` para ese archivo.
- RF-1045. El `ModalBottomSheet` ofrece, para el archivo, las acciones «Compartir», «Borrar» y
  «Copia contenido».
- RF-1046. La acción «Compartir» escribe una instantánea UTF-8 con el nombre y el contenido del
  archivo en `cacheDir/share/` (reutilizando `ShareFile`) y lanza `ACTION_SEND` con
  `EXTRA_STREAM`, tipo MIME por extensión y permiso de lectura; no usa `EXTRA_TEXT`.
- RF-1047. La acción «Borrar» invoca `onDeleteFile(file)`, de modo que el flujo de confirmación
  existente se conserva (diálogo en la vista de Main; borrado directo en la hoja del editor).
- RF-1048. La acción «Copia contenido» copia el contenido (texto) del archivo al portapapeles.
- RF-1049. `SettingsSelectionRow` (de `:tema`) acepta un parámetro opcional `onLongClick` y la
  fila de archivo lo pasa.

## Requisitos no funcionales

- RNF-485. Sin dependencias nuevas: se usa el `FileProvider`, `ShareFile`, `CombinedClickable` y
  el portapapeles ya existentes.
- RNF-486. Las etiquetas visibles del sheet y del icono de menú salen de `strings.xml` del módulo
  `:editor-markup`, en los locales que el módulo ya tiene (el módulo no tiene `values-en-rGB`,
  laguna preexistente que afecta a todas sus claves).
- RNF-487. El contenido usado por «Compartir» y «Copia contenido» es el contenido almacenado del
  `CodeFile` (su campo `content`).

## Casos límite

- Archivo con `content` vacío: «Compartir» entrega una instantánea vacía; «Copia contenido» copia
  una cadena vacía.
- El toque sobre la fila sigue seleccionando el archivo; solo el longpress (o el icono de menú)
  abre el sheet.
- «Borrar» respeta el flujo de cada contexto: el diálogo de confirmación de la vista de Main y el
  borrado directo de la hoja del editor.
- El sheet se cierra al hacer una acción o al desmontarse (el archivo objetivo se descarta).

## Fuera de alcance

- Compartir o copiar archivos externos cuyo contenido no esté en el `CodeFile`.
- Cambiar el diálogo de borrado de la vista de Main ni el borrado directo de la hoja del editor.
- Otros menús sobre las filas de archivo (el FAB, el menú de la fila de notas).

## Criterios de finalización

- El ítem «Editor Markup» ya no aparece en el menú del FAB en ninguna vista.
- La fila de archivo tiene icono de menú y responde al longpress con el sheet.
- El sheet ofrece Compartir, Borrar y Copia contenido, y cada acción hace lo previsto.
- `MainFabActionsTest` y `FilesPanelInvariantsTest` se actualizan; las pruebas dirigidas y la
  compilación de `:editor-markup` y `:app` están en verde.
