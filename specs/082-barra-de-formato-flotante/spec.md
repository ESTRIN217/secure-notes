# Spec 082 — Barra de formato flotante sobre la nota

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

La barra de formato del editor de notas se pinta hoy dentro del `bottomBar` del `Scaffold`: reserva altura,
empuja el contenido hacia arriba y queda alineada a la izquierda. Se quiere que **flote de verdad** sobre el
contenido de la nota, centrada, conservando su aspecto, su aparición (solo en pantalla compacta y con teclado
visible) y su fijación justo encima del teclado.

## Usuarios

- Quien edita notas en el móvil y usa la barra de formato mientras escribe.

## Historias de usuario

- HU-1. Como usuario, quiero que la barra de formato flote sobre la nota para no perder espacio de lectura y
  escritura.
- HU-2. Como usuario, quiero que siga pegada al teclado y que desaparezca al cerrarlo, como ahora.

## Requisitos funcionales

- RF-962. MIENTRAS la pantalla es compacta y el teclado está visible, EL SISTEMA muestra la barra de formato
  flotando sobre el contenido de la nota.
- RF-963. EL SISTEMA centra horizontalmente la barra flotante.
- RF-964. EL SISTEMA mantiene la barra fijada justo encima del teclado.
- RF-965. EL SISTEMA conserva el aspecto actual de la barra: colores, padding, altura máxima y los modos
  MAIN/TEXT_FORMAT/SEARCH con sus acciones.
- RF-966. CUANDO el teclado se oculta, EL SISTEMA oculta la barra, como hoy.
- RF-967. MIENTRAS la barra flotante está visible, EL SISTEMA permite desplazar el último bloque de la nota
  por encima de ella.
- RF-968. EL SISTEMA conserva la variante de tablet/PC: la barra vive en la barra superior, no flotante.
- RF-969. CUANDO el teclado está visible, EL SISTEMA mantiene el contenido editable por encima del teclado y
  no deja el cursor debajo de la barra.

## Requisitos no funcionales

- RNF-442. El hueco reservado al final del editor de bloques es un parámetro con valor por defecto 0: los
  demás usos del editor de bloques no cambian.
- RNF-443. La colocación se comprueba con un test Compose de límites (centro horizontal y borde inferior), sin
  depender de un dispositivo.
- RNF-444. Sin dependencias nuevas.

## Casos límite

- Modo SEARCH: la barra puede crecer hasta su altura máxima, siempre por encima del contenido y del teclado.
- Rotación con teclado visible: la barra se recoloca en el nuevo ancho.
- Tablet/PC: sin overlay; la barra sigue en la barra superior.
- Teclado cerrado: no se reserva hueco ni se pinta la barra.
- Selección de texto: la barra de formato convive con la toolbar de selección del sistema, como hoy.

## Fuera de alcance

- Cambiar iconos, acciones o el orden de la barra.
- Cambiar el teclado o su manejo.
- La barra de entrada del chat, que ya usa su propio `HorizontalFloatingToolbar`.

## Criterios de finalización

- La barra flota centrada encima del teclado sin reservar altura en el layout.
- El contenido se puede desplazar por debajo de ella.
- El test de colocación y la compilación independent en verde.
