# Plan 070 — Convertir texto en tabla

## Decisiones

### D1. La detección es una función pura del texto

`textToTable(segments): TableData?` vive en `ui/editor/TextToTable.kt`: recibe los tramos, detecta
el separador y devuelve la tabla o `null`. Sin Compose ni pantalla, se prueba en JVM.

- *Alternativa descartada:* decidir dentro de `NoteEditorScreen`. Habría que montar la pantalla
  para probar el reparto de celdas.

### D2. El separador se elige por consistencia, no por el primero que aparezca

Se prueban cinco candidatos por prioridad (tabulación, `|`, coma, punto y coma, guion con
espacios). Cada uno se puntúa por líneas partidas y por cuántas comparten el mismo número de
celdas; el mayor gana y los empates los resuelve la prioridad.

- *Alternativa descartada:* quedarse con el primer separador encontrado. Un texto con comas
  dentro de celdas TSV elegiría la coma.

### D3. Cabecera automática

Si la segunda fila (tras recortar) es toda `---`, `:---`, `---:` o `:---:`, se descarta y la
primera fila pasa a cabecera. Si no, `showHeader = false` y todo son datos.

- *Alternativa descartada:* la primera fila siempre cabecera. Robaría datos cuando el texto no
  tiene títulos.
- *Alternativa descartada:* preguntar en un diálogo. La conversión debe ser un gesto.

### D4. El comando solo existe cuando puede funcionar

La hoja «Convertir en» recibe `textToTableAvailable`, calculado con la misma función pura. Si el
texto no se puede leer como tabla, el comando no aparece: no hay acción muerta ni aviso que añadir.

- *Alternativa descartada:* mostrar siempre el comando y avisar con un toast al fallar. Añade una
  cadena y un estado de error para un caso que se puede evitar.

### D5. La conversión vacía el texto

`convertBlockToTable` reemplaza el bloque por `TABLE`, con `content = ""` y `richTextJson = null`,
porque el texto ya vive en la tabla. Dejarlo lo haría reaparecer al convertir de vuelta a texto.

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `ui/editor/TextToTable.kt` (nuevo) | Separadores, puntuación, cabecera automática, relleno y recorte enriquecido. |
| `ui/editor/BlockCommands.kt` | `convertBlockToTable` pura, en el sitio y sin tocar los demás bloques. |
| `ui/SlashCommandMenu.kt` | `BlockAction.TEXT_TO_TABLE` y el comando constante, fuera de `BLOCK_COMMANDS`. |
| `ui/MoreFormattingSheet.kt` | Comando extra en la sección básica cuando está disponible. |
| `ui/NoteEditorScreen.kt` | Disponibilidad, `convertActiveTextToTable` y rama del comando. |
| `res/values*/strings.xml` | Etiqueta y descripción en los 9 locales. |

## Algoritmo

```
texto = concatena el texto de los tramos
líneas = líneas no vacías con su desplazamiento absoluto
para cada separador candidato (en prioridad):
    filas = cada línea partida y recortada, sin celdas vacías en los extremos
    si no es tabla (menos de 2 líneas partidas y no es una línea de 3+ celdas): descarta
puntúa y elige el mejor
si la segunda fila es separador Markdown: cabecera = sí, descártala
ancho = máximo de celdas; rellena las filas cortas
por cada celda:
    texto plano = subcadena
    enriquecido = annotated.subSequence(rango) -> annotatedStringToSegments -> serializedRichCell
devuelve TableData(filas, cabecera, matriz rica)
```

## Estrategia de tests

- `TextToTableTest`: cada separador, prioridad, cabecera Markdown, sin separador, relleno, CRLF,
  una línea, texto vacío y conservación de estilos.
- `EditorLogicTest`: `convertBlockToTable` convierte en el sitio, vacía el texto, guarda la meta,
  no toca los demás y rechaza bloques no textuales o índices inexistentes.
- `:app:compileIndependentDebugKotlin` valida el enrutado de la hoja.

## Cobertura

| RF | Dónde |
|---|---|
| RF-758, RF-759, RF-760, RF-761, RF-762 | D1, D2, D3; `TextToTable.kt` |
| RF-763 | D4 |
| RF-764 | D5; `convertBlockToTable` |
