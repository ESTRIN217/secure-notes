# Plan — Spec 113: Updater solo en `full` y preparación de publicación

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/build.gradle.kts` | `HAS_UPDATER` true/false por flavor | RF-1 |
| `app/src/main/java/com/example/ui/settings/SettingsAvailability.kt` (nuevo) | `isUpdaterDestination`, `settingsCategories`, `resolveSettingsDestination` (puras) | RF-2, RNF-1 |
| `app/src/main/java/com/example/ui/settings/SettingsApp.kt` | catálogo filtrado, búsqueda sobre el filtrado y resolución del destino inicial | RF-2 |
| `app/src/main/java/com/example/SettingsActivity.kt` | resolver el deep link con la disponibilidad del flavor | RF-2 |
| `app/src/main/java/com/example/ui/Screen.kt` | no abrir el destino de actualizaciones si no hay updater | RF-2 |
| `app/src/main/java/com/example/MainActivity.kt` | gatear canal, comprobación silenciosa, permiso y `EXTRA_OPEN_UPDATE` | RF-3 |
| `app/src/main/java/com/example/ui/viewmodel/UpdaterViewModel.kt` | sin init de red/Shizuku y salidas tempranas en red/descarga/instalación/notificación cuando está apagado | RF-3, RF-4 |
| `app/src/full/AndroidManifest.xml` (nuevo) | permiso de instalación, proveedor Shizuku y receptor de instalación solo en `full` | RF-5 |
| `app/src/main/AndroidManifest.xml` | retirar esas declaraciones comunes | RF-5 |
| `fastlane/metadata/android/en-US/full_description.txt` | Android 9+ y aclaración de updater | RF-6 |
| `docs/RELEASE.md` | versión 4.3.0/7, estado real y borradores de reenvío | RF-7 |
| `specs/049-updater-unificado/spec.md` | enmienda que remite a esta spec | RF-4 |
| `app/src/test/java/com/example/SettingsFlavorAvailabilityTest.kt` (nuevo) | pruebas puras de catálogo/destinos | RF-2, RNF-1 |
| `app/src/test/java/com/example/UpdaterFlavorInvariantsTest.kt` (nuevo) | invariantes de build, manifiestos y gates | RF-1, RF-3, RF-5, RNF-4 |

## Decisiones

- El updater se apaga por bandera de flavor (`HAS_UPDATER`), no moviendo código a `src/full`: el
  flujo de `full` no cambia y `independent` conserva compilación simple.
- El catálogo `CATEGORIES` sigue siendo el completo (11 entradas) para no romper las pruebas
  existentes; la app consume `settingsCategories(BuildConfig.HAS_UPDATER)`. Así la regla se prueba
  con ambos valores sin depender del flavor de la tarea de tests.
- El catálogo filtrado decide también la búsqueda: no hace falta apagar términos del índice, porque
  se recorren solo las categorías visibles.
- Los deep links del updater en `independent` caen a `HUB`, igual que un extra desconocido.
- El proveedor de Shizuku y `REQUEST_INSTALL_PACKAGES` salen del manifiesto base mediante overlay
  de `full`; las librerías quedan en el classpath compartido y se documenta en `RELEASE.md`.

## Estrategia de pruebas

1. `SettingsFlavorAvailabilityTest`: catálogo completo con updater, catálogo sin `UPDATE` cuando no
   hay updater, grupos resultantes y resolución de deep links.
2. `UpdaterFlavorInvariantsTest`: bandera por flavor en Gradle, declaraciones solo en `full`, gates
   en `MainActivity`/`UpdaterViewModel`/`SettingsApp`.
3. `:app:testIndependentDebugUnitTest --tests ...` dirigido (pruebas puras) y compilación de ambos
   flavors con `assembleIndependentDebug` / `assembleFullDebug`.
