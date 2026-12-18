# Spec 070 — Convertir texto en tabla

Estado: implementada y verificada en dispositivo (2026-12-18)

## Contexto y objetivo

Quien escribe una lista de datos separada por comas, guiones o tabulaciones tiene que volver a
transcribirla para pasarla a una tabla. La app ya sabe convertir un bloque en otro desde la hoja
«Convertir en», y la tabla ya sabe guardar texto enriquecido por celda (spec 066).

El objetivo es que un bloque de texto se pueda convertir en tabla detectando el separador y
repartiendo cada elemento en su celda, sin transcribir nada y sin perder el texto.

## Usuarios

- Quien pega una lista de datos y quiere verla como tabla.
- Quien mantiene el editor y quiere una conversión pura y probada, no un caso especial en la pantalla.

## Historias de usuario

- HU-1. Como autor, quiero convertir mi lista separada por comas en una tabla sin volver a escribirla.
- HU-2. Como autor, quiero que la tabla resultante reconozca mi cabecera cuando la he marcado con guiones.

## Definiciones

- **Separador**: el carácter o patrón que reparte una línea en celdas (tabulación, `|`, coma, punto y coma o guion rodeado de espacios).
- **Cabecera automática**: la primera fila es cabecera solo si la segunda es una fila de separación tipo Markdown.

## Requisitos funcionales

- RF-758. CUANDO un bloque de texto se convierte en tabla desde la hoja «Convertir en», EL SISTEMA detecta el separador más consistente de su contenido y reparte cada elemento en una celda.
- RF-759. EL SISTEMA reconoce tabulación, barra vertical, coma, punto y coma y guion rodeado de espacios como separadores, y no parte fechas ni números negativos.
- RF-760. SI la segunda línea es una fila de separación tipo Markdown, ENTONCES EL SISTEMA la descarta y marca la primera fila como cabecera; si no, no hay cabecera.
- RF-761. EL SISTEMA rellena con celdas vacías las filas con menos columnas que la más ancha.
- RF-762. EL SISTEMA conserva el enriquecido de cada celda al recortar el texto de origen.
- RF-763. SI el bloque no es de texto o su contenido no se puede leer como tabla, ENTONCES EL SISTEMA no ofrece la conversión y no cambia nada.
- RF-764. CUANDO se convierte, EL SISTEMA deja el bloque como tabla, vacía su texto y guarda la tabla en su meta, sin tocar los demás bloques.

## Requisitos no funcionales

- RNF-402. Sin dependencias nuevas; la compilación del flavor independent queda en verde.
- RNF-403. La detección y la conversión del bloque son funciones puras con pruebas en JVM.
- RNF-404. Las cadenas nuevas existen en los 9 locales.
- RNF-405. El comando no aparece en el menú `/`, solo en la hoja «Convertir en».

## Casos límite

- Una sola línea con una coma no es tabla; con tres celdas o más, sí.
- Líneas vacías y CRLF: se descartan.
- Filas irregulares: se rellenan, no se pierden.
- Texto con dos separadores posibles: gana el que parte más líneas de forma consistente.
- Bloque vacío: no hay conversión.
- Celdas de los extremos vacías en una tabla Markdown (`| a | b |`): no cuentan como columnas.
- Enriquecido partido por un separador: la celda conserva el estilo del fragmento que le toca.

## Fuera de alcance

- CSV con comillas o separadores escapados.
- Convertir una celda de otra tabla.
- Cambiar la vista de lectura o las exportaciones de la tabla resultante.

## Criterios de finalización

- `:app:compileIndependentDebugKotlin` en verde.
- `TextToTableTest` y las pruebas de `convertBlockToTable` en verde.
- En dispositivo: convertir una lista con comas, una con tabulaciones y una con guiones; comprobar cabecera con `---`; y que un párrafo normal no ofrece la conversión.

## Dudas abiertas

Ninguna: la entrada es la hoja «Convertir en» y la cabecera es automática (decidido con el usuario
antes de implementar).
