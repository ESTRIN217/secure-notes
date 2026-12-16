# Spec 063 — Bloque de texto con el estado de texto vigente

Estado: implementada; pendiente de verificación en dispositivo

## Contexto y objetivo

El bloque de texto editable es el campo compartido por el editor de notas, la lista de
chequeo, el bloque de código WYSIWYG y la tarjeta flotante. Sigue usando la API de texto
obsoleta (`TextFieldValue` + `VisualTransformation`) con la supresión de avisos en la
cabecera. La enmienda 061a migró el bloque desplegable, la 062 las celdas de tabla y la 061d
(D16) dejó este campo pendiente a propósito.

Esta spec cierra esa deuda **sin cambiar el comportamiento**: el texto enriquecido, el corte
por salto de línea, la selección pendiente y la inserción de la barra siguen funcionando
igual, con la API de estado vigente.

## Usuarios

Quien escribe notas en el editor.

## Historias de usuario

- HU-1. Como autor de una nota, quiero editar texto enriquecido (negrita, listas, código,
  ecuaciones) sin que el campo pierda formato ni la posición del cursor, para escribir sin
  fricción.
- HU-2. Como autor, quiero que pegar un salto de línea en una lista o párrafo parta el bloque
  en dos, para seguir escribiendo en el bloque siguiente.

## Requisitos funcionales

- RF-705. EL SISTEMA edita el bloque de texto con la API de estado de texto vigente, sin la
  supresión de avisos de API obsoleta.
- RF-706. EL SISTEMA conserva los estilos del texto enriquecido (negrita, cursiva, subrayado,
  tachado, color, fondo, tamaño, familia), el resaltado de sintaxis del bloque de código y la
  paleta del tema claro/oscuro.
- RF-707. CUANDO se inserta, borra o reemplaza texto, EL SISTEMA hereda el estilo del carácter
  vecino como hasta ahora, respetando el estilo de escritura pendiente y el modo plano.
- RF-708. CUANDO se pega o se teclea un salto de línea en un bloque partible que no es de
  código, EL SISTEMA descarta el salto en el bloque original y lo parte en dos con el
  contenido anterior y posterior.
- RF-709. CUANDO llega una selección pendiente o una inserción de la barra flotante, EL
  SISTEMA las aplica sobre el texto visible y deja el cursor en la posición resultante.
- RF-710. CUANDO el texto del bloque cambia desde fuera (recarga de la nota o pestaña), EL
  SISTEMA actualiza el campo sin reenviar ese mismo texto como edición del usuario.
- RF-711. MIENTRAS el campo tiene el foco, EL SISTEMA informa los cambios de cursor y de
  selección (teclado, toque o IME) y los cambios de contenido al editor.
- RF-712. CUANDO el campo se restaura tras recrearse la pantalla y el texto restaurado no
  coincide con el de la nota, EL SISTEMA prioriza el texto de la nota.
- RF-713. EL SISTEMA mantiene la navegación entre bloques con las flechas en los extremos, el
  borrado del bloque vacío con retroceso y las acciones de conversión o borrado existentes.

## Requisitos no funcionales

- RNF-375. Sin dependencias nuevas; la compilación del flavor independent y las pruebas puras
  quedan en verde.
- RNF-376. La transformación de salida nunca aplica estilos fuera del rango del texto que
  muestra, para que la composición del IME no pueda provocar una excepción.
- RNF-377. La decisión de edición (partir, aplicar o no cambiar) es una función pura con
  pruebas en JVM.
- RNF-378. No cambian las firmas públicas de los bloques ni las llamadas existentes.

## Casos límite

- El texto visible del campo y el modelo enriquecido pueden diferir un instante mientras el
  IME compone: la transformación no pinta estilos hasta que coinciden.
- Un pegado que empieza con texto antes del salto no parte el bloque (igual que hoy).
- Una selección invertida se informa con el mismo rango que hoy.

## Fuera de alcance

- Migrar los otros campos que siguen con la API obsoleta (`Editable*Block` restantes,
  `FloatingChatInputField`, ajustes y editor de código).
- Añadir deshacer/rehacer al campo compartido (la 061a lo hizo en el desplegable).
- Cambiar la interacción de enlaces o ecuaciones del campo editable: hoy se manejan en la
  vista de lectura, no en la edición.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `TextFieldEditDecisionTest` y `TextFieldStateMigrationInvariantsTest` en verde.
- `CodeSyntaxInvariantsTest` y `EditorInvariantsTest` siguen en verde.
- Revisión visual en dispositivo: teclear, pegar salto de línea, selección, insertar desde la
  barra, negrita/cursiva, resaltado de código, ecuaciones y tema claro/oscuro.

## Dudas abiertas

Ninguna: el alcance, la restauración (gana la nota) y la conservación de la firma se
decidieron con el usuario antes de implementar.
