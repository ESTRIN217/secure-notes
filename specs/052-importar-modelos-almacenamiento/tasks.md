# Tareas 052

- [x] **T1. Piezas puras de modelos importados.** RF-465…RF-467, RF-470, RNF-262
  - Hecho cuando: `ImportedModelsTest` en rojo y luego en verde para construcción, fusión, resolución por ruta, nombre único, RAM y etiquetas.
- [x] **T2. Validación GGUF compartida y listado en disco.** RF-459, RF-472
  - Hecho cuando: descarga e importación usan la misma comprobación de cabecera y el escaneo ignora los ficheros del catálogo.
- [x] **T3. Copia con progreso y cancelación.** RF-461…RF-463, RNF-257, RNF-260
  - Hecho cuando: `ModelImporterTest` copia un fichero de prueba, valida la magia y no deja `.part` al fallar.
- [x] **T4. Integración en el ViewModel.** RF-464, RF-468, RF-469
  - Hecho cuando: la lista combinada se publica, el importado se puede seleccionar/cargar/borrar y las cachés por id lo reconocen.
- [x] **T5. UI en panel de modelos.** RF-458, RF-462, RF-471
  - Hecho cuando: el panel abre el selector, muestra progreso/cancelación y el importado aparece con origen local.
- [x] **T6. UI en Ajustes de IA.** RF-458, RF-462, RF-471
  - Hecho cuando: la sección de modelos abre el selector, muestra progreso/cancelación y oculta el enlace a Hugging Face.
- [x] **T7. Strings en los 9 locales.** RNF-261
  - Hecho cuando: `grep` de las claves nuevas aparece 9 veces.
- [x] **T8. Compilación y tests.** RNF-262
  - Hecho cuando: ambos flavors compilan y los tests puros implicados están en verde.
