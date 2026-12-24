# Spec 088 — FilesPanel con los componentes compartidos

Estado: implementada (verificada en dispositivo)

## Contexto y objetivo

`FilesPanel` (spec 081) es el panel de archivos compartido entre la vista Archivos de Main y la hoja
modal del editor Markup. Aunque ya usa `groupedCardShape` de `:tema`, mantiene implementaciones
locales que duplican piezas del lenguaje de ajustes: un buscador píldora (`FilesFilterField`), una
cabecera de sección con tipografía manual y una fila con `Surface`/`Row` y colores propios
(`FileItemRow`).

El objetivo es que el panel use las piezas compartidas de `:tema/components` y elimine ese código
duplicado, sin cambiar el comportamiento de abrir, borrar, buscar, el estado vacío ni los `testTag`.

## Usuarios

- Quien usa la vista Archivos de Main o la hoja de archivos del editor Markup.
- Quien mantiene la interfaz y necesita que buscador, cabeceras y filas tengan un solo origen.

## Historias de usuario

- HU-1. Como usuario, quiero que el panel de archivos se vea y se comporte como el resto de la app
  sin perder búsqueda, selección ni borrado.
- HU-2. Como desarrollador, quiero eliminar del editor las copias del buscador, la cabecera y la fila
  de selección para que los cambios visuales se hagan una sola vez.

## Definiciones

- **Componentes compartidos**: `SettingsSearchBar`, `SettingsSectionHeader`,
  `SettingsSelectionRow` y `groupedCardShape` de `:tema/components`, usados por `:app` y
  `:editor-markup`.
- **FilesPanel**: panel de archivos de `:editor-markup` consumido por Main y por `FilesDrawerSheet`.

## Requisitos funcionales

- RF-1017. EL SISTEMA usa `SettingsSearchBar` como buscador de archivos, con `files_filter_hint`,
  `cd_clear` y el `testTag("file_filter_input")`, y elimina `FilesFilterField` y su
  `OutlinedTextField`.
- RF-1018. EL SISTEMA usa `SettingsSectionHeader` para la cabecera `files_my_files` y elimina el
  `Text` con tipografía y espaciado manuales.
- RF-1019. EL SISTEMA usa `SettingsSelectionRow` para cada archivo, con título `file.name`, subtítulo
  `lenguaje • tamaño • origen`, icono del lenguaje, `selected = isSelected`, forma
  `groupedCardShape(index, total)` y `testTag("file_item_<nombre>")`.
- RF-1020. EL SISTEMA conserva en la fila la acción de borrar en `trailing`, con
  `contentDescription = delete`, `testTag("delete_file_<nombre>")` y color `error`.
- RF-1021. EL SISTEMA elimina `FileItemRow` como `Surface`/`Row` manual y deja de definir una fila
  de archivo propia.
- RF-1022. CUANDO el usuario escribe en el buscador, EL SISTEMA filtra los archivos por nombre; al
  pulsar limpiar, EL SISTEMA vacía la búsqueda y vuelve a mostrar todos los archivos.
- RF-1023. CUANDO el usuario pulsa una fila, EL SISTEMA invoca `onSelectFile`; AL pulsar borrar,
  invoca `onDeleteFile` sin abrir el archivo.
- RF-1024. EL SISTEMA conserva el estado vacío con sus botones Nuevo e Importar y los `testTag`
  `files_empty_new_btn` y `files_empty_import_btn`.
- RF-1025. EL SISTEMA conserva claves estables en la lista y añade `contentType` a la cabecera y a
  los elementos de archivo.

## Requisitos no funcionales

- RNF-466. Sin dependencias ni artefactos nuevos en el APK.
- RNF-467. La dirección de dependencias se conserva: `:app` → `:editor-markup` → `:tema`; no se
  modifica `:tema` ni `:app`.
- RNF-468. Sin cadenas nuevas: se reutilizan las existentes en los locales del editor.
- RNF-469. Una invariante de fuentes en `:editor-markup` vigila el uso de las piezas compartidas, la
  ausencia de la copia local y la conservación de los `testTag`.
- RNF-470. Las pruebas de `:tema` y `:editor-markup`, las invariantes dirigidas de `:app` y las
  compilaciones disponibles en el host quedan en verde.

## Casos límite

- Lista vacía sin búsqueda: estado vacío con Nuevo e Importar según los callbacks recibidos.
- Búsqueda sin coincidencias: estado vacío con lupa y sin botones de alta.
- Nombre de archivo largo: el título de la fila se recorta con elipsis (`SettingsSelectionRow`).
- Origen SAF, importado o de muestra: el subtítulo mantiene el origen correspondiente en sus textos
  traducidos.
- Tema claro, oscuro y dinámico: la fila seleccionada usa los roles de `SettingsSelectionRow`.
- Lista con un solo archivo: `groupedCardShape(0, 1)` da las cuatro esquinas exteriores.

## Fuera de alcance

- Cambiar `FilesDrawerSheet`, su cabecera o sus botones Abrir/Nuevo.
- Modificar `SettingsSearchBar`, `SettingsSectionHeader` o `SettingsSelectionRow` de `:tema`.
- Mover a `:tema` componentes de `:app` como `SettingsActionRow`.
- Cambiar el filtrado, la confirmación de borrado, los textos o las traducciones.

## Criterios de finalización

- `FilesPanel.kt` no contiene `FilesFilterField`, `OutlinedTextField`, `OutlinedTextFieldDefaults` ni
  una `Surface` manual para filas.
- Usa `SettingsSearchBar`, `SettingsSectionHeader` y `SettingsSelectionRow`, conserva callbacks,
  estado vacío y `testTag`.
- Invariante de fuentes nueva y suites dirigidas en verde.
