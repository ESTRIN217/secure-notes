# Spec 107 — Nuevo tema Windows 11 Fluent 2
Estado: implementada
## Contexto y objetivo
El catálogo de temas de Secure Notes tiene trece entradas, pero ninguna representa el aspecto claro
de Windows 11 con el lenguaje Fluent 2 de Microsoft. El usuario quiere un tema fijo claro nuevo,
«Windows 11 Fluent 2», con superficies Mica y tarjeta, texto neutro y acento azul de Windows, y con
su propia paleta de sintaxis para el editor y los bloques de código. El objetivo es añadir el tema
sin alterar los trece existentes ni relajar los contrastes AA de la app.
## Usuarios
- Quien elige un tema claro y espera el aspecto de Windows 11 Fluent 2.
- Quien escribe código y quiere una paleta clara coherente con ese tema.
- Quien mantiene la app y espera que el catálogo, el selector y las copias de seguridad sigan
  funcionando con un tema más.
## Historias de usuario
- HU-1. Como usuario, quiero un tema claro «Windows 11 Fluent 2» en el selector para usar el aspecto
  claro de Windows 11 sin depender del modo del sistema.
- HU-2. Como usuario, quiero que el editor y los bloques de código usen una paleta de sintaxis del
  tema para que el código siga siendo legible.
- HU-3. Como mantenedor, quiero pruebas puras que fijen los colores oficiales del tema y que sigan
  impidiendo que se degrade el contraste AA.
## Definiciones
- **Windows 11 Fluent 2 (claro):** tokens claros de Windows 11 y Fluent 2: fondo Mica `#F3F3F3`,
  superficie/tarjeta `#FFFFFF`, texto principal `#1B1B1B`, texto secundario `#5D5D5D`, acento azul
  `#005FB8`, teal `#038387`, morado `#8764B8` y error `#C42B1C`.
- **Desviación justificada:** un color oficial que no cumple un contraste exigido por la app se
  sustituye por otro color de la misma familia que sí lo cumpla, y se documenta.
- **Tema fijo claro:** tema del catálogo con un único `ColorScheme`, `isDark = false` y su paleta de
  sintaxis; ignora el modo claro/oscuro del sistema.
## Requisitos funcionales
- RF-1: EL SISTEMA añadirá al catálogo el tema fijo claro `windows_11_fluent` con nombre visible
  «Windows 11 Fluent 2», al final del orden del selector, sin cambiar identificadores, orden ni
  valores de los trece temas existentes.
- RF-2: EL ESQUEMA Material de `windows_11_fluent` será explícito y usará `background` `#F3F3F3`,
  `surface` `#FFFFFF`, `onBackground`/`onSurface` `#1B1B1B`, `surfaceVariant` `#F0F0F0`,
  `onSurfaceVariant` `#5D5D5D`, `surfaceContainerLowest` `#FFFFFF`, `surfaceContainerLow` `#FAFAFA`,
  `surfaceContainer` `#F3F3F3`, `surfaceContainerHigh` `#EBEBEB`,
  `surfaceContainerHighest` `#E5E5E5`, `surfaceDim` `#E5E5E5`, `surfaceBright` `#FFFFFF`,
  `outline` `#8A8A8A`, `outlineVariant` `#E0E0E0`, `inverseSurface` `#1B1B1B` e
  `inverseOnSurface` `#F3F3F3`.
- RF-3: LOS acentos del esquema serán `primary` `#005FB8`, `onPrimary` `#FFFFFF`,
  `primaryContainer` `#D6E8F8`, `onPrimaryContainer` `#003A6D`, `inversePrimary` `#4CC2FF`,
  `secondary` `#038387`, `onSecondary` `#FFFFFF`, `secondaryContainer` `#CCE8E8`,
  `onSecondaryContainer` `#003B3C`, `tertiary` `#8764B8`, `onTertiary` `#FFFFFF`,
  `tertiaryContainer` `#E8DDF4`, `onTertiaryContainer` `#3A1D63`, `error` `#C42B1C`,
  `onError` `#FFFFFF`, `errorContainer` `#F9DFDC` y `onErrorContainer` `#6E1A12`.
- RF-4: LA PALETA `SyntaxThemes.Fluent2` tendrá `id` `windows_11_fluent`, `isDark` `false` y los 22
  campos de sintaxis en colores claros coherentes con el tema: `background` `#FFFFFF`,
  `gutterBackground` `#FAFAFA`, `activeLineBackground` `#F3F3F3`, `text` `#1B1B1B`,
  `lineNumber` `#5D5D5D`, `activeLineNumber` `#005FB8`, `keyword` `#005FB8`, `string` `#107C10`,
  `comment` `#5D5D5D`, `number` `#9D5D00`, `function` `#744DA9`, `variable` `#C42B1C`,
  `propertyKey` `#00696D`, `operator` `#4F4F4F`, `punctuation` `#1B1B1B`,
  `booleanNull` `#005FB8`, `annotation` `#038387`, `type` `#00696D` y
  `searchMatchBackground` `#66FFD54F`.
- RF-5: TODOS los pares que vigilan `TonalSchemeContrastTest` y `SettingsContrastTest` cumplirán
  4.5:1 (3:1 para acentos) en `windows_11_fluent`; el tema conservará al menos cuatro contenedores
  de superficie distintos y el velo negro.
- RF-6: EL TEMA `windows_11_fluent` tendrá nombre visible en los nueve `strings.xml`, con la clave
  `theme_windows_11_fluent`.
- RF-7: UN identificador guardado o restaurado de una copia válido seguirá resolviendo al mismo
  tema; `windows_11_fluent` resolverá a sí mismo y los desconocidos seguirán cayendo en `dynamic`.
- RF-8: LAS pruebas puras fijarán el catálogo de catorce temas, los valores del esquema y los 22
  valores de la paleta de sintaxis del tema nuevo.
## Requisitos no funcionales
- RNF-1: El esquema y la paleta serán datos puros, probables con JUnit sin `Context` ni Robolectric.
- RNF-2: Cero dependencias nuevas.
- RNF-3: No se cambiarán textos visibles ni claves de `strings.xml` de los temas existentes.
- RNF-4: `./gradlew :tema:testDebugUnitTest` y las pruebas puras afectadas de `:app` quedarán en
  verde.
## Casos límite
- Con el modo oscuro del sistema activo, el tema fijo claro sigue siendo claro.
- Un tema fijo conserva su único esquema y su lado declarado.
- Un identificador unknown guardado en preferencias sigue cayendo en `dynamic`.
- Un contenedor de color oficial que no pase contraste AA se ajusta dentro de la familia Fluent.
## Fuera de alcance
- Añadir una variante oscura de Fluent 2.
- Cambiar el orden, los identificadores o los valores de los trece temas existentes.
- Añadir roles nuevos a `SyntaxTheme` o tocar los resaltadores de sintaxis.
- Relajar los umbrales de contraste AA.
## Criterios de finalización
- `windows_11_fluent` está en el catálogo con su esquema explícito y su paleta de sintaxis.
- Pruebas de catálogo, paletas, etiquetas y contraste actualizadas y en verde.
- Compilación de `:tema` y `:app` en verde.
- `MEMORY.md` actualizado.
