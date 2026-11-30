# Spec 048 — Componentes comunes de ajustes

Estado: **implementada y verificada en dispositivo** (2026-11-30)

## Contexto y objetivo
Tras la spec 044 el hub de ajustes usa `groupedCardShape` y `SettingsComponents.kt` para la lista
y el detalle, pero las sub-pantallas siguen con el patrón anterior de `SettingsWidgets.kt`:
`SettingsCardGroup` (OutlinedCard con borde y esquinas de 28 dp) y filas `Row` con `clickable`.
Hay ~100 usos repartidos en 11 archivos y dos formas de pintar la misma idea. El proyecto de
referencia `~/ui-polish-md3` centraliza todas las filas en `SettingsComponents.kt`: tarjetas
`Surface` agrupadas con `groupedCardShape(index, count)`, color `surfaceContainer`, y filas
reutilizables `SettingsSwitchRow` / `SettingsActionRow`.

Esta spec unifica **todas** las pantallas de ajustes bajo ese patrón, adaptado a las reglas del
proyecto (textos desde `strings.xml` en 9 locales, tipografía `MaterialTheme.typography`, sin
colores literales). El comportamiento —viewmodels, navegación, diálogos y datos— no cambia.

## Usuarios
- Usuario de teléfono o tablet que recorre los ajustes y espera una misma forma de fila, tarjeta
  y cabecera en todas las secciones.
- Mantenedor que añade un ajuste nuevo y debe tener un único sitio donde copiar la fila.

## Historias de usuario
- HU-1. Como usuario, quiero que todas las pantallas de ajustes usen el mismo estilo de filas y
  tarjetas, para no percibir cambios de diseño al entrar en una sub-pantalla.
- HU-2. Como mantenedor, quiero un único conjunto de componentes de fila, para añadir un ajuste
  sin inventar un tile nuevo.
- HU-3. Como usuario con necesidades de accesibilidad, quiero que las filas sigan siendo
  objetivos de pulsación completos y con textos localizados.

## Definiciones
- **Fila de ajuste**: fila que cambia un valor (`SettingsSwitchRow`) o abre otra pantalla/acción
  (`SettingsActionRow`).
- **Tarjeta agrupada**: `Surface` con `groupedCardShape(index, count)`; las filas consecutivas
  se separan 2 dp y comparten esquinas externas de 22 dp e internas de 6 dp.
- **Contenido especial**: slider, radio button, indicador de progreso o botón; se conserva, pero
  se aloja en una tarjeta agrupada en lugar de un `OutlinedCard` con borde.

## Requisitos funcionales
- RF-389: EL SISTEMA centraliza en `SettingsComponents.kt` los componentes `SettingsSwitchRow`,
  `SettingsActionRow`, `SettingsGroupedCard` y `SettingsBadge` (etiquetas sueltas), además de los
  ya existentes `groupedCardShape`, `SettingsSectionHeader`, búsqueda y filas del hub.
- RF-390: CUANDO una pantalla de ajustes muestra una cabecera de sección, EL SISTEMA usa
  `SettingsSectionHeader`.
- RF-391: CUANDO una pantalla de ajustes muestra una fila que cambia un valor, EL SISTEMA usa
  `SettingsSwitchRow`; cuando abre una pantalla o lanza una acción, usa `SettingsActionRow`.
- RF-392: CUANDO varias filas consecutivas forman un grupo, EL SISTEMA les aplica
  `groupedCardShape(index, count)` y las separa 2 dp, sin divisores entre ellas.
- RF-393: CUANDO una tarjeta contiene contenido especial, EL SISTEMA usa `SettingsGroupedCard`
  con la misma forma agrupada.
- RF-394: EL SISTEMA conserva el comportamiento de cada ajuste: mismos viewmodels, callbacks,
  diálogos, textos y navegación que antes de esta spec.
- RF-395: EL SISTEMA elimina `SettingsWidgets.kt` y ningún archivo de la app importa sus
  componentes (`SettingsSectionTitle`, `SettingsIconContainer`, `SettingsCardGroup`,
  `SettingsSwitchTile`, `SettingsListTile`). `SettingsBadge` no se retira: se traslada al archivo
  compartido (ver corrección). Esto incluye las hojas y diálogos
  de `ui/` que reutilizaban los mismos widgets (`AttachmentAiSheet`, `MoreFormattingSheet`,
  `MoreOptionsDialog`, `ShareFormatSheet` y el bloque de ajustes de `NoteEditorScreen`).
- RF-396: EL SISTEMA vigila el patrón con una prueba de invariantes de fuentes que falla si una
  pantalla de ajustes vuelve a usar los componentes retirados.

## Requisitos no funcionales
- RNF-231: Todo texto visible y todo `contentDescription` sale de `strings.xml` en los 9 locales;
  no se añaden literales ni se copian los textos hardcoded del proyecto de referencia.
- RNF-232: Se usa `MaterialTheme.typography` y roles de `colorScheme`; no se introduce
  `Color(0x...)` en los archivos de ajustes.
- RNF-233: Las filas usan `Surface(onClick = …)`, no `Modifier.clickable`, y conservan un
  objetivo de pulsación de altura suficiente.
- RNF-234: Los identificaciones y parámetros de los componentes nuevos van en inglés; los
  comentarios y la documentación, en español (spec 001).
- RNF-235: No se añaden dependencias ni se toca la lógica de IA, copia, almacenamiento ni bloqueo.

## Casos límite
- Una fila con icono `null`: no deja hueco de icono; el título empieza en el padding de la tarjeta.
- Una fila con `trailingBadge`: muestra el badge y no el chevron.
- Un grupo de una sola fila: `groupedCardShape` devuelve esquinas de 22 dp en los cuatro lados.
- Textos largos: título y subtítulo se limitan con `TextOverflow.Ellipsis` y `maxLines`.
- El panel de detalle de la spec 044 y las sub-pantallas con `Scaffold` propio comparten los
  mismos componentes; el patrón no altera el ancho de 600 dp ni la pila de navegación.

## Fuera de alcance
- `EngineStatusCard` del proyecto de referencia: depende de un modelo de datos ajeno y usa colores
  literales; el estado del motor en `AiSettingsScreen.kt` se migra con los componentes de aquí.
- Sliders, radio buttons, progresos y botones: siguen siendo contenido especial, no filas.
- Cambios de comportamiento, de textos existentes o de estructura de navegación.

## Criterios de finalización
- `SettingsComponentsInvariantsTest` en verde y `./gradlew :app:compileIndependentDebugKotlin`
  y `./gradlew :app:testIndependentDebugUnitTest` correctos.
- Cero usos de los componentes de `SettingsWidgets.kt` fuera de su propio archivo (que se borra).
- Sin `Color(0x...)` nuevo en `ui/settings/` y sin textos literales en `Text(`/`contentDescription`.
- `docs/GUIDELINES.md` y `MEMORY.md` actualizados. ✅ Verificada en dispositivo (2026-11-30):
  filas/tarjetas agrupadas, padding de Copia y Almacenamiento y badges recuperados.

## Corrección (2026-11-29)
- RF-395: al retirar `SettingsCardGroup` se fue su `padding(horizontal = 16.dp)`. El resto de
  pantallas ya lo tenía en el `contentPadding` de su `LazyColumn`, pero Copia de seguridad y
  Administrador de almacenamiento no, y sus tarjetas quedaron pegadas al borde. Ambas llevan
  ahora `PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp)` (el factory de
  Compose no mezcla `horizontal` con `top`/`bottom`); el `Snackbar` de almacenamiento pierde su
  `padding(16.dp)` propio para no quedar a 32 dp. La misma prueba de invariantes vigila el padding
  horizontal de esas dos listas.
- RF-389 (2026-11-30): el usuario pide recuperar las píldoras de `SettingsBadge`, que la migración
  había sustituido por texto plano. `SettingsBadge` vuelve a `SettingsComponents.kt` con
  `secondaryContainer`/`onSecondaryContainer` y se usa en las etiquetas sueltas de Acerca de.
  `HeaderCard` conserva sus guardas `if (label != null)`: el badge sigue siendo de `String` no nulo
  y las etiquetas opcionales (plataforma, arquitectura) no se pintan cuando faltan.

## Dudas abiertas
- Ninguna. Alcance, fidelidad al patrón y vía SDD aprobados por el usuario el 2026-11-29.
