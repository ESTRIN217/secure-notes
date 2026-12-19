# Spec 071 — La selección del IME llega ordenada

Estado: implementada y verificada en dispositivo (2026-12-19)

## Contexto y objetivo

Un IME puede informar la selección con el cursor antes que el ancla: al seleccionar hacia atrás con
las flechas de GBoard, `TextRange.start` puede ser mayor que `TextRange.end`. El editor guarda ese
rango tal cual en `activeSelection`. La barra de formato lo acota y algo aplica, pero todo lo que
hace `substring(first, last)` con él lee vacío: el adjunto «Selección» del asistente sale sin texto,
y la acción rápida de IA puede llegar a un `substring` con índices invertidos.

El objetivo es que lo que sale del campo hacia el editor sea siempre un rango ordenado, sin
cambiar la dirección que el campo usa por dentro para moverse.

## Usuarios

- Quien selecciona texto con las flechas del teclado y lo manda al asistente o a la barra.
- Quien usa un IME que informa selecciones invertidas.

## Historias de usuario

- HU-1. Como autor, quiero que la selección que hago hacia atrás con el teclado llegue entera al asistente.
- HU-2. Como autor, quiero que la barra de formato aplique el formato a toda la selección, no a un extremo.

## Requisitos funcionales

- RF-769. CUANDO el campo informa una selección invertida, EL SISTEMA la entrega al editor como su rango ordenado equivalente.
- RF-770. EL SISTEMA no sustituye una selección activa por su colapso cuando el colapso ocurre al perder el foco para usar la barra.
- RF-771. CUANDO se abre el asistente con una selección activa, EL SISTEMA adjunta exactamente ese texto.

## Requisitos no funcionales

- RNF-407. La ordenación del rango es una función pura con pruebas en JVM.
- RNF-408. El campo conserva internamente la dirección de la selección para su navegación.

## Casos límite

- Rango ya ordenado: no cambia.
- Rango colapsado: sigue colapsado.
- Extremos iguales: no se inventa una selección.
- Selección que se colapsa sin perder el foco (toque o flecha sin shift): se reenvía como hoy.
- Selección que se colapsa al perder el foco: se ignora y se conserva el rango anterior.

## Fuera de alcance

- Cambiar la dirección de la selección dentro del campo.
- El comportamiento de la barra de formato y del asistente: consumen el rango tal como llega.
- Otras plataformas de IME distintas de Android/Compose.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `SelectionRangeTest` y `EditorAssistantPresentationTest` en verde.
- En dispositivo con GBoard: seleccionar hacia delante y hacia atrás con las flechas, y comprobar negrita y el chip «Selección» al abrir el asistente.

## Dudas abiertas

Ninguna: se ordena el rango al informarlo y se difiere un frame la decisión del colapso por foco
(decidido con el usuario antes de implementar).
