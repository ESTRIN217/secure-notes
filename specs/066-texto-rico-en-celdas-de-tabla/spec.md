# Spec 066 — Texto enriquecido en las celdas de tabla

Estado: implementada y verificada en dispositivo (2026-12-17)

## Contexto y objetivo

Las celdas de la tabla guardan y editan **texto plano**: un `String` por celda dentro de
`TableData.rows`. El resto del editor ya trabaja con texto enriquecido (`TextSegment` + JSON), así
que en una tabla no se puede poner negrita, color ni un enlace con formato, y la cabecera se pinta
en negrita por su papel en la fila, no por su contenido.

El objetivo es que cada celda sea el **mismo campo enriquecido** que el resto de bloques, sin
cambiar lo que ya lee la tabla: búsqueda, TTS, vista de lectura y exportaciones siguen usando su
texto plano. La cabecera deja de imponer negrita y se distingue solo por su tinte.

## Usuarios

- Quien escribe notas con tablas y espera dar formato dentro de una celda como en un párrafo.
- Quien exporta o escucha la nota y necesita que la tabla siga siendo texto legible.
- El mantenedor que no quiere una segunda implementación del campo de texto dentro de la tabla.

## Historias de usuario

- HU-1. Como autor, quiero dar formato al texto de una celda para que la tabla se lea como el
  resto de la nota.
- HU-2. Como autor, quiero que la cabecera no fuerce negrita para poder decidir yo su formato.
- HU-3. Como mantenedor, quiero que la celda use el campo compartido para no arreglar dos veces
  el mismo fallo de edición.

## Definiciones

- **Proyección plana**: el texto visible de una celda, sin estilos. Es el contrato con todo lo que
  ya lee la tabla.
- **Celda rica**: celda con datos enriquecidos guardados además de su proyección plana.

## Requisitos funcionales

- RF-730. EL SISTEMA conserva en cada celda, junto a su texto plano, la versión enriquecida con
  los estilos del editor (negrita, cursiva, subrayado, tachado, código, color, fondo, tamaño,
  familia, subíndice, superíndice, enlace y ecuación).
- RF-731. EL SISTEMA mantiene el texto plano de la celda como proyección de su versión
  enriquecida, de modo que búsqueda, lectura, exportaciones y TTS leen el mismo texto.
- RF-732. CUANDO una celda no tiene datos enriquecidos, EL SISTEMA la muestra como un único tramo
  plano.
- RF-733. SI los datos enriquecidos de una celda no proyectan exactamente a su texto plano,
  ENTONCES EL SISTEMA muestra el texto plano.
- RF-734. EL SISTEMA conserva los datos enriquecidos de cada celda al insertar, borrar y mover
  filas y columnas.
- RF-735. CUANDO se edita una celda, EL SISTEMA conserva los estilos al insertar, borrar o
  reemplazar texto, como el bloque de texto.
- RF-736. EL SISTEMA pinta la cabecera de la tabla sin negrita, conservando su tinte de
  superficie.
- RF-737. EL SISTEMA aplica el estilo pendiente de la barra al texto que se teclea en la celda
  enfocada.
- RF-738. EL SISTEMA aplica la inserción pendiente de la barra en la celda enfocada.
- RF-739. EL SISTEMA conserva el foco entre celdas, la navegación con Enter, Tab y flechas, y el
  rango del cursor al recargar el contenido.

## Requisitos no funcionales

- RNF-384. Sin dependencias nuevas; `:app:compileIndependentDebugKotlin` en verde.
- RNF-385. El JSON de la tabla sigue siendo compatible: una tabla sin celdas ricas se escribe
  igual que antes y una tabla antigua se lee sin cambios.
- RNF-386. Las operaciones sobre la matriz enriquecida son funciones puras con pruebas en JVM.
- RNF-387. La decisión «qué tramos mostrar en una celda» es una función pura con pruebas en JVM.
- RNF-388. Las exportaciones, la vista de lectura y el TTS no cambian de comportamiento.
- RNF-389. Sin colores literales nuevos: cabecera y celdas salen de los roles del tema.

## Casos límite

- Celda vacía: no escribe datos enriquecidos vacíos que oculten la proyección plana.
- Tabla antigua sin enriquecido: todas sus celdas se leen planas.
- Dato enriquecido roto: se cae al plano, nunca se pierde el texto.
- La última celda rica se borra o su fila se elimina: la matriz enriquecida queda vacía, no una
  matriz de cadenas vacías.
- Cambio de solo estilo (negrita sobre una selección): el texto plano no cambia y aun así la
  tabla debe recargarse.

## Fuera de alcance

- La vista de lectura de la tabla y las exportaciones con formato: siguen con la proyección
  plana, como antes.
- La negrita de la cabecera en la vista de lectura.
- Cambiar el formato de la tabla en la base de datos o en las copias de seguridad: el
  enriquecido viaja en el mismo JSON.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `TableDataTest`, `TableRichTextTest` y `TablePreviewDataTest` en verde.
- `SheetsSettingsLanguageInvariantsTest` actualizado al campo compartido y en verde.
- En dispositivo: escribir con negrita y color en una celda, cambiar de celda con Enter, Tab y
  flechas, insertar y borrar filas y columnas, y comprobar la cabecera sin negrita.

## Dudas abiertas

Ninguna: el enriquecido vive en la tabla junto a su proyección plana y la celda reutiliza el campo
compartido (decidido con el usuario antes de implementar).

### Enmienda 066a — las exportaciones con formato pintan el enriquecido (2026-12-18)

Revisa el punto de «Fuera de alcance» sobre las exportaciones: Markdown, HTML y PDF dejan de
leer la proyección plana de las celdas ricas. TXT, TTS y la vista de lectura de la tabla la
siguen leyendo.

- RF-747. EL SISTEMA exporta las celdas ricas con su formato en Markdown, HTML y PDF.
- RF-748. EL SISTEMA mantiene la proyección plana en TXT, TTS y en la vista de lectura de la tabla.
- RNF-394. La exportación de una tabla sin celdas ricas no cambia ni un carácter.
