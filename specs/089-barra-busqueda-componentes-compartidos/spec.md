# Spec 089 — Barra de búsqueda y reemplazo con los componentes compartidos

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

`SearchReplaceBar` es la vista que abre y cierra `onToggleSearch` en el editor Markup. Aún mantiene
campos `BasicTextField` con fondo manual, colores de `SyntaxTheme`, tamaños en `sp` fijos y botones
con colores de la paleta de sintaxis, mientras la top bar (spec 084), la barra inferior (spec 085) y
los diálogos (specs 086/087) ya hablan el lenguaje de `MaterialTheme` y `:tema/components`.

El objetivo es usar las piezas compartidas en `SearchReplaceBar` sin cambiar su comportamiento ni sus
`testTag`, eliminando el parámetro `SyntaxTheme`.

## Historias de usuario

- HU-1. Como usuario, quiero que la búsqueda y el reemplazo del editor se vean y comporten como el
  resto de la app, conservando contador, navegación entre coincidencias y reemplazo.
- HU-2. Como desarrollador, quiero que la barra use `SettingsSearchBar`, `SettingsTextField`,
  `SettingsBadge` y roles semánticos en vez de duplicar campos y colores.

## Definiciones

- **Barra de búsqueda y reemplazo**: `SearchReplaceBar` de `:editor-markup`, visible según
  `isSearchVisible` y llamada desde `MarkupEditorApp`.

## Requisitos funcionales

- RF-1026. EL SISTEMA usa `SettingsSearchBar` como campo de búsqueda con `search_hint`, `cd_clear`,
  `ImeAction.Search` → `onNextMatch` y `testTag("search_text_input")`, y elimina el `BasicTextField`
  local.
- RF-1027. EL SISTEMA muestra el contador de coincidencias con `SettingsBadge` solo cuando la
  consulta no está vacía, usando `searchMatchLabel(currentMatchIndex, matchCount)` para `1/3` o `0/0`.
- RF-1028. EL SISTEMA usa `SettingsTextField` como campo de reemplazo con `replace_hint` y
  `testTag("replace_text_input")`, y elimina su `BasicTextField` local.
- RF-1029. EL SISTEMA usa roles semánticos de `MaterialTheme` en la superficie, iconos y botones de
  reemplazo, sin `SyntaxTheme`, `JetBrainsMono`, tokens de sintaxis ni tamaños `sp` fijos, y conserva
  `search_prev_btn`, `search_next_btn`, `toggle_replace_btn`, `close_search_btn`,
  `replace_single_btn` y `replace_all_btn`.
- RF-1030. EL SISTEMA elimina el parámetro `theme: SyntaxTheme` de `SearchReplaceBar` y deja de
  pasarlo desde `MarkupEditorApp`.
- RF-1031. EL SISTEMA conserva la apertura/cierre animados, el plegado de la fila de reemplazo, los
  callbacks, los textos existentes y las condiciones `enabled = matchCount > 0`.

## Requisitos no funcionales

- RNF-471. Sin dependencias ni artefactos nuevos en el APK.
- RNF-472. La dirección de dependencias se conserva: `:app` → `:editor-markup` → `:tema`; no se
  modifica `:tema` ni `:app`.
- RNF-473. Sin cadenas nuevas: se reutilizan `search_hint`, `replace_hint`, `cd_clear`, `cd_match_*`,
  `cd_toggle_replace`, `cd_close_search`, `replace_one` y `replace_all`.
- RNF-474. Una invariante de fuentes en `:editor-markup` vigila las piezas compartidas, la ausencia de
  campos/colores locales, los `testTag` y la llamada sin `theme`; `searchMatchLabel` tiene prueba pura.
- RNF-475. `:editor-markup:testDebugUnitTest`, `:tema:testDebugUnitTest`, las invariantes dirigidas de
  `:app` y las compilaciones `independent`/`full` quedan en verde.

## Casos límite

- Consulta vacía: sin contador, ambos botones de reemplazo deshabilitados si no hay coincidencias.
- Sin coincidencias: contador `0/0`, `Anterior`/`Siguiente` y botones de reemplazo deshabilitados.
- Fila de reemplazo plegada: el icono `FindReplace` se tiñe con `primary`; plegada, con
  `onSurfaceVariant`.
- Tema claro, oscuro y dinámico: la barra se pinta con roles semánticos de `MaterialTheme`.

## Fuera de alcance

- Cambiar `SettingsSearchBar`, `SettingsTextField` o `SettingsBadge` de `:tema`.
- Cambiar el ViewModel, el filtrado, la navegación entre coincidencias o el reemplazo.
- Modificar `MarkupEditorTopBar`, la top bar o la barra inferior.

## Criterios de finalización

- `SearchReplaceBar.kt` no contiene `BasicTextField`, `SyntaxTheme`, `JetBrainsMono`, tokens de
  sintaxis ni `sp` fijos; usa `SettingsSearchBar`, `SettingsTextField` y `SettingsBadge`.
- Conserva todos los `testTag`, callbacks y textos; `MarkupEditorApp` no pasa `theme`.
- Invariante de fuentes y prueba pura del contador en verde junto con las suites dirigidas.
