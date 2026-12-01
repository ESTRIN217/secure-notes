# Tareas — Spec 049

- [x] **T1. Tests rojos de catálogo, índice y presentación.** RF-404.
  Hecho cuando: fallan el test que espera 11 entradas, el que no espera `CHANGELOG` en el índice y el de etiquetas puras.

- [x] **T2. Destino y enrutamiento del detalle.** RF-397, RF-398, RF-401.
  Hecho cuando: `UPDATE_DETAIL` existe, `CHANGELOG` abre el resumen y `SettingsApp` enruta ambos sin `ChangelogScreen`.

- [x] **T3. Estado de releases y hora de última comprobación en el ViewModel.** RF-397, RF-403.
  Hecho cuando: `UpdaterUiState` expone releases/loading/error y última búsqueda; `loadReleases()` usa `UpdateFetcher`.

- [x] **T4. Pantalla resumen con tarjeta, ajustes y compartir APK.** RF-397, RF-402.
  Hecho cuando: la tarjeta abre el detalle, los switches siguen funcionando y `ACTION_SEND` usa el `FileProvider` existente.

- [x] **T5. Historial y hoja de notas de release.** RF-400.
  Hecho cuando: las releases se listan en la única `LazyColumn` y al pulsarlas se abre una hoja Markdown.

- [x] **T6. Pantalla de detalle con estado, última búsqueda y barra de progreso.** RF-398, RF-399, RF-403.
  Hecho cuando: muestra versión/arquitectura/hora, progreso lineal mientras busca, botón deshabilitado y descarga intacta.

- [x] **T7. Textos en 9 locales y limpieza de claves muertas.** RNF-236.
  Hecho cuando: nuevas claves en los 9 `strings.xml`, sin apóstrofos crudos, y cero claves huérfanas verificadas con `git grep`.

- [x] **T8. Validación y cierre.** RF-404.
  Hecho cuando: pruebas puras e invariantes en verde, ambos flavors compilan, `MEMORY.md` actualizado y spec marcada como implementada.
