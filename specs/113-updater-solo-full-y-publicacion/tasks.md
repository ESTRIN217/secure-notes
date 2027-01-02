# Tareas — Spec 113: Updater solo en `full` y preparación de publicación

- [x] **T1. Bandera y reglas puras (RF-1, RF-2, RNF-1).**
  - `HAS_UPDATER` en `app/build.gradle.kts`.
  - `SettingsAvailability.kt` con `isUpdaterDestination`, `settingsCategories` y
    `resolveSettingsDestination`.
  - `SettingsFlavorAvailabilityTest` en verde.

- [x] **T2. Ajustes y deep links (RF-2).**
  - `SettingsApp` usa `settingsCategories(BuildConfig.HAS_UPDATER)` para lista y búsqueda.
  - `SettingsActivity` y `SettingsApp` resuelven el destino inicial.
  - `Screen.kt` no lanza Ajustes de actualización sin updater.

- [x] **T3. Arranque y ViewModel apagados en `independent` (RF-3, RF-4).**
  - `MainActivity` gatea canal, auto-check, permiso de notificaciones y `EXTRA_OPEN_UPDATE`.
  - `UpdaterViewModel` no hace init de red/Shizuku y devuelve temprano en red/descarga/instalación/notificación.

- [x] **T4. Manifiestos por flavor (RF-5).**
  - Mover `REQUEST_INSTALL_PACKAGES`, `ShizukuProvider` y `UpdateInstallReceiver` a `src/full/AndroidManifest.xml`.

- [x] **T5. Metadata y documentación (RF-6, RF-7).**
  - Correcta Android 9+ y nota de updater en `full_description.txt`.
  - `docs/RELEASE.md` a 4.3.0/7 con estado real y borradores de F-Droid/IzzyOnDroid.
  - Enmienda en spec 049.

- [x] **T6. Invariantes, compilación y memoria (RNF-3, RNF-4).**
  - `UpdaterFlavorInvariantsTest`.
  - Compilación de ambos flavors y pruebas dirigidas.
  - `MEMORY.md` actualizado.
