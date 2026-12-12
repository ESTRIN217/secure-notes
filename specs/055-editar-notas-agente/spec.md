# Spec 055 — Herramienta del agente para editar notas

Fecha: 2026-12-12
Estado: implementada (pendiente de verificación en dispositivo)
RF-535…RF-545 · RNF-281…RNF-287 · HU-1 · HU-2 · HU-3

## Contexto y objetivo

El agente de IA ya puede buscar notas, leerlas y crear notas nuevas, pero no puede
cambiarlas: para corregir un título o añadir un párrafo existe únicamente el editor.
Crear sin poder editar obliga a duplicar la nota y deja la original intacta.

Objetivo: que el agente pueda editar **una** nota existente —título y contenido—
pidiendo aprobación antes de escribir, sin tocar el resto de sus datos y sin poder
romper una nota cifrada.

## Usuarios

Personas que piden al asistente «cambia el título de la nota de compras» o «añade a
la nota de bienvenida un resumen».

## Historias de usuario

- **HU-1.** Como usuario, quiero pedir al agente que cambie el título o el contenido
  de una nota existente sin crear una copia.
- **HU-2.** Como usuario, quiero ver qué nota y qué cambios voy a aprobar antes de
  que se escriban.
- **HU-3.** Como usuario, quiero que añadir contenido conserve lo que ya había
  (imágenes, dibujos, tablas) en vez de perderlo.

## Definiciones

- **Referencia de nota**: id numérico o título exacto/parcial, la misma aceptada por
  `get_note`.
- **Reemplazar**: el contenido nuevo sustituye todo el cuerpo de la nota.
- **Añadir** (`append`): el contenido nuevo se suma al final, conservando los
  bloques existentes.
- **Cambio efectivo**: título distinto o contenido distinto; un valor vacío o en
  blanco no es un cambio.

## Requisitos funcionales

- **RF-535**: EL SISTEMA registra la herramienta `edit_note` para el agente y la
  anuncia junto con las de búsqueda y lectura cuando la petición pide editar.
- **RF-536**: CUANDO el agente invoca `edit_note` con una referencia, EL SISTEMA
  localiza la nota igual que `get_note` (id o título) y solo entre notas no borradas.
- **RF-537**: SI no llega ninguna referencia o la nota no existe, ENTONCES EL SISTEMA
  devuelve un error legible y no escribe nada.
- **RF-538**: EL SISTEMA acepta `title` y/o `content`; SI ambos faltan, vienen vacíos
  o no producen ningún cambio efectivo, ENTONCES lo informa y no escribe.
- **RF-539**: EL SISTEMA modifica solo título y contenido de la nota: conserva
  etiquetas, favorito, pin, archivo, color, fondo, categoría y estado de papelera,
  y actualiza la fecha de modificación.
- **RF-540**: SI la nota está cifrada y no hay sesión desbloqueada, ENTONCES EL
  SISTEMA no la edita y lo dice. Con contraseña, la descifra para trabajar y la
  vuelve a cifrar con el mismo `salt`/`iv` (los genera si faltan).
- **RF-541**: CUANDO el contenido se reemplaza, EL SISTEMA convierte el Markdown a
  bloques con la misma conversión que usa la importación de notas.
- **RF-542**: CUANDO el contenido se añade, EL SISTEMA conserva los bloques
  existentes y suma los nuevos al final, sin perder imágenes, dibujos ni tablas.
- **RF-543**: EL SISTEMA pide confirmación siempre antes de aplicar una edición; el
  resumen muestra la nota afectada y los campos que cambian, y el diálogo usa un
  título propio de edición.
- **RF-544**: Después de escribir, EL SISTEMA devuelve al agente una observación con
  el id de la nota y los campos cambiados, sin volcar el contenido completo.
- **RF-545**: EL SISTEMA no cambia el comportamiento de las demás herramientas ni
  permite editar notas en la papelera.

## Requisitos no funcionales

- **RNF-281**: Cero dependencias nuevas.
- **RNF-282**: La decisión de contenido resultante (reemplazar o añadir) es una
  función pura, sin `Context`, `android` ni `androidx` de Compose, y se prueba con
  tests JVM normales.
- **RNF-283**: El título del diálogo de edición existe en los 9 locales.
- **RNF-284**: Funciones de ≤20 líneas con guard clauses; el manejador de la
  herramienta delega en piezas pequeñas.
- **RNF-285**: El título y el contenido de la nota no se escriben en logs; solo el
  id y el resultado.
- **RNF-286**: Los invariantes que cuentan herramientas registradas se actualizan
  al nuevo total; una herramienta nueva sin registrar no pasa las pruebas.
- **RNF-287**: La confirmación es la existente del bucle agente, no un mecanismo
  nuevo.

## Casos límite

- `note_id` numérico o título parcial: mismo comportamiento que `get_note`.
- Título repetido: se edita la primera coincidencia, como al leer.
- `title` solo: el contenido no se toca.
- `content` solo: el título no se toca.
- `title` vacío: se ignora, nunca borra el título.
- `append = true` sin `content`: no hay cambio.
- Nota con contenido legacy (HTML/Markdown antiguo) al añadir: se migra a bloques
  conservando lo que se pueda representar.
- Nota cifrada con contraseña incorrecta: el descifrado falla y se informa sin
  escribir.
- Nota en la papelera: no se edita.

## Fuera de alcance

- Etiquetas, favorito, pin, archivo, color, fondo, categoría o papelera desde el
  agente.
- Borrar notas.
- Editar varias notas en una misma invocación.
- Resolver la carrera con el editor abierto: si el editor guarda después, su
  versión gana.
- Refrescar el widget de inicio desde el flujo del agente.

## Criterios de finalización

- El agente edita una nota por id y por título, con confirmación previa.
- Añadir conserva los bloques existentes; reemplazar convierte el Markdown.
- Una nota cifrada no se edita sin sesión desbloqueada y se re-cifra correctamente.
- Las piezas puras nuevas están en verde con `./gradlew :app:testIndependentDebugUnitTest`.
- Los 9 locales tienen el título nuevo y los invariantes de registro cuentan seis.

## Dudas abiertas

Ninguna.
