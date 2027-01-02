# MEMORY.md — secure-notes
Memoria del proyecto entre sesiones. Máximo ~50 líneas: resume o elimina lo que ya no aporte.
## Estado actual
- Secure Notes Android: `:app` más `:tema`, `:editor-markup`, `:markdown`, `:visor-pdf`, `:visor-media` y `:lib`; flavors `full` e `independent`.
- La suite `testIndependentDebugUnitTest` está en verde (1697 tests) tras corregir IDs deterministas de Markdown, umbral del editor y expectativas migración/captura.
- 4.3.0 publicada: versión 4.3.0 / code 7, tag `v4.3.0` y GitHub Release con los dos APK y sus `.sha256` separados (2027-01-01).
- 4.3.1 publicada: versión 4.3.1 / code 8, tag `v4.3.1` y GitHub Release con ambos APK y sus `.sha256` separados (2027-01-02); `independent` sin updater en esta versión, volverá en la próxima release.
- Solicitudes 4.3.1 enviadas: MR F-Droid [!65607](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/65607) e issue IzzyOnDroid [#1323](https://codeberg.org/IzzyOnDroid/repodata/issues/1323), a la espera de revisión.
- Las specs 056 (LiteRT-LM en independent) y 057 (catálogo/importación LiteRT) siguen siendo borradores y se incluyen en el commit de preparación, no se describen como funciones publicadas.
- README y documentación de arquitectura/guías reflejan el código actual; la landing estática tiene galerías responsive de capturas de teléfono y tablet.
- Spec 112 implementada: descargas de modelos atómicas (`.part` → rename tras validar) y progreso limitado a 200 ms; `ModelDownloader` singleton en `SecureNotesApplication`.
- Spec 113 implementada: updater apagado en `independent` con `BuildConfig.HAS_UPDATER` (catálogo, búsqueda, deep links, arranque y ViewModel); `REQUEST_INSTALL_PACKAGES`, `ShizukuProvider` y `UpdateInstallReceiver` solo en `src/full/AndroidManifest.xml`; Fastlane corregido a Android 9+; `docs/RELEASE.md` actualizado con borradores de reenvío F-Droid/IzzyOnDroid.
- Specs 111–103 implementadas según el estado descrito en `AGENTS.md`; visuales y verificaciones de dispositivo pendientes para algunas superficies.
- Corregido el crash de `ButtonGroup` de Material3 1.5.0: no puede recibir `fillMaxWidth()` porque el desbordamiento recorta `maxWidth` sin resetear `minWidth`. Corregidos Backup/Restore, nube y tabla, con invariantes en tests.
## Decisiones (y por qué)
- El motor llama.cpp permanece fuera del repo; solo se vendoriza el binding Android en `lib/`.
- `independent` no depende de NDK/CMake ni Google Drive; CI verifica esa variante y los módulos de librería.
- El motor on-device solo se materializa mediante `AiModelHost`; estado/pesos no se inicializan al crear el ViewModel.
- La lógica decidible sin `Context` vive en funciones puras y se prueba con JUnit.
- Para 4.3.1 la nota de Fastlane usa `versionCode` 8; la release GitHub adjunta los APK y un checksum separado por flavor.
- En 4.3.1 el updater solo existe en `full`; `independent` (F-Droid/IzzyOnDroid) no consulta GitHub ni declara permisos/Shizuku de instalación. El usuario indicó que el updater volverá en la próxima release.
## Aprendizajes y errores a evitar
- Suite Robolectric/Roborazzi completa aborta con SIGABRT en este host aarch64; se valida en CI x86_64. No confundirlo con un fallo de producto.
- Las conversiones Markdown que se serializan deben asignar `stableId` deterministas; UUID aleatorio rompe comparaciones entre dos conversiones iguales.
- En cambios de Room/KSP, limpiar solo si el código generado queda obsoleto; no desactivar incremental.
- Las 9 localizaciones deben recibir juntas cada cadena nueva; AAPT2 requiere escapar apóstrofes crudos como `\'`.
- Mantener las notas de release separadas de los specs que continúan como borrador.
## Próximos pasos
- Seguir la revisión de la MR F-Droid !65607 y de la issue IzzyOnDroid #1323 (4.3.1) y corregir lo que pidan.
- Continuar revisión de los borradores 056 y 057 antes de aprobarlos.
