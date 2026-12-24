# Plan 089 — Barra de búsqueda y reemplazo con los componentes compartidos

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../ui/components/SearchReplaceBar.kt` | Usa `SettingsSearchBar`, `SettingsTextField`, `SettingsBadge` y roles de `MaterialTheme`; añade `searchMatchLabel`. | RF-1026…RF-1031 |
| `editor-markup/.../ui/MarkupEditorApp.kt` | Deja de pasar `theme` a `SearchReplaceBar`. | RF-1030 |
| `editor-markup/src/test/.../SearchReplaceBarInvariantsTest.kt` | Pruebas puras del contador e invariantes de fuentes. | RNF-474 |
| `specs/089-barra-busqueda-componentes-compartidos/` | Spec, plan y tareas. | — |

- `SearchReplaceBar` divide la fila de búsqueda y la de reemplazo en composables privados.
- `SettingsBadge` sustituye el texto del contador fuera de la píldora.
- Los iconos respetan `enabled` mediante `IconButtonDefaults.iconButtonColors`.
- Verificación: `SearchReplaceBarInvariantsTest` (4), `:editor-markup:testDebugUnitTest` (190),
  `:tema:testDebugUnitTest`, `SettingsComponentsInvariantsTest` y
  `SheetsSettingsLanguageInvariantsTest`, `:app:compileIndependentDebugKotlin` y
  `:app:compileFullDebugKotlin`.
