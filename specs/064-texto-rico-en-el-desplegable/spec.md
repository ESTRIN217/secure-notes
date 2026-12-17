# Spec 064 — Texto enriquecido en el contenido del desplegable

Estado: implementada; pendiente de verificación en dispositivo

## Contexto y objetivo

El bloque desplegable guarda su cuerpo como texto enriquecido (`richTextJson`), pero al
editarlo lo convertía a markup y lo trataba como texto plano con las etiquetas ocultas por
una transformación de salida. El resultado: mientras se escribía no había estilos reales, y la
barra de formato no podía actuar sobre lo seleccionado porque el bloque nunca informaba su
selección ni recibía el estilo pendiente.

Esta spec hace que el **contenido** se edite como texto enriquecido con el mismo campo que el
resto de bloques. El **resumen** sigue siendo texto plano: se guarda como cadena y se pinta
plano en lectura, búsqueda, Markdown y PDF.

## Usuarios

Quien escribe notas en el editor.

## Historias de usuario

- HU-1. Como autor, quiero aplicar negrita, cursiva o color al contenido del desplegable
  mientras lo escribo, para verlo igual al editarlo que al leerlo.
- HU-2. Como autor, quiero que la barra de formato actúe sobre lo que tengo seleccionado
  dentro del desplegable, sin salir del bloque.

## Requisitos funcionales

- RF-714. EL SISTEMA edita el contenido del bloque desplegable como texto enriquecido con el
  mismo campo que los demás bloques de texto, sin ocultar etiquetas.
- RF-715. EL SISTEMA conserva el resumen como texto plano editable, con su corte por Enter y
  su navegación entre bloques.
- RF-716. CUANDO se formatea una selección del contenido desde la barra, EL SISTEMA aplica el
  formato al rango seleccionado y devuelve el cursor a su inicio.
- RF-717. CUANDO la barra inserta texto (fecha, etc.) sobre el contenido, EL SISTEMA lo
  inserta en la posición del cursor con los estilos correspondientes.
- RF-718. EL SISTEMA informa a la barra la selección y el estilo pendiente del contenido,
  como en el resto de bloques de texto.
- RF-719. EL SISTEMA conserva el contenido enriquecido guardado sin el viaje de ida y vuelta
  por markup.
- RF-720. EL SISTEMA mantiene deshacer y rehacer del contenido desde la barra y con los
  atajos de teclado.

## Requisitos no funcionales

- RNF-379. Sin dependencias nuevas; la compilación del flavor independent y las pruebas
  puras y de Compose quedan en verde.
- RNF-380. El resumen sigue guardándose en `meta["summary"]` como cadena, y la lectura,
  búsqueda, Markdown y PDF no cambian.

## Casos límite

- Al plegar y desplegar, el campo se recrea y se sincroniza desde el contenido guardado
  (igual que antes).
- Si el buffer y el modelo enriquecido difieren un instante durante la composición del IME,
  no se pintan estilos (la guarda del campo compartido).

## Fuera de alcance

- Texto enriquecido en el resumen: implicaría cambiar su formato guardado y todos sus
  consumidores (lectura, búsqueda, exportación, copia de seguridad).
- Cambiar la lectura del bloque desplegable.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `CollapsibleRichTextSelectionTest`, `TextFieldStateMigrationInvariantsTest` y
  `SheetsSettingsLanguageInvariantsTest` en verde.
- En dispositivo: expandir, seleccionar texto y aplicar negrita/cursiva/color; insertar fecha;
  deshacer/rehacer; pegar texto y comprobar que los estilos se conservan.

## Dudas abiertas

Ninguna: resumen plano y solo contenido enriquecido, decidido con el usuario antes de
implementar.
