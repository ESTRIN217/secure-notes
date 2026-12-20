# Spec 076 — Barra de desplazamiento del editor de notas

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

El editor de notas se desplaza con el dedo, la rueda o las teclas, pero no hay ninguna señal de
dónde está uno en la nota ni de cuánto queda. Con ratón o teclado se espera una barra de
desplazamiento que además se pueda arrastrar. En táctil puro no debe estorbar.

El objetivo es una barra superpuesta al borde derecho, visible solo con entrada de precisión,
arrastrable y que se apaga sola cuando no se usa.

## Usuarios

- Quien edita en PC, tablet con teclado o teléfono con ratón o teclado conectado.

## Historias de usuario

- HU-1. Como autor con ratón, quiero ver y arrastrar una barra para recorrer la nota sin usar la rueda.
- HU-2. Como autor con teclado, quiero que la barra aparezca para saber por dónde voy.
- HU-3. Como usuario táctil, quiero que no aparezca nada que me tape el texto.

## Definiciones

- **Entrada de precisión**: ratón, touchpad o teclado alfanumérico (conectado o usado de verdad).
- **Thumb**: la parte móvil de la barra que representa el tramo visible.

## Requisitos funcionales

- RF-826. CUANDO el editor de notas tiene contenido desplazable y se detecta entrada de
  precisión, EL SISTEMA muestra una barra de desplazamiento en su borde derecho.
- RF-827. SI no se detecta entrada de precisión, ENTONCES EL SISTEMA no muestra la barra.
- RF-828. MIENTRAS no haya actividad, EL SISTEMA oculta la barra tras un breve retardo y la
  vuelve a mostrar al desplazar o al pasar el puntero por encima.
- RF-829. CUANDO se arrastra el thumb, EL SISTEMA desplaza la nota en proporción.
- RF-830. EL SISTEMA mantiene el thumb sincronizado con cualquier desplazamiento (rueda,
  teclado o dedo).
- RF-831. SI el contenido no desborda la ventana visible, ENTONCES EL SISTEMA no muestra la barra.
- RF-832. EL SISTEMA superpone la barra al contenido sin reservar ancho.

## Requisitos no funcionales

- RNF-418. La geometría (tamaño y posición del thumb, y su arrastre) es una función pura con
  prueba en JVM.
- RNF-419. Sin dependencias nuevas.
- RNF-420. Desplazarse no recompone los bloques de la nota: el thumb se calcula en la fase de
  dibujo leyendo el estado del scroll.

## Casos límite

- El dispositivo «Virtual» del IME existe siempre y se declara teclado alfabético: se descarta
  por ser virtual, para que la barra no aparezca en un móvil táctil.
- Un teclado de auricular o los botones del teléfono se anuncian como teclado pero no son
  alfanuméricos: no cuentan.
- Un ratón o teclado conectado después de abrir la pantalla se detecta con su primer evento.
- Con las animaciones del sistema desactivadas, la barra se sigue mostrando y ocultando, sin
  transición.

## Fuera de alcance

- Barra horizontal u otras barras del editor de código.
- Barras en otras pantallas (chat, ajustes, listas).
- Pulsar la pista para saltar: solo se arrastra el thumb.
- Semántica de accesibilidad propia de la barra.

## Criterios de finalización

- `EditorScrollbarGeometryTest` e `InputSignalsTest` en verde.
- `:app:compileIndependentDebugKotlin` en verde.
- Prueba en dispositivo con teclado o ratón conectado, y en táctil puro sin que aparezca.

## Dudas abiertas

Ninguna: visibilidad con auto-ocultado y arrastre decididos con el usuario.
