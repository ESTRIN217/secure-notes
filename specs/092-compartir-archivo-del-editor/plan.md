# Plan 092 — «Compartir» envía el archivo del editor como adjunto

| Archivo | Responsabilidad | RF |
|---|---|---|
| `editor-markup/.../utils/ShareFile.kt` | Instantánea en `cacheDir/share/`, nombre seguro, intent `ACTION_SEND` con `EXTRA_STREAM`. | RF-1038, RF-1039 |
| `editor-markup/.../ui/MarkupEditorApp.kt` | Sustituye el envío de texto por `compartirArchivo(...)` en `Dispatchers.IO` y registra fallos. | RF-1038, RF-1040 |
| `editor-markup/src/main/res/values*/strings.xml` | `share_script` pasa a «Compartir»/«Share» y equivalentes. | RF-1037 |
| `editor-markup/src/test/.../ShareFileTest.kt` | Pruebas JVM puras del nombre y la instantánea UTF-8 en `@TempDir`. | RNF-484 |
| `editor-markup/src/test/.../ShareFileInvariantsTest.kt` | Invariantes de fuentes del intent, del menú y de los locales. | RNF-484 |

- El `FileProvider` de `:app` ya expone `cacheDir` (`<cache-path path=".">`) y la authority es
  `${context.packageName}.fileprovider`, el mismo patrón del resto de la app.
- La instantánea usa el contenido en memoria para cubrir SAF y cambios sin guardar; se sobrescribe
  por nombre en `cacheDir/share/`.
- El MIME sale de `MimeTypeMap` por extensión; si no hay tipo, cae a `text/plain`.
- `ClipData.newRawUri` y `FLAG_GRANT_READ_URI_PERMISSION` propagan la lectura al destino.
- Verificación: `ShareFileTest`, `ShareFileInvariantsTest` y `:editor-markup:compileDebugKotlin`.
