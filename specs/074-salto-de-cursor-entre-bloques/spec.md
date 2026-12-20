# Spec 074 — Salto de cursor entre bloques

Estado: implementada (pendiente de verificación en dispositivo)

## Contexto y objetivo

En el editor de notas, las flechas arriba/abajo solo intentan saltar de bloque cuando el cursor
está pegado al extremo exacto (posición 0 o final del texto) y, al hacerlo, solo cambian el bloque
«activo»: el foco real no viaja, el campo enfocado se desmonta y el teclado se cierra. Además el
destino es el vecino inmediato, aunque sea un medio sin cursor (imagen, dibujo, archivo), y la
tabla nunca deja escapar el foco vertical.

El objetivo es que las flechas verticales puedan cruzar de un bloque de texto al siguiente, con el
cursor colocado donde corresponde, en todos los bloques que aceptan texto, sin tocar lo que ya
funciona dentro de un bloque (mover el cursor de línea).

**Enmienda 074a**: dentro de una tabla las flechas laterales también navegan: al final de una fila
pasan a la primera celda de la siguiente (y al principio, a la última de la anterior), y solo salen
al bloque vecino en los extremos de la tabla. La decisión de cambiar de celda se toma con el cursor
vivo del campo, no con un espejo compartido que puede ir un paso por detrás.

## Usuarios

- Quien escribe con teclado físico (tablet, Chromebook, PC) y espera recorrer la nota con las
  flechas como en Notion.
- Quien edita tablas o desplegables y quiere salir de ellos sin levantar las manos del teclado.

## Historias de usuario

- HU-1. Como autor, quiero subir desde el inicio de un bloque y caer al final del anterior, para
  recorrer la nota hacia arriba sin tocar la pantalla.
- HU-2. Como autor, quiero bajar desde el final de un bloque y caer al inicio del siguiente, para
  seguir escribiendo donde toca.
- HU-3. Como autor, quiero que la flecha se salte imágenes, dibujos y archivos, porque no tienen
  cursor de texto donde dejarme.
- HU-4. Como autor, quiero que la tabla no me atrape: subir en la primera fila o bajar en la última
  debe salir de ella.
- HU-5. Como autor, quiero que el desplegable se recorra por dentro (resumen → contenido) antes de
  saltar al bloque siguiente.

## Definiciones

- **Bloque de texto**: el que acepta un cursor de texto: párrafo, título, lista, cita, callout,
  código, lista de tareas, tabla y desplegable.
- **Primera/última línea**: la línea **visual** donde está el cursor (con el texto ajustado al
  ancho, una misma línea lógica puede ser varias visuales).
- **Campo**: cada superficie de texto de un bloque compuesto: resumen y contenido del
  desplegable, cada celda de la tabla.

## Requisitos funcionales

- RF-807. CUANDO se pulsa la flecha arriba con el cursor en la primera línea de un campo de texto,
  EL SISTEMA lleva el foco al bloque de texto anterior, con el cursor al final de su último campo.
- RF-808. CUANDO se pulsa la flecha abajo con el cursor en la última línea de un campo de texto,
  EL SISTEMA lleva el foco al bloque de texto siguiente, con el cursor al inicio de su primer
  campo.
- RF-809. EL SISTEMA salta los bloques que no aceptan cursor (imagen, vídeo, audio, dibujo, voz,
  archivo, marcador, página, enlace de página y separador) y elige el más cercano en la dirección
  pedida.
- RF-810. SI no hay ningún bloque de texto en esa dirección, ENTONCES EL SISTEMA no mueve nada y
  la flecha no altera la nota.
- RF-811. SI hay una selección activa o se pulsa con Shift, ENTONCES la flecha sigue siendo del
  campo (colapsa o extiende la selección) y no salta de bloque.
- RF-812. CUANDO el destino es una tabla, EL SISTEMA entra por su primera celda al bajar y por la
  última al subir.
- RF-813. CUANDO el cursor está en la primera fila de una tabla y se pulsa arriba, o en la última
  fila y se pulsa abajo, EL SISTEMA sale de la tabla al bloque de texto anterior o siguiente.
- RF-814. CUANDO el destino es un desplegable, EL SISTEMA entra por el resumen al bajar; al subir
  entra por el contenido si está abierto y por el resumen si está cerrado.
- RF-815. EL SISTEMA recorre el desplegable campo a campo: bajar desde el resumen pasa al
  contenido (si está abierto) antes que al bloque siguiente, y subir desde el contenido vuelve al
  resumen antes que al bloque anterior.
- RF-816. MIENTRAS hay un arrastre de bloques en curso, EL SISTEMA no ejecuta el salto.
- RF-817. CUANDO se salta, EL SISTEMA deja enfocado el campo destino y conserva el teclado abierto.
- RF-818. CUANDO se pulsa derecha al final del texto de la última celda de una fila que no es la
  última, EL SISTEMA lleva el cursor al inicio de la primera celda de la fila siguiente.
- RF-819. CUANDO se pulsa izquierda al inicio del texto de la primera celda de una fila que no es
  la primera, EL SISTEMA lleva el cursor al final de la última celda de la fila anterior.
- RF-820. CUANDO se pulsa derecha al final de la última celda de la última fila, EL SISTEMA sale al
  bloque de texto siguiente; y al pulsar izquierda al inicio de la primera celda de la primera
  fila, sale al bloque anterior.
- RF-821. SI se pulsa una flecha con Shift, ENTONCES EL SISTEMA no sale de la tabla: la flecha
  sigue siendo del campo.

## Requisitos no funcionales

- RNF-412. La decisión de a qué bloque saltar y la de si la flecha sale del campo son funciones
  puras con pruebas en JVM (sin Android ni Compose).
- RNF-413. Sin dependencias nuevas.
- RNF-414. El salto no reordena bloques, no guarda la nota ni cambia su contenido: solo mueve el
  foco y el cursor.
- RNF-415. La navegación no añade trabajo de composición por pulsación de tecla: el estado de
  layout del campo se lee en el manejador de la tecla, no durante la composición.

## Casos límite

- Un bloque de texto vacío cuenta como destino, tanto arriba como abajo.
- Con el texto ajustado (soft wrap), «primera/última línea» es la visual.
- Si el layout del campo aún no está disponible, la decisión cae al extremo lógico (0 o final).
- Una tabla sin celdas no acepta el foco de entrada; el salto se queda donde estaba.
- La flecha se dispara al soltar la tecla, para que mantenerla pulsada no recorra la nota entera.
- En la celda de una tabla, las flechas verticales siguen moviéndose entre celdas; solo el borde
  sale de la tabla.

## Fuera de alcance

- Flechas izquierda/derecha entre bloques fuera de la tabla (dentro de la tabla, la 074a sí las lleva
  de celda en celda y al bloque vecino en sus extremos).
- Teclados táctiles que no envían flechas: el comportamiento táctil no cambia.
- Seleccionar, mover o reordenar bloques con las flechas.
- Llevar el foco a bloques de medios (imagen, dibujo, archivo…).

## Criterios de finalización

- `BlockJumpTest` en verde.
- `:app:compileIndependentDebugKotlin` en verde.
- Navegación verificada en dispositivo con teclado físico: subir/bajar entre bloques, entrar y
  salir de tabla y desplegable, y flechas normales dentro de un bloque largo.

## Dudas abiertas

Ninguna: el alcance (borde del texto, siguiente bloque de texto, cursor según la dirección) se
decidió con el usuario antes de implementar.
