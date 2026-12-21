# Spec 079 — Prefijo de lista alineado arriba

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

En los bloques de viñeta, lista numerada y tarea, el prefijo (`•`, `N.` y la casilla) se
alinea verticalmente al centro del bloque. Con una sola línea no se nota, pero en cuanto el
texto ocupa dos o más líneas el prefijo queda flotando a media altura, separado de la línea
a la que pertenece.

El objetivo es que el prefijo quede en la primera línea: arriba del bloque.

## Usuarios

- Quien escribe listas de varios renglones en el editor.

## Historias de usuario

- HU-1. Como autor de una viñeta larga, quiero que el `•` siga en la primera línea para saber
  dónde empieza el elemento.
- HU-2. Como autor de una tarea de varios renglones, quiero que la casilla quede arriba, a la
  altura del primer renglón que se puede marcar.

## Requisitos funcionales

- RF-856. CUANDO un bloque de viñeta o de lista numerada tiene más de una línea, EL SISTEMA
  alinea el prefijo con la primera línea en vez de centrarlo en la altura del bloque.
- RF-857. CUANDO un elemento de tarea tiene más de una línea, EL SISTEMA alinea la casilla con
  la primera línea.
- RF-858. EL SISTEMA aplica la misma alineación en el campo editable, en el bloque de solo
  lectura y en la checklist de la vista de solo lectura de la nota.
- RF-859. CUANDO el bloque tiene una sola línea, EL SISTEMA lo deja como está: no hay altura
  sobrante que repartir.
- RF-860. EL SISTEMA mantiene centrados los iconos de cita y de llamada: no son prefijos de
  lista.

## Requisitos no funcionales

- RNF-427. Sin dependencias nuevas; la compilación del flavor independent queda en verde.

## Casos límite

- Con escala de fuente grande la casilla mide 24 dp fijos y puede quedar algo alta respecto
  a la primera línea; se acepta como límite conocido.
- Una tarea marcada (texto tachado) se alinea igual que una sin marcar.

## Fuera de alcance

- Los iconos de cita y llamada.
- La exportación a PDF y cualquier superficie que no sea Compose.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `EditorInvariantsTest` sigue en verde.
- Revisión en dispositivo de los tres tipos con texto de dos o más líneas.

## Dudas abiertas

Ninguna: el alcance (todo, incluidas las superficies de solo lectura) se decidió con el
usuario.
