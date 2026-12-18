# Spec 068 — La cita y el resumen del desplegable sin énfasis impuesto

Estado: implementada; pendiente de verificación en dispositivo

## Contexto y objetivo

Dos bloques imponen un estilo desde su **papel** y no desde su contenido: el resumen del
desplegable se pinta en peso medio (negrita) y el bloque de cita en cursiva. Con texto enriquecido,
ese estilo base se suma al del contenido e impide que el usuario decida: un tramo no negrita del
resumen no puede verse sin negrita, y una cita no puede escribirse sin cursiva.

El objetivo es quitar esas dos imposiciones en todas las superficies donde se aplican (editor,
vista de lectura, HTML y PDF), conservando el color de la cita, el tinte y la estructura del
desplegable, y sin tocar el formato que el usuario haya aplicado a sus tramos.

## Usuarios

- Quien escribe y lee notas y quiere que el formato sea el que puso.
- Quien exporta a PDF o HTML y espera el mismo aspecto que en la app.

## Historias de usuario

- HU-1. Como autor, quiero que el resumen de un desplegable no salga en negrita para poder decidir su formato.
- HU-2. Como autor, quiero que una cita no salga en cursiva para poder usar la cursiva cuando la elija.

## Requisitos funcionales

- RF-749. EL SISTEMA pinta el resumen del desplegable sin negrita en el editor y en la vista de lectura.
- RF-750. EL SISTEMA pinta el bloque de cita sin cursiva en el editor y en la vista de lectura.
- RF-751. EL SISTEMA exporta el resumen del desplegable sin negrita implícita en HTML y PDF.
- RF-752. EL SISTEMA exporta el bloque de cita sin cursiva en PDF.

## Requisitos no funcionales

- RNF-395. Los tramos con formato explícito conservan su negrita, cursiva y color en todas las superficies.
- RNF-396. Sin dependencias nuevas; la compilación del flavor independent queda en verde.
- RNF-397. Una invariante de fuentes vigila que no vuelvan la cursiva de la cita ni la negrita del resumen.

## Casos límite

- Resumen con un tramo en negrita explícita: se sigue viendo y exportando en negrita.
- Cita con un tramo en cursiva explícita: se sigue viendo en cursiva.
- Resumen vacío o cita vacía: nada que pintar, sin estilos fantasma.
- El `<summary>` del HTML sigue en negrita del navegador si no se neutraliza: se neutraliza con estilo propio.

## Fuera de alcance

- La etiqueta `<quote>` inline del markup heredado: es formato de una línea, no el bloque de cita.
- Rediseñar el desplegable o la cita más allá de quitar el énfasis base.
- Cambiar los colores de ninguno de los dos.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `CollapsibleExportTest` y `SheetsSettingsLanguageInvariantsTest` en verde.
- En dispositivo: resumen sin negrita (editor y lectura), cita sin cursiva, y un tramo con formato explícito sigue con su formato; PDF y HTML revisados.

## Dudas abiertas

Ninguna: se quitan los dos énfasis base en todas las superficies, también PDF y HTML (decidido con
el usuario antes de implementar).
