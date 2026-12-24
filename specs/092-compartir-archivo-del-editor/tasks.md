# Tareas 092 — «Compartir» envía el archivo del editor como adjunto

- [x] **T1. Pruebas primero.** RF-1037, RF-1038, RF-1039, RNF-484
  - Hecho cuando: `ShareFileTest` prueba el nombre seguro y la instantánea; la invariante exige
    `EXTRA_STREAM`, permiso de lectura, ausencia de `EXTRA_TEXT` y el texto en los locales.
- [x] **T2. Compartidor de archivos.** RF-1038, RF-1039
  - Hecho cuando: `ShareFile` escribe la instantánea y construye el intent con `FileProvider`,
    `EXTRA_STREAM`, `ClipData` y tipo MIME.
- [x] **T3. Menú y etiquetas.** RF-1037, RF-1040
  - Hecho cuando: el menú llama a `compartirArchivo` en `Dispatchers.IO`, registra fallos y los
    locales dicen «Compartir»/«Share» y equivalentes.
- [x] **T4. Pruebas y compilación.** RNF-484
  - Hecho cuando: las pruebas puras dirigidas y `compileDebugKotlin` de `:editor-markup` quedan en
    verde.
- [x] **T5. Documentación y memoria.**
  - Hecho cuando: la spec 092 figura implementada y `MEMORY.md` recoge el cambio.
