# Tareas 059 — Ajustes más expresivos

Orden de dependencia. Cada tarea se hace de una en una: primero el test en rojo, después el
código, después la prueba en verde, y se marca aquí.

- [x] **T1. Layout puro por clase de tamaño.** RF-596, RF-597, RNF-317
  - `SettingsLayout.kt` con `SettingsWidth`, `SettingsLayoutMode`, `settingsLayoutFor` y
    `settingsContentMaxWidthDp`.
  - Hecho cuando: `SettingsLayoutTest` cubre compacta, media y expandida, incluidos los valores de
    límite, y está en verde.

- [x] **T2. Adaptatividad del hub.** RF-596, RF-597, RF-598
  - `SettingsApp` lee `currentWindowAdaptiveInfo()`, traduce la clase de ancho y centra el conjunto
    de dos paneles con `widthIn(max = 1200.dp)` en expandida; fuera el `maxWidth >= 600.dp`.
  - Hecho cuando: redimensionar conserva categoría, pila y búsqueda, y la invariante deja de ver el
    ancho fijo.

- [x] **T3. Título grande colapsable.** RF-599
  - `MobileSettingsOverview` pasa de `MediumTopAppBar` a `LargeTopAppBar` con el mismo
    `exitUntilCollapsedScrollBehavior`; el panel izquierdo de dos paneles no cambia.
  - Hecho cuando: el hub compacto muestra el título grande y colapsa al desplazar.

- [x] **T4. Selección expresiva.** RF-600, RF-607, RF-609
  - `SettingsCategoryCardRow`: píldora de 4 dp superpuesta en el padding inicial, icono en círculo
    tonal animado y título con `titleMediumEmphasized` al seleccionar. `SettingsSectionHeader`
    con `labelLargeEmphasized`; `SettingsSelectionRow` con énfasis al seleccionar.
  - Hecho cuando: seleccionar no desplaza la fila y el indicador aparece y desaparece animado.

- [x] **T5. Transición expresiva del detalle.** RF-601, RF-602, RF-603
  - `AnimatedContent` del panel con escala + desplazamiento direccional (`paneDirection`) y
    fundido; con `ValueAnimator.areAnimatorsEnabled()` en falso, solo fundido.
  - Hecho cuando: cambiar de categoría anima en el sentido del catálogo y una selección nueva
    cancela la anterior.

- [x] **T6. Grupos de botones.** RF-604
  - `ButtonGroup` con `clickableItem` en las acciones de copia (exportar/restaurar) y en las
    acciones hermanas de actualización, con `ButtonGroupDefaults.OverflowIndicator`.
  - Hecho cuando: las dos pantallas compilan y las acciones conservan sus callbacks y su
    deshabilitado.

- [x] **T7. Progreso ondulado en Drive.** RF-605
  - `LinearProgressIndicator` → `LinearWavyProgressIndicator` en la sincronización de la nube.
  - Hecho cuando: la compilación full pasa y la tarjeta muestra el progreso ondulado.

- [x] **T8. Contraste de los nuevos pares.** RNF-321
  - `SettingsContrastTest` añade indicador de selección, contenedor tonal del icono y grupo de botones.
  - Hecho cuando: los pares superan 4.5:1 en texto y 3:1 en elementos no textuales en los temas
    fijos, claro y oscuro.

- [x] **T9. Invariantes y verificación final.** RNF-315…RNF-325, RF-610
  - `SettingsComponentsInvariantsTest` cubre ancho fijo, `ButtonGroup`, progreso ondulado,
    énfasis y el nodo único del interruptor.
  - Hecho cuando: las pruebas dirigidas y `:app:compileIndependentDebugKotlin` y
    `:app:compileFullDebugKotlin` quedan en verde, el usuario revisa en dispositivo y
    `MEMORY.md` queda actualizado.
