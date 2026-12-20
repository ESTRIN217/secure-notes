# Plan 053 — Lenguaje visual de ajustes en las hojas modales

Spec: `specs/053-lenguaje-ajustes-en-hojas/spec.md` (aprobada 2026-12-11).
Solo cambio visual: no se toca ningún callback, texto, `testTag`, orden de opción ni cierre de hoja
(RF-482).

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/MainListScreen.kt` | Hoja de ordenar: título `titleLarge`, tres filas agrupadas 2 dp y `SortOptionRow` con `Surface` + check primario. | RF-473, RF-474, RF-481, RF-482 |
| `app/src/main/java/com/example/ui/BlockSheetGrouping.kt` (nuevo) | Regla pura de agrupación por `dividerBefore`, genérica y sin Compose. | RF-475 |
| `app/src/main/java/com/example/ui/BlockOptionsSheet.kt` | Agrupa acciones y pinta filas agrupadas conservando habilitado, interruptor y peligro. `BlockOptionsSheetDivider` sigue público. | RF-475, RF-476, RF-477, RF-481, RF-482 |
| `app/src/main/java/com/example/ui/MoreFormattingSheet.kt` | Cabeceras con `SettingsSectionHeader` y tarjetas de comando agrupadas por fila y columna con `gridCardShape`. | RF-478, RF-481 |
| `app/src/main/java/com/example/ui/NoteEditorSheets.kt` | Hoja de añadir archivo: `SettingsActionRow` para imagen/vídeo/archivo y `SettingsGroupedCard` para el grabador. | RF-479, RF-480, RF-481 |
| `app/src/main/java/com/example/ui/settings/SettingsComponents.kt` | Sin cambios: se reutilizan `SettingsActionRow`, `SettingsGroupedCard`, `SettingsSectionHeader`, `groupedCardShape` y `groupedRowShape`. | RNF-266 |
| `app/src/test/java/com/example/BlockSheetGroupingTest.kt` (nuevo) | Casos de la agrupación pura. | RF-475 |
| `app/src/test/java/com/example/GroupedShapeTest.kt` | Añadir la forma de fila de la cuadrícula (2 columnas, fila impar, fila de uno). | RF-478 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` (nuevo) | Invariante de fuentes: las hojas migradas usan el lenguaje compartido y no vuelven a `OutlinedCard`/divisores entre filas. | RNF-267 |
| `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt` | Retirar `MoreFormattingSheet.kt` de `filesWithoutRows` (ahora sí usa componentes compartidos). | RNF-267 |
| `MEMORY.md` | Estado al cerrar la spec. | — |

## Funciones puras

1. `groupByDivider(items: List<T>, startsGroup: (T) -> Boolean): List<List<T>>` en
   `BlockSheetGrouping.kt`. Genérica a propósito: el test la ejercita con cadenas y no arrastra
   `ImageVector` ni Compose a la prueba.
2. `gridCardShape(index: Int, total: Int, columns: Int = 2): RoundedCornerShape` en
   `MoreFormattingSheet.kt` (`internal`, para poder probarla). Combina el índice de fila y de
   columna: una esquina solo es exterior si lo es en los dos ejes. `RoundedCornerShape` es Compose
   UI, no Android: se prueba sin Robolectric, igual que `groupedCardShape` en `GroupedShapeTest`.
3. Se reutilizan `groupedCardShape(index, count)` y `groupedRowShape(index, count)` existentes;
   sus radios exterior/interior pasan a constantes compartidas para que `gridCardShape` no los
   repita.

## Algoritmo en pseudocódigo

```
groupByDivider(items, startsGroup):
    grupos = []
    actual = []
    para item en items:
        si startsGroup(item) y actual no está vacío:
            grupos += actual
            actual = []
        actual += item
    si actual no está vacío:
        grupos += actual
    devolver grupos
```

- Un `dividerBefore` en la primera acción se ignora: no crea un grupo vacío (caso límite de la spec).
- Cada grupo se pinta con `groupedCardShape(indexDentroDelGrupo, tamañoDelGrupo)` y 2 dp entre filas.
- Entre grupos: 8 dp. Sin `HorizontalDivider` entre filas del mismo grupo.

```
gridCardShape(index, total, columns = 2):
    si total <= 1: devolver forma exterior completa
    filas = techo(total / columns)
    fila = index / columns
    columna = index % columns
    tamañoÚltimaFila = total - (filas - 1) * columns
    últimaColumna = si fila == filas - 1: tamañoÚltimaFila - 1 si no columns - 1
    esquina(extremoVertical, extremoHorizontal):
        devolver exterior si los dos son extremo; si no, unión
    devolver forma(
        arribaIzquierda = esquina(fila == 0, columna == 0),
        arribaDerecha = esquina(fila == 0, columna == últimaColumna),
        abajoIzquierda = esquina(fila == filas - 1, columna == 0),
        abajoDerecha = esquina(fila == filas - 1, columna == últimaColumna)
    )
```

- Solo los cuatro extremos de la cuadrícula tienen esquina exterior; las uniones entre tarjetas
  (horizontal y vertical) son de 6 dp.
- La última fila con un solo elemento lo trata como si fuera a la vez primera y última columna, así
  que conserva sus dos esquinas exteriores.
- Separación de 2 dp en los dos ejes para que las uniones se lean como un solo grupo.

## Interfaz visible

- **Ordenar notas**: título `titleLarge`; tres tarjetas `surfaceContainer` agrupadas (0/3, 1/3, 2/3)
  separadas 2 dp; icono 22 dp y check en `primary` solo en la opción activa.
- **Opciones de bloque**: título `titleLarge`; grupos de tarjetas `surfaceContainer`; icono
  `primary` (o `error` si peligro, atenuado si deshabilitado); interruptor a la derecha cuando
  la acción lo lleva.
- **Insertar bloque**: cabecera de sección compartida; cuadrícula de 2 columnas con tarjetas
  `surfaceContainer` sin borde, unidas por fila y por columna.
- **Añadir archivo**: título `titleLarge`; grupo de 2 (imagen, vídeo), tarjeta especial con el
  grabador de voz, grupo de 1 (archivo externo).

## Decisiones justificadas

- **D1. Filas locales en ordenar y bloques; componentes compartidos solo donde encajan.**
  `SettingsActionRow` no tiene interruptor, deshabilitado ni peligro, y la fila de selección no es
  una fila de acción. Ampliar la API compartida obligaría a tocar ajustes por un cambio visual.
  Alternativa descartada: añadir `enabled`, `trailingContent` y color de título a
  `SettingsActionRow`; se descarta por riesgo en las pantallas de ajustes ya verificadas.
- **D2. Agrupación genérica en su propio archivo.** Alternativa descartada:
  `List<BlockSheetAction>` como parámetro; arrastraría `ImageVector`/Compose al test puro.
- **D3. Forma de la cuadrícula como función pura.** Combina fila y columna: la esquina solo es
  exterior si lo es en los dos ejes. Alternativa descartada: calcularla dentro del lambda de
  `itemsIndexed`; no se podría probar sin UI y un número impar se rompería sin aviso. Alternativa
  descartada para el agrupado: unir solo por fila (dejaría cortes verticales entre filas).
- **D4. `SettingsSectionHeader` en la cuadrícula.** Es la cabecera del lenguaje compartido;
  alternativa descartada: conservar `GridSectionTitle` (sería otro estilo más en la misma hoja).
- **D5. Sin cadenas nuevas.** Se reutilizan las existentes en los 9 locales (RNF-263).
- **D6. `BlockOptionsSheetDivider` se conserva.** Lo usan `EditableAudioBlock` y
  `EditableTableBlock` dentro de `contentAfterActions`; retirarlo rompería esos contenidos.
- **D7. Iconos de acción en `primary`.** Decidido por el usuario; `error` para peligro y alpha 0.38
  para deshabilitado.

## Detalles de implementación

- `MainListScreen.kt`: `SortOptionRow` gana `shape: RoundedCornerShape`; se retira `OutlinedCard`,
  el borde y `CardDefaults` solo de esa fila (el resto del archivo conserva sus tarjetas).
- `BlockOptionsSheet.kt`: `BlockSheetActionRow(action, shape)` pasa a
  `Surface(onClick, enabled, shape, surfaceContainer)` con padding 18/14; el clic de fila y el del
  interruptor llaman a `onClick()` como hoy.
- `MoreFormattingSheet.kt`: `items(...)` → `itemsIndexed(...)`; separación de 2 dp en los dos ejes;
  iconos de comando en `primary`. `SettingsComponents.kt` expone los radios exterior/interior del
  grupo como constantes para que `gridCardShape` no repita `22.dp`/`6.dp`.
- `NoteEditorSheets.kt`: se elimina `AttachmentOptionCard`; `VoiceRecorderPanel` deja de tener
  tarjeta propia y su contenido va dentro de `SettingsGroupedCard(0, 1)`; fuera
  `HorizontalDivider` (el `OutlinedCard` de la vista previa del fondo de la paleta se queda).

## Estrategia de tests

- Rojos primero (JVM puros, sin Robolectric):
  - `BlockSheetGroupingTest`: lista vacía, sin divisores, divisor inicial ignorado, divisores
    consecutivos, varios grupos, grupos de uno.
  - `GroupedShapeTest`: cuadrícula 2×2 (cada esquina exterior en su tarjeta), fila intermedia
    totalmente interna, fila impar final, fila de uno.
  - `SheetsSettingsLanguageInvariantsTest`: recorta el cuerpo de cada función y falla si:
    - `SortOptionRow` no usa `groupedCardShape` o vuelve a `OutlinedCard`;
    - `BlockOptionsSheet` no usa la agrupación y la forma agrupada;
    - `MoreFormattingSheet` no usa `SettingsSectionHeader`/`groupedRowShape` o vuelve a `OutlinedCard`;
    - `NoteEditorVoiceFileSheet` no usa `SettingsActionRow`/`SettingsGroupedCard`.
- Comandos:
  - `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.BlockSheetGroupingTest" --tests "com.example.GroupedShapeTest" --tests "com.example.SheetsSettingsLanguageInvariantsTest"`
  - `./gradlew :app:compileIndependentDebugKotlin`
- La suite completa con capturas sigue siendo de CI x86_64 (RNF-268); aquí se corren las pruebas
  puras dirigidas.
- Revisión visual en dispositivo por el usuario antes de cerrar.

## Cobertura de RF

| RF | Dónde |
|---|---|
| RF-473, RF-474 | `MainListScreen.kt` |
| RF-475, RF-476, RF-477 | `BlockOptionsSheet.kt` + `BlockSheetGrouping.kt` |
| RF-478 | `MoreFormattingSheet.kt` |
| RF-479, RF-480 | `NoteEditorSheets.kt` |
| RF-481 | Las cuatro hojas |
| RF-482 | Sin cambios de comportamiento; lo vigilan las pruebas existentes y la revisión visual |
| RNF-263…268 | Sin cadenas/deps/colores nuevos; forma compartida; invariante; independent en verde |

## Enmienda 053a — superficies de `ChatSessionCard` (2026-12-11)

Aprobada tras la verificación de la spec. Mismo lenguaje, ahora en las tarjetas de sesión y en su menú.

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/ChatHistoryScreen.kt` | `ChatSessionCard` recibe `shape`; las dos secciones del historial usan `itemsIndexed` y 2 dp; el menú ⋮ pasa a `SettingsActionRow` agrupadas. | RF-483…486 |
| `app/src/main/java/com/example/ui/ChatSearchScreen.kt` | Lista de búsqueda con `itemsIndexed` y 2 dp. | RF-483, RF-484 |
| `app/src/main/java/com/example/ui/chat/AssistantRail.kt` | Rail con `itemsIndexed` sobre fijadas + resto. | RF-483, RF-484 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de la enmienda. | RNF-269 |

### Decisiones

- **D8. La sesión activa se marca sin borde.** El borde de 1 dp rompe la unión de las esquinas agrupadas y el lenguaje de ajustes no usa bordes. Alternativa descartada: mantener el borde solo cuando el grupo tiene un elemento.
- **D9. El menú ⋮ reutiliza `SettingsActionRow`.** `iconTint` primario y de error para la acción destructiva. Alternativa descartada: una fila propia como la de bloques; aquí no hay interruptor ni deshabilitado.
- **D10. Agrupación por sección.** En el historial, fijadas y resto son grupos independientes porque entre ellas hay cabecera y divisor; en el rail y la búsqueda, una sola lista.

### Estrategia de tests

- `GroupedShapeTest` ya cubre la forma agrupada.
- `SheetsSettingsLanguageInvariantsTest` vigila: `ChatSessionCard` recibe `shape` y no vuelve al borde; las tres listas usan `itemsIndexed`; `SheetAction` usa `SettingsActionRow`.
- `./gradlew :app:compileIndependentDebugKotlin` + pruebas dirigidas + revisión visual en dispositivo.

## Enmienda 053b — hoja de archivos del editor y diálogo de etiquetas (2026-12-12)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-de-codigo/src/main/java/com/estrin217/editordecodigo/ui/theme/GroupedShapes.kt` (nuevo) | Forma agrupada local del editor: el módulo no puede depender de `:app`. | RNF-270 |
| `editor-de-codigo/src/main/java/com/estrin217/editordecodigo/ui/components/FilesDrawerSheet.kt` | Buscador redondeado, cabecera de sección, filas agrupadas a 2 dp y sin divisor; fuera la monoespaciada. | RF-487…489 |
| `editor-de-codigo/src/test/java/com/estrin217/editordecodigo/GroupedShapesTest.kt` (nuevo) | Casos de la forma agrupada local. | RNF-270 |
| `app/src/main/java/com/example/ui/ManageTagsDialog.kt` | Superficie redondeada sin borde, etiquetas agrupadas y acciones de 48 dp. | RF-490…492 |
| `app/src/main/java/com/example/ui/TagDialogParts.kt` (nuevo) | Superficie, campo de nombre y selector de color comunes a crear/editar etiqueta. | RF-493, RF-494 |
| `app/src/main/java/com/example/ui/CreateTagDialog.kt` | Diálogo de crear etiqueta con el lenguaje compartido. | RF-493 |
| `app/src/main/java/com/example/ui/EditTagDialog.kt` | Diálogo de editar etiqueta con el mismo lenguaje. | RF-494 |
| `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt` | `ManageTagsDialog.kt` entra en la lista vigilada. | RNF-272 |

### Decisiones

- **D11. Forma agrupada local en el editor.** La dirección de dependencia (`:app` → `:editor-de-codigo`) impide usar `SettingsComponents`. Alternativa descartada: mover el catálogo de formas a `:tema`; obligaría a cambiar decenas de imports de ajustes por un cambio visual.
- **D12. Fuera la monoespaciada de la fila de archivo.** El usuario pidió el lenguaje al 100 %; `JetBrainsMono` se queda solo donde es identidad del editor (nombre del fichero abierto en el editor, no en la hoja).
- **D13. Objetivo de 48 dp en las acciones de etiqueta.** Mínimo M3; el borrado de archivo del editor conserva su densidad de 32 dp para no inflar la fila.
- **D14. El `AlertDialog` de confirmación de borrado se conserva.** No es el diálogo de gestión.
- **D15. Partes comunes de los diálogos de etiqueta en `TagDialogParts.kt`.** Crear y editar comparten superficie, campo de nombre y selector de color. Alternativa descartada: duplicar el bloque en los dos archivos.

### Estrategia de tests

- `:editor-de-codigo:testDebugUnitTest --tests "com.estrin217.editordecodigo.GroupedShapesTest"` (rojo → verde).
- `:app:testIndependentDebugUnitTest --tests "com.example.SettingsComponentsInvariantsTest"` con `ManageTagsDialog.kt` en la lista.
- `:app:compileIndependentDebugKotlin` + revisión visual en dispositivo.

## Enmienda 053c — hoja de color de texto y fondo (2026-12-20)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/TextBgColorSheet.kt` | Hoja con cabeceras de sección, paleta agrupada, filas de acción y selector HSV en tarjeta; sin divisor ni botones con borde. | RF-495…500 |
| `app/src/main/res/values*/strings.xml` (9 idiomas) | Descripción accesible de la muestra con su hex. | RNF-274 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de la enmienda. | RNF-276 |

### Decisiones

- **D16. La paleta es contenido de una tarjeta agrupada, no filas de selección.** Las 16 muestras caben en una rejilla y una fila por color haría la hoja larguísima; la tarjeta conserva el aspecto de ajustes sin cambiar la interacción (pulsar aplica el color). Alternativa descartada: `SettingsSelectionRow` por color.
- **D17. El selector HSV se expande desde una fila de acción.** La fila alterna el selector y su chevron anuncia el estado; el picker vive en una tarjeta de contenido especial como el grabador de voz de la hoja de adjuntos. Alternativa descartada: una hoja aparte, que perdería la continuidad con la paleta.
- **D18. La muestra conserva un anillo de contorno.** El blanco y los tonos muy claros desaparecerían sobre la tarjeta; el anillo usa `outlineVariant` del tema, no un color literal. Alternativa descartada: sin anillo y con un fondo de contraste fijo.
- **D19. Objetivo de 48 dp con círculo interior de 36 dp.** El mínimo táctil M3 no cambia el tamaño visible del color. Alternativa descartada: agrandar el círculo a 48 dp, que dejaría 2 dp entre muestras.

### Estrategia de tests

- `:app:testIndependentDebugUnitTest --tests "com.example.SheetsSettingsLanguageInvariantsTest"` (rojo → verde).
- `:app:compileIndependentDebugKotlin`.
- Revisión visual en dispositivo verificada por el usuario (2026-12-20).

## Enmienda 053d — hoja de fuente y tamaño (2026-12-20)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/FontSizeSheet.kt` | Secciones con cabecera compartida, familias y tamaños como filas agrupadas a 2 dp; fuera el divisor y los textos pulsables. | RF-501…505 |
| `app/src/main/java/com/example/ui/settings/SettingsComponents.kt` | `SettingsActionRow` gana `titleFontFamily` opcional para previsualizar la familia en el título. | RNF-277 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante de la enmienda. | RNF-279 |

### Decisiones

- **D20. La familia se previsualiza en el título de la fila.** El nombre «Serif» se ve en serif; el parámetro es opcional y el resto de filas conserva la tipografía del tema. Alternativa descartada: un «Aa» líder, que exigía otro hueco en la fila y no probaba la familia sobre el texto real.
- **D21. Sin marca de selección.** La hoja no conoce la familia ni el tamaño activos; derivarlos del texto en el cursor sería otro cambio de comportamiento. Alternativa descartada: `SettingsSelectionRow` con `selected = false` en todas, que mentiría al lector de pantalla.
- **D22. Filas de acción, no de selección.** Cada fila aplica y cierra, como hoy; el grupo usa `groupedCardShape(index, count)` para que solo los extremos conserven las esquinas exteriores.

### Estrategia de tests

- `:app:testIndependentDebugUnitTest --tests "com.example.SheetsSettingsLanguageInvariantsTest"` (rojo → verde).
- `:app:compileIndependentDebugKotlin`.
- Revisión visual en dispositivo verificada por el usuario (2026-12-20).


## Enmienda 053e — selector de notas compartido (2026-12-20)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/NotePickerSheet.kt` (nuevo) | Una sola UI de selección de notas: hoja, buscador, filas agrupadas y envoltorios del enlace inline y del asistente; filtro local puro. | RF-506…510 |
| `app/src/main/java/com/example/ui/PageLinkNotePickerSheet.kt` | Se elimina: su contenido se mueve al archivo compartido. | RF-510 |
| `app/src/main/java/com/example/ui/AiChatScreen.kt` | Se retiran `NoteAttachmentSheet` y su constante de lista. | RF-509, RF-510 |
| `app/src/test/java/com/example/NotePickerFilterTest.kt` (nuevo) | Casos del filtro puro (nota actual, borradas, título, contenido y sin coincidencias). | RNF-281 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante actualizada a la ruta nueva y al enlace inline. | RNF-282 |

### Decisiones

- **D23. UI compartida con envoltorios que conservan las firmas.** El llamante del enlace inline no cambia y cada hoja mantiene su flujo de datos. Alternativa descartada: que los llamantes usen directamente la hoja compartida, que obligaría a repetir parámetros en tres usos.
- **D24. El filtro del enlace inline se extrae a una función pura.** Se prueba sin Robolectric y el envoltorio la usa con `remember`. Alternativa descartada: filtrar dentro de la hoja compartida, que mezclaría el flujo local con el del ViewModel.
- **D25. Una sola hoja de estado, solo oculto o expandido.** Unifica el comportamiento del asistente y evita la API obsoleta `rememberModalBottomSheetState`. Alternativa descartada: parametrizar el estado, que mantiene dos comportamientos distintos.
- **D26. La vista previa se muestra en las dos hojas.** El enlace inline gana el subtítulo del asistente y las dos quedan idénticas. Alternativa descartada: ocultar el subtítulo en el enlace inline.

### Estrategia de tests

- `NotePickerFilterTest` (JVM) en rojo → verde.
- `:app:testIndependentDebugUnitTest --tests "com.example.SheetsSettingsLanguageInvariantsTest" --tests "com.example.SettingsComponentsInvariantsTest"`.
- `:app:compileIndependentDebugKotlin`.
- Revisión visual en dispositivo verificada por el usuario (2026-12-20).

## Enmienda 053f — diálogo de ecuación (2026-12-20)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/TagDialogParts.kt` | `TagDialogShell` pasa a llamarse `SettingsDialogShell`, con la misma superficie genérica. | RNF-283 |
| `app/src/main/java/com/example/ui/CreateTagDialog.kt` / `EditTagDialog.kt` | Llamada al shell renombrado. | RNF-283 |
| `app/src/main/java/com/example/ui/NoteEditorDialogs.kt` | `EquationDialog` deja `AlertDialog`: campo redondeado, vista previa en tarjeta y acciones al pie. | RF-511…515 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Renombrado y cobertura del diálogo de ecuación. | RNF-285 |

### Decisiones

- **D27. Un solo shell para los diálogos del lenguaje.** `SettingsDialogShell` vive en `TagDialogParts.kt` y lo usan etiquetas y ecuación; renombrarlo no cambia su cuerpo. Alternativa descartada: duplicar la superficie en `NoteEditorDialogs.kt`.
- **D28. El campo usa el contenedor alto y el borde solo con foco.** Igual que el campo de etiqueta: forma de 16 dp, `surfaceContainerHigh` y borde no enfocado transparente. Alternativa descartada: el `OutlinedTextField` por defecto.
- **D29. La vista previa va en la tarjeta agrupada, sin recuadro interior.** El LaTeX se pinta directamente sobre la tarjeta con scroll horizontal. Alternativa descartada: conservar la `Surface` con `surfaceVariant` dentro de la tarjeta.

### Estrategia de tests

- `:app:testIndependentDebugUnitTest --tests "com.example.SheetsSettingsLanguageInvariantsTest"` (rojo → verde).
- `:app:compileIndependentDebugKotlin`.
- Revisión visual en dispositivo verificada por el usuario (2026-12-20).

## Enmienda 053g — diálogo de más opciones de la nota (2026-12-20)

### Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/MoreOptionsDialog.kt` | Shell compartido, fecha como texto, cabecera de compartir y borrar como fila de error; fuera borde, chip y divisor. | RF-516…521 |
| `app/src/test/java/com/example/SheetsSettingsLanguageInvariantsTest.kt` | Invariante del diálogo de más opciones. | RNF-288 |

### Decisiones

- **D30. El título y la superficie salen de `SettingsDialogShell`.** Es el mismo shell de los diálogos de etiqueta y ecuación, así que no hay un tercer estilo de diálogo. Alternativa descartada: mantener el `OutlinedCard` quitándole solo el borde.
- **D31. La fecha pasa a texto secundario.** El chip no pertenece al lenguaje y la fecha es información de apoyo. Alternativa descartada: `SettingsBadge`, pensada para valores compactos dentro de filas.
- **D32. Las acciones rápidas se quedan como botones de icono en su tarjeta.** Es contenido especial y convertir cada una en fila triplicaría la altura del diálogo. Alternativa descartada: `SettingsSwitchRow` para fijar, favorita y archivar.

### Estrategia de tests

- `:app:testIndependentDebugUnitTest --tests "com.example.SheetsSettingsLanguageInvariantsTest"` (rojo → verde).
- `:app:compileIndependentDebugKotlin`.
- Revisión visual en dispositivo verificada por el usuario (2026-12-20).
