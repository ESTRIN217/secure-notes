# Plan 052 — Importar modelos GGUF del almacenamiento compartido

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `data/ai/ImportedModels.kt` (nuevo) | Piezas puras: construir el `OnDeviceModel` de un importado, fusionar listas, resolver por ruta, nombre único, estimación de RAM y etiquetas. |
| `data/ai/GgufFile.kt` (nuevo) | Magia `GGUF` y validación de cabecera compartida por descarga e importación. |
| `data/ai/ModelImporter.kt` (nuevo) | `ImportState` + copia con progreso/cancelación desde una `Uri` al directorio de modelos. `Context` solo para el `ContentResolver`. |
| `data/ai/ModelDownloader.kt` | Expone el directorio, lista los `.gguf` locales que no son del catálogo, nombres ocupados y espacio libre; usa `GgufFile`. |
| `ui/viewmodel/AiViewModel.kt` | Lista combinada `onDeviceModels`, `importedModels`, `importOnDeviceModel(uri)`, `cancelImport()`; las búsquedas por catálogo pasan a la lista combinada. |
| `ui/AiChatScreen.kt` | Pasa la lista combinada y el estado de importación al selector/panel. |
| `ui/ModelManagerPanel.kt` | Acción de importar + progreso/cancelación. |
| `ui/settings/AiSettingsScreen.kt` | Acción de importar + progreso/cancelación; lista combinada; origen local para importados. |
| `res/values*/strings.xml` | 9 locales. |
| `app/src/test/java/com/example/ImportedModelsTest.kt`, `ModelImporterTest.kt` | Tests JVM puros. |

## Funciones puras (sin `Context`, con tests)

```kotlin
fun importedModelFrom(fileName: String, sizeBytes: Long): OnDeviceModel
fun mergeOnDeviceModels(catalog: List<OnDeviceModel>, imported: List<OnDeviceModel>): List<OnDeviceModel>
fun resolveModelByPath(models: List<OnDeviceModel>, path: String): OnDeviceModel?
fun uniqueFileName(taken: Set<String>, requested: String): String
fun estimateMinRamMb(fileSizeMb: Int): Long
fun estimateRecommendedRamMb(fileSizeMb: Int): Long
fun paramsLabelFromFileName(fileName: String): String
internal fun copyWithProgress(input: InputStream, output: OutputStream, totalBytes: Long, onCopied: (Long) -> Unit)
```

## Algoritmo

**Importación** (IO):
1. `OpenDocument("*/*")` → `Uri`.
2. Resolver nombre visible (`OpenableColumns.DISPLAY_NAME`) y tamaño (`SIZE`); sanear y normalizar a `.gguf`.
3. `uniqueFileName` con los nombres existentes.
4. Si se conoce el tamaño y `usableSpace` no alcanza → fallo con aviso.
5. Copiar a `<nombre>.part` con `copyWithProgress` publicando `ImportState.Copying`.
6. Validar cabecera `GGUF` del `.part`; si no → borrar y fallo.
7. Renombrar a `<nombre>.gguf`; publicar `Completed`.
8. En cancelación o excepción: borrar `.part` (RNF-260).

**Listado** (IO, al refrescar):
1. Listar `filesDir/models/*.gguf`.
2. Descartar los que pertenecen al catálogo (por `ggufFileName`) y los de cabecera inválida.
3. Construir `OnDeviceModel` por fichero (id `imported:<nombre>`).
4. Fusionar con el catálogo y recalcular descargados.
5. Sincronizar las cachés de contexto/plantilla por id.

## Interfaz

- `ModelImporter.state: StateFlow<ImportState>` (`Idle`, `Copying`, `Completed`, `Failed`).
- `AiViewModel.onDeviceModels: StateFlow<List<OnDeviceModel>>`, `importedModels`, `importState`,
  `importOnDeviceModel(uri: Uri)`, `cancelImport()`.

## Decisiones justificadas

- **El registro de importados se deriva del disco, no de preferencias.** La fuente de verdad es el
  `.gguf` presente; así el borrado externo se auto-sana y la copia de seguridad no restaura entradas
  huérfanas. Alternativa descartada: JSON en `SharedPreferences`.
- **Se copia el contenido en vez de retener el `content://`.** El motor abre el fichero por ruta y
  hace mmap; un URI no es fiable a largo plazo y el permiso persistible añade fugas de permisos.
  Alternativa descartada: `takePersistableUriPermission`.
- **Los importados son `OnDeviceModel` construidos en runtime.** Reutiliza selector, descarga de
  pesos, cachés por id, favoritos y borrado sin bifurcar toda la app. Alternativa descartada:
  una jerarquía nueva `LocalModel` sellada.
- **Si el nombre coincide con el catálogo no hay entrada nueva.** Es el mismo fichero que descargaría
  el descargador y así se evita un duplicado en la lista (RF-465).
- **Id estable = `imported:<nombre de fichero>`.** Favoritos y ocultos sobreviven a reimportar.

## Estrategia de tests

- JVM puros con JUnit Jupiter y `@TempDir` para `copyWithProgress`/validación.
- `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.ImportedModelsTest" --tests "com.example.ModelImporterTest"` y los tests existentes del catálogo.
- La suite con Roborazzi no es fiable en este host (SIGABRT documentado); la UI se verifica compilando ambos flavors.
