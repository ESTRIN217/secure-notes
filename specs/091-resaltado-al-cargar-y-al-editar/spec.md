# Spec 091 — Resaltado sintáctico aplicado al llegar y completo al editar

Estado: implementada

## Contexto y objetivo

Al abrir un archivo en el editor Markup el resaltado de sintaxis no aparece hasta tocar el editor, y
al escribir se pintan unas zonas sí y otras no. La causa es que la transformación visual se
memoriza sin clave: cuando llega el resaltado calculado en segundo plano, `BasicTextField` no ve
cambiar ninguno de sus parámetros y no vuelve a ejecutar el filtrado.

El objetivo es que el resaltado completo se pinte en cuanto está calculado, sin depender de un toque
o de una nueva edición.

## Historias de usuario

- HU-1. Como usuario del editor Markup, quiero ver el archivo resaltado al abrirlo para leerlo sin
  tener que tocar la pantalla.
- HU-2. Como usuario, quiero que tras editar se pinte el resaltado completo y no solo las zonas que
  cubría el resaltado anterior.

## Requisitos funcionales

- RF-1035. EL SISTEMA memoriza `SyntaxVisualTransformation` tomando el resaltado calculado como
  clave, de modo que cada resultado nuevo es una instancia nueva que `BasicTextField` aplica aunque
  el texto no haya cambiado.
- RF-1036. EL SISTEMA sigue reutilizando el resaltado anterior recortado mientras el nuevo se
  calcula, sin esperar al toque ni a la siguiente tecla.

## Requisitos no funcionales

- RNF-479. Sin dependencias ni cadenas nuevas.
- RNF-480. Prueba pura de que un resaltado nuevo se aplica con el mismo texto e invariante de
  fuentes de la clave en `:editor-markup`.
- RNF-481. `:editor-markup:compileDebugKotlin` y las pruebas puras dirigidas de `:editor-markup`
  quedan en verde.

## Casos límite

- Carga inicial con resaltado `null`: al llegar el primer resultado se aplica sin tocar el editor.
- Edición rápida: mientras el nuevo resaltado está en retardo se mantienen los estilos anteriores
  recortados; al llegar el nuevo se repintan todos.
- Cambio de lenguaje, tema o búsqueda: se recalcula y se aplica con la nueva clave.

## Fuera de alcance

- Cambiar el algoritmo de resaltado, el retardo ni el motor Markdown.
- Migrar la API de `BasicTextField` a `TextFieldState`.

## Criterios de finalización

- `MarkupEditorView` memoriza la transformación con el resaltado como clave.
- Prueba pura e invariante en verde junto con la compilación de `:editor-markup`.
