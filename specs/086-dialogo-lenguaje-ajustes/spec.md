# Spec 086 — Diálogo de resaltado de sintaxis con el lenguaje de ajustes

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

El diálogo `LanguageSelectorDialog` del editor Markup (el que abre la insignia de lenguaje de la
barra de estado) sigue usando `AlertDialog`, un `OutlinedTextField` heredado, un `Row` de selección
artesanal con `RoundedCornerShape(8.dp)` y un `Icon` de check pintado a mano. La spec 083 llevó las
piezas base del lenguaje de ajustes a `:tema/components` y migró `NewFileDialog`, pero dejó fuera este
diálogo porque sus filas de selección vivían en `:app`.

El objetivo es aplicar el lenguaje de ajustes al diálogo (`SettingsDialogShell`, `SettingsSearchBar`,
filas de selección agrupadas) sin cambiar su búsqueda, selección, textos ni `testTag`. Para poder
reutilizar `SettingsSelectionRow` sin duplicarlo ni invertir la dependencia `:app` →
`:editor-markup` → `:tema`, la fila de selección compartida pasa a `:tema/components`.

## Usuarios

- Quien cambia el lenguaje de resaltado desde la barra de estado del editor Markup.
- Quien mantiene la interfaz y necesita una sola fila de selección para `:app` y `:editor-markup`.

## Historias de usuario

- HU-1. Como usuario, quiero que el diálogo de lenguajes se vea como los demás diálogos y hojas de la
  app.
- HU-2. Como usuario, quiero seguir buscando lenguajes y viendo cuál está seleccionado con las mismas
  acciones y etiquetas.
- HU-3. Como desarrollador, quiero compartir la fila de selección entre `:app` y `:editor-markup` sin
  copiarla.

## Definiciones

- **Lenguaje de ajustes**: superficie redondeada de 28 dp, buscador en píldora, filas agrupadas con
  forma `groupedCardShape` y selección con `secondaryContainer`.
- **Diálogo de resaltado de sintaxis**: `LanguageSelectorDialog` de `:editor-markup`.

## Requisitos funcionales

- RF-1001. EL SISTEMA expone `SettingsSelectionRow` en `:tema/components` como única implementación,
  consumida por `:app` y `:editor-markup`, con la misma semántica de opción de radio, forma agrupada,
  colores de selección e icono de check.
- RF-1002. EL SISTEMA conserva el aspecto y comportamiento actual de `:app` al cambiar solo el
  origen de `SettingsSelectionRow`; las pantallas y hojas de ajustes existentes siguen importándola
  desde `:tema`.
- RF-1003. `LanguageSelectorDialog` usa `SettingsDialogShell` como superficie, con el título
  `syntax_title` y el cierre `close` al pie.
- RF-1004. `LanguageSelectorDialog` usa `SettingsSearchBar` para filtrar lenguajes por nombre,
  extensión principal o extensiones, conservando `testTag("search_language_input")`.
- RF-1005. `LanguageSelectorDialog` presenta cada lenguaje con `SettingsSelectionRow`: título
  `displayName`, subtítulo con `.extensión (extensiones)`, estado seleccionado cuando coincide con el
  lenguaje actual, forma `groupedCardShape(index, total)` y `testTag("lang_item_<fileExtension>")`.
- RF-1006. AL pulsar una fila, EL SISTEMA invoca `onSelectLanguage` con ese lenguaje y después
  `onDismiss`; al cerrar con el botón o tocando fuera se invoca `onDismiss` sin seleccionar.
- RF-1007. EL SISTEMA no añade cadenas nuevas: reutiliza `syntax_title`, `syntax_search_hint`,
  `cd_clear`, `close` y `selected_cd` en los locales existentes.
- RF-1008. EL SISTEMA conserva la lista desplazable de lenguajes con claves estables y sin perder la
  agrupación de filas al filtrar.

## Requisitos no funcionales

- RNF-458. Sin dependencias ni artefactos nuevos en el APK; los módulos y dependencias actuales
  bastan.
- RNF-459. La dirección de dependencias se conserva: `:app` → `:editor-markup` → `:tema`; ningún
  módulo depende de `:app`.
- RNF-460. Existe una invariante de fuentes en `:editor-markup` que verifica el uso de las piezas
  compartidas y los `testTag` en `LanguageSelectorDialog`.
- RNF-461. Las pruebas de `:tema` y `:editor-markup`, las invariantes dirigidas de `:app` y las
  compilaciones de los flavors disponibles en el host quedan en verde.

## Casos límite

- Búsqueda vacía: se muestran todos los lenguajes.
- Búsqueda sin coincidencias: lista vacía, sin filas y sin error.
- Lenguaje actual fuera del filtro: ninguna fila muestra selección hasta limpiar la búsqueda.
- Nombres o extensiones largas: las filas recortan el texto con elipsis sin romper la forma agrupada.
- Tema claro, oscuro y dinámico: la fila seleccionada usa `secondaryContainer`/`onSecondaryContainer`.

## Fuera de alcance

- Migrar `JumpToLineDialog`, `ConfirmDeleteDialog` ni otros diálogos del editor Markup.
- Cambiar el catálogo de lenguajes, su detección o el comportamiento de resaltado.
- Mover `SettingsActionRow` o `SettingsSwitchRow` a `:tema`.
- Cambiar textos, traducciones o añadir lenguajes.

## Criterios de finalización

- `SettingsSelectionRow` vive solo en `:tema/components` y `:app` la consume desde allí.
- `LanguageSelectorDialog` usa `SettingsDialogShell`, `SettingsSearchBar` y `SettingsSelectionRow`,
  conserva sus `testTag` y comportamiento.
- Nueva invariante de fuentes y suites dirigidas en verde.
