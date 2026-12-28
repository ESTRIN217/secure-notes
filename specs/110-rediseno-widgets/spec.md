# Spec 110 — Rediseño visual de widgets
Estado: implementada

## Contexto y objetivo

Los tres widgets de Secure Notes se perciben visualmente apretados: las tarjetas de la lista parecen una sola superficie, las acciones rápidas forman una tira casi continua y el contenido largo de una nota individual puede competir con el control flotante. El objetivo es mejorar separación, jerarquía y legibilidad en los tres widgets sin cambiar qué datos muestran ni qué acciones ejecutan.

## Usuarios

Personas que consultan o abren notas desde la pantalla de inicio del dispositivo.

## Historias de usuario

- HU-1. Como persona que consulta la lista desde el widget, quiero distinguir cada nota de un vistazo para poder elegirla sin confundir tarjetas contiguas.
- HU-2. Como persona que abre una nota individual, quiero leer y desplazar su contenido sin que el control de apertura lo tape.
- HU-3. Como persona que usa el widget de acciones rápidas, quiero reconocer cada acción como una opción independiente y poder pulsarla con comodidad.

## Requisitos funcionales

- RF-1: CUANDO el widget de lista muestra más de una nota, EL SISTEMA separa visualmente las tarjetas con una franja visible del fondo de al menos 8 dp entre sus superficies, en los tamaños admitidos y al redimensionar el widget.
- RF-2: EL SISTEMA conserva para cada tarjeta el título, el resumen y la fecha que ya muestra, así como la acción que abre esa nota.
- RF-3: MIENTRAS se muestra una nota individual, EL SISTEMA mantiene distinguible el título y permite recorrer el contenido largo; el botón de apertura no oculta texto que se está leyendo.
- RF-4: CUANDO se muestran varias acciones rápidas, EL SISTEMA las presenta como opciones visualmente separadas, con al menos 8 dp de fondo visible entre superficies adyacentes cuando el tamaño disponible lo permita.
- RF-5: CUANDO cambia el tamaño del widget de acciones rápidas, EL SISTEMA adapta la composición al espacio disponible y conserva las acciones actuales; en el formato compacto se mantiene la acción de nueva nota.
- RF-6: EL SISTEMA mantiene las acciones táctiles y sus descripciones accesibles. Ninguna acción tendrá un área menor de 48 × 48 dp cuando el tamaño y la composición visibles lo permitan.
- RF-7: CUANDO la lista o la nota individual no tiene contenido disponible, está bloqueada o está vacía, EL SISTEMA conserva los estados informativos existentes y los presenta sin solapamientos.

## Requisitos no funcionales

- RNF-1: El rediseño usa los colores semánticos y el tema ya disponibles para los widgets; no introduce colores fijos que rompan los temas existentes.
- RNF-2: No se añaden dependencias ni se reemplaza la tecnología actual de widgets.
- RNF-3: Los textos siguen localizados mediante los recursos existentes.

## Casos límite

- La lista contiene una sola nota: no se exige espacio entre tarjetas.
- El widget se encuentra en su tamaño mínimo o se redimensiona a un formato estrecho o bajo: la composición no debe unir visualmente las superficies ni perder las acciones disponibles para ese formato.
- El título, el resumen o el contenido de una nota es largo: se conserva el recorte o desplazamiento previsto sin tapar controles ni cambiar el destino de las acciones.
- El widget está bloqueado o no hay notas disponibles: el mensaje de estado sigue legible.

## Fuera de alcance

- Cambiar los datos, orden o reglas de privacidad de las notas mostradas.
- Cambiar destinos de acciones, añadir acciones o modificar los flujos de creación y edición.
- Rediseñar pantallas dentro de la aplicación, atajos del launcher o notificaciones.
- Cambiar los temas globales o sustituir Glance.

## Criterios de finalización

- Los tres widgets se revisan en tamaño mínimo, tamaño inicial y al menos un tamaño redimensionado representativo.
- En el widget de lista y el de acciones rápidas se observa el espacio mínimo especificado entre superficies, no solo en el código del modificador.
- El contenido desplazable de una nota individual se puede leer sin que el botón flotante tape la zona visible.
- Se comprueban estados vacío y bloqueado, etiquetas y acciones táctiles existentes, y al menos un tema claro y uno oscuro.
- Compila la variante Android afectada y pasan las pruebas dirigidas disponibles; la verificación visual en host se registra por separado de la compilación.

## Dudas abiertas

- Ninguna para el alcance acordado. Los detalles de disposición se decidirán en el plan, respetando estos criterios.
