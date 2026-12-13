# Spec 059 — Ajustes más expresivos

Estado: implementada y verificada en dispositivo (2026-12-12)

## Contexto y objetivo

La spec 058 dejó un lenguaje de ajustes coherente y accesible: una sola escala
tipográfica, una forma por rol, una insignia, un chevrón espejado y una selección que no
depende solo del color. El lenguaje ya es maduro, pero su expresividad sigue siendo
conservadora:

- La decisión de una o dos columnas usa un ancho fijo en vez de las clases de tamaño de
  ventana que la plataforma ya ofrece, y en ventana ancha el detalle se estira de borde a
  borde.
- El hub usa una barra de título mediana, sin el título grande colapsable que Material 3
  Expressive propone para las superficies de navegación.
- La selección en dos paneles cambia de color, pero no tiene un indicador propio ni una
  transición de contenido compartido entre la fila y el detalle.
- Las acciones hermanas (copiar/restaurar, buscar/instalar) siguen siendo botones sueltos,
  y la sincronización de Drive usa un progreso lineal no expresivo.
- La tipografía usa la escala normal del tema, sin sus variantes de énfasis.

El objetivo es subir la expresividad del lenguaje de ajustes sin convertirlo en un
escaparate: cada recurso expresivo debe mejorar jerarquía, reconocimiento o continuidad, y
la pantalla debe seguir siendo igual de rápida y comprensible.

## Usuarios

- Quien usa la app en teléfono, tablet o ventana de escritorio y espera que el diseño se
  adapte al espacio real, no a un umbral mágico.
- Quien navega entre categorías y necesita una señal de dónde está y de dónde viene.
- Quien usa la app con movimiento reducido, fuente grande o idioma de derecha a izquierda:
  la expresividad no puede costarle legibilidad ni control.
- El mantenedor que añade una acción o una pantalla y necesita el patrón expresivo ya
  decidido, no uno nuevo por pantalla.

## Historias de usuario

- HU-1. Como usuario, quiero que Ajustes aproveche el ancho de mi pantalla sin estirar el texto, para leer cómodo en tablet y escritorio.
- HU-2. Como usuario, quiero ver de dónde vengo y adónde voy al cambiar de categoría, para no perder el hilo de la navegación.
- HU-3. Como usuario, quiero que las acciones hermanas se lean como un grupo y no como botones sueltos, para saber que pertenecen a lo mismo.
- HU-4. Como usuario con movimiento reducido o fuente grande, quiero que la expresividad se adapte y no me quite legibilidad ni control.
- HU-5. Como mantenedor, quiero que lo expresivo viva en las piezas compartidas, para no repetirlo en cada pantalla.

## Definiciones

- **Clase de tamaño de ventana**: la clasificación que hace la plataforma del espacio
  disponible (compacta, media, expandida), en vez de un ancho en píxeles elegido a mano.
- **Transformación de contenedor**: la transición en la que el contenido de una fila se
  convierte visualmente en el contenido de la pantalla de destino y viceversa.
- **Grupo de botones**: varias acciones hermanas presentadas como un solo control
  conectado, con los extremos redondeados y las uniones sutiles.
- **Indicador de selección**: la marca visual propia de la categoría activa en dos
  paneles, además del color del contenedor.
- **Estilo de énfasis**: la variante tipográfica expresiva de un estilo de la escala del
  tema.
- **Movimiento reducido**: la preferencia del sistema que acorta o elimina animaciones.

## Requisitos funcionales

### Adaptatividad

- RF-596. CUANDO la ventana cambia de tamaño, EL SISTEMA decide entre una columna y lista-detalle según la clase de tamaño de ventana de la plataforma, no según un ancho fijo elegido a mano.
- RF-597. MIENTRAS la ventana está en la clase expandida, EL SISTEMA limita el ancho de lectura del contenido de detalle y lo centra, de modo que filas y textos no se estiren de borde a borde.
- RF-598. CUANDO se redimensiona entre modos, EL SISTEMA conserva la categoría seleccionada, la pila de navegación y el texto de búsqueda.

### Movimiento y continuidad

- RF-599. CUANDO se abre el hub de ajustes en una ventana compacta, EL SISTEMA muestra un título grande que se colapsa al desplazar la lista.
- RF-600. MIENTRAS una categoría está seleccionada en dos paneles, EL SISTEMA la marca con un indicador propio de selección además del color del contenedor.
- RF-601. CUANDO se abre una categoría desde la lista en dos paneles, EL SISTEMA anima el contenido del detalle con una transformación de entrada (escala y desplazamiento desde la dirección de la fila seleccionada) y un fundido, no solo con un fundido.
- RF-602. CUANDO el sistema pide movimiento reducido, EL SISTEMA sustituye la transformación de contenedor por un fundido y conserva la navegación y el foco.
- RF-603. MIENTRAS una transición de categoría está en curso, EL SISTEMA no bloquea la interacción: una nueva selección cancela la anterior y termina en el destino elegido.

### Componentes expresivos

- RF-604. CUANDO una pantalla de ajustes ofrece dos o más acciones hermanas de la misma importancia, EL SISTEMA las presenta como un grupo de botones conectado, no como botones sueltos.
- RF-605. MIENTRAS una sincronización o descarga está en curso, EL SISTEMA muestra el progreso con el indicador ondulado expresivo.
- RF-606. MIENTRAS una operación de IA prepara el modelo, EL SISTEMA muestra el indicador de carga expresivo.

### Tipografía expresiva

- RF-607. EL SISTEMA usa los estilos tipográficos de énfasis en las cabeceras de sección y en el título de la categoría seleccionada, en lugar de los estilos normales.
- RF-608. EL SISTEMA aplica el mismo estilo de título al detalle en móvil y en dos paneles; el énfasis no cambia la jerarquía entre modos.

### Personalidad

- RF-609. MIENTRAS una categoría está seleccionada, EL SISTEMA marca su icono con un contenedor tonal propio, además del color de la fila.
- RF-610. EL SISTEMA conserva el comportamiento de cada ajuste, sus datos, textos, callbacks, orden y navegación; el cambio es visual y de movimiento.

## Requisitos no funcionales

- RNF-315. Sin dependencias nuevas: las utilidades adaptativas y expresivas ya están en el proyecto.
- RNF-316. Las APIs expresivas y adaptativas se usan con la anotación de opt-in que exija la versión resuelta, y lo experimental se aísla para poder retirarlo sin tocar las pantallas.
- RNF-317. La decisión de modo de ventana y la dirección de la transición son funciones puras con prueba JVM, sin `android`.
- RNF-318. Una prueba de invariantes de fuentes falla si el hub vuelve a un ancho fijo, si las acciones hermanas vuelven a botones sueltos donde la spec pide grupo o si el interruptor pierde su único nodo accesible.
- RNF-319. Sin cambios de datos, navegación ni comportamiento; las pruebas existentes de navegación de ajustes y de la copia siguen en verde.
- RNF-320. Las animaciones respetan la escala de animación del sistema y no bloquean la interacción.
- RNF-321. Todo texto nuevo o repintado cumple 4.5:1 de contraste y todo icono o estado no textual 3:1, en tema claro y oscuro.
- RNF-322. En idiomas de derecha a izquierda y con fuente del sistema al 200 %, los grupos de botones y los indicadores no se recortan ni se salen de la pantalla.
- RNF-323. La compilación del flavor independent, la del flavor full y las pruebas puras dirigidas quedan en verde; la suite completa con capturas sigue siendo de CI x86_64.
- RNF-324. Toda cadena nueva existe en los 9 locales.
- RNF-325. Al terminar la transformación compartida, el detalle conserva su estado (scroll y foco) y no queda ningún hueco ni superposición.

## Casos límite

- Ventana justo en el límite entre clases de tamaño: no parpadea ni se muestran dos paneles a la vez.
- Redimensionar durante una animación: se cancela y se conserva la selección.
- Rotación con una búsqueda escrita: el texto se conserva.
- Fuente al 200 % con un grupo de botones: el grupo se apila o se desplaza, no se recorta.
- Movimiento reducido: sin transformación, con fundido.
- Tema claro y oscuro: el grupo de botones y el indicador conservan contraste.
- Idioma de derecha a izquierda: el grupo y el indicador se espejan.
- Categoría sin contenido: se conserva el estado vacío de la spec 058.
- Transformación interrumpida por atrás: vuelve sin dejar hueco ni contenido duplicado.
- Hojas y diálogos: sin cambios de comportamiento.

## Fuera de alcance

- Cambiar el comportamiento, los datos o las opciones de cada ajuste.
- Añadir o quitar categorías, filas, iconos o funciones.
- Un tercer panel: Ajustes es lista-detalle y no lo necesita.
- Rediseñar el tema global o la paleta más allá de usar sus tokens.
- Sustituir el buscador redondeado por el componente de búsqueda de Material 3.
- Migrar los campos de texto legacy a la API nueva de Compose.
- Las previews de Compose, salvo que sigan compilando.
- Pruebas instrumentadas o capturas nuevas.

## Criterios de finalización

- La ventana decide el modo por clase de tamaño, y en expandida el detalle se lee con ancho limitado y centrado.
- El hub compacto muestra el título grande colapsable, y la categoría seleccionada tiene indicador propio.
- La transformación lista-detalle se ve en dos paneles, se cancela al cambiar de selección y se convierte en fundido con movimiento reducido.
- Las acciones hermanas de copia y actualización se ven como grupos de botones, y la sincronización usa el progreso ondulado.
- Las cabeceras y el título seleccionado usan los estilos de énfasis.
- Las pruebas puras y las compilaciones independent y full están en verde.
- El usuario verifica visualmente en dispositivo con tema claro y oscuro, fuente normal y grande.
- `MEMORY.md` queda actualizado.

## Dudas abiertas

- Ninguna. Se decide: grupo de botones en copia y actualización; transformación de contenedor solo entre la fila del hub y su detalle; título grande solo en el hub compacto; el panel izquierdo de dos paneles conserva su barra media para no robar altura a la lista.
