# Spec 090 — Vista previa Markdown en mitad y mitad (mitades reales y vertical en móvil)

Estado: implementada

## Contexto y objetivo

En el modo «Mitad y mitad» del editor Markup la vista previa de Markdown ocupa todo el ancho: el
`modifier` que le pasa el contenedor (con su peso) se pierde antes de llegar al layout. Además, en
pantallas estrechas el reparto lado a lado deja dos columnas demasiado estrechas para leer Markdown.
El objetivo es que las dos mitades compartan el espacio real y que en móvil se apilen verticalmente.

## Usuarios

- Usuario del editor Markup en móvil y en tablet/PC.

## Historias de usuario

- HU-1. Como usuario en tablet o PC, quiero ver el editor y la vista previa lado a lado a mitades
  iguales para editar y comprobar el resultado a la vez.
- HU-2. Como usuario en móvil, quiero ver el editor arriba y la vista previa abajo para que ambas
  mitades tengan ancho suficiente.

## Requisitos funcionales

- RF-1032. EN el modo `SPLIT`, EL SISTEMA aplica el `modifier` recibido por la vista previa a su
  contenedor raíz, de modo que editor y vista previa reparten el espacio disponible en mitades
  iguales.
- RF-1033. SI el ancho de ventana es menor que 600 dp, ENTONCES EL SISTEMA dispone el modo `SPLIT`
  en vertical (editor arriba, vista previa abajo) con un divisor horizontal; SI es 600 dp o más,
  lo dispone en horizontal (editor a la izquierda, vista previa a la derecha) con un divisor
  vertical.
- RF-1034. EL SISTEMA conserva en `PREVIEW` la vista previa ocupando todo el espacio y sin cambios
  en los demás modos de vista.

## Requisitos no funcionales

- RNF-476. Sin dependencias ni cadenas nuevas.
- RNF-477. La decisión de orientación es una función pura con prueba JUnit.
- RNF-478. `:editor-markup:compileDebugKotlin` y las pruebas puras dirigidas de `:editor-markup`
  quedan en verde.

## Casos límite

- Ancho 599 dp: vertical. Ancho 600 dp: horizontal.
- Cambio de orientación o de ancho de ventana en tiempo de ejecución: la composición se recoloca sin
  perder el estado del editor ni el desplazamiento de la vista previa.
- Estado de retardo de la vista previa (`markdown == null`): el contenedor sigue ocupando su mitad.

## Fuera de alcance

- Cambiar el motor de Markdown o el ViewModel.
- Añadir un divisor arrastrable o proporciones configurables.
- Cambiar los modos `EDIT` y `VIEW`.

## Criterios de finalización

- En `SPLIT` las dos mitades ocupan la mitad del espacio en horizontal y en vertical según el ancho.
- Prueba pura de orientación e invariante de fuentes en verde; compilación de `:editor-markup` en
  verde.
