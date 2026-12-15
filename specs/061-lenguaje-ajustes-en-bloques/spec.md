# Spec 061 — Lenguaje visual de ajustes en los bloques

Estado: implementada y verificada en dispositivo (2026-12-13), migración a TextFieldState incluida y enmiendas 061b, 061c y 061d verificadas; enmiendas 061e, 061f, 061g, 061h, 061i, 061j, 061k y 061l verificadas en dispositivo (2026-12-15)

## Contexto y objetivo

Las pantallas de ajustes, las hojas y los diálogos ya comparten un lenguaje visual: superficies del
tema con formas agrupadas, filas con icono y texto tipográfico, sin bordes ni tarjetas anidadas. El
bloque desplegable del editor (la «lista desplegable», `Toggle List`) todavía se pinta con una
tarjeta propia de esquinas pequeñas y un color heredado, distinta en edición y en lectura.

El objetivo es que los bloques especiales hablen ese mismo lenguaje en **edición y lectura**, sin
cambiar lo que hacen. Esta spec arranca con el bloque desplegable y sirve de patrón para sumar
otros bloques especiales más adelante.

## Usuarios

- Quien escribe notas y espera que un bloque se vea igual mientras lo edita y cuando lo lee.
- Quien lee una nota y necesita distinguir de un vistazo qué es una cabecera desplegable y qué se
  despliega.
- El mantenedor que añade un bloque especial nuevo y debe tener un patrón único que copiar.

## Historias de usuario

- HU-1. Como usuario, quiero que el bloque desplegable se vea como el resto de la app para no percibir saltos de estilo al editar o leer.
- HU-2. Como usuario, quiero que el indicador de despliegue sea fácil de pulsar y que el estado se anuncie, para usar el bloque con una sola mano o con lector de pantalla.
- HU-3. Como mantenedor, quiero un patrón de bloque especial único que copie los demás.

## Definiciones

- **Bloque desplegable**: el bloque `COLLAPSIBLE` («Toggle List»): una cabecera con resumen que se
  alterna y un contenido que se muestra al expandir.
- **Lenguaje de ajustes**: superficies del tema con la forma compartida, filas con icono, título y
  subtítulo tipográficos, sin bordes ni divisores, y estados de selección, foco y deshabilitado.
- **Modo edición / modo lectura**: el bloque dentro del editor de notas y el bloque renderizado en la
  vista de lectura.
- **Indicador de despliegue**: el chevron que gira y alterna el bloque.

## Requisitos funcionales

- RF-617. CUANDO se muestra el bloque desplegable, EL SISTEMA lo pinta como una superficie redondeada del tema, sin borde y sin tarjetas anidadas.
- RF-618. EL SISTEMA presenta la cabecera como una fila del lenguaje de ajustes: indicador de despliegue de 22 dp, 16 dp hasta el resumen y el resumen con la tipografía de título de fila.
- RF-619. CUANDO el bloque está expandido, EL SISTEMA alinea el contenido con el texto de la cabecera y conserva la tipografía de cuerpo.
- RF-620. EL SISTEMA aplica el mismo lenguaje visual en edición y en lectura.
- RF-621. EL SISTEMA conserva el comportamiento: en lectura la cabecera alterna el desplegable; en edición lo hace el indicador; el resumen y el contenido siguen siendo editables; se conservan el corte por salto de línea y la navegación por teclado.
- RF-622. EL SISTEMA da al indicador de despliegue del editor un objetivo de pulsación mínimo de 48 dp sin cambiar su tamaño visual.
- RF-623. MIENTRAS el bloque se muestra, EL SISTEMA expone el estado del desplegable a la accesibilidad («expandir»/«colapsar») y conserva el foco al alternarlo.

## Requisitos no funcionales

- RNF-331. Sin cadenas nuevas: se reutilizan las existentes en los 9 locales.
- RNF-332. Sin dependencias nuevas.
- RNF-333. La forma sale de las constantes compartidas del lenguaje y ningún color es literal.
- RNF-334. La compilación del flavor independent y las pruebas puras quedan en verde; toda decisión pura nueva lleva su test JVM.
- RNF-335. Con el tamaño de fuente del sistema grande, la cabecera y el contenido crecen en alto sin recortarse.

### Enmienda 061a — migración a `TextFieldState` (2026-12-13)

- RF-624. EL SISTEMA edita el bloque desplegable con la API de estado de texto vigente, sin la supresión de avisos de API obsoleta.
- RF-625. EL SISTEMA conserva el texto visible del contenido enriquecido (etiquetas ocultas, viñetas y checkbox) y la posición del cursor.
- RF-626. EL SISTEMA conserva el comportamiento de edición, foco, corte por salto de línea y navegación entre bloques.
- RF-627. EL SISTEMA pinta el cursor con el color del texto en todos los bloques editables, de modo que se vea en tema claro y oscuro.
- RF-628. EL SISTEMA permite deshacer y rehacer en los campos del bloque con los atajos de teclado (Ctrl+Z, Ctrl+Mayús+Z y Ctrl+Y).
- RF-629. CUANDO la barra flotante del editor pide deshacer o rehacer y hay un campo de texto enfocado, EL SISTEMA actúa sobre ese campo antes que sobre el historial de bloques.

### Enmienda 061b — bloques página y enlace a página (2026-12-13)

- RF-630. CUANDO se muestra el bloque página o el enlace a página, EL SISTEMA los pinta como filas de superficie agrupada del tema, sin borde.
- RF-631. EL SISTEMA da al icono del bloque página un objetivo de pulsación mínimo de 48 dp.
- RF-632. CUANDO se abre la hoja de cambio de icono, EL SISTEMA usa la tipografía del tema en cabecera y pestañas, sin divisor, y conserva borrar y cerrar.
- RF-633. EL SISTEMA pinta emojis e iconos de la hoja sobre superficies del tema y con objetivo mínimo de 48 dp.
- RF-634. EL SISTEMA presenta la subida de imagen y el enlace de la hoja con las filas y el campo del lenguaje de ajustes.
- RF-635. EL SISTEMA conserva las acciones y estados de la hoja: elegir emoji o icono, subir imagen, aplicar enlace, cancelar, borrar y cerrar.

### Enmienda 061c — bloques expresivos consecutivos como grupo (2026-12-13)

- RF-636. CUANDO dos o más bloques expresivos (página, enlace a página y desplegable) son consecutivos, EL SISTEMA los pinta como un grupo: solo los extremos conservan las esquinas exteriores.
- RF-637. EL SISTEMA separa los miembros de un grupo con 2 dp, de modo que sus uniones se tocan.
- RF-638. EL SISTEMA usa 8 dp de margen fuera del grupo en esos tipos de bloque, en vez del margen anterior de 16 dp.

### Enmienda 061d — destacado y cita con el lenguaje de ajustes (2026-12-13)

Solo visual: el campo compartido no se migra en esta enmienda.

- RF-639. CUANDO se muestra el bloque destacado, EL SISTEMA lo pinta como superficie agrupada del tema, con la bombilla como icono principal y sin barra lateral.
- RF-640. EL SISTEMA aplica el mismo tratamiento a la cita, con su icono y conservando el texto en cursiva.
- RF-641. CUANDO cita o destacado se muestran sin foco, EL SISTEMA los pinta igual que con foco, sin barra lateral.
- RF-642. EL SISTEMA agrupa cita y destacado con los demás bloques expresivos consecutivos, mezclados entre sí.
- RNF-336. Las ediciones que reproduce el contenido enriquecido son una pieza pura del parser, probada en JVM.
- RNF-337. El cambio es interno: ningún texto, callback ni interacción visible cambia.
- RNF-338. En la enmienda 061b no hay cadenas ni dependencias nuevas, y las superficies migradas no usan tamaños de fuente ni colores literales.
- RNF-339. La posición de cada bloque dentro de su grupo es una función pura con test JVM.
- RNF-340. La enmienda 061d no cambia el campo compartido ni su comportamiento: solo el contenedor, los iconos y los colores del tema.
- RNF-341. La fila de cita y destacado comparte la métrica de la fila de página (texto a 56 dp, 18 dp al final y 52 dp de alto) en edición y lectura.

### Enmienda 061e — bloque de dibujo (2026-12-14)

- RF-653. CUANDO se muestra el bloque de dibujo en edición, EL SISTEMA lo pinta como una superficie agrupada del tema, sin borde exterior ni tarjetas anidadas.
- RF-654. EL SISTEMA pinta el papel del dibujo como una superficie de contenido clara y sin borde, con la forma de control compartida, dentro de la superficie del bloque.
- RF-655. EL SISTEMA mantiene el papel claro en tema claro y oscuro, porque la tinta guardada incluye colores que solo se leen sobre papel claro.
- RF-656. EL SISTEMA da al botón de más opciones del bloque un objetivo de pulsación mínimo de 48 dp sin cambiar su tamaño visual.
- RF-657. MIENTRAS el bloque está activo, EL SISTEMA presenta las herramientas como filas del lenguaje de ajustes: ancho del trazo, deshacer, limpiar y paleta de colores.
- RF-658. EL SISTEMA da a deshacer, limpiar y cada color de la paleta un objetivo de pulsación mínimo de 48 dp sin cambiar su tamaño visual.
- RF-659. EL SISTEMA expone cada color de la paleta como opción seleccionable, con su nombre y su estado de selección, a la accesibilidad.
- RF-660. EL SISTEMA usa una única paleta de colores de dibujo compartida por el bloque y el lienzo.
- RF-661. CUANDO se muestra el bloque de dibujo en lectura, EL SISTEMA lo pinta con la misma superficie agrupada y el mismo papel, sin borde ni colores literales de interfaz.
- RF-662. EL SISTEMA conserva el comportamiento del bloque: dibujar, activar, deshacer, limpiar, cambiar color y grosor, leyenda, alineación, hoja de opciones y navegación al lienzo.
- RF-663. EL SISTEMA conserva la leyenda centrada y editable, con la tipografía y los colores del tema.
- RNF-347. Sin dependencias nuevas.
- RNF-348. La forma sale de las constantes compartidas del lenguaje y ningún color de interfaz es literal: la tinta y el papel son contenido y viven en una sola pieza documentada.
- RNF-349. Las etiquetas de los colores de la paleta existen en los 9 locales.
- RNF-350. La compilación del flavor independent y las pruebas puras quedan en verde; la paleta lleva su test JVM.
- RNF-351. Una invariante de fuentes falla si el bloque vuelve a `OutlinedCard`, a `Color.LightGray` o al borde primario del lienzo.
- RNF-352. Con el tamaño de fuente del sistema grande, la leyenda crece en alto sin recortarse.

### Enmienda 061f — dibujo con estado vigente y grupo expresivo (2026-12-14)

- RF-664. EL SISTEMA edita la leyenda del bloque de dibujo con la API de estado de texto vigente, sin la supresión de avisos de API obsoleta.
- RF-665. EL SISTEMA conserva el texto, la selección, el foco y la sincronización con cambios externos de la leyenda, y sigue avisando de cada edición.
- RF-666. CUANDO dos o más bloques expresivos consecutivos incluyen el dibujo, EL SISTEMA los pinta como un grupo: solo los extremos conservan las esquinas exteriores.
- RF-667. EL SISTEMA aplica al dibujo la separación del grupo (2 dp dentro, 8 dp fuera), sin sumar un margen propio del bloque.
- RNF-353. La compilación del flavor independent y las pruebas puras quedan en verde; la agrupación con dibujo lleva su caso JVM.
- RNF-354. Una invariante de fuentes falla si la leyenda vuelve a `TextFieldValue` o a la supresión de obsolescencia, o si el dibujo deja de recibir la forma del grupo.

### Enmienda 061g — bloque imagen (2026-12-14)

- RF-668. CUANDO se muestra el bloque imagen en edición, EL SISTEMA lo pinta como superficie agrupada del tema, sin borde activo ni tarjetas anidadas.
- RF-669. EL SISTEMA pinta la imagen dentro con la forma de control compartida, sin borde, centrada y escalada para verse entera sin superar el tope de altura de su superficie.
- RF-670. EL SISTEMA da a las acciones del bloque imagen y de los medios en lectura un objetivo de 48 dp, icono de 22 dp y un fondo opaco del tema, sin colores construidos con transparencia.
- RF-671. CUANDO el bloque imagen es consecutivo con otros bloques expresivos, EL SISTEMA lo agrupa con ellos y solo los extremos conservan las esquinas exteriores.
- RF-672. EL SISTEMA edita la leyenda de la imagen con la API de estado de texto vigente, sin la supresión de obsolescencia del archivo, conservando el borrado con retroceso.
- RF-673. EL SISTEMA conserva el comportamiento del bloque imagen: abrir, sustituir, alinear, descripción, duplicar, mover, borrar y resolver la URL de la imagen.
- RNF-355. La imagen nunca se recorta: usa ajuste contenido en edición y lectura, con el tope de altura propio de cada superficie (480 dp en el editor, 200 dp en la lectura).
- RNF-356. La compilación del flavor independent y las pruebas puras quedan en verde; la agrupación con imagen lleva su caso JVM.
- RNF-357. Una invariante de fuentes falla si el bloque imagen vuelve a la tarjeta con borde, a la píldora con alfa o al escalado que rellena el ancho, o si la leyenda vuelve a `TextFieldValue`.
- RNF-358. El overlay compartido conserva borrar y más en todos los tipos de medio.

### Enmienda 061h — bloque de vídeo (2026-12-14)

- RF-674. CUANDO se muestra el bloque de vídeo en edición, EL SISTEMA lo pinta como superficie agrupada del tema, sin borde activo ni tarjetas anidadas.
- RF-675. EL SISTEMA pinta el área de vídeo con la forma de control compartida y un fondo opaco del tema, conservando la proporción 16:9.
- RF-676. EL SISTEMA pinta el icono de reproducir sobre un fondo opaco del tema, sin colores construidos con transparencia.
- RF-677. EL SISTEMA da a la acción de más opciones del bloque un objetivo de 48 dp, icono de 22 dp y fondo opaco.
- RF-678. CUANDO el bloque de vídeo es consecutivo con otros bloques expresivos, EL SISTEMA lo agrupa con ellos y solo los extremos conservan las esquinas exteriores.
- RF-679. EL SISTEMA edita la leyenda del vídeo con la API de estado de texto vigente, sin la supresión de obsolescencia del archivo, conservando el borrado con retroceso.
- RF-680. EL SISTEMA conserva el comportamiento del bloque de vídeo: abrir en el visor o fuera, sustituir, alinear, descripción, duplicar, mover y borrar.
- RNF-359. Sin cadenas ni dependencias nuevas.
- RNF-360. La compilación del flavor independent y las pruebas puras quedan en verde; la agrupación con vídeo lleva su caso JVM.
- RNF-361. Una invariante de fuentes falla si el bloque de vídeo vuelve a la tarjeta con borde, a la píldora con alfa, al icono de reproducir con alfa o a `TextFieldValue`.
- RNF-362. La proporción 16:9 del área de vídeo se conserva en edición y lectura.

### Enmienda 061i — bloque de audio (2026-12-14)

- RF-681. CUANDO se muestra el bloque de audio en edición, EL SISTEMA lo pinta como superficie agrupada del tema, sin borde activo ni tarjetas anidadas.
- RF-682. EL SISTEMA mantiene los controles de reproducción con objetivo mínimo de 48 dp y las superficies interiores con fondos opacos del tema.
- RF-683. CUANDO el bloque de audio es consecutivo con otros bloques expresivos, EL SISTEMA lo agrupa con ellos y solo los extremos conservan las esquinas exteriores.
- RF-684. CUANDO se muestra el bloque de audio en lectura, EL SISTEMA lo pinta con la misma superficie agrupada, conservando el reproductor compartido y su overlay.
- RF-685. EL SISTEMA conserva el comportamiento del bloque de audio: reproducir, pausar, buscar, cambiar velocidad, guardar, sustituir y borrar.
- RNF-363. Sin cadenas ni dependencias nuevas.
- RNF-364. La compilación del flavor independent y las pruebas puras quedan en verde; la agrupación con audio lleva su caso JVM.
- RNF-365. Una invariante de fuentes falla si el bloque de audio vuelve al borde primario o a un fondo construido con transparencia.

### Enmienda 061j — bloque de código (2026-12-14)

- RF-686. CUANDO se muestra el bloque de código, EL SISTEMA lo pinta como superficie agrupada del tema, sin borde ni divisor.
- RF-687. EL SISTEMA presenta la cabecera del bloque como fila del lenguaje: icono de 22 dp, etiqueta del idioma, indicador de despliegue y acción de más en objetivo de 48 dp.
- RF-688. EL SISTEMA pinta el contenido del código dentro de la misma superficie, con la forma de control compartida, y conserva el resaltado, los números de línea y el ajuste.
- RF-689. CUANDO el bloque de código es consecutivo con otros bloques expresivos, EL SISTEMA lo agrupa con ellos y solo los extremos conservan las esquinas exteriores.
- RF-690. CUANDO se abre la hoja de idioma, EL SISTEMA la pinta con filas de selección del lenguaje de ajustes, agrupadas, y anuncia la opción activa como seleccionada.
- RF-691. EL SISTEMA edita la leyenda del código con la API de estado de texto vigente, sin la supresión de obsolescencia del archivo, conservando el borrado con retroceso.
- RF-692. EL SISTEMA conserva el comportamiento del bloque: elegir idioma, copiar, ajustar, números de línea, leyenda, sustituir, duplicar, mover, borrar y editar el contenido.
- RNF-366. Sin cadenas ni dependencias nuevas.
- RNF-367. La compilación del flavor independent y las pruebas puras quedan en verde; la agrupación con código lleva su caso JVM.
- RNF-368. Una invariante de fuentes falla si el bloque vuelve al divisor, al botón de texto o a una forma literal, si la hoja vuelve a su fila propia o si la leyenda vuelve a `TextFieldValue`.

### Enmienda 061k — bloque de archivo (2026-12-14)

- RF-693. CUANDO se muestra el bloque de archivo en edición, EL SISTEMA lo pinta como superficie agrupada del tema, sin borde activo ni tarjetas anidadas, conservando el color elegido por el usuario en el fondo de la fila.
- RF-694. EL SISTEMA presenta el bloque como fila del lenguaje: chip de icono con roles del tema, nombre como título, extensión como subtítulo y acción de más con objetivo de 48 dp.
- RF-695. CUANDO el bloque de archivo es consecutivo con otros bloques expresivos, EL SISTEMA lo agrupa con ellos y solo los extremos conservan las esquinas exteriores.
- RF-696. CUANDO se muestra el bloque de archivo en lectura, EL SISTEMA lo pinta con la misma superficie agrupada y sus acciones como botones de 48 dp al final de la fila, sin superponerse al nombre.
- RF-697. EL SISTEMA edita la leyenda del archivo con la API de estado de texto vigente, sin la supresión de obsolescencia del archivo, conservando el borrado con retroceso.
- RF-698. EL SISTEMA conserva el comportamiento del bloque: abrir, sustituir, renombrar, cambiar color, descripción, duplicar, mover y borrar.
- RNF-369. Sin cadenas ni dependencias nuevas.
- RNF-370. La compilación del flavor independent y las pruebas puras quedan en verde; la agrupación con archivo lleva su caso JVM.
- RNF-371. Una invariante de fuentes falla si el bloque vuelve al borde primario o a la forma literal, o si la leyenda vuelve a `TextFieldValue`.

### Enmienda 061l — bloque marcador (2026-12-15)

- RF-699. CUANDO se muestra el bloque marcador en edición, EL SISTEMA lo pinta como superficie agrupada del tema, sin borde activo ni tarjetas anidadas, conservando el color elegido por el usuario en el fondo de la fila.
- RF-700. EL SISTEMA presenta el bloque como fila del lenguaje: contenedor de icono que solo se pinta cuando el bloque está activo, título como título, descripción y host como subtítulos, y acción de más con objetivo de 48 dp.
- RF-701. CUANDO el bloque marcador es consecutivo con otros bloques expresivos, EL SISTEMA lo agrupa con ellos y solo los extremos conservan las esquinas exteriores.
- RF-702. CUANDO se muestra el bloque marcador en lectura, EL SISTEMA lo pinta con la misma superficie agrupada y sus acciones como botones de 48 dp al final de la fila, sin superponerse al título.
- RF-703. EL SISTEMA edita la leyenda del marcador con la API de estado de texto vigente, sin la supresión de obsolescencia del archivo, conservando el borrado con retroceso.
- RF-704. EL SISTEMA conserva el comportamiento del bloque: abrir, convertir en mención, cambiar color, descripción, sustituir, refrescar, duplicar, mover y borrar.
- RNF-372. Sin cadenas ni dependencias nuevas.
- RNF-373. La compilación del flavor independent y las pruebas puras quedan en verde; la agrupación con marcador lleva su caso JVM.
- RNF-374. Una invariante de fuentes falla si el bloque vuelve al borde primario o a la forma literal, o si la leyenda vuelve a `TextFieldValue`.

## Casos límite

- Resumen vacío: la cabecera conserva la altura de fila y el indicador sigue siendo pulsable.
- Contenido vacío: al expandir no se pinta contenido, pero el bloque no salta de tamaño.
- Resumen o contenido muy largo: crece en líneas, sin recortar texto.
- Foco en el resumen mientras se expande: no se pierde.
- Fuente del sistema grande: sin alturas fijas que recorten.
- Bloque dentro de otro contenedor: conserva su forma exterior completa, no comparte grupo con otros bloques.

## Fuera de alcance

- Cambiar el modelo de datos, el parser, los atajos o el comportamiento de expandir o colapsar.
- Las exportaciones a PDF, HTML, Markdown y JSON.
- Otros bloques especiales en esta entrega; se sumarán a esta misma spec con el mismo patrón.

## Criterios de finalización

- El bloque desplegable se ve con el lenguaje de ajustes en edición y en lectura en un dispositivo.
- Ningún comportamiento del bloque cambió.
- La compilación independent y las pruebas puras están en verde.

## Dudas abiertas

- Ninguna: se aplica también en lectura y se incluye el objetivo de 48 dp (decidido por el usuario).
