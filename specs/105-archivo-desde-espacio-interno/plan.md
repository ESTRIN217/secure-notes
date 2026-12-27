# Plan 105 — Archivo desde el espacio interno (Code Files)

Estado: implementada

## Archivos y responsabilidades

- `editor-markup/.../utils/CodeFileLocalPath.kt`: función pura que resuelve la ruta local de una fila
  `CodeFile` o `null` si es de SAF.
- `editor-markup/.../data/CodeFileStore.kt`: expone `localPathOf(file)` con el directorio de `code_files`.
- `editor-markup/src/test/.../CodeFileLocalPathTest.kt`: tests puros de resolución.
- `app/.../ui/NoteEditorDialogs.kt`: diálogo `FileSourceDialog` con las dos opciones.
- `app/.../ui/InternalFilePickerSheet.kt`: hoja con la lista de archivos internos.
- `app/.../ui/NoteEditorFileOperations.kt`: método para adjuntar una ruta local existente.
- `app/.../ui/NoteEditorScreen.kt`: estados del diálogo y la hoja en los tres puntos de entrada.
- `app/src/main/res/values*/strings.xml`: cadenas nuevas en los 9 locales.

## Funciones puras propuestas

- `CodeFileLocalPath.resolve(file: CodeFile, storageDirectory: String): String?`: `null` si la fila
  tiene `uriString` o ruta `content://`; normaliza `file://`; usa `storageDirectory/name` si no hay
  `filePath`.

## Algoritmo

1. El editor pide origen al añadir/reemplazar archivo.
2. Compartido → lanza el picker del sistema actual.
3. Interno → abre la hoja de archivos locales; al elegir, resuelve la ruta, comprueba que existe y
   aplica la selección al bloque con `applyFileSelection`.

## Interfaz

- Diálogo con dos tarjetas: «Almacenamiento compartido» y «Espacio interno».
- Hoja «Archivos internos» con nombre, lenguaje e icono por extensión; estado vacío.

## Decisiones y alternativas

- Se referencia la ruta de `code_files` sin copiar (decisión del usuario): los cambios en el archivo se
  reflejan en la nota. Alternativa descartada: copiar al `filesDir` de la nota, rompe el enlace vivo.
- Los archivos solo-SAF se excluyen porque no tienen ruta local que el bloque pueda abrir.

## Estrategia de tests

- Test puro `CodeFileLocalPathTest`: ruta absoluta, prefijo `file://`, fila sin `filePath`, `uriString`
  de contenido, `filePath` de contenido y nombre en blanco.
- Compilación dirigida `:app:compileIndependentDebugKotlin` y `:editor-markup:test`.

## Cobertura RF

- RF-105.1–105.4: diálogo, hoja y aplicación de ruta.
- RF-105.5: comprobación de existencia y aviso.
- RF-105.6: estado vacío.
- RNF-105.1–105.3: función pura con test, store perezoso, cadenas en 9 locales.
