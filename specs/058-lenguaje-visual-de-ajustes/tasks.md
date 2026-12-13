# Tareas 058 — Lenguaje visual de las pantallas de ajustes

Orden de dependencia. Cada tarea se hace de una en una: primero el test en rojo, después el
código, después la prueba en verde, y se marca aquí.

- [x] **T1. Escala de formas compartida.** RF-587, RNF-307
  - Constantes `internal` en `SettingsComponents.kt`: `panelShape` (28 dp), `badgeShape`
    (10 dp) y `controlShape` (14 dp), junto a los radios de grupo existentes.
  - Hecho cuando: `GroupedShapeTest` fija la escala y sigue cubriendo grupo de uno, extremos,
    unión y fila impar.

- [x] **T2. Tipografía de los componentes del hub.** RF-572, RF-573, RF-574
  - `SettingsSectionHeader`, `SettingsSearchBar`, `SettingsCategoryCardRow`,
    `SettingsSearchOptionRow`, `SettingsEmptySearchState` y `SettingsRowLabels` usan estilos de
    `MaterialTheme.typography`; se retiran los `fontSize`/`lineHeight` sueltos.
  - Hecho cuando: `grep 'fontSize'` en esos componentes no devuelve nada y la app compila.

- [x] **T3. Fila de selección compartida.** RF-577, RF-579
  - `SettingsSelectionRow` en `SettingsComponents.kt` (icono o `leading`, título, subtítulo,
    seleccionado, forma), con `Modifier.selectable(role = Role.RadioButton)` y el check de la
    opción activa.
  - Migrar `ThemeOptionRow`, `LanguageOptionRow` y `BackendOption`; la bandera entra como
    `leading`.
  - Hecho cuando: las tres listas usan la misma fila y una opción seleccionada se anuncia como
    seleccionada.

- [x] **T4. Interruptor accesible y filas que crecen.** RF-578, RF-580, RF-581
  - `SettingsSwitchRow`: fila `toggleable(role = Role.Switch)` y `Switch(onCheckedChange = null)`;
    mínimo de 48 dp en filas y acciones; el buscador pasa de alto fijo a `heightIn(min = 52.dp)`.
  - Hecho cuando: TalkBack anuncia un solo control por interruptor y una fuente al 200 % no
    recorta el texto de la fila.

- [x] **T5. Selección del hub, insignia, chevrón y color.** RF-579, RF-588, RF-589, RF-590, RNF-310
  - Selección en dos paneles con `secondaryContainer`/`onSecondaryContainer`, título en negrita
    y `semantics { selected }`; una sola insignia (`SettingsBadge`) también para el E2EE de la copia;
    chevrón auto-mirrado; fuera los colores con alfa.
  - Hecho cuando: `SettingsContrastTest` está en verde en los temas fijos, claro y oscuro, y no
    queda ningún `Icons.Default.ChevronRight` en `ui/settings`.

- [x] **T6. Buscador del hub.** RF-582, RF-583, RF-584, RF-585, RF-586, RNF-308
  - Semántica de etiqueta única en la píldora; cabeceras «Categorías encontradas» y «Opciones
    encontradas»; botón de limpiar en el estado vacío; recuerdo con clave `(query, locale)`.
  - Tres cadenas nuevas en los 9 locales.
  - Hecho cuando: no hay literales en `Text(`/`contentDescription`, los 9 `strings.xml` tienen
    las claves nuevas y cambiar de idioma con una búsqueda escrita recalcula los resultados.

- [x] **T7. Tipografía del resto de superficies.** RF-572, RF-574, RNF-314
  - Subpantallas (privacidad, copia, almacenamiento, IA, Acerca de, legal, licencias,
    actualizaciones), hojas y diálogos (tema, idioma, backend, selector de tema), sección de
    Drive del flavor full y previews.
  - Hecho cuando: `grep 'fontSize ='` no devuelve nada en `ui/settings` ni en `DriveCloudSection.kt`
    y `SettingsPreviews.kt` compila.

- [x] **T8. Detalle, estados y categoría vacía.** RF-592, RF-593, RF-594
  - Título del detalle con `headlineSmall` en móvil y dos paneles; `SettingsEmptyCategoryState`
    con acción para volver a la primera categoría; estados de carga, vacío y error con el mismo
    lenguaje en las subpantallas.
  - Hecho cuando: `STORAGE`, `INFORMATION` y `LEGAL` por extra ya no pintan un panel en blanco y
    ambos modos de ventana muestran la misma jerarquía.

- [x] **T9. Movimiento de eje compartido.** RF-591
  - `paneDirection` en `SettingsTransition.kt` y `transitionSpec` dirigido en el `AnimatedContent`
    del panel de detalle.
  - Hecho cuando: `SettingsTransitionTest` está en verde y cambiar de categoría desliza en el
    sentido del catálogo.

- [x] **T10. Invariantes y verificación final.** RNF-305, RNF-306, RNF-309, RNF-311, RNF-312,
  RNF-313, RF-595
  - Ampliar `SettingsComponentsInvariantsTest` (sp, colores literales, chevrón no espejado, doble
    nodo del interruptor, fila de selección); añadir `SettingsTransitionTest` y
    `SettingsContrastTest`.
  - Hecho cuando: las pruebas dirigidas y `:app:compileIndependentDebugKotlin` quedan en verde,
    las pruebas existentes de navegación y copia siguen pasando, el usuario revisa en dispositivo
    y `MEMORY.md` queda actualizado.
