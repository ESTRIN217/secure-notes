# Spec 085 — Zona inferior del editor Markup con Material 3 Expressive

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

La zona inferior del editor Markup está formada por dos tiras dentro de la `Column` de
`MarkupEditorApp`: `QuickSymbolBar` (acciones y símbolos de inserción, solo en edición con archivo
abierto) y la barra de estado (posición del cursor, líneas, lenguaje y zoom). Ambas usan todavía
tokens de la paleta de sintaxis (`theme.gutterBackground`, `theme.background`, `theme.keyword`,
`theme.function`, `theme.lineNumber`, `theme.text`), tamaños fijos en `sp` (11, 12 y 15 sp),
`JetBrainsMono` para toda la chrome, formas ad hoc (`RoundedCornerShape(4.dp/6.dp)`) y `IconButton`
de 24 dp para el zoom, por debajo del objetivo táctil de 48 dp.

La top bar ya habla el lenguaje de Material 3 Expressive y usa solo roles semánticos del tema de la
app (spec 084); la zona inferior quedó con el lenguaje anterior y rompe la coherencia de la chrome.
El objetivo es modernizar las dos tiras con los tokens semánticos de `MaterialTheme`, tipografía y
formas del tema, objetivo táctil accesible y reparto compacto/expandido en la barra de estado, sin
tocar el lienzo de código (que conserva su paleta de sintaxis), sin cambios de comportamiento y sin
perder ninguna acción, texto ni `testTag`.

## Usuarios

- Quien edita archivos Markup desde la actividad del editor o desde una pestaña dentro del editor
  de notas.
- Quien mantiene el editor y necesita que la chrome inferior siga el tema de la app (claro, oscuro y
  color dinámico) y no acumule estilos ad hoc.

## Historias de usuario

- HU-1. Como usuario, quiero que la barra de símbolos y la de estado se vean como el resto de la app
  y respeten el tema claro, oscuro y dinámico.
- HU-2. Como usuario, quiero que los botones de la zona inferior sean fáciles de pulsar sin cambiar
  el aspecto compacto de las tiras.
- HU-3. Como usuario en pantalla estrecha, quiero que la barra de estado no se apriete ni desborde
  con textos largos o tamaño de letra grande, conservando lenguaje y zoom a mano.
- HU-4. Como desarrollador, quiero que la chrome inferior use una pieza pura para decidir compacto o
  expandido y que una invariante impida volver a meter tokens de sintaxis o `sp` fijos en ella.

## Definiciones

- **Zona inferior**: `QuickSymbolBar` y la barra de estado del editor.
- **Chrome inferior**: ambas tiras; no incluye el lienzo de edición (`MarkupEditorView`), que conserva
  su `SyntaxTheme`.
- **Compacto**: ancho de pantalla en dp menor que 600.
- **Expandido**: ancho de pantalla en dp mayor o igual que 600.

## Requisitos funcionales

- RF-991. EL SISTEMA extrae la barra de estado a su propio componente `MarkupEditorStatusBar` y
  `MarkupEditorApp` solo lo compone pasándole el estado y los callbacks; la barra de símbolos
  (`QuickSymbolBar`) deja de recibir el tema de sintaxis.
- RF-992. EL SISTEMA usa en la chrome inferior exclusivamente roles de `MaterialTheme.colorScheme`,
  estilos de `MaterialTheme.typography` y formas de `MaterialTheme.shapes` o `badgeShape`; no usa
  tokens de `SyntaxTheme` ni tamaños fijos en `sp`. Puede conservar la familia monoespaciada solo
  para símbolos y valores numéricos.
- RF-993. LA BARRA DE SÍMBOLOS muestra las acciones TAB, comentar, duplicar y borrar línea como
  chips tonales con icono y etiqueta (`secondaryContainer`/`onSecondaryContainer`, forma
  `shapes.small`) y los símbolos como teclas compactas (`surfaceContainerHighest`/`onSurface`,
  forma `shapes.small`) dentro de la fila con desplazamiento horizontal; la superficie usa
  `surfaceContainer`.
- RF-994. LA BARRA DE SÍMBOLOS conserva los `testTag` `symbol_tab`, `action_toggle_comment`,
  `action_duplicate_line`, `action_delete_line` y `symbol_key_<símbolo>`, las etiquetas existentes
  y los callbacks de inserción, indentación, comentario, duplicado y borrado.
- RF-995. LA BARRA DE ESTADO usa `surfaceContainerLow`, muestra a la izquierda la posición del cursor
  (y el número de líneas si está expandida) con tipografía del tema y a la derecha la insignia de
  lenguaje y los controles de zoom; los textos usan `onSurfaceVariant`.
- RF-996. LA BARRA DE ESTADO presenta el lenguaje actual como un chip tonal clicable con forma
  `badgeShape`, color `secondaryContainer`/`onSecondaryContainer`, una sola línea con elipsis y
  `testTag("status_lang_badge")`; al pulsarlo abre el selector de lenguaje.
- RF-997. LA BARRA DE ESTADO presenta el zoom con dos `IconButton` de objetivo táctil de al menos
  48 dp, conservando `testTag("zoom_out_btn")` y `testTag("zoom_in_btn")`, con las cadenas
  `zoom_out` y `zoom_in` como descripción accesible.
- RF-998. EL SISTEMA decide compacto o expandido en una función pura `statusBarLayoutFor` con umbral
  600 dp: en compacto la barra muestra cursor, lenguaje y zoom; en expandido añade el número de
  líneas y el valor del tamaño de fuente.
- RF-999. EL SISTEMA conserva la colocación actual de ambas tiras dentro de la `Column` del
  `Scaffold`, sin duplicar insets de barras del sistema ni del teclado.
- RF-1000. EL SISTEMA no añade cadenas nuevas: reutiliza las existentes en los 8 locales del editor
  (`status_cursor`, `status_lines`, `status_font_size`, `zoom_in`, `zoom_out`, `qsb_*`).

## Requisitos no funcionales

- RNF-454. Sin artefactos ni dependencias nuevas en el APK: la chrome inferior usa Material 3,
  `:tema` y los iconos ya declarados por `:editor-markup`.
- RNF-455. La decisión compacto/expandido tiene test JVM puro y existe una invariante de fuentes en
  `:editor-markup` que rechaza tokens de `SyntaxTheme`, `sp` fijos, pérdida de `testTag` y la barra
  de estado inline en `MarkupEditorApp`.
- RNF-456. Las pruebas de `:editor-markup`, las invariantes dirigidas de `:app` y las compilaciones
  `independent` y `full` según disponibilidad del host quedan en verde.
- RNF-457. Sin cambios de comportamiento en inserción de símbolos, indentación, comentario,
  duplicado/borrado de línea, zoom, selección de lenguaje ni guardado; el contenido del editor
  conserva su paleta de sintaxis.

## Casos límite

- Sin archivo abierto o en modo vista: `QuickSymbolBar` no se muestra; la barra de estado tampoco,
  como hasta ahora.
- Pantalla compacta (<600 dp): la barra de estado omite número de líneas y valor de tamaño, pero
  conserva cursor, lenguaje y ambos botones de zoom.
- Nombres de lenguaje largos: la insignia se recorta con elipsis en una línea sin empujar al zoom.
- Zoom en el mínimo o máximo: los botones siguen habilitados igual que hoy; el valor se actualiza.
- Tema claro, oscuro y dinámico: la chrome inferior sigue el esquema semántico; el código mantiene su
  paleta.
- Texto grande e idiomas largos: la tipografía escala sin tamaños fijos y la barra evita literales
  decorativos.

## Fuera de alcance

- Cambiar la top bar, `SearchReplaceBar` o `FilesDrawerSheet` (specs 084 y anteriores).
- Cambiar el lienzo de edición, resaltado de sintaxis, fuente o números de línea.
- Rediseñar el diálogo `LanguageSelectorDialog` ni añadir más símbolos o acciones a la barra.
- Reorganizar las acciones del menú de desbordamiento.

## Criterios de finalización

- La barra de estado vive en `MarkupEditorStatusBar.kt` y `QuickSymbolBar.kt` no usa `SyntaxTheme`.
- La zona inferior no tiene tokens de sintaxis, `sp` fijos ni `IconButton` de 24 dp; conserva todos
  los `testTag` y las acciones existentes.
- `MarkupBottomBarInvariantsTest` cubre la decisión compacto/expandido y las invariantes de fuentes.
- `:editor-markup:test`, pruebas dirigidas de `:app` y compilación de los flavors disponibles en el
  host quedan en verde.
