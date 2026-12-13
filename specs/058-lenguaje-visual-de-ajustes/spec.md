# Spec 058 — Lenguaje visual de las pantallas de ajustes

Estado: implementada y verificada en dispositivo (2026-12-12)

## Contexto y objetivo

Las hojas de la app ya hablan el lenguaje de ajustes (specs 048 y 053): filas de superficie
agrupadas, forma compartida en los extremos del grupo, 2 dp entre filas, sin bordes ni divisores,
icono de 22 dp y estados de selección, interruptor y peligro. Las propias pantallas de ajustes,
en cambio, mezclan hoy varios lenguajes a la vez:

- Tamaños de fuente fijados a mano (13.5 sp en las cabeceras de sección, 15.5 sp en el título de
  categoría, 12.5 sp en el subtítulo, 24 sp en el título del panel de detalle) frente a pantallas
  que sí usan los estilos del tema.
- Tres niveles de contenedor para el mismo rol de fila (`surfaceContainerLow`,
  `surfaceContainer` y `surfaceContainerHigh`) y dos estilos de insignia.
- Dos chevrones distintos para la misma acción de avance, uno de ellos sin espejar en idiomas
  de derecha a izquierda.
- Una selección que solo cambia de color, con un color compuesto por transparencia y sin
  exponerse como seleccionada a la accesibilidad.
- Una fila de interruptor con dos nodos interactivos (la fila y el propio interruptor).
- Un buscador cuyas cabeceras de resultados no nombran lo que agrupan y cuyo estado vacío no
  ofrece ninguna acción.

El objetivo es que todo lo alcanzable desde Ajustes use un único lenguaje visual y accesible,
coherente con Material 3 Expressive y con el lenguaje que las hojas ya usan, sin cambiar lo que
cada ajuste hace.

## Usuarios

- Quien configura la app en teléfono, tablet o ventana grande y espera la misma jerarquía,
  la misma forma de fila y el mismo comportamiento en cualquier pantalla de ajustes.
- Quien usa la app con lector de pantalla, fuente del sistema grande o idioma de derecha a
  izquierda: necesita controles anunciados una sola vez, texto que no se recorte por alturas
  fijas y estados que no dependan solo del color.
- El mantenedor que añade un ajuste y debe tener un único patrón que copiar para tipografía,
  fila, insignia, forma y estado.

## Historias de usuario

- HU-1. Como usuario, quiero que el hub, las subpantallas, las hojas y los diálogos de ajustes se vean como un mismo producto, para no percibir saltos de estilo al navegar entre ellos.
- HU-2. Como usuario con lector de pantalla, quiero que cada interruptor y cada opción se anuncie una sola vez y con su estado, para saber qué cambiar sin recorrer controles duplicados.
- HU-3. Como usuario con fuente grande o idioma de derecha a izquierda, quiero que las filas crezcan y los iconos se espejen, para poder leer y usar todos los ajustes.
- HU-4. Como mantenedor, quiero una sola escala tipográfica, una sola insignia, un solo chevrón y una sola forma por rol, para añadir ajustes sin inventar un estilo nuevo.

## Definiciones

- **Lenguaje de ajustes**: filas de superficie agrupadas con forma compartida (exterior
  redondeada, unión sutil), separadas 2 dp, sin bordes ni divisores; título y subtítulo
  tipográficos del tema; icono de 22 dp; estados de selección, interruptor, peligro y
  deshabilitado; cabecera de sección compartida; insignia compacta.
- **Pantalla de ajustes**: cualquiera de las superficies alcanzables desde Ajustes: el hub, el
  panel de detalle, las subpantallas (apariencia, idioma, herramientas, privacidad y seguridad,
  copia y restauración, almacenamiento, IA, información legal, licencias, actualizaciones y
  acerca de), las hojas (tema, idioma, backend, changelog) y los diálogos (selector de tema,
  selector de modo oscuro, permiso de superposición y confirmaciones).
- **Fila de interruptor**: fila que cambia un valor binario.
- **Fila de acción**: fila que abre otra pantalla o lanza una acción.
- **Fila de selección**: fila de una lista de opciones exclusivas (tema, idioma, backend) que
  marca la opción activa.
- **Insignia**: etiqueta compacta para un valor corto (versión, plataforma, arquitectura,
  categoría).
- **Panel de detalle**: el lado derecho del hub cuando hay ancho para dos paneles.
- **Rol de superficie**: el significado de una superficie (panel, grupo, unión, insignia, hoja o
  diálogo), independiente de la pantalla que la pinta.

## Requisitos funcionales

### Tipografía y jerarquía

- RF-572. EL SISTEMA compone todo texto visible de las pantallas de ajustes con los estilos tipográficos del tema, sin tamaños de fuente fijados a mano.
- RF-573. CUANDO una pantalla de ajustes agrupa filas bajo un título, EL SISTEMA usa la cabecera de sección compartida con el estilo de etiqueta del tema.
- RF-574. EL SISTEMA usa un mismo estilo de título y uno de subtítulo en todas las filas de ajustes, y recorta con elipsis cuando el texto no cabe.

### Filas y agrupación

- RF-575. EL SISTEMA elige la fila compartida por la función del ajuste: fila de interruptor para los que cambian un valor, fila de acción para los que abren o lanzan algo, y tarjeta agrupada para el contenido especial.
- RF-576. CUANDO varias filas consecutivas forman un grupo, EL SISTEMA les aplica la forma agrupada compartida y 2 dp entre ellas, sin divisores.
- RF-577. CUANDO se muestra una lista de opciones exclusivas, EL SISTEMA usa una única fila de selección con icono, título, subtítulo opcional y marca de la opción activa.

### Accesibilidad

- RF-578. MIENTRAS una fila de interruptor está visible, EL SISTEMA la expone como un único control accesible con rol de interruptor y estado marcado o no marcado.
- RF-579. MIENTRAS una opción exclusiva está seleccionada, EL SISTEMA la expone como seleccionada a la accesibilidad y la distingue por color y por énfasis tipográfico, no solo por color.
- RF-580. EL SISTEMA mantiene un objetivo de pulsación mínimo de 48 dp en cada fila, icono o acción interactiva de ajustes.
- RF-581. MIENTRAS el tamaño de fuente del sistema crece, EL SISTEMA deja crecer las filas en alto y conserva el texto legible sin alturas fijas que lo recorten.

### Búsqueda

- RF-582. MIENTRAS el buscador del hub está vacío, EL SISTEMA lo expone como campo de búsqueda con una sola etiqueta accesible y no anuncia el mismo texto dos veces.
- RF-583. CUANDO la búsqueda devuelve categorías, EL SISTEMA las agrupa bajo una cabecera que nombra categorías encontradas.
- RF-584. CUANDO la búsqueda devuelve opciones internas, EL SISTEMA las agrupa bajo una cabecera que nombra opciones encontradas.
- RF-585. SI la búsqueda no devuelve resultados, ENTONCES EL SISTEMA muestra el estado vacío con una acción para limpiar la búsqueda.
- RF-586. CUANDO cambia el idioma de la app, EL SISTEMA vuelve a calcular los resultados de la búsqueda en el idioma nuevo.

### Formas, iconos y color

- RF-587. EL SISTEMA usa una sola forma por rol de superficie (panel, grupo, unión, insignia, hoja y diálogo) en todas las pantallas de ajustes, y esas formas salen de constantes compartidas.
- RF-588. EL SISTEMA usa un único icono de avance, reflejado automáticamente en idiomas de derecha a izquierda.
- RF-589. EL SISTEMA usa una única insignia para valores compactos, con el mismo color, forma y tipografía en todas las pantallas.
- RF-590. EL SISTEMA toma los colores de estado del tema, sin construir colores nuevos aplicando transparencia a un token.

### Movimiento y adaptatividad

- RF-591. CUANDO se cambia de categoría en el panel de detalle de dos paneles, EL SISTEMA anima la transición con un eje compartido horizontal coherente con la dirección de la navegación en móvil.
- RF-592. EL SISTEMA pinta el título del detalle con el mismo estilo tipográfico en móvil y en dos paneles, y conserva el control de vuelta o cierre que corresponde a cada uno.
- RF-593. SI una categoría de ajustes no tiene contenido, ENTONCES EL SISTEMA muestra un estado vacío explicativo o vuelve al hub, nunca un panel en blanco.
- RF-594. EL SISTEMA pinta los estados de carga, vacío y error con el mismo lenguaje visual en todas las pantallas de ajustes.

### Conservación

- RF-595. EL SISTEMA conserva el comportamiento de cada ajuste: mismos datos, ajustes, etiquetas propias, callbacks, diálogos, orden de categorías, persistencia del texto de búsqueda y navegación que antes del cambio.

## Requisitos no funcionales

- RNF-303. Sin dependencias nuevas.
- RNF-304. Ningún color literal en las pantallas de ajustes: todos salen del tema.
- RNF-305. Una prueba de invariantes de fuentes falla si las pantallas de ajustes reintroducen tamaños de fuente en sp, colores literales, chevrones no espejados o los componentes retirados.
- RNF-306. Una prueba de invariantes de fuentes falla si una fila de interruptor vuelve a tener dos nodos interactivos.
- RNF-307. Las formas y radios del lenguaje de ajustes viven en constantes compartidas y una prueba pura cubre sus casos (grupo de uno, extremos, unión y fila impar).
- RNF-308. Toda cadena nueva o cambiada existe en los 9 locales; ningún texto visible es un literal en `Text(` o `contentDescription`.
- RNF-309. La compilación del flavor independent y las pruebas puras dirigidas quedan en verde; la suite completa con capturas sigue siendo de CI x86_64.
- RNF-310. Todo texto cumple 4.5:1 de contraste y todo icono o estado no textual 3:1, en tema claro y oscuro.
- RNF-311. Los paddings usan inicio y fin, y los iconos direccionales se espejan en idiomas de derecha a izquierda.
- RNF-312. Sin cambios de datos, navegación ni comportamiento; las pruebas existentes de navegación de ajustes y de la copia siguen en verde.
- RNF-313. Las animaciones respetan la escala de animación del sistema (movimiento reducido).
- RNF-314. Los consumidores ya migrados en las specs 048 y 053 siguen compilando: si un componente compartido cambia de API, se actualizan en la misma entrega.

## Casos límite

- Grupo de una sola fila: conserva las cuatro esquinas exteriores.
- Última fila de un grupo impar: conserva sus esquinas exteriores.
- Texto largo: título a una línea y subtítulo a dos, con elipsis.
- Fuente del sistema al 200 %: la fila crece en alto y el buscador no recorta el texto escrito.
- Tema claro y oscuro: selección, insignia y deshabilitado conservan contraste.
- Idioma de derecha a izquierda: el chevrón de avance apunta al lado correcto y los paddings no se cruzan.
- Ventana estrecha con búsqueda activa: una columna y el texto escrito se conserva.
- Cambio de idioma con una búsqueda escrita: los resultados aparecen en el idioma nuevo.
- Categoría sin contenido: estado vacío o vuelta al hub.
- Opción deshabilitada: atenuada, sin respuesta y anunciada como deshabilitada.
- Insignia con un valor muy largo: elipsis, sin desbordar la fila.
- Redimensionar entre uno y dos paneles: se conservan la selección y la pila de navegación.
- Hoja o diálogo con el teclado abierto: el contenido sigue desplazándose.
- Interruptor encendido y apagado: se anuncia una sola vez en cada estado.

## Fuera de alcance

- Cambiar el comportamiento, los datos o las opciones de cada ajuste.
- Añadir o quitar categorías, filas, iconos o funciones.
- Rediseñar el tema global o la paleta más allá de usar sus tokens.
- Sustituir el buscador redondeado por el componente de búsqueda de Material 3.
- Migrar los campos de texto legacy a la API nueva de Compose.
- Las previews de Compose, salvo que sigan compilando.
- Pruebas instrumentadas o capturas nuevas.

## Criterios de finalización

- Ninguna pantalla, hoja o diálogo de ajustes usa tamaños de fuente a mano, colores literales, chevrones no espejados, dos insignias distintas ni dos nodos interactivos por interruptor.
- La misma pantalla de detalle se ve con la misma jerarquía tipográfica en móvil y en dos paneles.
- Las invariantes y las pruebas puras dirigidas están en verde, y `compileIndependentDebugKotlin` también.
- El usuario verifica visualmente en dispositivo con tema claro y oscuro, fuente normal y grande.
- `MEMORY.md` queda actualizado.

## Dudas abiertas

- Ninguna. Resueltas el 2026-12-12: se crean las tres cadenas nuevas en los 9 locales
  (`settings_search_categories`, `settings_search_options` y `settings_search_clear`); la
  selección se distingue con el contenedor de selección, el título en negrita y la semántica de
  seleccionado, sin icono nuevo; y el panel de detalle conserva 28 dp como rol «panel» dentro de
  la escala de formas.
