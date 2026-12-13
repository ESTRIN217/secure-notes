# Plan 058 — Lenguaje visual de las pantallas de ajustes

Spec: `specs/058-lenguaje-visual-de-ajustes/spec.md` (aprobada 2026-12-12).

Solo cambio visual y de accesibilidad: no se toca ningún callback, dato, etiqueta propia de un
ajuste, orden de categoría ni navegación (RF-595). La referencia es el lenguaje que ya usan las
hojas migradas en las specs 048 y 053.

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/ui/settings/SettingsComponents.kt` | Escala tipográfica de cabecera, buscador, filas, insignia y estado vacío; fila de selección compartida; semántica del interruptor; chevrón espejado; constantes de forma. | RF-572…574, RF-577…580, RF-588…590 |
| `app/src/main/java/com/example/ui/settings/SettingsApp.kt` | Cabeceras de búsqueda, acción de limpiar, recálculo por idioma, título del detalle, eje compartido, categoría vacía y forma del panel. | RF-583…586, RF-591…593 |
| `app/src/main/java/com/example/ui/settings/SettingsCategoryDetail.kt` | Estado de categoría sin contenido y tipografía de secciones. | RF-572, RF-593 |
| `app/src/main/java/com/example/ui/settings/LanguageOptions.kt` | Fila de selección compartida y semántica de opción seleccionada. | RF-577, RF-579 |
| `app/src/main/java/com/example/ui/settings/SettingsScreen.kt` | Hojas de tema, idioma y backend: fila de selección, forma de hoja por defecto y tipografía del título. | RF-577, RF-579, RF-587 |
| `app/src/main/java/com/example/ui/settings/ThemePickerDialog.kt` | Forma del selector de tema y tipografía del nombre. | RF-572, RF-587 |
| `app/src/main/java/com/example/ui/settings/AboutScreen.kt` | Forma del héroe como panel, semántica del botón y tipografía. | RF-572, RF-580, RF-587 |
| `app/src/main/java/com/example/ui/settings/LegalInfoScreen.kt` | Forma de panel y tipografía de las secciones legales. | RF-572, RF-587 |
| `app/src/main/java/com/example/ui/settings/BackupRestoreScreen.kt` | Tipografía de filas y estados; insignia E2EE compartida; superficie de 10 dp como insignia. | RF-572, RF-574, RF-589 |
| `app/src/main/java/com/example/ui/settings/StorageManagerScreen.kt` | Tipografía de tarjetas y estados. | RF-572, RF-574 |
| `app/src/main/java/com/example/ui/settings/AiSettingsScreen.kt` | Superficie de control anidada con forma de la escala; tipografía. | RF-572, RF-587 |
| `app/src/main/java/com/example/ui/settings/PrivacySettingsScreen.kt` | Tipografía de tarjetas y diálogos. | RF-572, RF-574 |
| `app/src/main/java/com/example/ui/settings/UpdateOverviewScreen.kt` | Chevrones espejados y tipografía. | RF-572, RF-588 |
| `app/src/main/java/com/example/ui/settings/UpdateInfoScreen.kt` | Chevrones espejados y tipografía. | RF-572, RF-588 |
| `app/src/main/java/com/example/ui/settings/LicensesScreen.kt` | Chevrones espejados. | RF-588 |
| `app/src/main/java/com/example/ui/settings/ChangelogSheet.kt` | Forma de hoja por defecto. | RF-587 |
| `app/src/full/java/com/example/ui/settings/DriveCloudSection.kt` | Tipografía de las filas de Drive. | RF-572, RF-574 |
| `app/src/main/java/com/example/ui/settings/SettingsPreviews.kt` | Adaptar las previews a la API nueva de los componentes. | RNF-314 |
| `app/src/main/res/values*/strings.xml` (9 locales) | Tres cadenas nuevas de búsqueda. | RNF-308 |
| `app/src/test/java/com/example/GroupedShapeTest.kt` | Escala de formas (panel, insignia, grupo de uno, extremos, unión, fila impar). | RNF-307 |
| `app/src/test/java/com/example/SettingsTransitionTest.kt` (nuevo) | Dirección de la transición entre categorías. | RF-591 |
| `app/src/test/java/com/example/SettingsContrastTest.kt` (nuevo) | Contraste de los pares de color del lenguaje de ajustes en los temas fijos, claro y oscuro. | RNF-310 |
| `app/src/test/java/com/example/SettingsComponentsInvariantsTest.kt` | Invariantes de sp, colores literales, chevrón no espejado, doble nodo del interruptor y fila de selección. | RNF-305, RNF-306 |
| `MEMORY.md` | Estado al cerrar la spec. | — |

## Piezas puras

1. `paneDirection(initial: SettingsDestination, target: SettingsDestination): Int` en
   `ui/settings/SettingsTransition.kt`. Devuelve `1` si el destino está después en el catálogo,
   `-1` si está antes y `0` si es el mismo o alguno no es una categoría del catálogo. No importa
   `android`: se prueba con JVM pura.
2. La escala de formas como constantes `internal` en `SettingsComponents.kt`:
   `groupedOuterRadius` (22 dp), `groupedInnerRadius` (6 dp), `panelShape` (28 dp),
   `badgeShape` (10 dp) y `controlShape` (14 dp). Las hojas y los diálogos usan las formas por
   defecto de Material 3; no se define una constante para ellas porque no se sobreescriben.
3. `groupedCardShape` y `groupedRowShape` ya son puras y siguen siendo la única fuente de la
   forma del grupo. `GroupedShapeTest` las cubre.

## Algoritmo en pseudocódigo

```
paneDirection(initial, target):
    i = CATEGORIES.indexOf(initial)
    t = CATEGORIES.indexOf(target)
    si i < 0 o t < 0 o i == t:
        devolver 0
    devolver si t > i: 1 si no -1
```

- En `AnimatedContent` del panel de detalle, `transitionSpec` usa `paneDirection(initialState, targetState)`:
  - dirección `>= 0`: entra desde la derecha (`slideInHorizontally { it / 6 } + fadeIn()`) y sale
    hacia la izquierda (`slideOutHorizontally { -it / 6 } + fadeOut()`).
  - dirección `< 0`: al revés.
- En móvil se conserva exactamente el `AnimatedContent` actual, que ya distingue ida y vuelta.

```
fila de interruptor:
    Surface(
        modifier = Modifier
            .toggleable(value = checked, onValueChange = onCheckedChange, role = Role.Switch),
        shape = shape, color = surfaceContainer
    ) {
        Row(...) {
            etiquetas
            Switch(checked = checked, onCheckedChange = null, ...)
        }
    }
```

```
fila de selección exclusiva:
    Surface(
        modifier = Modifier.selectable(selected, onClick, role = Role.RadioButton),
        shape = shape, color = si selected: secondaryContainer si no: surfaceContainer
    ) {
        icono o contenido inicial
        título (SemiBold si selected) y subtítulo
        si selected: check en primary
    }
```

- El interruptor deja de tener su propio callback: toda la fila es el único nodo interactivo
  y conserva el comportamiento actual (pulsar la fila cambia el valor).
- La selección del hub en dos paneles no es una lista exclusiva de formulario: usa
  `Modifier.semantics { selected = isSelected }` sobre la fila clicable, con el mismo contenedor
  y el título en negrita cuando está seleccionada.

```
buscador:
    recordar los resultados con clave (searchQuery, configuración.locales)
    cabecera de categorías encontradas -> cadena que nombra categorías
    cabecera de opciones encontradas -> cadena que nombra opciones
    vacío -> icono + texto + botón para limpiar
```

## Interfaz visible

- **Hub, móvil y dos paneles**: mismas filas y grupos; títulos y subtítulos con la escala del
  tema; la categoría seleccionada del panel derecho usa el contenedor de selección del tema,
  título en negrita y se anuncia como seleccionada; un único chevrón espejado.
- **Buscador**: la píldora se conserva (52 dp mínimo, crece con la fuente); el campo se anuncia
  una sola vez; los resultados se agrupan bajo «Categorías encontradas» y «Opciones encontradas»;
  si no hay nada, botón de limpiar.
- **Detalle**: el título usa `headlineSmall` en móvil y en dos paneles; el panel conserva 28 dp
  como forma de panel; al cambiar de categoría el contenido entra y sale en la dirección del
  catálogo.
- **Subpantallas**: las filas, tarjetas, insignias, estados y cabeceras hablan el mismo lenguaje;
  ninguna usa tamaños de fuente sueltos.
- **Hojas y diálogos**: forma por defecto de Material 3 (sin radios locales), filas de selección
  compartidas y títulos `titleLarge`.

## Decisiones justificadas

- **D1. Selección con `secondaryContainer`/`onSecondaryContainer`, sin transparencia.** Es el
  rol que Material 3 usa para el elemento seleccionado en listas y el que ya usa la sesión de
  chat activa (053a). Alternativa descartada: mantener `primaryContainer` al 72 %; el color
  resultante depende del fondo y no es un token.
- **D2. Una fila de selección compartida en `SettingsComponents.kt`.** Hoy hay tres copias
  (tema, idioma y backend) con icono vectorial, imagen de bandera o subtítulo. La fila acepta un
  `leading` composable para la bandera. Alternativa descartada: dejar las tres copias y solo
  cambiar tokens; volverían a divergir.
- **D3. Mapa tipográfico único.** Cabecera de sección `labelLarge` (SemiBold, `primary`); título
  de fila `titleMedium`; subtítulo `bodyMedium`; entrada y placeholder del buscador `bodyLarge`;
  estado vacío `bodyMedium`; título de hoja `titleLarge`; título de detalle `headlineSmall`.
  Alternativa descartada: conservar los tamaños a mano; es justo lo que impide RF-572.
- **D4. El interruptor se queda con la fila como único objetivo.** `Switch(onCheckedChange = null)`
  evita el doble nodo de TalkBack y el doble toggle potencial que ya apareció en la hoja de
  herramientas (spec 042). Alternativa descartada: quitar el clic de la fila y dejar solo el
  interruptor; cambiaría el comportamiento actual.
- **D5. Escala de formas en constantes, no números repetidos.** `panelShape` (28 dp) cubre el
  panel de detalle y las tarjetas héroe; `badgeShape` (10 dp) cubre insignias y chips compactos;
  `controlShape` (14 dp) cubre el control anidado de origen de modelo. Las hojas y los diálogos
  usan el valor por defecto de Material 3. Alternativa descartada: una forma distinta por
  pantalla; es lo que hoy mezcla 28, 20, 16, 14 y 10 dp.
- **D6. Tres cadenas nuevas en los 9 locales.** «Categorías encontradas», «Opciones encontradas»
  y «Limpiar búsqueda». Alternativa descartada: reutilizar `settings_group_general` y
  `settings_search_placeholder`; hoy dicen otra cosa y confunden (una cabecera «General» para
  todas las categorías).
- **D7. El locale forma parte de la clave del recuerdo de búsqueda.** `LocalConfiguration.current`
  como clave; alternativa descartada: no recordar y refiltrar en cada recomposición (coste
  innecesario) o seguir ignorando el idioma (resultados viejos tras cambiarlo).
- **D8. Categoría sin contenido con estado vacío y acción.** `STORAGE`, `INFORMATION` y `LEGAL`
  son categorías de `SettingsDestination.CATEGORIES` pero no están en el catálogo del hub; hoy
  pintan un panel en blanco si se llega por extra. Alternativa descartada: retirarlas del enum;
  cambiaría el contrato de `fromExtra` y la navegación.
- **D9. Contraste probado solo en los temas fijos.** El tema dinámico lo aporta el sistema y no se
  puede afirmar nada de sus colores desde una prueba; se documenta la limitación. Alternativa
  descartada: no probar contraste; RNF-310 quedaría sin evidencia.
- **D10. Estados de carga, vacío y error solo visuales.** No se añaden reintentos ni flujos
  nuevos; se unifica cómo se pintan los que ya existen. Alternativa descartada: añadir acciones
  de recuperación; sería comportamiento nuevo fuera de esta spec.
- **D11. La dirección de la transición sale del catálogo, no de la pila.** En dos paneles la
  selección de la izquierda manda; la pila solo guarda el historial de móvil. Alternativa
  descartada: usar `backStack` también en dos paneles; hoy no participa de esa navegación.
- **D12. Sin dependencias nuevas y sin cambiar el buscador-píldora.** El buscador se queda como
  campo propio (comparte aspecto con la lista principal), no se sustituye por `SearchBar` de
  Material 3. Alternativa descartada: migrar a `SearchBar`; cambiaría el aspecto y el
  comportamiento sin que la spec lo pida.

## Estrategia de tests

- Rojos primero (JVM puros, sin Robolectric):
  - `GroupedShapeTest`: añadir la escala `panelShape`, `badgeShape`, `controlShape` y conservar
    los casos de grupo de uno, extremos, unión y fila impar.
  - `SettingsTransitionTest`: destino después, antes, igual, desconocido y `HUB` (no categoría).
  - `SettingsContrastTest`: para cada tema fijo de `AppThemes.all`, en claro y oscuro, los pares
    usados por el lenguaje de ajustes superan 4.5:1 (texto) o 3:1 (elemento no textual):
    `onSurface/surface`, `onSurfaceVariant/surface`, `primary/surface`,
    `onSurface/surfaceContainer`, `onSurfaceVariant/surfaceContainer`,
    `onSecondaryContainer/secondaryContainer` y `error/surface`.
  - `SettingsComponentsInvariantsTest`: falla si un archivo de ajustes vuelve a tener
    `fontSize =`, `Color(0x`, `Icons.Default.ChevronRight`, `OutlinedCard` o los widgets
    retirados; falla si `SettingsSwitchRow` no usa `toggleable(` con `role = Role.Switch` y
    `onCheckedChange = null`; falla si una opción exclusiva no usa `SettingsSelectionRow`.
- Comandos:
  - `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.GroupedShapeTest" --tests "com.example.SettingsTransitionTest" --tests "com.example.SettingsContrastTest" --tests "com.example.SettingsComponentsInvariantsTest"`
  - `./gradlew :app:compileIndependentDebugKotlin`
- La suite completa con capturas sigue siendo de CI x86_64 (RNF-309); aquí se corren las pruebas
  puras dirigidas.
- Revisión visual en dispositivo por el usuario con tema claro y oscuro y fuente grande antes de
  cerrar.

## Cobertura de RF

| RF | Dónde |
|---|---|
| RF-572, RF-573, RF-574 | `SettingsComponents.kt` + subpantallas + hojas |
| RF-575, RF-576 | `SettingsComponents.kt` y consumidores ya migrados |
| RF-577, RF-579 | `SettingsSelectionRow` + tema/idioma/backend + hub |
| RF-578, RF-580, RF-581 | `SettingsSwitchRow`, filas y buscador |
| RF-582…RF-586 | `SettingsApp.kt` + `strings.xml` |
| RF-587 | Escala de formas y migración de superficies |
| RF-588, RF-589, RF-590 | `SettingsComponents.kt` + pantallas |
| RF-591 | `SettingsTransition.kt` + `SettingsApp.kt` |
| RF-592, RF-593, RF-594 | `SettingsApp.kt`, `SettingsCategoryDetail.kt` y subpantallas |
| RF-595 | Sin cambios de comportamiento; lo vigilan las pruebas existentes y la revisión visual |
| RNF-303…RNF-314 | Invariantes, pruebas puras, 9 locales y compilación independent |
