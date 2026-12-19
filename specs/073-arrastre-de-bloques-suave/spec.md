# Spec 073 — Arrastre de bloques suave

Estado: implementada (pendiente de verificación en dispositivo)

## Contexto y objetivo

El editor reordena bloques con pulsación larga (y la tabla con su tirador inferior). El bloque
sujetado «tildea» mientras se arrastra: cada movimiento del dedo recompone todos los bloques de la
nota, y el indicador de destino se inserta como una línea dentro del propio bloque, así que su
layout salta 2 dp cada vez que cambia el destino. Además el destino se calcula con un alto fijo de
72 px por bloque (no con el alto real), el indicador queda un lugar desplazado al arrastrar hacia
abajo, no hay auto-scroll y no hay respuesta háptica.

El objetivo es un arrastre estable y predecible: el bloque sigue al dedo sin saltos, el destino usa
el alto real, la lista se desplaza cerca de los bordes, se siente con háptica y al soltar cae donde
lo indica el indicador.

## Usuarios

- Quien escribe notas largas y reordena bloques a menudo.
- Quien arrastra la tabla desde su tirador y espera el mismo comportamiento.

## Historias de usuario

- HU-1. Como autor, quiero arrastrar un bloque sin que tiemble, para poder soltarlo donde quiero.
- HU-2. Como autor, quiero que la lista se desplace al arrastrar cerca del borde, para alcanzar
  destinos fuera de pantalla.
- HU-3. Como autor, quiero notar cuándo empieza el arrastre y cuándo cambia el destino, para no
  soltar a ciegas.
- HU-4. Como autor, quiero que el indicador señale exactamente dónde caerá el bloque, tanto al
  subir como al bajar.

## Definiciones

- **Bloque sujetado**: el bloque que se está arrastrando.
- **Destino**: índice final que tendrá el bloque sujetado al soltar, contado sobre la lista sin él.

## Requisitos funcionales

- RF-775. CUANDO se arrastra un bloque con la pulsación larga o con el tirador de la tabla, EL
  SISTEMA mueve el bloque sujetado siguiendo al dedo sin saltos de posición.
- RF-776. EL SISTEMA calcula el destino con el alto real de cada bloque, no con un alto fijo.
- RF-777. MIENTRAS se arrastra, EL SISTEMA muestra el indicador en el borde donde caerá el bloque,
  tanto al subir como al bajar.
- RF-778. CUANDO se suelta, EL SISTEMA coloca el bloque en el destino indicado.
- RF-779. MIENTRAS se arrastra cerca del borde superior o inferior de la pantalla, EL SISTEMA
  desplaza la lista y mantiene el bloque bajo el dedo.
- RF-780. CUANDO empieza el arrastre, EL SISTEMA responde con háptica; y otra vez cada vez que
  cambia el destino.
- RF-781. SI el gesto se cancela o no supera la pulsación larga, ENTONCES EL SISTEMA no reordena
  nada y deja la lista como estaba.
- RF-782. SI la lista tiene un solo bloque, ENTONCES EL SISTEMA no lo mueve.
- RF-783. SI el destino queda fuera de la lista, ENTONCES EL SISTEMA lo limita al primer o al
  último bloque.
- RF-784. CUANDO se suelta un bloque con destino distinto, EL SISTEMA asienta el bloque en su
  destino con una animación breve.

## Requisitos no funcionales

- RNF-411. Mover el dedo durante el arrastre no recompone los bloques ajenos al arrastre: el
  desplazamiento se lee en fase de dibujo (solo se redibuja el bloque sujetado y el indicador).
- RNF-412. El cálculo del destino, del indicador y del auto-scroll son funciones puras probadas
  sin Robolectric.
- RNF-413. Sin dependencias nuevas; la compilación del flavor independent queda en verde.
- RNF-414. En una nota de 50 bloques el arrastre no pierde frames de forma perceptible en el
  dispositivo (perfilado manual).

## Casos límite

- Alturas todavía no medidas (primer frame): se usa un alto por defecto.
- Bloques de alturas muy distintas (tabla, imagen, H1).
- Arrastrar hacia el borde con la lista ya al principio o al final: el auto-scroll no hace nada.
- El bloque activo no se arrastra por pulsación larga: se conserva la regla de hoy.
- Soltar sin haber cambiado de destino: no se reordena ni se anima.

## Fuera de alcance

- Un tirador visible nuevo para reordenar bloques.
- La animación de «hacer hueco» de los bloques intermedios.
- Arrastrar ficheros desde fuera del editor.
- Cambiar el gesto de la tabla: su tirador sigue igual, solo comparte el cálculo del destino.

## Criterios de finalización

- `./gradlew :app:testIndependentDebugUnitTest` en verde y `:app:compileIndependentDebugKotlin`
  en verde.
- Comprobación manual en dispositivo: arrastrar un bloque corto sobre una tabla, hacia arriba y
  hacia abajo, y soltar fuera de pantalla con auto-scroll.

## Dudas abiertas

- Ninguna.

## Enmienda 073a (2026-12-19) — identidad estable y cierre de la interacción de texto

El arrastre mezclaba alturas y estado de composición posicionales con la interacción del
campo de texto: el mapa de alturas se desfasaba tras reordenar y la pulsación larga competía
con la selección y el teclado.

- RF-785. EL SISTEMA usa una identidad estable por bloque para las claves de composición y
  para indexar sus alturas medidas, de modo que reordenar no desfase las mediciones.
- RF-786. EL SISTEMA conserva la igualdad por contenido de los bloques: la identidad no
  altera comparaciones, duplicados ni serialización.
- RF-787. CUANDO empieza un arrastre, EL SISTEMA oculta la barra de selección, quita el foco
  y cierra el teclado antes de mover nada.
- RF-788. MIENTRAS se arrastra o se asienta un bloque, EL SISTEMA no activa otro bloque por
  toque.
- RF-789. EL SISTEMA no reutiliza la posición del dedo de un arrastre anterior para el
  auto-scroll.
- RNF-415. Las alturas y el destino se resuelven por identidad con funciones puras probadas
  sin Robolectric.
- RNF-416. La identidad es de la sesión: no se guarda en la nota ni cambia su formato.

## Enmienda 073b (2026-12-19) — selección, toolbar y hueco durante el arrastre

En dispositivo, al soltar quedaban pegados el menú «Pegar / Seleccionar todo» y la selección
azul, y durante el arrastre el popover reaparecía y el bloque sujetado se mezclaba con sus
vecinos.

- RF-790. CUANDO empieza un arrastre, EL SISTEMA vacía la selección pendiente, limpia la
  selección activa y oculta la barra de selección.
- RF-791. MIENTRAS un bloque se arrastra o se asienta, EL SISTEMA mantiene oculta la barra de
  selección aunque el campo de texto intente reabrirla.
- RF-792. CUANDO se suelta o se cancela, EL SISTEMA vuelve a ocultar la barra y no deja selección
  residual.
- RF-793. MIENTRAS se arrastra, EL SISTEMA no pide foco para ningún bloque.
- RF-794. MIENTRAS se arrastra, EL SISTEMA abre el hueco del destino desplazando a los vecinos de
  forma continua, y el bloque sujetado se pinta opaco sobre ellos.
- RNF-417. El hueco se calcula en fase de dibujo: mover el dedo no recompone la lista.

## Enmienda 073c (2026-12-19) — la selección no sobrevive al arrastre

Aun ocultando la toolbar, el menú y la selección azul volvían a aparecer durante el arrastre y al
soltar: el campo de texto conservaba su selección, el teclado seguía abierto y el bloque destino
se activaba antes de que terminara el asentamiento.

- RF-795. CUANDO empieza un arrastre, EL SISTEMA oculta la barra de selección, esconde el teclado,
  quita el foco, y limpia la selección activa y la pendiente del editor.
- RF-796. MIENTRAS se arrastra, EL SISTEMA colapsa a un cursor la selección de los campos de texto
  del bloque y no les pide foco.
- RF-797. MIENTRAS se asienta el bloque, EL SISTEMA no reactiva el bloque destino: lo activa al
  terminar.
- RF-798. MIENTRAS se arrastra o se asienta, EL SISTEMA no sincroniza el bloque activo desde el
  autoguardado diferido.
- RF-799. MIENTRAS se arrastra, EL SISTEMA ignora la activación por toque de los bloques de solo
  lectura.
- RF-800. MIENTRAS se arrastra, EL SISTEMA no publica cursor ni selección pendiente desde el
  editor.
- RNF-418. El campo de texto no reabre la barra de selección mientras dura el arrastre.

## Enmienda 073d (2026-12-19) — tras soltar, modo lectura como Notion

Notion mantiene el bloque en modo lectura mientras lo arrastra y no lo reactiva al soltar. Nuestra
app terminaba el asentamiento activando el bloque destino (RF-797), lo que devolvía la edición
justo después del gesto. Esta enmienda **sustituye a RF-797**.

- RF-801. CUANDO termina el asentamiento de un bloque arrastrado, EL SISTEMA lo deja en modo
  lectura sin reactivarlo: la edición empieza con un toque posterior.
- RF-802. MIENTRAS se arrastra, EL SISTEMA no permite que ningún campo del bloque tome foco y
  mantiene el campo de texto principal en solo lectura.
- RF-803. CUANDO se suelta tras un arrastre, EL SISTEMA consume el evento de soltar para que el
  toque no reactive el bloque.
- RF-804. CUANDO se mantiene pulsado un bloque en modo lectura sin mover el dedo, EL SISTEMA
  inicia el arrastre al cumplirse el tiempo de la pulsación larga, sin depender de nuevos eventos.

## Enmienda 073e (2026-12-19) — el arrastre por pulsación larga vuelve al modo lectura

La condición del gesto estaba invertida: se pasaba `index != activeBlockIndex` a un parámetro
llamado `isActive`, así que el texto solo era arrastrable cuando estaba en edición (con cursor y
teclado) y no en lectura; y al desactivarse al inicio del gesto, el `pointerInput` se desmontaba
a mitad del arrastre.

- RF-805. EL SISTEMA permite arrastrar por pulsación larga los bloques que están en modo lectura
  y no los que están en edición.
- RF-806. MIENTRAS el gesto de arrastre está en curso, EL SISTEMA mantiene su manejador aunque el
  bloque cambie de estado de activación.
