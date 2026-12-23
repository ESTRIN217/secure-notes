# Spec 084 — Top bar del editor Markup con Material 3 Expressive

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

La top bar del editor Markup usa todavía tokens de la paleta de sintaxis VS Code
(`theme.gutterBackground`, `theme.lineNumber`, `theme.comment`, `theme.activeLineBackground`), textos de
11-12 sp, una píldora de búsqueda artesanal con borde y 6 dp de radio, y un chip de modo que usa
`FilterChip`. En pantalla estrecha compiten demasiadas acciones y el literal `" › "` se pinta directamente.
Además, el `Scaffold` ya aplica `statusBarsPadding()` mientras `TopAppBar` conserva sus insets por defecto.

El objetivo es modernizar la chrome del editor con Material 3 Expressive y los tokens semánticos del tema
de la app, sin tocar el lienzo de código (que conserva su paleta de sintaxis), sin duplicar componentes
compartidos y sin perder ninguna acción, texto o `testTag`.

## Usuarios

- Quien edita archivos Markup desde la actividad del editor o desde una pestaña dentro del editor de notas.
- Quien mantiene el editor y necesita que la barra siga el tema de la app y no acumule estilos ad hoc.

## Historias de usuario

- HU-1. Como usuario, quiero que la barra del editor se vea y se comporte como el resto de la app,
  respetando el tema claro, oscuro y el color dinámico.
- HU-2. Como usuario en pantalla estrecha, quiero llegar a Archivos, modo, Guardar y Más sin que la barra
  se apriete, y seguir teniendo acceso a Deshacer y Rehacer desde el menú.
- HU-3. Como usuario en pantalla ancha, quiero ver el buscador centrado y las acciones principales a mano.
- HU-4. Como desarrollador, quiero reutilizar el buscador compartido en `:tema` en la barra del editor en
  vez de crear otro parecido.

## Definiciones

- **Compacto**: ancho de pantalla en dp menor que 600.
- **Expandido**: ancho de pantalla en dp mayor o igual que 600.
- **Chrome del editor**: barra superior y contenedor de pestañas; no incluye el área de edición
  (`MarkupEditorView`), que conserva `SyntaxTheme`.

## Requisitos funcionales

- RF-981. EL SISTEMA expone `SettingsSearchBar` en `:tema/components`, con `placeholder` y
  `clearContentDescription` obligatorios y un `onClick` opcional para usarla como disparador de búsqueda
  en modo solo lectura; `:app` la consume desde `:tema` sin duplicarla y actualiza sus llamadas.
- RF-982. La top bar del editor Markup usa exclusivamente roles de `MaterialTheme.colorScheme` y estilos de
  `MaterialTheme.typography` para su superficie, textos, iconos, chip de modo, píldora de búsqueda y
  estados; no usa `SyntaxTheme` en la chrome.
- RF-983. EL SISTEMA muestra el nombre del archivo actual como título de la barra con
  `titleMediumEmphasized`, una sola línea y elipsis; no pinta el literal `" › "` ni limita el nombre a
  110 dp. Si no hay archivo abierto, la barra no muestra título vacío.
- RF-984. MIENTRAS la pantalla es compacta, EL SISTEMA muestra Archivos, título, selector de modo,
  Guardar y Más; coloca Deshacer y Rehacer como entradas del menú de Más con `enabled = canUndo/canRedo`
  y sin la píldora de búsqueda en línea; una acción de búsqueda con `testTag("topbar_command_center")`
  alterna la barra de búsqueda existente.
- RF-985. MIENTRAS la pantalla es expandida, EL SISTEMA muestra Archivos, título, la píldora centrada de
  búsqueda basada en `SettingsSearchBar` (en solo lectura, al pulsarla alterna la búsqueda), selector de
  modo, Deshacer, Rehacer, Guardar y Más.
- RF-986. EL SISTEMA sustituye el `FilterChip` del selector de modo por un `FilledTonalButton` con icono,
  etiqueta `labelLargeEmphasized` y flecha, conservando el `testTag("toggle_mode_chip")`, el toque que
  alterna edición con dos modos, el desplegable cuando hay más de dos y los `mode_item_<MODO>`.
- RF-987. EL SISTEMA deja los estados deshabilitados de Deshacer/Rehacer a `IconButton(enabled = ...)` y
  retira el teñido manual con `alpha = 0.4f`; Guardar muestra estado de cambios sin guardar con color
  semántico (`primary`) y punto, conservando `appbar_save_btn` y su acción.
- RF-988. EL SISTEMA conserva los `testTag` `appbar_files_btn`, `appbar_undo_btn`, `appbar_redo_btn`,
  `appbar_save_btn`, `appbar_overflow_btn`, `toggle_mode_chip` y todos los `menu_*`, así como las
  acciones, textos y callbacks existentes del menú de desbordamiento.
- RF-989. EL SISTEMA aplica los insets de la barra de estado una sola vez: la `TopAppBar` usa
  `windowInsets = WindowInsets(0)` porque el `Scaffold` ya aplica `statusBarsPadding()`.
- RF-990. EL SISTEMA no añade cadenas nuevas: reutiliza las existentes en los 8 locales del editor,
  incluidos `cd_undo` y `cd_redo` como etiquetas del menú compacto.

## Requisitos no funcionales

- RNF-450. Sin artefactos nuevos en el APK: `:tema` declara `material-icons-core` para el buscador
  compartido, dependencia que ya llega por `:app` y `:editor-markup`; `:tema` sigue sin recursos propios.
- RNF-451. La decisión compacto/expandido está en una función pura con test JVM y existe una invariante
  de fuentes en `:editor-markup` contra tokens de sintaxis, tamaños `sp` fijos y pérdida de `testTag`.
- RNF-452. `:tema:test`, las pruebas de `:editor-markup`, las invariantes y pruebas dirigidas de `:app`,
  y las compilaciones `independent` y `full` según disponibilidad del host quedan en verde.
- RNF-453. Sin cambios de comportamiento en crear/abrir/guardar, búsqueda, formato, menú de archivo o
  envío a notas; el contenido del editor conserva su paleta de sintaxis.

## Casos límite

- Sin archivo abierto: no hay título; en compacto se ve la acción de búsqueda y las acciones restantes.
- Búsqueda visible con consulta: la píldora expandida muestra el texto de búsqueda actual; el icono de
  búsqueda se tiñe con `primary`.
- Dos modos disponibles: tocar el modo alterna edición; más de dos abre el desplegable.
- Deshacer/Rehacer deshabilitados: deshabilitados en `IconButton` (expandido) y en `DropdownMenuItem`
  (compacto), sin cambiar el estado del historial.
- Tema claro, oscuro y dinámico: la chrome sigue el esquema semántico; el código mantiene su paleta.
- Texto grande e idiomas largos: el título y la etiqueta del modo no empujan las acciones; el título se
  recorta con elipsis.

## Fuera de alcance

- Cambiar el lienzo de edición, resaltado de sintaxis, fuente o números de línea.
- Rediseñar `OpenNoteTabBar` de `:app`.
- Reorganizar las acciones del menú de desbordamiento salvo insertar Deshacer/Rehacer en compacto.
- Cambiar `SearchReplaceBar` o `FilesDrawerSheet`.

## Criterios de finalización

- `SettingsSearchBar` vive en `:tema/components` y la usan `:app` y `:editor-markup`.
- La top bar del editor está en su propio archivo, sin tokens de sintaxis ni sp fijos, con reparto
  compacto/expandido y todos los `testTag` intactos.
- Tests puros/invariantes nuevos y suites dirigidas en verde.
- Verificación en dispositivo en ambos anfitriones, claro/oscuro y rotación.
