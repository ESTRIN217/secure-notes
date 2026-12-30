# MEMORY.md — secure-notes
Memoria del proyecto entre sesiones. Máximo ~50 líneas: resume o elimina lo que ya no aporte.

## Estado actual
- Editor Markup: gutter consciente del ajuste de línea (`gutterRows` puro + `TextMeasurer` con el ancho real del texto); una línea lógica ajustada deja filas en blanco para sus continuaciones. Pruebas `GutterLinesTest` y `MarkupEditorGutterInvariantsTest` en verde.
- Widget rápido: checklist abre una nota nueva en modo lista de tareas, audio abre el grabador de Main, dibujo abre el lienzo de una nota nueva y cámara abre el diálogo de galería/cámara (mismo flujo que la imagen del FAB de Main). Las acciones con bóveda bloqueada esperan al desbloqueo. `QuickWidgetActionTest` y pruebas de widget en verde.
- `SingleNoteWidget` ancla el botón de apertura en la esquina inferior derecha como overlay (`Box` `BottomEnd`) y añade 48 dp al final del scroll, sin barra inferior de ancho completo; título a 20 sp bold y cuerpo a 14 sp. Compilación y `WidgetLayoutMetricsTest` verdes.
- Spec 110 (`rediseno-widgets`) implementada y cerrada. T1–T5 verdes en pruebas dirigidas y builds independent/full; visualmente se verificó separación en lista, scroll en nota individual y cinco tiles rápidos en Infinix. `./gradlew test` abortó con SIGABRT conocido de Robolectric/Roborazzi en este host aarch64; no cambió el resultado dirigido. El modo radial de `QuickNoteWidget` usa la forma `Cookie4Sided` de Material Shapes (vector estático teñido con `widgetBackground` vía `ColorFilter`, sin dependencias nuevas); el modo 2×1 (`PILL`) usa cápsula con app_name, bombillo y botón `+`.
- Spec 109 implementada: `windows_11_fluent` tiene fondos Mica/halos y cristal Haze 2.3.0 opt-in en Main, Ajustes y barra del editor; los demás temas conservan superficies planas. `FluentGlassTest`, `:tema:testDebugUnitTest` y `assembleIndependentDebug` verdes.
- Spec 108 implementada: el tema se comparte en toda la app con `rememberSharedThemeViewModel()` (mismo `ThemeViewModel` del proceso en Main, Settings, editor Markup y CrashReport); `SharedThemeViewModelTest` y pruebas dirigidas de `:app` en verde.
- Spec 107 implementada: tema fijo claro `windows_11_fluent` («Windows 11 Fluent 2») con esquema explícito `Fluent2Palettes` y paleta `SyntaxThemes.Fluent2`; catálogo de catorce temas, etiqueta en los nueve locales, `:tema:testDebugUnitTest` y pruebas puras dirigidas de `:app` en verde.
- Spec 106 implementada: `vscode_dark` corregido contra VS Code Dark Modern de Microsoft (esquema explícito `VSCodePalettes` + paleta `VSCodeDark`); `:tema:testDebugUnitTest`, `SettingsContrastTest`, `ThemeLabelsTest`, `DarkModeTest` y `ThemePreferenceTest` en verde.
- Spec 105 implementada: al añadir o reemplazar un bloque de archivo se elige entre almacenamiento compartido (picker del sistema) y espacio interno (archivos locales de `code_files` enlazados por ruta, sin copia); test puro `CodeFileLocalPathTest`, compilación `independentDebug` y recursos en verde.
- Spec 104 implementada: la píldora flotante de vistas de Main se oculta en la sección Papelera mediante la regla pura `mainViewSwitcherVisible`; test dirigido y compilación `independentDebug` en verde.
- Spec 103 implementada (verificación local): un `REASON_CRASH` del sistema ya no pisa el informe del manejador del mismo fallo, el respaldo sin traza explica el caso y el manejador se instala en `attachBaseContext`; pendiente comprobar en dispositivo con un crash real.
- App Android (`:app`) + módulos `:tema`, `:editor-markup`, `:markdown`, `:visor-pdf`, `:visor-media` y `:lib` (binding llama.cpp); flavors `full` e `independent`.
- Spec 102 implementada (verificación local parcial): archivos del editor enviados a la papelera (`isDeleted`/`deletedAt`, migración Room v2→v3 real), visibles junto a notas con restaurar/eliminar permanente, vaciado unificado y purge de 90 días al arrancar; pendiente migración real y flujo visual en dispositivo/CI.
- Enmienda 044 aplicada: `MainActivity` y `SettingsActivity` comparten el `NotesViewModel`; ajustes hereda el desbloqueo salvo con «bloquear al salir», que bloquea antes de pintar el detalle. Corregido el crash de constructor: el owner se inicializa en `SettingsActivity.onCreate`, después de `super.onCreate()`.
- Spec 101 implementada: catálogo de 13 temas (los 6 históricos + 7 de Terminal), un único esquema por tema fijo, `black_amoled` `#000000` y `light` `#FFFFFF`, siete paletas de sintaxis nuevas, selector desplazable y fila «Modo oscuro» solo con `dynamic`.
- Spec 100 implementada y verificada en dispositivo: jerarquía `parentId`/`sortOrder`, migración Room 12→13, reglas puras de subárbol y operaciones básicas de movimiento/papelera/duplicado; la purga definitiva con confirmación explícita sigue abierta.
- Spec 099 implementada: duplicados de UI migrados a `:tema` (`SettingsDialogShell`, `SettingsSearchBar`, `SettingsSelectionRow`, `SettingsTextField`, `rememberSyncedTextFieldState`); el motor llama.cpp queda fuera del repo (solo se vendoriza el binding `lib/`).

## Decisiones (y por qué)
- Las acciones del widget rápido viajan como extra de `Intent` y se traducen con `QuickWidgetAction`; audio/cámara se ejecutan como acción inicial de `MainListScreen`, no como pantallas nuevas, reutilizando los flujos del FAB. La decisión de ejecutar o esperar a la bóveda vive en `decidirAccionWidget` (pura).
- Spec 109: Haze 2.3.0 difumina el backdrop real solo con `AppTheme.glass != null`; el `ColorScheme` no cambia y los componentes compartidos exponen fallback plano para los otros temas.
- Spec 108: el `ThemeViewModel` vive en el `ViewModelStore` de `SecureNotesApplication` y se obtiene con `rememberSharedThemeViewModel()`; crear instancias por Activity hacía que el cambio de tema en Ajustes no llegara a main hasta recrear.
- Spec 107: `windows_11_fluent` es un tema fijo claro con esquema explícito (Mica `#F3F3F3`, tarjeta `#FFFFFF`, azul Windows `#005FB8`); se añade al final del catálogo y usa una paleta de sintaxis clara propia de 22 campos, sin roles nuevos ni cambios en los temas existentes.
- Spec 106: `vscode_dark` usa un esquema explícito (`VSCodePalettes.kt`) con los colores oficiales de `dark_modern.json`/`dark_plus.json`/`dark_vs.json`; `primary` es `#4DAAFC` (azul de enlace oficial, 6.65:1) y `#0078D4` queda en `inversePrimary` porque el foco oficial solo da 3.64:1 sobre `#1F1F1F` y no pasa AA. `activeLineBackground` `#282828` es `editor.lineHighlightBorder` (Dark Modern no define relleno); `keyword.control` `#C586C0` va a `tertiary` porque `SyntaxTheme` no tiene rol propio.
- Spec 105: un archivo interno se enlaza por su ruta real en `filesDir/code_files` sin copiarlo (decisión del usuario); los archivos solo-SAF (`content://`) no aparecen porque no tienen ruta local que el bloque pueda abrir. El store del editor se crea solo al abrir la opción interna.
- Spec 104: la visibilidad de la píldora de vistas se decide en `mainViewSwitcherVisible(selectionActive, section)` (falsa en `TRASH` o con selección múltiple), no en el composable, para probarla sin Robolectric.
- Spec 103: `ApplicationExitInfo.REASON_CRASH` no conserva la traza Java; `SystemExitReports` solo sobrescribe el informe pendiente si no coincide con la salida dentro de `TOLERANCIA_MISMO_FALLO_MS` (10 s). El manejador se instala en `attachBaseContext` para cubrir `ContentProvider` (p. ej. `ShizukuProvider`) antes de `onCreate`.
- Spec 044 enmienda: `SecureNotesApplication` es el `ViewModelStoreOwner` compartido de `NotesViewModel`; evita que ajustes pida contraseña si main ya está desbloqueada. Con `autoLockTimeout=-1L`, Settings bloquea antes de `setContent`.
- Spec 101: un tema fijo es un solo `ColorScheme` con `isDark` fijo y su `SyntaxTheme`; ignorar `DarkModeOption` evita que un tema negro/ blanco se invierta. Solo `dynamic` sigue al sistema/ajuste.
- Las paletas de Terminal se portan como datos Material (`TerminalPalettes.kt`), no sus paletas de terminal de 16 colores; se ajusta solo lo que no llega a WCAG AA y se conserva el fondo de cada familia. `default` queda claro para no romper su morado.
- Spec 100 usa preorden iterativo y IDs estables `stableId` en `DataBlock`; `PAGE` reescribe referencias internas al duplicar y `PAGE_LINK` conserva referencias libres.
- Los componentes compartidos viven en `:tema` (o `:markdown`): la dependencia entre módulos va en un solo sentido (`:app` → `:editor-markup` → `:tema`; `:visor-pdf` → `:tema`).
- `SearchReplaceBar` recibe `searchPlaceholder` opcional y el reemplazo usa rangos con final exclusivo. La lógica decidible sin `Context` va a una función pura con test JUnit.

## Aprendizajes y errores a evitar
- Las invariantes de fuente leen el código sin comentarios ni textos (escáner lineal, no regex): un KDoc que explica por qué algo NO está no debe contar.
- Robolectric/Roborazzi aborta la suite completa en aarch64 (host de trabajo); aquí se verifican pruebas puras y suites dirigidas.
- Un acento de Terminal puede superar 0.8 de luminancia (el cian de `black_amoled`, 0.81) sin ser un ajuste desbocado; el límite de la prueba de contraste lo contempla.
- Para un `isDark` de UI derivado, usa `currentThemeIsDark()`: respeta el `isDark` de un tema fijo y, en el dinámico, la superficie de la esquema elegida.
- El motor de IA solo se materializa a través de `AiModelHost`; nunca se instancia `LlamaCppEngine`/`OnDeviceService` fuera de él.
- `RichTextConverter.splitSegmentsAt` perdía los segmentos posteriores al corte y `replaceTextRange` perdía el estilo al reemplazar un tramo entero; corregidos al implementar el reemplazo.

## Próximos pasos
- Verificación visual en dispositivo del Mica, blur de listas/barras y fallback plano al cambiar de tema (spec 109).
- Verificar en dispositivo que el informe de un crash conserva la traza del manejador (spec 103).
- Verificación visual en dispositivo de temas nuevos, selector y pantallas tocadas cuando haya dispositivo; mantener la suite completa (Robolectric/Roborazzi) en CI x86_64.
