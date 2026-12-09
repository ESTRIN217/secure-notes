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

## Enmienda 2026-12-05

- [x] **E1. Estado del ítem de actualización (4 estados).** RF-473, RNF-263.
  Hecho cuando: `UpdateStatusTest` en verde y resumen/detalle pintan el mismo estado.
- [x] **E2. Fila «Ajustes de notificaciones de Android».** RF-474, RNF-264.
  Hecho cuando: abre los ajustes de notificación del sistema y la cadena está en 9 locales.
- [x] **E3. Changelog en el detalle y botón de búsqueda al final.** RF-475, RF-476.
  Hecho cuando: con actualización pendiente se ve el Markdown de la release y el botón queda después.
- [x] **E4. Historial de versiones en una tarjeta compacta.** RF-477.
  Hecho cuando: las releases van en un único ítem con 2 dp entre filas.
- [x] **E5. Atrás vuelve a la pantalla anterior.** RF-478, RNF-263.
  Hecho cuando: `SettingsBackStackTest` en verde y `UPDATE_DETAIL → UPDATE → hub → cerrar` en móvil y dos paneles.
- [x] **E6. Selector de instalador y auto-instalación.** RF-479…RF-482, RNF-265.
  Hecho cuando: `UpdatePolicyTest` cubre el método guardado y la guarda de auto-instalación; Android compila y root/Shizuku (no verificables sin dispositivo) quedan documentados.
- [x] **E7. Título del detalle, tamaño de la actualización y botón fijo.** RF-483…RF-485.
  Hecho cuando: la barra dice «Actualización de la aplicación», el tamaño del asset se ve con actualización pendiente y el botón vive en la barra inferior.
- [x] **E8. Estado del botón, flavor, descarga visible y estado persistido.** RF-486…RF-490, RNF-266.
  Hecho cuando: `UpdatePolicyTest` y `UpdaterViewModelTest` cubren acción, flavor y guarda de auto-instalación; Ajustes restaura la actualización detectada de fondo.
