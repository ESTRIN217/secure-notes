# Spec 099 — Migración de duplicados a los componentes compartidos
Estado: implementada

## Contexto y objetivo
La auditoría de uso de los componentes de `com.estrin217.tema.components` mostró que la mayoría
de pantallas ya consumen las piezas compartidas (`groupedCardShape`, `SettingsSectionHeader`,
`SettingsBadge`, `SettingsGroupedCard`, `SettingsDialogShell`, `SettingsSearchBar`,
`SettingsSecureField`, `SettingsSelectionRow`, `SettingsTextField`,
`rememberSyncedTextFieldState`). Quedan duplicados manifiestos en cinco áreas: el diálogo de
gestión de etiquetas, los campos de búsqueda de las tarjetas flotantes,
las filas de selección/radio de modelos e instalador y los puntos de color, el campo de enlace
de página y el campo LaTeX del editor de diálogos, y los dos puentes de sincronización de
estado equivalentes a `rememberSyncedTextFieldState`. El objetivo es que esos puntos consuman
las piezas compartidas, sin duplicar la lógica ni los estilos.

## Usuarios
- Usuario que gestiona etiquetas (diálogo Manage Tags).
- Usuario que usa la búsqueda de las tarjetas flotantes.
- Usuario que selecciona opciones de modelo (on-device) o método de instalador.
- Usuario que elige colores en el bloque de dibujo.
- Usuario que escribe un enlace en bloques de página o una ecuación LaTeX en diálogos.
- Usuario del visor PDF y del Anotador (sincronización de campos).

## Historias de usuario
- HU-1. Como usuario de etiquetas, quiero que el diálogo Manage Tags use `SettingsDialogShell`, para ver coherencia con el resto de diálogos.
- HU-2. Como usuario, quiero que las búsquedas de las tarjetas flotantes usen `SettingsSearchBar`.
- HU-3. Como usuario, quiero que las opciones de modelo, el método de instalador y los puntos de color se elijan con `SettingsSelectionRow`.
- HU-4. Como usuario, quiero que el campo de enlace de página y el campo LaTeX usen `SettingsTextField`.
- HU-5. Como usuario, quiero que los campos del Anotador y del visor PDF sincronicen con el estado de la pantalla mediante `rememberSyncedTextFieldState`.

## Requisitos funcionales
- RF-99.1: EL SISTEMA muestra el diálogo de gestión de etiquetas con `SettingsDialogShell`, conservando el título, la acción de cerrar (icono Close) y el contenido (lista de etiquetas + botón OK).
- RF-99.2: EL SISTEMA usa `SettingsSearchBar` en `FloatingNoteCard` (pestaña Recientes); el contador de coincidencias y los botones prev/siguiente se conservan fuera de la barra.
- RF-99.3: EL SISTEMA usa `SettingsSelectionRow` en `ModelOptionRow` (título = nombre del modelo, `selected` = selección, `supporting` = texto de RAM mínima + insignias de capacidades + texto de recomendación, `trailing` = check de descarga y aviso de RAM), en las filas del selector de instalador (título = etiqueta, `selected` = método actual, `supporting` = descripción) y en los puntos de color de `EditableDrawingBlock` (`leading` = muestra de color, `title` = etiqueta, `selected` = color activo).
- RF-99.4: EL SISTEMA usa `SettingsTextField` en el campo de enlace de `PageBlockSheet` (valor, cambio, label y placeholder existentes) y en el campo LaTeX de `NoteEditorDialogs` (valor, cambio y label existentes).
- RF-99.5: EL SISTEMA usa `rememberSyncedTextFieldState` en `MeetingField` (el campo custom se conserva) y en el puente de `PdfViewerScreen`.

## Requisitos no funcionales
- RNF-99.1: Sin nuevos recursos ni cadenas; los textos existentes se conservan (`search_placeholder`, `label_search`, `clear_search` para la barra de búsqueda; los demás strings ya existen).
- RNF-99.2: Las invariantes de fuente (`SharedComponentsDuplicatesInvariantsTest`) vigilan cada migración.
- RNF-99.3: `:visor-pdf` gana la dependencia `:tema` para usar `rememberSyncedTextFieldState`; la dirección es `:visor-pdf` → `:tema` (sin ciclo).
- RNF-99.4: Las pruebas puras dirigidas y la compilación `independent` quedan en verde.

## Casos límite
- Diálogo Manage Tags con cero etiquetas: la lista vacía se mantiene dentro de la superficie compartida.
- Búsqueda sin texto: la barra muestra el placeholder y no el botón de limpiar.
- Opción de modelo no descargada ni en riesgo de RAM: `trailing` queda vacío.
- Bloque de página sin enlace: el campo de enlace se comporta como antes (vacío, placeholder).
- PDF con valor externo distinto del estado del campo: el estado externo manda y no se reenvía el cambio (comportamiento de `rememberSyncedTextFieldState`).

## Fuera de alcance
- Unificación de constantes de radio (G): `groupedOuterRadius`, `groupedInnerRadius`, `badgeShape` ya tienen dueño único en `:tema`.
- Patrón `padding(horizontal = 18.dp, vertical = 14.dp)` repetido (H).
- Vocabulario local de ajustes (I): nombres como `SettingsSwitchRow`, `SettingsCategoryDetail`, etc.
- Bridges custom de `Editable*` y `WysiwygCodeBlock` (definir, no duplican).
- `InlineSearchBar` de `FloatingEditorToolbar`: mantiene su diseño de fila única (icono + campo + contador + controles); el fichero queda fuera del alcance de este spec.

## Criterios de finalización
- `ManageTagsDialog` usa `SettingsDialogShell`; `FloatingNoteCard` usa `SettingsSearchBar`; `ModelOptionRow`, el selector de instalador y los puntos de color usan `SettingsSelectionRow`; `PageBlockSheet` y `NoteEditorDialogs` usan `SettingsTextField`; `MeetingText` y `PdfViewerScreen` usan `rememberSyncedTextFieldState`.
- Las invariantes de fuente pasan y la compilación `independent` está en verde; `MEMORY.md` queda actualizado.

## Dudas abiertas
- Ninguna: todas las decisiones se tomaron en el plan (diseños de las piezas compartidas, slots `leading`/`supporting`/`trailing`, labels como `String`, campo custom del Anotador conservado.
