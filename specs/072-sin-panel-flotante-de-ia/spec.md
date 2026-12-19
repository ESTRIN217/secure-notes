# Spec 072 — Sin el panel flotante de IA

Estado: implementada y verificada en dispositivo (2026-12-19)

## Contexto y objetivo

El editor tiene **dos** entradas al asistente IA: el icono AutoAwesome, que desde la enmienda 050a
adjunta el contexto y abre el chat (anclado o a pantalla completa), y el botón «panel IA»
(`onToggleAiPanel`), que abre un overlay flotante con su propio prompt, acciones in-place y un
diálogo de progreso. La segunda duplica la primera y arrastra estado y APIs que solo ella usa.

El objetivo es retirar el panel flotante y todo lo que se queda sin consumidor, dejando el
asistente por AutoAwesome y el panel anclado.

## Usuarios

- Quien usa el asistente desde el editor y no necesita dos superficies para lo mismo.
- El mantenedor que no quiere estado ni flujos muertos.

## Historias de usuario

- HU-1. Como autor, quiero una sola forma clara de abrir el asistente desde el editor.
- HU-2. Como mantenedor, quiero que retirar una superficie no deje APIs ni cadenas huérfanas.

## Requisitos funcionales

- RF-772. EL SISTEMA no muestra el panel flotante de IA ni su botón en la barra del editor.
- RF-773. EL SISTEMA conserva el asistente IA por AutoAwesome, el panel anclado y la inserción de sus respuestas.
- RF-774. EL SISTEMA no conserva estado, flujos ni cadenas sin consumidores del panel retirado.

## Requisitos no funcionales

- RNF-409. Sin dependencias nuevas; la compilación del flavor independent queda en verde.
- RNF-410. El chat, sus adjuntos y sus pruebas no cambian.

## Casos límite

- El panel anclado abierto: sigue igual y no depende del panel retirado.
- La inserción streaming del asistente (`requestInsert`): se conserva.
- La selección activa: sigue alimentando `selectedText` del panel anclado.
- El diálogo de progreso in-place: desaparece con su único productor.

## Fuera de alcance

- Cambiar el chat, sus adjuntos o el panel anclado.
- Rediseñar la barra flotante más allá de quitar el botón.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `EditorInvariantsTest` en verde con el inventario y el presupuesto de líneas actualizados.
- `EditorAssistantPresentationTest` sigue en verde.
- En dispositivo: la barra no muestra el botón del panel; AutoAwesome y el asistente anclado funcionan.

## Dudas abiertas

Ninguna: se retira todo lo que quede sin uso, no solo el overlay (decidido con el usuario antes de
implementar).
