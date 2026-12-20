# Spec 077 — Formato enriquecido sobre un rango

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

Al seleccionar texto con formato parcial o solapado y pulsar un botón de formato (sobre todo
Negrita), el botón se pinta según el **primer carácter** de la selección, no según el rango
entero; y tras aplicar el cambio la selección se **colapsa** al inicio, así que una segunda
pulsación ya no actúa sobre el mismo rango. El resultado es que solo se cambia una parte del
formato y la barra queda desincronizada con lo que se ve.

El objetivo es que la barra describa el rango completo (encendido, apagado o a medias), que la
operación de formato sea exacta sobre el rango y que la selección sobreviva para poder conmutar
dos veces.

## Usuarios

- Quien da formato a texto ya escrito seleccionando tramos con los handles o el teclado.

## Historias de usuario

- HU-1. Como autor, quiero que el botón B diga la verdad cuando selecciono texto a medias en
  negrita, para saber si la pulsación va a poner o a quitar.
- HU-2. Como autor, quiero pulsar B dos veces sobre la misma selección para poner y luego quitar,
  sin volver a seleccionar.
- HU-3. Como autor, quiero que quitar la negrita no me borre la cursiva ni el subrayado.

## Definiciones

- **Rango**: `[inicio, fin)` de la selección, con el fin inclusivo tal y como lo guarda el editor.
- **ACTIVE**: todo el rango tiene el formato.
- **MIXED**: solo una parte del rango lo tiene.
- **INACTIVE**: ninguna parte lo tiene.

## Requisitos funcionales

- RF-833. CUANDO hay una selección, EL SISTEMA calcula el estado de cada botón de formato
  recorriendo **todos** los tramos que pisan el rango: ACTIVE si todos lo tienen, MIXED si solo
  algunos e INACTIVE si ninguno.
- RF-834. EL SISTEMA muestra un botón encendido solo con ACTIVE; con MIXED lo muestra apagado con
  un indicador parcial.
- RF-835. CUANDO se aplica o se quita un formato sobre un rango, EL SISTEMA fusiona los tramos
  equivalentes contiguos y no deja residuos fragmentados.
- RF-836. CUANDO se aplica o se quita un formato desde la barra, EL SISTEMA conserva la selección
  para que la siguiente pulsación actúe sobre el mismo rango.
- RF-837. CUANDO el texto cambia desde fuera del campo, EL SISTEMA descarta el historial de
  deshacer del campo y deja el del editor como único.
- RF-838. CUANDO se quita un formato, EL SISTEMA conserva los demás formatos del tramo (cursiva,
  subrayado, código, color…).

## Requisitos no funcionales

- RNF-421. Las decisiones de rango y de tri-estado son funciones puras con prueba en JVM.
- RNF-422. Sin dependencias nuevas.
- RNF-423. Sin regresión de rendimiento: el estado de la barra se sigue calculando una vez por
  recomposición sobre los tramos del bloque activo.

## Casos límite

- Una ecuación dentro del rango no lo vuelve mixto: no toma estilos inline.
- Un rango que empieza fuera del formato y lo contiene sale MIXED, nunca INACTIVE.
- Un rango que se sale del texto se acota.
- Con el cursor suelto se conserva el comportamiento de siempre (tramo bajo el cursor más el
  estilo pendiente).

## Fuera de alcance

- Cambiar el estilo visual de la barra más allá del indicador parcial.
- Restaurar la selección tras deshacer o rehacer.
- El formato en la tarjeta de nota flotante.

## Criterios de finalización

- `FormattingToggleTest` y `EditorLogicTest` en verde.
- `:app:compileIndependentDebugKotlin` en verde.
- Comprobación en dispositivo: seleccionar con handles, pulsar B dos veces, undo/redo.

## Dudas abiertas

Ninguna: la conservación de la selección y el tri-estado se decidieron con el usuario.
