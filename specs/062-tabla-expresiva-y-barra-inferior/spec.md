# Spec 062 — Tabla expresiva con TextFieldState y barra inferior conectada

Estado: implementada y verificada en dispositivo (2026-12-13)

## Contexto y objetivo

La tabla es el bloque editable más complejo de la app: conserva la API de texto anterior en sus
celdas, una tarjeta propia y una barra flotante que solo aparece al pasar el ratón o al enfocar,
reservando 44 dp arriba. El resto de la app ya habla el lenguaje de ajustes y el bloque desplegable
ya usa el estado de texto vigente.

El objetivo es que la tabla comparta el lenguaje visual de ajustes, use el estado de texto vigente
en sus celdas y sustituya la barra flotante superior por un grupo de botones conectado en la parte
inferior de la tarjeta, siempre visible y ocupando todo el ancho, sin cambiar lo que la tabla hace.

## Usuarios

- Quien escribe notas con tablas y espera la misma superficie y tipografía que el resto de bloques.
- Quien usa la tabla con el teclado o el ratón y necesita las acciones de la tabla siempre a mano.
- El mantenedor que añade una acción a la tabla y debe tener un único sitio donde colocarla.

## Historias de usuario

- HU-1. Como usuario, quiero que la tabla se vea como el resto de bloques expresivos para no percibir saltos de estilo.
- HU-2. Como usuario, quiero que las acciones de la tabla estén siempre visibles abajo y ocupen todo el ancho, para alcanzarlas con una mano.
- HU-3. Como mantenedor, quiero que las celdas usen el estado de texto vigente, para poder migrar el resto de bloques con el mismo patrón.

## Definiciones

- **Tabla**: el bloque `TABLE` con cabecera, filas, columnas y celdas editables.
- **Grupo inferior conectado**: grupo de botones del lenguaje Material3 Expresivo alineado al borde inferior de la tarjeta, con sus elementos unidos y ocupando el ancho completo.
- **Celda**: cada campo editable de la tabla, con su propio estado de texto.

## Requisitos funcionales

- RF-643. CUANDO se muestra la tabla, EL SISTEMA la pinta como superficie agrupada del tema, sin borde y conservando el color propio si el usuario lo eligió.
- RF-644. EL SISTEMA pinta la cabecera de la tabla con la superficie alta del tema y el texto de cabecera en negrita.
- RF-645. EL SISTEMA usa el estado de texto vigente en las celdas editables, sin la supresión de avisos de API obsoleta en ese archivo.
- RF-646. EL SISTEMA conserva en cada celda el foco, la selección, la navegación entre celdas y el rango del cursor al recargar el contenido.
- RF-647. EL SISTEMA sustituye la barra flotante superior por un grupo de botones conectado en la parte inferior de la tarjeta, siempre visible y a todo el ancho.
- RF-648. EL SISTEMA mantiene en el grupo el tirador de la tabla y la acción de más opciones, que abre la hoja de opciones existente.
- RF-649. EL SISTEMA conserva los tiradores de fila y columna, el redimensionado, la selección de celdas y el resto de gestos de la tabla.
- RF-650. EL SISTEMA conserva el comportamiento de la tabla: mismos datos, callbacks, textos, orden de acciones y hoja de opciones.
- RF-651. CUANDO la tabla es consecutiva con otros bloques expresivos, EL SISTEMA la agrupa con ellos y solo los extremos del grupo conservan las esquinas exteriores.
- RF-652. EL SISTEMA permite deshacer y rehacer en las celdas con los atajos de teclado físico y desde la barra flotante del editor.

## Requisitos no funcionales

- RNF-342. Sin cadenas ni dependencias nuevas.
- RNF-343. Sin colores literales nuevos: los estados salen de los roles del tema.
- RNF-344. La compilación del flavor independent y las pruebas puras quedan en verde.
- RNF-345. La invariante de fuentes vigila que la tabla use el estado de texto vigente y el grupo inferior, y que no vuelva a la barra flotante superior.
- RNF-346. El deshacer de la celda se apoya en el estado de texto vigente, sin cadenas nuevas.

## Casos límite

- Tabla con una sola fila o columna: el grupo inferior sigue ocupando el ancho y los tiradores no se descolocan.
- Celda vacía: el cursor y el foco se conservan.
- Recarga externa (deshacer, restaurar) mientras la celda tiene foco: la selección se acota al nuevo texto, no se teletransporta.
- Tabla ancha con scroll horizontal: el grupo inferior no se desplaza con el contenido.
- Fuente del sistema grande: las celdas crecen en alto y la cabecera no se recorta.
- Color de tabla propio: el contenedor lo respeta; la cabecera sigue usando el rol del tema.

## Fuera de alcance

- Cambiar el modelo de datos de la tabla o su serialización.
- Las exportaciones a PDF, HTML, Markdown y JSON.
- Rediseñar la hoja de opciones de la tabla más allá de lo ya hecho.

## Criterios de finalización

- La tabla se ve con el lenguaje de ajustes y el grupo inferior siempre visible en el dispositivo.
- Las celdas usan el estado de texto vigente sin cambios de comportamiento.
- Compilación independent y pruebas puras en verde.

## Dudas abiertas

- Ninguna: el grupo va dentro de la tarjeta, su menú queda vacío y la cabecera usa `surfaceContainerHigh` (decidido por el usuario).

### Enmienda 062a — la cabecera pierde la negrita (2026-12-17)

- RF-644 queda revisado: la cabecera se distingue por su superficie alta, **no** por negrita.
  La negrita de cabecera se sumaba al estilo base e impedía que un tramo enriquecido de la celda
  pudiera pintarse sin negrita (spec 066, RF-736).
