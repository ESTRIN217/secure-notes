# Spec 101 — Temas de Terminal en `:tema`

Estado: implementada

## Contexto y objetivo

La app vecina `/root/Terminal` define diez temas de Material 3 con un solo lado fijo por tema
(`isDark`) y fondos propios (incluido AMOLED negro puro). Secure Notes tiene seis temas en `:tema`,
pero cada tema fijo guarda dos esquemas generados —claro y oscuro— que el ajuste de modo invierte.
El usuario quiere unificar ambos catálogos, eliminar ese doble esquema y distinguir claramente los
temas negros y blancos.

## Usuarios

- Quien usa temas fijos y espera que un tema oscuro sea oscuro siempre y uno claro sea claro siempre.
- Quien usa Black (AMOLED) y espera `#000000` real, o Light y espera `#FFFFFF` real.
- Quien quiere elegir entre los temas de Terminal además de los de Secure Notes.

## Historias de usuario

- HU-1. Como usuario, quiero que cada tema fijo tenga un solo aspecto para no verlo invertirse al
  cambiar el modo del sistema.
- HU-2. Como usuario, quiero poder elegir los temas de Terminal junto a los actuales sin perder
  ninguno de los seis de Secure Notes ni duplicar One Dark o Monokai.
- HU-3. Como usuario de AMOLED, quiero negro puro en Black (AMOLED); y como usuario de un tema claro,
  quiero blanco puro en Light.
- HU-4. Como usuario, quiero que el editor y los bloques de código sigan teniendo una paleta de
  sintaxis coherente en cada tema nuevo.
- HU-5. Como mantenedor, quiero que todas las decisiones del catálogo y del lado oscuro se prueben sin
  Android y que el contraste AA no se degrade.

## Definiciones

- **Tema fijo:** tema del catálogo con un único `ColorScheme`, un `isDark` explícito y su paleta de
  sintaxis. No depende del ajuste de modo.
- **Tema dinámico:** `dynamic`, sin colores propios; sigue al sistema y al ajuste de modo.
- **Eliminar las copias de contraste:** cada tema fijo deja de declarar/generar dos esquemas
  (claro y oscuro) y declara/genera uno solo.
- **Paleta de Terminal:** los colores Material 3 de los temas de `/root/Terminal`; sus paletas de
  terminal de 16 colores no se copian porque Secure Notes no tiene terminal.
- **Lado real de un `isDark` de UI derivado:** se resuelve con `currentThemeIsDark()`, que respeta el
  `isDark` de un tema fijo y, en el dinámico, la superficie de la esquema que el tema material ya
  puso; no se mezcla con `isSystemInDarkTheme()`.

## Requisitos funcionales

- RF-1: EL SISTEMA ofrecerá trece temas: `dynamic`, `default`, `vscode_dark`, `one_dark`,
  `monokai`, `github_light`, `light`, `tokyo_night`, `dracula`, `nord`, `solarized_dark`,
  `github_dark` y `black_amoled`.
- RF-2: EL SISTEMA conservará `one_dark` y `monokai` existentes sin duplicarlos y no añadirá
  `md3_expressive` porque `dynamic` cubre ese papel.
- RF-3: CADA tema fijo tendrá exactamente un `ColorScheme`, un `isDark` booleano y una paleta de
  sintaxis; `dynamic` no tendrá ninguno de los tres.
- RF-4: CUANDO el tema activo sea fijo, EL SISTEMA usará su único esquema y su `isDark`, ignorando el
  ajuste Sistema/Encendido/Apagado.
- RF-5: CUANDO el tema activo sea `dynamic`, EL SISTEMA seguirá usando el modo del sistema y el ajuste
  Sistema/Encendido/Apagado.
- RF-6: `black_amoled` tendrá `background` y `surface` `#000000` y `isDark = true`.
- RF-7: `light` tendrá `background` y `surface` `#FFFFFF` y `isDark = false`.
- RF-8: Los demás temas oscuros conservarán el fondo de su familia de Terminal; no se forzarán a
  negro puro.
- RF-9: LOS temas `default` y `github_light` serán claros; `vscode_dark`, `one_dark` y `monokai`
  serán oscuros.
- RF-10: CADA tema nuevo (`light`, `tokyo_night`, `dracula`, `nord`, `solarized_dark`, `github_dark`,
  `black_amoled`) tendrá una paleta de sintaxis propia derivada de su paleta Material, con
  `background` `#FFFFFF` en `light` y `#000000` en `black_amoled`.
- RF-11: LAS paletas de sintaxis actuales (`VSCodeDark`, `OneDark`, `Monokai`, `GitHubLight`,
  `Standard`) conservarán todos sus valores.
- RF-12: TODOS los esquemas de tema fijo cumplirán los contrastes WCAG AA que ya exigen las pruebas
  del catálogo; si un color de Terminal no llega, se ajustará el color afectado sin cambiar el fondo
  de su familia ni bajar umbrales.
- RF-13: EL selector mostrará los trece temas en una lista desplazable y la vista previa de cada fila
  usará el `surface`, `onSurface`, `primary` y `secondary` reales del esquema del tema.
- RF-14: LA fila «Modo oscuro» de Ajustes solo se mostrará cuando el tema activo sea `dynamic`.
- RF-15: CADA tema nuevo tendrá nombre visible en los nueve `strings.xml`.
- RF-16: UN identificador guardado de los seis temas actuales seguirá resolviendo al mismo tema; uno
  desconocido seguirá cayendo en `dynamic`. La validación de copias de seguridad seguirá usando el
  catálogo.

## Requisitos no funcionales

- RNF-1: La lógica del catálogo, el lado oscuro y la construcción de esquemas será pura y se probará
  con JUnit sin `Context` ni Robolectric.
- RNF-2: Cero dependencias nuevas.
- RNF-3: Todo texto visible saldrá de `strings.xml` en los nueve locales.
- RNF-4: No se guardarán las paletas de 16 colores de Terminal en `:tema`.
- RNF-5: `./gradlew :tema:testDebugUnitTest` y las pruebas puras de `:app` quedarán en verde.

## Casos límite

- Tema fijo con el modo del sistema en el lado contrario: manda el tema.
- Tema fijo con `DarkModeOption` forzado al lado contrario: manda el tema.
- `default` conserva su morado claro y su paleta de sintaxis `Standard`.
- Colores de Terminal con contraste insuficiente (p. ej. Solarized): se ajustan manteniendo la
  familia y el fondo.
- Guardar/restaurar una copia con cualquiera de los trece identificadores.

## Fuera de alcance

- Copiar las paletas de terminal de 16 colores o la lógica de terminal de `/root/Terminal`.
- Añadir un tema `md3_expressive` aparte de `dynamic`.
- Cambiar las preferencias o el formato de copia de seguridad.

## Criterios de finalización

- Catálogo de trece temas con un solo esquema por tema fijo.
- Tests puros del catálogo, contraste, etiquetas, preferencia y modo en verde.
- Compilación de `:tema` y `:app` en verde.
- `MEMORY.md` actualizado y reglas permanentes reflejadas en `AGENTS.md`.
