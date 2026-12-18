# Spec 067 — La barra de formato sobre la celda de tabla

Estado: implementada y verificada en dispositivo (2026-12-17)

## Contexto y objetivo

La barra de formato del editor trabaja sobre «el bloque activo»: lee sus tramos y su selección y
escribe el resultado en el bloque. Una tabla no tiene texto propio, lo tiene cada celda, así que
con una celda enfocada la barra no sabe qué formatear: aplicar negrita a una selección dentro de
una celda no hace nada.

El objetivo es que la barra trate la **celda activa** como el campo activo del bloque, igual que
la spec 065 hizo con el resumen del desplegable: leer sus tramos y su selección, escribir el
formato en ella y devolverle el cursor al rango formateado.

## Usuarios

- Quien selecciona texto dentro de una celda y espera que la barra lo formatee.
- Quien inserta texto o una ecuación desde la barra con una celda enfocada.
- El mantenedor que necesita que la tabla no se convierta en título por un toque de la barra.

## Historias de usuario

- HU-1. Como autor, quiero formatear una selección de una celda desde la barra para no salir de la tabla.
- HU-2. Como autor, quiero que la barra sepa en qué celda estoy para que la acción caiga donde miro.
- HU-3. Como autor, quiero que un botón de título no destruya mi tabla.

## Definiciones

- **Celda activa**: la última celda de la tabla que tuvo el foco. Se conserva al pasar a la barra,
  que también se lleva el foco.
- **Selección pendiente**: el rango que la barra pide restaurar en el campo tras formatear.

## Requisitos funcionales

- RF-740. CUANDO se formatea una selección de una celda desde la barra, EL SISTEMA aplica el
  formato a esa selección y no a otra celda ni al bloque.
- RF-741. CUANDO la barra inserta texto con una celda enfocada, EL SISTEMA lo inserta en esa celda.
- RF-742. EL SISTEMA informa a la barra de los tramos, el cursor y la selección de la celda
  enfocada.
- RF-743. CUANDO la barra formatea una celda, EL SISTEMA devuelve la selección al rango formateado.
- RF-744. SI se pulsa una etiqueta de título con una tabla activa, ENTONCES EL SISTEMA no
  convierte la tabla en título.
- RF-745. EL SISTEMA aplica la edición de ecuación de la barra a la celda activa.
- RF-746. CUANDO la celda pierde el foco por usar la barra, EL SISTEMA la conserva como destino
  hasta que se active otro bloque.

## Requisitos no funcionales

- RNF-390. El puente entre la barra y la celda son funciones puras con pruebas en JVM.
- RNF-391. La selección pendiente solo se aplica al campo y la celda que la originaron.
- RNF-392. Sin cadenas nuevas.
- RNF-393. La compilación independent y las pruebas puras quedan en verde.

## Casos límite

- Tabla con varias celdas: solo la destinada consume la selección pendiente; las demás no la
  consumen ni la descartan.
- La celda destino ya no existe (fila borrada): la selección pendiente caduca con el siguiente
  cambio de bloque.
- La barra formatea y el texto no cambia (solo estilo): el bloque se recarga y la selección se
  restaura.
- Celda vacía: el estilo pendiente sigue funcionando al teclear.

## Fuera de alcance

- Formatear desde la barra una tabla sin ninguna celda activa.
- Llevar el enriquecido a la vista de lectura o a las exportaciones (spec 066).
- Cambiar la barra de formato o sus acciones.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `PendingTextSelectionTest`, `TableEditorBridgeTest` y `TagApplication` en verde.
- En dispositivo: seleccionar texto en una celda y aplicar negrita, cursiva y color; insertar la
  fecha; editar una ecuación; comprobar que un título no convierte la tabla.

## Dudas abiertas

Ninguna: la celda activa se conserva al pasar a la barra y la selección pendiente lleva la
identidad de la celda (decidido con el usuario antes de implementar).
