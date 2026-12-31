# MEMORY.md — secure-notes
Memoria del proyecto entre sesiones. Máximo ~50 líneas: resume o elimina lo que ya no aporte.
## Estado actual
- Secure Notes Android: `:app` más `:tema`, `:editor-markup`, `:markdown`, `:visor-pdf`, `:visor-media` y `:lib`; flavors `full` e `independent`.
- La suite `testIndependentDebugUnitTest` está en verde (1697 tests) tras corregir IDs deterministas de Markdown, umbral del editor y expectativas migración/captura.
- Preparación de 4.3.0: versión 4.3.0 / code 7 y notas listas; commit `55070fd` ya está en `origin/main`. Aún sin tag ni compilación.
- Las specs 056 (LiteRT-LM en independent) y 057 (catálogo/importación LiteRT) siguen siendo borradores y se incluyen en el commit de preparación, no se describen como funciones publicadas.
- README y documentación de arquitectura/guías reflejan el código actual; la landing estática tiene galerías responsive de capturas de teléfono y tablet.
- Spec 112 implementada: descargas de modelos atómicas (`.part` → rename tras validar) y progreso limitado a 200 ms; `ModelDownloader` singleton en `SecureNotesApplication`.
- Specs 111–103 implementadas según el estado descrito en `AGENTS.md`; visuales y verificaciones de dispositivo pendientes para algunas superficies.
## Decisiones (y por qué)
- El motor llama.cpp permanece fuera del repo; solo se vendoriza el binding Android en `lib/`.
- `independent` no depende de NDK/CMake ni Google Drive; CI verifica esa variante y los módulos de librería.
- El motor on-device solo se materializa mediante `AiModelHost`; estado/pesos no se inicializan al crear el ViewModel.
- La lógica decidible sin `Context` vive en funciones puras y se prueba con JUnit.
- Para 4.3.0 la nota de Fastlane usa `versionCode` 7; los APK, checksums, tag y publicación quedan para la fase posterior.
## Aprendizajes y errores a evitar
- Suite Robolectric/Roborazzi completa aborta con SIGABRT en este host aarch64; se valida en CI x86_64. No confundirlo con un fallo de producto.
- Las conversiones Markdown que se serializan deben asignar `stableId` deterministas; UUID aleatorio rompe comparaciones entre dos conversiones iguales.
- En cambios de Room/KSP, limpiar solo si el código generado queda obsoleto; no desactivar incremental.
- Las 9 localizaciones deben recibir juntas cada cadena nueva; AAPT2 requiere escapar apóstrofes crudos como `\'`.
- Mantener las notas de release separadas de los specs que continúan como borrador.
## Próximos pasos
- Compilar ambos APK release y verificar las pruebas en CI x86_64.
- Después, crear `v4.3.0`, publicar en GitHub con los dos APK y sus `.sha256` separados, y actualizar roadmap/metadata.
- Continuar revisión de los borradores 056 y 057 antes de aprobarlos.
