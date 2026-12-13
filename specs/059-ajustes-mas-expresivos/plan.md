# Plan 059 — Ajustes más expresivos

Spec: `specs/059-ajustes-mas-expresivos/spec.md` (aprobada 2026-12-12).

Cambio visual y de movimiento: no se toca ningún callback, dato, texto propio de un ajuste,
orden ni navegación (RF-610). Las utilidades adaptativas (`material3-adaptive 1.3.0`,
`material3-window-size-class`) ya son dependencias de `:app`; `material3 1.5.0` ya trae
`ButtonGroup`, `SplitButton`, `LoadingIndicator`, el progreso ondulado y los estilos
`*Emphasized`. La transición compartida existe pero es experimental y **no se usa** (ver D4).

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/settings/SettingsLayout.kt` (nuevo) | Modo de layout y ancho de lectura a partir de una clase de tamaño propia, sin `android`. | RF-596, RF-597, RNF-317 |
| `app/src/main/java/com/example/ui/settings/SettingsApp.kt` | `currentWindowAdaptiveInfo()`, centrado con ancho máximo, `LargeTopAppBar` en el hub compacto y transición expresiva del detalle con movimiento reducido. | RF-596…599, RF-601…603 |
| `app/src/main/java/com/example/ui/settings/SettingsComponents.kt` | Estilos de énfasis en cabecera y títulos seleccionados, indicador de selección y contenedor tonal del icono. | RF-600, RF-607, RF-609 |
| `app/src/main/java/com/example/ui/settings/BackupRestoreScreen.kt` | Grupo de botones para copiar y restaurar. | RF-604 |
| `app/src/main/java/com/example/ui/settings/UpdateOverviewScreen.kt` | Grupo de botones para las acciones hermanas de actualización. | RF-604 |
| `app/src/full/java/com/example/ui/settings/DriveCloudSection.kt` | Progreso ondulado en la sincronización. | RF-605 |
| `app/src/test/java/com/example/SettingsLayoutTest.kt` (nuevo) | Modo y ancho por clase de tamaño, incluidas las clases límite. | RF-596, RF-597 |
| `app/src/test/java/com/example/SettingsContrastTest.kt` | Nuevos pares de color: indicador, contenedor tonal y grupo de botones. | RNF-321 |
| `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt` | Invariantes de ancho fijo, grupo de botones, progreso ondulado, énfasis y nodo único del interruptor. | RNF-318 |
| `MEMORY.md` | Estado al cerrar la spec. | — |

## Piezas puras

1. `SettingsLayout.kt`:
   - `enum class SettingsWidth { COMPACT, MEDIUM, EXPANDED }`
   - `enum class SettingsLayoutMode { SINGLE_PANE, LIST_DETAIL }`
   - `fun settingsLayoutFor(width: SettingsWidth): SettingsLayoutMode`
   - `fun settingsContentMaxWidthDp(width: SettingsWidth): Int` (`0` = sin límite)
2. `paneDirection(initial, target)` ya existe en `SettingsTransition.kt` y sigue siendo la
   dirección de la transición; no se duplica.
3. `groupedCardShape`/`groupedRowShape` no cambian.

## Algoritmo en pseudocódigo

```
settingsLayoutFor(width):
    si width == COMPACT: SINGLE_PANE
    si no: LIST_DETAIL

settingsContentMaxWidthDp(width):
    si width == EXPANDED: 1200
    si no: 0

en SettingsApp:
    adaptiveInfo = currentWindowAdaptiveInfo()
    width = cuando adaptiveInfo.windowSizeClass.windowWidthSizeClass:
        COMPACT -> COMPACT
        MEDIUM  -> MEDIUM
        EXPANDED -> EXPANDED
        si no -> COMPACT
    isTwoPane = settingsLayoutFor(width) == LIST_DETAIL
    maxWidth = settingsContentMaxWidthDp(width)
```

- El `Row` de dos paneles se centra dentro de un `Box`; si `maxWidth > 0` se le aplica
  `widthIn(max = maxWidth.dp)`. Los fondos siguen llenando la ventana.
- El umbral deja de ser un número: la clase compacta es una columna; media y expandida son
  lista-detalle, igual que hoy desde 600 dp.

```
transición del detalle:
    direction = paneDirection(initialState, targetState)
    motion = ValueAnimator.areAnimatorsEnabled()
    si !motion:
        fadeIn() togetherWith fadeOut()
    si direction >= 0:
        (slideInHorizontally { it / 6 } + fadeIn() +
            scaleIn(initialScale = 0.94f, transformOrigin = TransformOrigin(0f, 0.5f))) togetherWith
        (slideOutHorizontally { -it / 6 } + fadeOut() + scaleOut(targetScale = 0.94f))
    si no: al revés
```

- `AnimatedContent` cancela la transición anterior al cambiar de estado: una nueva selección
  termina en el destino nuevo (RF-603).
- El movimiento reducido se consulta una vez con `ValueAnimator.areAnimatorsEnabled()`; si el
  sistema tiene la escala a cero, se usa solo el fundido (RF-602).

```
indicador de selección en SettingsCategoryCardRow:
    Box(fila) {
        Row(padding start 18)
        AnimatedVisibility(isSelected, Modifier.align(CenterStart).padding(start = 6.dp)) {
            Box(Modifier.width(4.dp).height(24.dp).clip(CircleShape).background(primary))
        }
    }
```

- El indicador se dibuja en el padding inicial: no desplaza el contenido al seleccionar.

```
contenedor tonal del icono:
    Box(34.dp, fondo animado = si selected: primaryContainer si no: Transparent, forma círculo) {
        Icon(24.dp, tinte animado = si selected: onPrimaryContainer si no: onSurfaceVariant)
    }
```

## Interfaz visible

- **Hub compacto**: `LargeTopAppBar` con título que colapsa al desplazar; la lista conserva filas,
  búsqueda y grupos.
- **Dos paneles**: el conjunto lista-detalle se centra y se limita a 1200 dp en ventana
  expandida; el panel izquierdo sigue entre 290 y 360 dp.
- **Selección**: contenedor `secondaryContainer`, título con énfasis, píldora de 4 dp en el
  borde inicial e icono en círculo tonal `primaryContainer`/`onPrimaryContainer`.
- **Detalle**: entra con deslizamiento direccional, fundido y escala leve; con movimiento
  reducido solo funde.
- **Cabeceras y títulos**: `labelLargeEmphasized`, `titleMediumEmphasized` y
  `headlineSmallEmphasized`.
- **Copia y actualización**: las acciones hermanas se ven como un grupo conectado.
- **Sincronización de Drive**: progreso ondulado.

## Decisiones justificadas

- **D1. Clase de tamaño propia (`SettingsWidth`) en vez de `WindowWidthSizeClass` en la pieza pura.**
  Mantiene la prueba sin Android y permite cubrir las tres clases y sus límites. Alternativa
  descartada: probar directamente la clase de `androidx.window`; arrastra la dependencia de la
  plataforma al test.
- **D2. Se centra y limita el conjunto lista-detalle, no solo el detalle.** El panel de detalle
  contiene subpantallas con `Scaffold` y fondo propio; constreñir solo el detalle dejaría franjas
  de otro color y obligaría a tocar cada subpantalla. Alternativa descartada: limitar el ancho
  dentro de cada pantalla de detalle.
- **D3. `LargeTopAppBar` solo en el hub compacto.** Es la superficie de navegación; en dos
  paneles el panel izquierdo mantiene la barra media para no robar altura a la lista. Alternativa
  descartada: título grande en el detalle, que ya tiene su propio encabezado.
- **D4. Se descarta el elemento compartido literal fila→detalle.** En dos paneles la fila no sale
  de composición, así que no hay elemento saliente con el que compartir; `SharedTransitionLayout`
  es además experimental. Se anima la entrada del detalle con escala, desplazamiento direccional y
  fundido. Alternativa descartada: overlay manual que interpola el rectángulo de la fila al panel;
  frágil, sin contenido real que transformar y difícil de probar.
- **D5. Movimiento reducido con `ValueAnimator.areAnimatorsEnabled()`.** Es la señal real del
  sistema; Compose ya escala sus animaciones, pero con escala cero el salto no es un fundido.
  Alternativa descartada: confiar solo en la escala de duración.
- **D6. Indicador de selección superpuesto en el padding.** No desplaza la fila al cambiar de
  estado. Alternativa descartada: un hueco reservado en la fila, que movería el contenido 10 dp.
- **D7. Contenedor tonal del icono con `primaryContainer`/`onPrimaryContainer`.** Separa el icono
  del contenedor de fila (`secondaryContainer`) y da el acento expresivo. Alternativa
  descartada: otro `secondaryContainer`, que se fundiría con la fila.
- **D8. Grupo de botones con `ButtonGroup` + `clickableItem`.** Es el componente expresivo oficial
  para acciones hermanas; el desbordamiento lo resuelve `ButtonGroupDefaults.OverflowIndicator`.
  Alternativa descartada: seguir con dos botones sueltos.
- **D9. Progreso ondulado también en Drive.** Ya se usa en actualizaciones e IA; faltaba la
  sincronización. Alternativa descartada: dejar el progreso lineal en esa tarjeta.

## Estrategia de tests

- Rojos primero (JVM puros, sin Robolectric):
  - `SettingsLayoutTest`: compacta → una columna y sin límite; media → lista-detalle y sin límite;
    expandida → lista-detalle y 1200 dp.
  - `SettingsContrastTest`: añadir `onPrimaryContainer/primaryContainer`,
    `primary/secondaryContainer`, `onPrimary/primary` y `onSecondaryContainer/secondaryContainer`
    (ya estaba) a los temas fijos, claro y oscuro.
  - `SettingsComponentsInvariantsTest`:
    - `SettingsApp.kt` no contiene `maxWidth >=` ni `600.dp`, y sí `settingsLayoutFor(` y
      `LargeTopAppBar(`.
    - `SettingsComponents.kt` contiene `Emphasized`.
    - `BackupRestoreScreen.kt` y `UpdateOverviewScreen.kt` contienen `ButtonGroup(`.
    - `DriveCloudSection.kt` contiene `LinearWavyProgressIndicator(`.
    - Se conservan las invariantes de sp, colores literales, chevrón y nodo único del interruptor.
- Comandos:
  - `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.SettingsLayoutTest" --tests "com.example.SettingsContrastTest" --tests "com.example.SettingsComponentsInvariantsTest" --tests "com.example.SettingsTransitionTest" --tests "com.example.GroupedShapeTest"`
  - `./gradlew :app:compileIndependentDebugKotlin`
  - `./gradlew :app:compileFullDebugKotlin`
- La suite completa con capturas sigue siendo de CI x86_64 (RNF-323).
- Revisión visual en dispositivo por el usuario antes de cerrar.

## Cobertura de RF

| RF | Dónde |
|---|---|
| RF-596, RF-597 | `SettingsLayout.kt` + `SettingsApp.kt` |
| RF-598 | `SettingsApp.kt` (estado `rememberSaveable` existente) |
| RF-599 | `SettingsApp.kt` |
| RF-600, RF-609 | `SettingsComponents.kt` |
| RF-601, RF-602, RF-603 | `SettingsApp.kt` + `paneDirection` |
| RF-604 | `BackupRestoreScreen.kt` + `UpdateOverviewScreen.kt` |
| RF-605, RF-606 | `DriveCloudSection.kt` + indicadores de IA existentes |
| RF-607, RF-608 | `SettingsComponents.kt` + título del detalle |
| RF-610 | Sin cambios de comportamiento; lo vigilan las pruebas existentes y la revisión visual |
| RNF-315…RNF-325 | Opt-in aislado, pruebas puras, invariantes, contraste, RTL, 9 locales y compilación independent/full |
