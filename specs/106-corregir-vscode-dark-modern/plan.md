# Plan — Spec 106 — Corregir VS Code Dark Modern

## Mapa de ficheros

| Fichero | Cambio |
|---|---|
| `tema/.../VSCodePalettes.kt` (nuevo) | Esquema explícito de Dark Modern con los colores oficiales, las mezclas de contenedores y los roles fijos tomados de `TonalScheme` como respaldo. |
| `tema/.../AppTheme.kt` | `vscodeDark` deja de generarse con `fixed(...)` y usa `VSCodePalettes.darkModern()`. |
| `tema/.../SyntaxColors.kt` | Corrige `gutterBackground`, `activeLineNumber` y `searchMatchBackground` de `VSCodeDark`; documenta la fuente y la desviación de `activeLineBackground`. |
| `tema/src/test/.../ThemeCatalogPalettesTest.kt` | Fija los valores corregidos de `VSCodeDark` y actualiza el comentario de la mudanza histórica. |
| `tema/src/test/.../ThemeCatalogTest.kt` | Añade prueba de los valores Microsoft del esquema de `vscode_dark`. |
| `MEMORY.md` | Estado y decisiones de la spec 106. |

## Decisiones

- **Esquema explícito en vez de semillas.** `fixed(...)` deriva las superficies de `TonalScheme`, que
  no puede dar `#1F1F1F` ni los contenedores `#181818`/`#202020`/`#2B2B2B`/`#313131`. Se usa un
  objeto de paleta explícito, como terminal ya hace en `TerminalPalettes`.
- **`primary` = `#4DAAFC`, no `#0078D4`.** El foco/botón oficial `#0078D4` contra `#1F1F1F` da
  3.64:1 y no pasa `SettingsContrastTest` (4.5:1). Se usa el azul de enlace oficial `#4DAAFC`
  (6.65:1) y `#0078D4` se conserva en `inversePrimary`.
- **Contenedores con colores oficiales.** `primaryContainer` usa `editor.selectionBackground`
  (`#264F78`), `secondaryContainer` usa `list.inactiveSelectionBackground` (`#37373D`) y los
  contenedores de terciario/error se mezclan al 22 % con el fondo, igual que la regla de mezcla de
  `TerminalPalettes`; todos los pares superan AA.
- **`activeLineBackground` = `#282828`.** Microsoft no define relleno para
  `editor.lineHighlightBackground` en Dark Modern; `#282828` es el color oficial de
  `editor.lineHighlightBorder` para tema oscuro y se mantiene como adaptación visual.
- **Sin rol nuevo de sintaxis.** El modelo de 22 campos y todos los resaltadores se quedan igual;
  `keyword.control` (`#C586C0`) se representa en `tertiary` y el límite se documenta.

## Estrategia de tests

- `ThemeCatalogPalettesTest`: los 22 valores de `VSCodeDark` con los corregidos.
- `ThemeCatalogTest`: valores del esquema de `vscode_dark` (fondo, superficies, acentos y error).
- `SettingsContrastTest` de `:app` sigue validando AA en todos los temas fijos.
- Comandos: `./gradlew :tema:testDebugUnitTest` y pruebas puras dirigidas de `:app`.
