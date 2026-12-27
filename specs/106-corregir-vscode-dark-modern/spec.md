# Spec 106 — Corregir VS Code Dark Modern

Estado: implementada

## Contexto y objetivo

El tema `vscode_dark` se muestra como «VS Code Dark Modern», pero no coincide del todo con lo que
Microsoft definió para su editor. La revisión contra `dark_modern.json` —y sus inclusiones
`dark_plus.json` y `dark_vs.json`— encontró diferencias en el número de línea activo, el resaltado
de búsqueda, el fondo del canal y, sobre todo, en el esquema Material: la interfaz se generaba con
`TonalScheme` a partir de tres semillas en vez de usar los colores de Dark Modern. El objetivo es
que `vscode_dark` sea fiel al tema de Microsoft manteniendo los contrastes AA de la app.

## Usuarios

- Quien elige «VS Code Dark Modern» y espera ver exactamente los colores del editor de Microsoft.

## Historias de usuario

- HU-1. Como usuario, quiero que la interfaz de `vscode_dark` use las superficies y acentos de VS
  Code Dark Modern para que el tema no sea solo una aproximación.
- HU-2. Como usuario, quiero que el editor y el resaltado de código del tema usen los colores de
  Dark+ que Microsoft incluye en Dark Modern.
- HU-3. Como mantenedor, quiero pruebas puras que fijen los valores del tema y sigan impidiendo
  que se degrade el contraste AA.

## Definiciones

- **VS Code Dark Modern:** `dark_modern.json` de `microsoft/vscode`, que incluye `dark_plus.json` y
  `dark_vs.json`. Los colores que el tema no sobrescribe son los valores por defecto del editor
  (`editorColorRegistry.ts`, `baseColors.ts`, `editorColors.ts`, `listColors.ts`).
- **Desviación justificada:** un color oficial que no cumple un contraste exigido por la app se
  sustituye por otro color oficial del mismo tema que sí lo cumpla, y se documenta.

## Requisitos funcionales

- RF-1: EL SISTEMA conservará el identificador `vscode_dark`, su nombre visible, su posición en el
  catálogo y su condición de tema fijo oscuro con la paleta `SyntaxThemes.VSCodeDark`.
- RF-2: LA PALETA `VSCodeDark` usará los colores de Dark Modern/Dark+: `background` `#1F1F1F`,
  `gutterBackground` `#1F1F1F`, `activeLineBackground` `#282828`, `text` `#CCCCCC`, `lineNumber`
  `#6E7681`, `activeLineNumber` `#CCCCCC`, `keyword` `#569CD6`, `string` `#CE9178`, `comment`
  `#6A9955`, `number` `#B5CEA8`, `function` `#DCDCAA`, `variable` `#9CDCFE`, `propertyKey`
  `#9CDCFE`, `operator` `#D4D4D4`, `punctuation` `#CCCCCC`, `booleanNull` `#569CD6`, `annotation`
  `#4EC9B0`, `type` `#4EC9B0` y `searchMatchBackground` `#9E6A03`.
- RF-3: EL ESQUEMA Material de `vscode_dark` será explícito y usará `background`/`surface`
  `#1F1F1F`, `onSurface`/`onBackground` `#CCCCCC`, `surfaceVariant` `#2B2B2B`, `onSurfaceVariant`
  `#9D9D9D`, `surfaceContainerLowest` `#181818`, `surfaceContainerLow` `#1F1F1F`,
  `surfaceContainer` `#202020`, `surfaceContainerHigh` `#2B2B2B`, `surfaceContainerHighest`
  `#313131`, `surfaceDim` `#181818`, `surfaceBright` `#3C3C3C`, `outline` `#3C3C3C`,
  `outlineVariant` `#2B2B2B`, `inverseSurface` `#CCCCCC`, `inverseOnSurface` `#1F1F1F` y `scrim`
  `#000000`.
- RF-4: LOS acentos del esquema serán `primary` `#4DAAFC`, `onPrimary` `#1F1F1F`,
  `primaryContainer` `#264F78`, `onPrimaryContainer` `#FFFFFF`, `inversePrimary` `#0078D4`,
  `secondary` `#4EC9B0`, `onSecondary` `#1F1F1F`, `secondaryContainer` `#37373D`,
  `onSecondaryContainer` `#CCCCCC`, `tertiary` `#C586C0`, `onTertiary` `#1F1F1F`,
  `tertiaryContainer` `#443642`, `onTertiaryContainer` `#FFFFFF`, `error` `#F85149`, `onError`
  `#1F1F1F`, `errorContainer` `#4F2A28` y `onErrorContainer` `#FFFFFF`.
- RF-5: EL acento `#0078D4` de Microsoft se usará como `inversePrimary`, no como `primary`, porque
  contra `#1F1F1F` da 3.64:1 y la app exige 4.5:1; `primary` usará el azul de enlace oficial
  `#4DAAFC`, que da 6.65:1.
- RF-6: TODOS los pares que vigila `SettingsContrastTest` y los del catálogo seguirán cumpliendo
  4.5:1 en `vscode_dark`.
- RF-7: `keyword.control` de Dark+ (`#C586C0`) se representará como `tertiary` del esquema Material;
  la paleta de sintaxis mantiene sus 22 campos y no añade un rol de palabra clave de control.
- RF-8: LOS otros doce temas y sus paletas conservarán sus valores, identificadores y orden.
- RF-9: LAS pruebas puras fijarán los valores corregidos de la paleta y del esquema de `vscode_dark`.

## Requisitos no funcionales

- RNF-1: La paleta y el esquema serán datos puros, probables con JUnit sin `Context` ni Robolectric.
- RNF-2: Cero dependencias nuevas.
- RNF-3: `./gradlew :tema:testDebugUnitTest` y las pruebas puras afectadas de `:app` quedarán en verde.
- RNF-4: No se cambiarán textos visibles ni claves de `strings.xml`.

## Casos límite

- Un tema fijo `vscode_dark` sigue ignorando el ajuste de modo claro/oscuro del sistema.
- El tema no se puede construir sin su esquema y su paleta (regla existente de `AppTheme`).
- El resaltado de palabras clave de control no se distingue del resto de palabras clave porque el
  modelo de 22 colores de `SyntaxTheme` no tiene un campo para ello; afecta a todos los temas por
  igual y queda fuera de esta corrección.

## Fuera de alcance

- Añadir un tema nuevo o cambiar el nombre visible de `vscode_dark`.
- Añadir un rol nuevo a `SyntaxTheme` o tocar los resaltadores de sintaxis.
- Cambiar el orden o los valores de los otros temas.
- Relajar los umbrales de contraste AA de las pruebas.

## Criterios de finalización

- `vscode_dark` usa el esquema explícito de Dark Modern y la paleta de sintaxis corregida.
- Pruebas de catálogo, paletas y contraste actualizadas y en verde.
- Compilación de `:tema` y `:app` en verde.
- `MEMORY.md` actualizado.
