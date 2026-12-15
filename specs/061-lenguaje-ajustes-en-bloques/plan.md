# Plan 061 — Lenguaje visual de ajustes en los bloques

Spec: `specs/061-lenguaje-ajustes-en-bloques/spec.md` (aprobada 2026-12-13).

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableCollapsibleBlock.kt` | Editor: superficie agrupada de 22 dp sobre `surfaceContainer`, cabecera 18/14 con chevron en objetivo de 48 dp, contenido alineado a 56 dp. | RF-617…623 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` (`renderCollapsibleBlock`) | Lectura: el mismo lenguaje, con la cabecera entera pulsable y el estado anunciado. | RF-617…621, RF-623 |

## Funciones puras

- Ninguna nueva. La forma se toma de `groupedCardShape(0, 1)` (ya probada en `GroupedShapeTest`) y
  el alineado es la constante compartida `collapsibleContentStart = 56.dp` (18 + 22 + 16).
- No hay reglas nuevas que decidir: es composición visual sobre piezas existentes.

## Algoritmo en pseudocódigo

```
bloqueDesplegable(resumen, contenido, expandido):
    superficie(forma = groupedCardShape(0, 1), color = surfaceContainer):
        fila(padding inicio 0, fin 18, vertical 2):
            botónIcono(48) { chevron(22, girado si expandido) }   // alterna
            espacio(8)
            resumen editable (bodyLarge Medium)
        si expandido:
            contenido (padding inicio 56, fin 18, abajo 14)
```

- En lectura el `clickable` va en la fila completa y el chevron no es botón.
- Sin divisores ni tarjetas anidadas: el contenido vive dentro de la misma superficie.

## Interfaz

- **Colapsado**: una tarjeta redondeada de 22 dp con la fila del resumen y el chevron a la izquierda.
- **Expandido**: el contenido aparece debajo, sangrado hasta el texto del resumen, con la misma
  superficie de fondo.
- **Edición**: el chevron tiene 48 dp de objetivo; el resumen y el contenido son campos editables.
- **Lectura**: toda la cabecera alterna el bloque y el icono anuncia «expandir»/«colapsar».

## Decisiones justificadas

- **D1. Forma agrupada de un solo elemento (22 dp), no `panelShape` (28 dp).** El bloque convive con
  otros bloques en una lista y no es un panel de pantalla. Alternativa descartada: 28 dp, que lo
  haría parecer un contenedor de nivel superior.
- **D2. `IconButton` de 48 dp para el chevron en edición.** Cumple RF-622 y deja el texto en 56 dp
  (0 + 48 + 8). Alternativa descartada: `minimumInteractiveComponentSize` sobre el icono, que
  desplazaría el texto a 82 dp.
- **D3. El contenido no va en tarjeta anidada.** Es contenido especial dentro de la misma
  superficie. Alternativa descartada: un `SettingsGroupedCard` interno.
- **D4. En lectura la cabecera entera sigue siendo el objetivo.** No se añade botón donde ya había
  una fila pulsable.

## Estrategia de tests

- Sin lógica pura nueva: `GroupedShapeTest` ya cubre la forma.
- `./gradlew :app:compileIndependentDebugKotlin` y las pruebas puras existentes.
- Revisión visual en dispositivo: colapsado, expandido, foco, fuente grande y modo lectura.

## Enmienda 061a — migración a `TextFieldState` (2026-12-13)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/util/RichTextParser.kt` | `ParseResult.edits`: los rangos ocultos con el glifo visible que les corresponde. | RF-625, RNF-336 |
| `app/src/main/java/com/example/ui/EditableCollapsibleBlock.kt` | `TextFieldState` en resumen y contenido, `OutputTransformation` con las ediciones, teclado y foco sobre el estado. | RF-624…626 |
| `app/src/test/java/com/example/RichTextParserTest.kt` | La propiedad «aplicar las ediciones al texto original da el texto visible». | RNF-336 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` (nuevo) | El archivo migrado no vuelve a los símbolos legacy. | RF-624 |

### Decisiones

- **D5. `OutputTransformation` con ediciones puntuales en orden inverso**, no un reemplazo completo: el buffer conserva el mapeo del cursor por cada cambio localizado. Alternativa descartada: `replace(0, length, visibleText)`, que colapsa el cursor.
- **D6. Las ediciones se derivan del mapeo ya existente** (`protectedRanges` + `sourceToTransformed`/`transformedToSource`), sin tocar los doce puntos del parser que insertan texto: el ancla de un glifo es la posición cuyo índice transformado vuelve a su índice fuente, y el glifo va desde la primera posición que mapea a esa fuente hasta la siguiente emisión.
- **D7. `snapshotFlow` + `rememberUpdatedState` para los callbacks**, comparando con las props para no reaccionar a la sincronización externa. Alternativa descartada: `onTextChanged` de `rememberTextFieldState`, que también dispara con la sincronización externa.
- **D8. Se retira la supresión de obsolescencia solo de este archivo**; los otros 16 siguen con la tarea pendiente.

### Estrategia de tests

- Rojo → verde en `RichTextParserTest`: para una lista de textos crudos (tags, listas, checkbox, regla horizontal, enlaces de referencia, ecuación), `applyEdits(raw, edits) == parseWithMapping(raw).text`.
- `TextFieldStateMigrationInvariantsTest`: `EditableCollapsibleBlock.kt` usa `TextFieldState` y no contiene `TextFieldValue`, `VisualTransformation` ni la cabecera de supresión.
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.RichTextParserTest" --tests "com.example.TextFieldStateMigrationInvariantsTest"` y `:app:compileIndependentDebugKotlin`.

## Enmienda 061b — bloques página y enlace a página (2026-12-13)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Filas de página y enlace a página: `Surface` agrupada, 18/14, icono 22 en objetivo de 48 y acción final. | RF-630, RF-631, RF-635 |
| `app/src/main/java/com/example/ui/PageBlockSheet.kt` | Hoja de icono: cabecera y pestañas tipográficas, sin divisor, rejillas con superficies del tema y 48 dp, subida con fila y campo compartidos. | RF-632…635 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de la enmienda. | RNF-338 |

### Decisiones

- **D9. Una fila privada común para página y enlace.** Comparten estructura; alternativa descartada: dos copias de la fila.
- **D10. El icono del bloque página pasa a `IconButton` de 48 dp.** Hoy su caja de 28 dp es menor que el mínimo táctil; alternativa descartada: mantener 28 dp.
- **D11. La hoja conserva sus pestañas (navegación interna) pero con tipografía del tema.** Alternativa descartada: sustituirlas por filas agrupadas, que perderían el cambio rápido entre emoji/iconos/subida.
- **D12. Los botones de la pestaña de subida se mantienen.** El lenguaje de ajustes no define botones de formulario; solo se migran la tarjeta de elegir imagen y el campo de enlace.

### Estrategia de tests

- Sin lógica pura nueva: se reutilizan `groupedCardShape` y las constantes del tema.
- Invariante de fuentes: las ramas de `PAGE`/`PAGE_LINK` usan `groupedCardShape` y `surfaceContainer`; `PageBlockOptionsSheet` no vuelve a `HorizontalDivider` ni a `13.sp`.
- `./gradlew :app:compileIndependentDebugKotlin` + revisión visual en dispositivo.

## Enmienda 061c — bloques expresivos consecutivos como grupo (2026-12-13)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/BlockGrouping.kt` (nuevo) | Tipos expresivos y posición dentro del grupo, puro. | RNF-339 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Calcula los grupos de la lista, los pasa a `BlockRow`, ajusta márgenes (2 dp dentro, 8 dp fuera) y reparte la forma a página, enlace y desplegable. | RF-636, RF-637, RF-638 |
| `app/src/main/java/com/example/ui/EditableCollapsibleBlock.kt` | Recibe `shape` en vez de fijar `groupedCardShape(0, 1)`. | RF-636 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` (nuevo) | Casos de la agrupación pura. | RNF-339 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de la enmienda. | RNF-339 |

### Funciones puras

`blockGroupPositions(types: List<BlockType>): List<BlockGroupPosition?>`: recorre las rachas de tipos expresivos y devuelve, por índice, `(posición, tamaño)`; `null` si la racha es de uno. `BlockGroupPosition` expone `isFirst`/`isLast`.

### Decisiones

- **D13. Los tres tipos se agrupan mezclados.** Decidido por el usuario; alternativa descartada: exigir el mismo tipo.
- **D14. 2 dp dentro del grupo y 8 dp fuera.** La separación interna deja las uniones de 6 dp tocándose; el exterior baja de 16 a 8.
- **D15. La posición se calcula una vez por lista con `remember(blocks)`.** Alternativa descartada: recalcularla en cada fila (O(n²) por pulsación).

### Estrategia de tests

- `BlockGroupingTest`: vacío, sin expresivos, uno solo, racha de tres mezclados, grupos separados por otro tipo, racha de dos al final.
- Invariante: `BlockRow` usa `blockGroupPositions`, y `PageBlockRow` y `EditableCollapsibleBlock` reciben `shape`.
- `:app:compileIndependentDebugKotlin` + revisión visual.

## Enmienda 061d — destacado y cita (2026-12-13)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableTextBlock.kt` | Contenedor agrupado e iconos para destacado y cita; fuera las barras laterales. | RF-639, RF-640 |
| `app/src/main/java/com/example/ui/ReadOnlyTextBlock.kt` | El mismo lenguaje en el camino sin foco (era el que aún pintaba la barra). | RF-641 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | Cita y destacado entran en los tipos expresivos. | RF-642 |

### Decisiones

- **D16. Solo el contenedor cambia.** El campo sigue con `TextFieldValue` y `VisualTransformation`; la migración a `TextFieldState` queda para una entrega posterior (decidido por el usuario).
- **D17. Icono en vez de barra.** La bombilla y el icono de cita ocupan el lugar de las barras de 4 dp; es el patrón de las filas de ajustes. Alternativa descartada: conservar la barra y cambiar solo el fondo.

### Estrategia de tests

- Sin lógica pura nueva: se reutilizan `groupedCardShape` y el tema.
- `:app:compileIndependentDebugKotlin` + revisión visual en dispositivo.

## Enmienda 061e — bloque de dibujo (2026-12-14)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/drawing/DrawingPalette.kt` (nuevo) | Paleta única con etiqueta accesible y tokens del papel. | RF-660, RNF-348 |
| `app/src/main/java/com/example/ui/EditableDrawingBlock.kt` | Edición: superficie agrupada, papel en forma de control, más a 48 dp, herramientas como filas y paleta seleccionable. | RF-653…660, RF-662, RF-663 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` (`renderDrawingBlock`) | Lectura: la misma superficie y el mismo papel, sin borde. | RF-661, RF-662 |
| `app/src/main/java/com/example/ui/DrawingCanvasScreen.kt` | Solo pasa a leer la paleta compartida; aspecto intacto. | RF-660 |
| `app/src/main/res/values*/strings.xml` | Etiquetas de los colores que faltan en los 9 locales. | RNF-349 |
| `app/src/test/java/com/example/DrawingPaletteTest.kt` (nuevo) | La paleta tiene siete colores y etiquetas únicas. | RNF-350 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante del bloque. | RNF-351 |

### Funciones puras

- Ninguna decisión nueva: la paleta es un dato compartido y su test vigila que no se dupliquen colores ni etiquetas.
- La forma se toma de `groupedCardShape(0, 1)` y `controlShape`, ya cubiertas por `GroupedShapeTest` y las invariantes de ajustes.

### Decisiones

- **D18. El papel es contenido, no cromo: siempre claro.** La tinta guardada incluye negro y el dibujo debe verse igual en tema claro y oscuro. Alternativa descartada: `surface` del tema, que en oscuro haría desaparecer el trazo negro.
- **D19. Sin cabecera de título.** El dibujo es un bloque de contenido como imagen, vídeo o audio; una fila «Drawing» sumaría altura a cada dibujo de la nota. El «más» vive sobre el papel con objetivo de 48 dp. Alternativa descartada: `SettingsActionRow` de cabecera.
- **D20. La paleta envuelve con `FlowRow`.** Siete objetivos de 48 dp no caben en una línea en pantallas estrechas; se prefiere dos líneas a encoger por debajo del mínimo táctil. Alternativa descartada: fila con scroll horizontal, que esconde colores.
- **D21. Los puntos conservan 32 dp visuales con anillo del tema.** El anillo `outlineVariant` siempre visible mantiene legible el punto negro en tema oscuro; el seleccionado usa `primary` y la semántica de seleccionado. Alternativa descartada: borde `Color.LightGray`.
- **D22. La leyenda no se migra a `TextFieldState`.** Es solo un cambio visual, como en 061d. Alternativa descartada: mezclar la migración en esta enmienda.
- **D23. El bloque no se agrupa con los expresivos consecutivos.** Es un bloque alto con lienzo; unirlo a filas pequeñas rompería el grupo. Alternativa descartada: añadir `DRAWING` a `expressiveBlockTypes`.
- **D24. El lienzo a pantalla completa no cambia de aspecto en esta enmienda.** Solo comparte la paleta para no dejarla duplicada.

### Estrategia de tests

- `DrawingPaletteTest`: siete colores, siete etiquetas y ninguna repetición; el primero es el negro por defecto.
- Invariante: el bloque y la lectura usan `groupedCardShape`, `surfaceContainer`, `controlShape` y `drawingPaper`; no vuelven a `OutlinedCard`, `Color.LightGray` ni al borde primario; las herramientas usan `drawingPalette` y `selectable`.
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.DrawingPaletteTest" --tests "com.example.SheetsSettingsLanguageInvariantsTest" --tests "com.example.GroupedShapeTest"` y `:app:compileIndependentDebugKotlin`.
- Revisión visual en dispositivo: tema claro y oscuro, paleta en pantalla estrecha, fuente grande y lectura.

## Enmienda 061f — dibujo con estado vigente y grupo expresivo (2026-12-14)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableDrawingBlock.kt` | Leyenda con `TextFieldState` y parámetro `shape` para la forma del grupo. | RF-664, RF-665, RF-666 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | El dibujo entra en los tipos expresivos. | RF-666 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Pasa la forma del grupo al bloque de dibujo. | RF-666, RF-667 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` | Caso del dibujo en la racha. | RNF-353 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | La leyenda no vuelve a la API legacy ni a la supresión. | RNF-354 |

### Decisiones

- **D25. `TextFieldState` con `snapshotFlow` + `rememberUpdatedState`**, el mismo puente de 061a: se avisa solo cuando el texto no viene de la sincronización externa. Alternativa descartada: `onTextChanged`, que también dispara al sincronizar desde la prop.
- **D26. El dibujo entra en la racha expresiva.** Comparte superficie agrupada con el resto y `BlockRow` le reparte la forma y los márgenes. Alternativa descartada: dejarlo fuera y romper el grupo entre dos bloques del mismo lenguaje.
- **D27. Se retira la supresión de obsolescencia del archivo.** La leyenda migra y el slider conserva su supresión local.
- **D28. Se retira el margen inferior propio de 5 dp.** El hueco dentro del grupo lo decide `BlockRow` (2 dp dentro, 8 dp fuera); sumarle 5 dp rompería la unión.

### Estrategia de tests

- `BlockGroupingTest`: dibujo junto a otros expresivos forma un solo grupo.
- `TextFieldStateMigrationInvariantsTest`: el bloque de dibujo importa y usa `TextFieldState`, no contiene `TextFieldValue` ni la supresión de cabecera.
- `SheetsSettingsLanguageInvariantsTest`: el bloque sigue recibiendo `shape` y usando la superficie compartida.
- `:app:testIndependentDebugUnitTest` con las pruebas dirigidas y `:app:compileIndependentDebugKotlin`.

## Enmienda 061g — bloque imagen (2026-12-14)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableImageBlock.kt` | Edición: superficie agrupada, imagen con forma de control y ajuste contenido, acciones de 48 dp y leyenda con `TextFieldState`. | RF-668…673, RNF-355 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` (`renderImageBlock` y overlay de medios) | Lectura: misma superficie y ajuste, overlay compartido de 48 dp con fondo opaco. | RF-669, RF-670, RNF-358 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | La imagen entra en los tipos expresivos. | RF-671 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Pasa la forma del grupo al bloque imagen. | RF-671 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` | Caso de la imagen en la racha. | RNF-356 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | La leyenda de imagen no vuelve a la API legacy. | RNF-357 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de superficie, forma y ajuste. | RNF-357 |

### Decisiones

- **D29. Ajuste contenido (`ContentScale.Fit`), no relleno del ancho.** La imagen entera se ve centrada; una vertical deja bandas del fondo de la superficie en vez de recortarse. Alternativa descartada: `FillWidth`, que recorta.
- **D30. Cada superficie conserva su tope de altura (480 dp editor, 200 dp lectura).** Son contextos distintos: el editor da espacio para apreciar la imagen y la lectura mantiene la nota compacta. Alternativa descartada: un único tope compartido.
- **D31. Fondo opaco `surfaceContainerHighest` para las acciones sobre medios.** Garantiza contraste del icono sobre cualquier imagen sin construir colores con alfa. Alternativa descartada: la píldora `surface` al 90 %.
- **D32. La leyenda migra igual que la del dibujo (061f).** `TextFieldState` + `snapshotFlow` + `rememberUpdatedState`; el borrado con retroceso consulta el estado. Se retira la supresión de cabecera del archivo.
- **D33. El hueco propio del bloque desaparece.** El grupo reparte 2 dp dentro y 8 dp fuera.

### Estrategia de tests

- `BlockGroupingTest`: imagen junto a otros expresivos forma un solo grupo.
- `TextFieldStateMigrationInvariantsTest`: el archivo de imagen no contiene `TextFieldValue`, `VisualTransformation` ni la supresión de cabecera.
- `SheetsSettingsLanguageInvariantsTest`: el bloque imagen usa `groupedCardShape`/`surfaceContainer`/`controlShape`/`ContentScale.Fit` y no `FillWidth`; la lectura usa la misma superficie y el overlay tiene 48 dp.
- `:app:testIndependentDebugUnitTest` con las pruebas dirigidas y `:app:compileIndependentDebugKotlin`.

## Enmienda 061h — bloque de vídeo (2026-12-14)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableVideoBlock.kt` | Edición: superficie agrupada, área de vídeo con forma de control y fondo opaco, play opaco, acción de 48 dp y leyenda con `TextFieldState`. | RF-674…677, RF-679, RF-680 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` (`renderVideoBlock`) | Lectura: misma superficie, fondo opaco y leyenda del tema, conservando 16:9. | RF-674, RF-675, RF-676 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | El vídeo entra en los tipos expresivos. | RF-678 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Pasa la forma del grupo al bloque de vídeo. | RF-678 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` | Caso del vídeo en la racha. | RNF-360 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | La leyenda de vídeo no vuelve a la API legacy. | RNF-361 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de superficie, forma, opacidad y proporción. | RNF-361, RNF-362 |

### Decisiones

- **D34. El área de vídeo conserva 16:9 y el recorte de la miniatura.** Es una miniatura de vídeo, no el contenido completo: el ajuste contenido queda para la imagen y el dibujo. Alternativa descartada: `Fit`, que dejaría bandas en una miniatura que ya es el marco del reproductor.
- **D35. El icono de reproducir usa `surfaceContainerHighest` opaco**, como las acciones sobre medios de 061g. Alternativa descartada: `surface` con alfa, que es un color construido.
- **D36. La leyenda migra con el patrón de 061f/061g** y conserva el borrado con retroceso; se retira la supresión de cabecera.
- **D37. El hueco propio del bloque desaparece.** El grupo reparte 2 dp dentro y 8 dp fuera.

### Estrategia de tests

- `BlockGroupingTest`: vídeo junto a otros expresivos forma un solo grupo.
- `TextFieldStateMigrationInvariantsTest`: el archivo de vídeo no contiene `TextFieldValue`, `VisualTransformation` ni la supresión de cabecera.
- `SheetsSettingsLanguageInvariantsTest`: el bloque usa `groupedCardShape`/`surfaceContainer`/`controlShape`, conserva `aspectRatio(16f / 9f)` y no contiene `surface.copy(alpha`; la lectura usa la misma superficie.
- `:app:testIndependentDebugUnitTest` con las pruebas dirigidas y `:app:compileIndependentDebugKotlin`.

## Enmienda 061i — bloque de audio (2026-12-14)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableAudioBlock.kt` | Edición: superficie agrupada con `shape`, fila de reproducción dentro, hueco como fila y fuera el borde y los fondos translúcidos. | RF-681, RF-682, RF-685 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` (`renderAudioBlock`) | Lectura: la misma superficie agrupada conservando el reproductor compartido. | RF-684 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | El audio entra en los tipos expresivos. | RF-683 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Pasa la forma del grupo al bloque de audio. | RF-683 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` | Caso del audio en la racha. | RNF-364 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de superficie y opacidad. | RNF-365 |

### Decisiones

- **D38. El reproductor compartido (`AudioPlayerWidget`) no se toca.** Es contenido y lo usan el bloque de voz y el visor de medios; el cambio se limita al cromo del bloque. Alternativa descartada: reestilizarlo en `:visor-media`.
- **D39. Una sola superficie.** La fila de reproducción vive dentro de la tarjeta agrupada, sin tarjeta anidada. Alternativa descartada: `SettingsGroupedCard` interno.
- **D40. El hueco sin audio es una fila del lenguaje**, no una caja translúcida: icono, texto y objetivo de pulsación.
- **D41. El hueco propio del bloque desaparece.** El grupo reparte 2 dp dentro y 8 dp fuera.

### Estrategia de tests

- `BlockGroupingTest`: audio junto a otros expresivos forma un solo grupo.
- `SheetsSettingsLanguageInvariantsTest`: el bloque de audio usa `groupedCardShape`/`surfaceContainer` y no contiene `border(2.dp` ni `surfaceVariant.copy(alpha`; la lectura usa la misma superficie.
- `:app:testIndependentDebugUnitTest` con las pruebas dirigidas y `:app:compileIndependentDebugKotlin`.

## Enmienda 061j — bloque de código (2026-12-14)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/WysiwygCodeBlock.kt` | Bloque: superficie agrupada con `shape`, cabecera como fila, sin divisor, área de código en forma de control y leyenda con `TextFieldState`. | RF-686…688, RF-691, RF-692 |
| `app/src/main/java/com/example/ui/CodeLanguageSheet.kt` | Hoja: filas de selección agrupadas del lenguaje de ajustes. | RF-690 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | El código entra en los tipos expresivos. | RF-689 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Pasa la forma del grupo al bloque de código. | RF-689 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` | Caso del código en la racha. | RNF-367 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | La leyenda de código no vuelve a la API legacy. | RNF-368 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante del bloque y de la hoja. | RNF-368 |

### Decisiones

- **D42. La fila de idioma es una fila pulsable del lenguaje**, no un `TextButton`: icono de 22 dp, texto de título y flecha, con la acción de más en 48 dp.
- **D43. El área de código va en `controlShape` sobre `surfaceContainerHigh`.** Es contenido especial dentro de la tarjeta agrupada, como el papel del dibujo; no una tarjeta anidada con su propia cabecera. Alternativa descartada: dejar todo el bloque en `surfaceContainerHigh`, que rompería el color común del grupo.
- **D44. La hoja reutiliza `SettingsSelectionRow`** y su forma agrupada en vez de su fila propia: una sola implementación de opción exclusiva en la app.
- **D45. La leyenda migra con el patrón de 061f/061g/061h** y conserva el borrado con retroceso; se retira la supresión de cabecera.
- **D46. El hueco propio del bloque desaparece.** El grupo reparte 2 dp dentro y 8 dp fuera.

### Estrategia de tests

- `BlockGroupingTest`: código junto a otros expresivos forma un solo grupo.
- `TextFieldStateMigrationInvariantsTest`: el archivo de código no contiene `TextFieldValue`, `VisualTransformation` ni la supresión de cabecera.
- `SheetsSettingsLanguageInvariantsTest`: el bloque usa `groupedCardShape`/`surfaceContainer`/`controlShape` y la forma recibida, no contiene `HorizontalDivider` ni `TextButton`; la hoja usa `SettingsSelectionRow` y no su fila propia.
- `:app:testIndependentDebugUnitTest` con las pruebas dirigidas y `:app:compileIndependentDebugKotlin`.

## Enmienda 061k — bloque de archivo (2026-12-14)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableFileBlock.kt` | Edición: superficie agrupada con `shape`, chip de icono del tema, acción de 48 dp y leyenda con `TextFieldState`. | RF-693, RF-694, RF-697, RF-698 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` (`renderFileBlock`) | Lectura: superficie agrupada y acciones en la fila. | RF-696 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | El archivo entra en los tipos expresivos. | RF-695 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Pasa la forma del grupo al bloque de archivo. | RF-695 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` | Caso del archivo en la racha. | RNF-370 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | La leyenda de archivo no vuelve a la API legacy. | RNF-371 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de superficie y forma. | RNF-371 |

### Decisiones

- **D47. El color elegido sigue en el fondo de la fila** (decidido por el usuario): la forma agrupada se aplica encima y el texto conserva el color actual. Alternativa descartada: moverlo al chip del icono con un tinte de contraste calculado.
- **D48. En lectura las acciones van en la fila, no superpuestas.** Con 48 dp, el overlay tapaba el nombre; dos `IconButton` finales reservan su espacio. Alternativa descartada: padding final a ojo bajo el overlay.
- **D49. El contenedor del icono solo se pinta cuando el bloque está activo**: transparente en reposo y `primaryContainer`/`onPrimaryContainer` con animación al activarse (patrón de `CategoryIcon`); en lectura, icono desnudo. Nada de `primaryContainer` con alfa.
- **D50. La leyenda migra con el patrón de 061f/061g/061h/061j** y conserva el borrado con retroceso; se retira la supresión de cabecera.
- **D51. El hueco propio del bloque desaparece.** El grupo reparte 2 dp dentro y 8 dp fuera.

### Estrategia de tests

- `BlockGroupingTest`: archivo junto a otros expresivos forma un solo grupo.
- `TextFieldStateMigrationInvariantsTest`: el archivo no contiene `TextFieldValue`, `VisualTransformation` ni la supresión de cabecera.
- `SheetsSettingsLanguageInvariantsTest`: el bloque usa `groupedCardShape`/`surfaceContainer` y la forma recibida, no contiene `border(2.dp` ni `RoundedCornerShape(10.dp)`; la lectura usa la misma superficie y sus acciones son botones de 48 dp en la fila.
- `:app:testIndependentDebugUnitTest` con las pruebas dirigidas y `:app:compileIndependentDebugKotlin`.

## Enmienda 061l — bloque marcador (2026-12-15)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/EditableBookmarkBlock.kt` | Edición: superficie agrupada con `shape`, color del usuario en el fondo, contenedor de icono solo activo, tipografía de fila y leyenda con `TextFieldState`. | RF-699, RF-700, RF-703, RF-704 |
| `app/src/main/java/com/example/ui/NoteContentBlockRenderer.kt` (`renderBookmarkBlock`) | Lectura: superficie agrupada, icono desnudo y acciones en la fila. | RF-702 |
| `app/src/main/java/com/example/ui/BlockGrouping.kt` | El marcador entra en los tipos expresivos. | RF-701 |
| `app/src/main/java/com/example/ui/BlockEditor.kt` | Pasa la forma del grupo al bloque marcador. | RF-701 |
| `app/src/test/java/com/example/BlockGroupingTest.kt` | Caso del marcador en la racha. | RNF-373 |
| `app/src/test/java/com/example/TextFieldStateMigrationInvariantsTest.kt` | La leyenda de marcador no vuelve a la API legacy. | RNF-374 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de superficie y forma. | RNF-374 |

### Decisiones

- **D52. El color elegido sigue en el fondo de la fila** (decidido por el usuario en 061k): la forma agrupada se aplica encima.
- **D53. El contenedor del icono solo se pinta cuando el bloque está activo**, con el patrón de `CategoryIcon`; en lectura no hay estado activo y el favicon va desnudo.
- **D54. En lectura las acciones van en la fila, no superpuestas.** Con 48 dp, el overlay tapaba el título; dos `IconButton` finales reservan su espacio.
- **D55. La leyenda migra con el patrón de 061f…061k** y conserva el borrado con retroceso; se retira la supresión de cabecera.
- **D56. El hueco propio del bloque desaparece.** El grupo reparte 2 dp dentro y 8 dp fuera.

### Estrategia de tests

- `BlockGroupingTest`: marcador junto a otros expresivos forma un solo grupo.
- `TextFieldStateMigrationInvariantsTest`: el archivo no contiene `TextFieldValue`, `VisualTransformation` ni la supresión de cabecera.
- `SheetsSettingsLanguageInvariantsTest`: el bloque usa `groupedCardShape`/`surfaceContainer` y la forma recibida, no contiene `border(2.dp` ni `RoundedCornerShape(10.dp)`; la lectura usa la misma superficie y no vuelve al overlay.
- `:app:testIndependentDebugUnitTest` con las pruebas dirigidas y `:app:compileIndependentDebugKotlin`.
