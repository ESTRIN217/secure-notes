# Spec 053 — Lenguaje visual de ajustes en las hojas modales

Estado: implementada; enmiendas 053a, 053c, 053d, 053e, 053f y 053g verificadas en dispositivo (2026-12-11 y 2026-12-20), enmienda 053b implementada (2026-12-12), pendiente de verificación visual

## Contexto y objetivo

Las pantallas de ajustes y varias hojas de la app ya comparten un mismo lenguaje visual:
tarjetas de superficie agrupadas (las filas contiguas comparten grupo y las esquinas se
redondean en los extremos), filas con icono, título y subtítulo, y estados claros de selección
(check), interruptor y peligro. Otras cuatro hojas de uso frecuente siguen con el patrón
anterior: tarjetas con borde, filas sueltas o divisores entre opciones.

El objetivo es que esas cuatro hojas hablen el mismo idioma visual que los ajustes, sin cambiar
lo que hacen: la hoja de ordenar notas, la de opciones de un bloque, el menú de insertar bloque
y la de añadir archivo del editor.

## Usuarios

- Quien usa la app en teléfono o tablet y espera la misma forma de fila y tarjeta en cualquier
  hoja, sin saltos de estilo al pasar de una a otra.
- El mantenedor que añade una opción a una hoja y debe tener un único patrón que copiar.
- Una persona con necesidades de accesibilidad: toda la fila sigue siendo el objetivo de
  pulsación y todos los textos siguen saliendo de los recursos localizados.

## Historias de usuario

- HU-1. Como usuario, quiero que las hojas de ordenar, de bloques, de insertar bloque y de añadir archivo se vean como los ajustes, para no percibir cambios de diseño entre pantallas.
- HU-2. Como mantenedor, quiero un patrón único de fila, tarjeta y grupo, para añadir opciones sin inventar un estilo nuevo.
- HU-3. Como usuario con necesidades de accesibilidad, quiero que las filas sigan siendo objetivos de pulsación completos y con textos localizados.

## Definiciones

- **Lenguaje de ajustes**: filas de superficie agrupadas con la forma compartida (exterior
  redondeada, unión sutil), separadas 2 dp, sin bordes ni divisores; título y subtítulo
  tipográficos del tema; icono de 22 dp; estados de selección, interruptor, peligro y
  deshabilitado.
- **Hoja de selección**: la de ordenar notas.
- **Hoja de acciones**: la de opciones de un bloque (la que se abre desde el botón de más opciones del bloque).
- **Menú de comandos**: el de insertar bloque (la cuadrícula que se abre desde el botón de añadir bloque).
- **Hoja de adjuntos del editor**: la de añadir archivo (imagen, vídeo, voz y archivo externo).
- **Contenido especial**: lo que no es una fila de opción (por ejemplo, el grabador de voz); se aloja en una tarjeta agrupada.

## Requisitos funcionales

- RF-473. CUANDO se abre la hoja de ordenar notas, EL SISTEMA muestra sus opciones como filas agrupadas de superficie, separadas 2 dp y sin bordes.
- RF-474. MIENTRAS una opción de ordenación está activa, EL SISTEMA la marca con un check en el color primario y pinta su icono con el color primario; las no activas usan el color de texto secundario.
- RF-475. CUANDO se abre la hoja de acciones de un bloque, EL SISTEMA presenta sus acciones como tarjetas agrupadas por grupos, sin divisor entre las filas de un mismo grupo.
- RF-476. EL SISTEMA conserva en cada acción de bloque si está habilitada, si lleva interruptor y si es peligrosa; una acción deshabilitada se ve atenuada y no responde.
- RF-477. CUANDO una acción de bloque es peligrosa, EL SISTEMA la pinta con el color de error; el resto de acciones pinta su icono con el color primario.
- RF-478. CUANDO se abre el menú de insertar bloque, EL SISTEMA usa la cabecera de sección compartida y tarjetas de comando sin borde con la superficie del lenguaje de ajustes, agrupadas por fila y por columna: las tarjetas contiguas comparten la unión sutil en horizontal y en vertical, y solo los extremos de la cuadrícula conservan la forma exterior redondeada.
- RF-479. CUANDO se abre la hoja de añadir archivo, EL SISTEMA muestra imagen, vídeo y archivo como filas de acción agrupadas con título y descripción.
- RF-480. EL SISTEMA aloja el grabador de voz de la hoja de añadir archivo en una tarjeta agrupada de contenido especial, conservando sus estados (grabar, detener, reproducir, adjuntar y descartar).
- RF-481. EL SISTEMA usa en las cuatro hojas el mismo estilo de título de hoja que las hojas de ajustes ya migradas.
- RF-482. EL SISTEMA conserva el orden, los textos, los eventos, los identificadores de prueba y el cierre de cada hoja; el cambio es solo visual.

### Enmienda 053a — superficies de `ChatSessionCard` (2026-12-11)

Mismo lenguaje de ajustes para las tarjetas de sesión de chat y su menú de más opciones.

- RF-483. CUANDO la lista de sesiones muestra tarjetas contiguas, EL SISTEMA las agrupa con la forma compartida: solo los extremos del grupo conservan las esquinas exteriores y la separación entre tarjetas es de 2 dp.
- RF-484. EL SISTEMA agrupa por sección: en el historial, las sesiones fijadas y el resto son grupos distintos; en la búsqueda y en el rail lateral, cada lista es un grupo.
- RF-485. CUANDO se abre el menú de más opciones de una sesión, EL SISTEMA lo muestra con filas de acción agrupadas del lenguaje de ajustes, con el icono en el color primario y en el de error la acción destructiva.
- RF-486. MIENTRAS una sesión está activa, EL SISTEMA la marca con el color de contenedor secundario, sin borde.

### Enmienda 053b — hoja de archivos del editor de código y diálogo de etiquetas (2026-12-12)

- RF-487. CUANDO se abre la hoja de archivos del editor de código, EL SISTEMA presenta la lista como tarjetas agrupadas con la forma compartida, separadas 2 dp y sin divisor.
- RF-488. EL SISTEMA usa en esa hoja el buscador redondeado del lenguaje de ajustes y la cabecera de sección compartida.
- RF-489. EL SISTEMA conserva en esa hoja el filtro, la selección, la eliminación y los botones de abrir y crear archivo.
- RF-490. CUANDO se abre el diálogo de gestionar etiquetas, EL SISTEMA lo muestra como superficie redondeada sin borde y con las etiquetas en filas agrupadas.
- RF-491. EL SISTEMA mantiene en cada etiqueta su punto de color, su nombre y las acciones de editar y borrar, con objetivo de pulsación de 48 dp.
- RF-492. EL SISTEMA conserva el diálogo de confirmación de borrado de etiqueta.
- RF-493. CUANDO se abre el diálogo de crear una etiqueta, EL SISTEMA lo muestra como superficie redondeada sin borde, con el nombre en un campo redondeado y los colores en una tarjeta agrupada.
- RF-494. EL SISTEMA aplica el mismo lenguaje al diálogo de editar una etiqueta, que se abre desde la gestión de etiquetas.

### Enmienda 053c — hoja de color de texto y fondo (2026-12-20)

Mismo lenguaje de ajustes para la hoja que abre el formato de color de texto y de fondo del editor.

- RF-495. CUANDO se abre la hoja de color de texto o de fondo, EL SISTEMA la muestra con la forma de hoja del lenguaje de ajustes, la superficie del tema y sin divisor entre secciones.
- RF-496. EL SISTEMA encabeza cada sección de la hoja de color con la cabecera de sección compartida.
- RF-497. EL SISTEMA aloja la paleta de 16 colores en una tarjeta agrupada y da a cada muestra un objetivo de pulsación de 48 dp con su círculo de color interior.
- RF-498. EL SISTEMA presenta las acciones de abrir el selector y de usar el color por defecto como filas de acción agrupadas, separadas 2 dp, con el icono en el color primario; la del selector alterna el selector HSV y anuncia si está expandido.
- RF-499. CUANDO el selector HSV está visible, EL SISTEMA lo aloja en una tarjeta agrupada de contenido especial con la vista previa, el código hex, los sliders etiquetados y la acción de aplicar.
- RF-500. EL SISTEMA conserva en la hoja la paleta, los textos, los eventos, el estado independiente del selector de cada sección y que elegir un color no cierre la hoja.

### Enmienda 053d — hoja de fuente y tamaño (2026-12-20)

Mismo lenguaje de ajustes para la hoja que abre la familia tipográfica y el tamaño de letra del editor.

- RF-501. CUANDO se abre la hoja de fuente, EL SISTEMA la muestra con la forma de hoja del lenguaje de ajustes, la superficie del tema y sin divisor entre las secciones de familia y tamaño.
- RF-502. EL SISTEMA encabeza las secciones de familia y tamaño con la cabecera de sección compartida.
- RF-503. EL SISTEMA presenta cada familia y cada tamaño como filas de acción agrupadas con la forma compartida, separadas 2 dp y sin bordes.
- RF-504. EL SISTEMA dibuja el nombre de cada familia en su propia tipografía y deja el resto de títulos con la del tema.
- RF-505. EL SISTEMA conserva que elegir una familia o un tamaño aplique el valor y cierre la hoja, con los mismos textos y eventos.

### Enmienda 053e — selector de notas compartido (2026-12-20)

Mismo lenguaje de ajustes para el selector de notas del enlace inline y una sola implementación con el de adjuntar nota del asistente IA.

- RF-506. CUANDO se abre el selector de notas del enlace inline, EL SISTEMA lo muestra con el lenguaje de ajustes: forma de hoja de 28 dp, título de hoja, buscador redondeado y notas como filas agrupadas separadas 2 dp.
- RF-507. EL SISTEMA muestra en cada nota su icono (favorita o nota), su título y un adelanto del contenido en texto plano; una nota que no se pudo descifrar se muestra bloqueada y en el color de error.
- RF-508. EL SISTEMA conserva en el selector del enlace inline el filtro de la nota actual y de las borradas, la búsqueda por título o contenido, el estado vacío y la selección de una nota.
- RF-509. CUANDO se abre la hoja de adjuntar nota del asistente IA, EL SISTEMA la muestra con la misma implementación compartida del selector de notas.
- RF-510. EL SISTEMA aloja las dos hojas en un único archivo propio, conservando sus textos, eventos y flujos de datos: filtro local en el enlace inline y búsqueda del ViewModel en el asistente.

### Enmienda 053f — diálogo de ecuación (2026-12-20)

Mismo lenguaje de ajustes para el diálogo que inserta o edita una ecuación.

- RF-511. CUANDO se abre el diálogo de insertar o editar ecuación, EL SISTEMA lo muestra como superficie redondeada de 28 dp sobre el contenedor bajo, sin borde y con el título de la acción en tipografía de título grande.
- RF-512. EL SISTEMA presenta el campo LaTeX con la forma redondeada y el contenedor alto del lenguaje de ajustes, sin borde visible cuando no tiene el foco.
- RF-513. MIENTRAS el campo tiene LaTeX, EL SISTEMA muestra la vista previa dentro de una tarjeta agrupada con la etiqueta de vista en vivo y desplazamiento horizontal.
- RF-514. EL SISTEMA alinea al pie las acciones de cancelar e insertar o guardar, con el texto que corresponde a insertar o editar.
- RF-515. EL SISTEMA conserva la regla de confirmación: recorta el LaTeX, solo confirma si no está en blanco y cierra por confirmar, cancelar o tocar fuera.

### Enmienda 053g — diálogo de más opciones de la nota (2026-12-20)

Mismo lenguaje de ajustes para el diálogo que reúne las opciones de una nota en el editor.

- RF-516. CUANDO se abre el diálogo de más opciones de una nota, EL SISTEMA lo muestra como superficie redondeada de 28 dp sobre el contenedor bajo, sin borde y con el título en tipografía de título grande.
- RF-517. EL SISTEMA muestra la fecha de última modificación como texto discreto en el color secundario, sin chip ni contenedor propio.
- RF-518. EL SISTEMA conserva el interruptor de cifrado y la fila de acciones rápidas (fijar, favorita, archivar y paleta) en tarjetas agrupadas.
- RF-519. EL SISTEMA encabeza la sección de compartir con la cabecera de sección compartida y mantiene cada formato como fila de acción agrupada.
- RF-520. EL SISTEMA presenta borrar como una fila de acción agrupada propia en el color de error, con su icono y sin flecha, en lugar del botón con borde y el divisor.
- RF-521. EL SISTEMA conserva los textos, eventos, identificadores de prueba y exportaciones del diálogo.

## Requisitos no funcionales

- RNF-263. Sin cadenas nuevas: se reutilizan las existentes y no se añaden traducciones.
- RNF-264. Sin dependencias nuevas.
- RNF-265. Ningún color literal: todos los colores salen del tema.
- RNF-266. Las formas agrupadas usan el mismo cálculo compartido que los ajustes, también cuando el grupo tiene una sola fila o la fila es la última de un grupo impar.
- RNF-267. Una prueba de invariantes de fuentes impide que las hojas migradas vuelvan a las tarjetas con borde o a los divisores entre filas del mismo grupo.
- RNF-268. La compilación del flavor independent y las pruebas puras quedan en verde; la suite completa con capturas sigue siendo de CI x86_64.
- RNF-269. Las tarjetas de sesión reutilizan la misma forma agrupada que los ajustes; no hay cadenas ni dependencias nuevas.
- RNF-270. La hoja del editor de código replica la forma agrupada dentro de su propio módulo (no puede depender de `:app`) y esa forma se prueba con un test JVM.
- RNF-271. Sin cadenas ni dependencias nuevas en la enmienda 053b.
- RNF-272. La invariante de `:app` cubre el diálogo de gestionar etiquetas.
- RNF-273. La invariante de `:app` cubre también los diálogos de crear y editar etiqueta.
- RNF-274. Cada muestra de color se anuncia a los servicios de accesibilidad con su código hex, leído de una cadena de `strings.xml` presente en los 9 idiomas.
- RNF-275. Sin dependencias nuevas; la interfaz usa solo colores del tema (la paleta es contenido) y no se añaden cadenas salvo la descripción de la muestra.
- RNF-276. El cambio es solo visual: mismos eventos, textos e identificadores; un invariante de fuentes impide volver a los divisores, a los botones con borde o a muestras sin objetivo de 48 dp.
- RNF-277. La fila de acción compartida admite una familia tipográfica opcional para el título, con la del tema por defecto, sin cambiar la salida de las filas existentes.
- RNF-278. Sin cadenas ni dependencias nuevas en la enmienda 053d.
- RNF-279. La invariante de fuentes cubre la hoja de fuente: sin divisor y con filas agrupadas.
- RNF-280. Sin cadenas ni dependencias nuevas en la enmienda 053e.
- RNF-281. El filtro local del selector es una función pura con su test JVM.
- RNF-282. La invariante de fuentes cubre las dos hojas en su nueva ubicación y el selector de enlace no vuelve al campo con borde.
- RNF-283. El shell del diálogo es uno solo para etiquetas y ecuación (`SettingsDialogShell`), sin duplicar la superficie.
- RNF-284. Sin cadenas ni dependencias nuevas en la enmienda 053f.
- RNF-285. La invariante de fuentes cubre el diálogo de ecuación y los de etiqueta tras el renombrado.
- RNF-286. Sin cadenas ni dependencias nuevas en la enmienda 053g.
- RNF-287. Ningún borde de tarjeta ni divisor en el diálogo; la superficie sale del shell compartido.
- RNF-288. La invariante de fuentes cubre el diálogo: sin `OutlinedCard`, sin `HorizontalDivider` y con las filas compartidas.

## Casos límite

- Grupo de una sola acción: conserva las cuatro esquinas exteriores.
- Acción marcada para empezar grupo pero primera de la lista: no genera un grupo vacío.
- Hoja larga (opciones de una tabla): el contenido sigue desplazándose.
- Interruptor usado como selección única (velocidad de reproducción): sigue habiendo un solo valor activo.
- Grabación en curso: el cambio de estilo no reinicia el grabador ni el reproductor.
- Acción deshabilitada dentro de un grupo: el resto del grupo no cambia de forma.
- Cuadrícula de comandos con un número impar de elementos en la última fila: la tarjeta sobrante conserva su forma exterior completa.
- Muestra de color blanca o muy clara: conserva su anillo de contorno para no desaparecer sobre la tarjeta.
- Familia «default» en la hoja de fuente: la fila usa la tipografía del tema.
- Ninguna nota coincide en el selector: el buscador sigue visible y se muestra el estado vacío.
- Ecuación vacía: no se muestra la vista previa y el botón de insertar no confirma.
- Exportación HTML en curso: el progreso sigue en su tarjeta agrupada y el resto de formatos no cambia.

## Fuera de alcance

- Cambiar la estructura, el orden o el comportamiento de las hojas.
- Las hojas que ya usan el lenguaje de ajustes (adjuntos del chat, compartir, idioma, backend, notas de release, etc.).
- Rediseñar la navegación o los flujos que abren estas hojas.
- Añadir o quitar opciones, iconos o textos.
- Cambiar qué valores de fuente o tamaño existen o cómo se aplican al texto.

## Criterios de finalización

- Las cuatro hojas se ven con el lenguaje de ajustes en un dispositivo.
- Ningún callback, texto, identificador de prueba ni orden de opción cambió.
- La invariante de fuentes y las pruebas puras están en verde.

## Dudas abiertas

- Ninguna. En la cuadrícula de insertar bloque, las tarjetas se agrupan por fila y por columna: las contiguas comparten la unión sutil en ambos sentidos y solo los extremos conservan la forma exterior.
