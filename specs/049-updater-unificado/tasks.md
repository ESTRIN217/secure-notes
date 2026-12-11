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

## Enmienda 2026-12-09b: revisión de diseño

- [x] **E9. Función pura de antigüedad de release + tests.** RF-494, RNF-267.
  Hecho cuando: `UpdatePresentationTest` cubre misma fecha, ayer, N días y fecha inválida en verde.
- [x] **E10. Entrada de estado visual y orden/iconos de ajustes.** RF-491, RF-492.
  Hecho cuando: el resumen tinta la entrada según estado, muestra la versión pendiente como insignia y cada fila tiene su icono.
- [x] **E11. Auto-instalación deshabilitada sin permiso.** RF-493.
  Hecho cuando: con instalador Android y sin permiso el interruptor no responde y se explica el motivo; vuelve a activarse al concederlo.
- [x] **E12. Historial con antigüedad y carga expresiva.** RF-494.
  Hecho cuando: cada release muestra fecha + «hace N días» y la carga usa `LoadingIndicator`.
- [x] **E13. Detalle: versión pendiente, progreso único y tarjeta.** RF-495…RF-497.
  Hecho cuando: se ve la versión a instalar, una sola barra expresiva y versión/tamaño/última búsqueda en una tarjeta con insignia de ABI.
- [x] **E14. Detalle: pie, pull-to-refresh y reintento de descarga.** RF-498…RF-501.
  Hecho cuando: cancelar es de contorno, no hay doble inset, tirar hacia abajo rebusca y un fallo de descarga reintenta la descarga.
- [x] **E15. Cadenas y plurales en 9 locales.** RNF-268.
  Hecho cuando: `update_retry_download` y `update_release_age_days` existen en los 9 `strings.xml` y compilan.
- [x] **E16. Validación y cierre.** RF-491…RF-501.
  Hecho cuando: tests puros en verde, `:app:compileIndependentDebugKotlin` compila y `MEMORY.md` está actualizado.

## Enmienda 2026-12-10b: instaladores verificados

- [x] **E17. Motivo de fallo puro + tests.** RF-506, RNF-269.
  Hecho cuando: `UpdatePolicyTest` cubre la salida de `pm` (conflicto, almacenamiento, inválida, bloqueada, cancelada, genérica) y `canInstallWithoutPrompt`.
- [x] **E18. Etiqueta traducida del motivo + tests.** RF-506.
  Hecho cuando: `UpdatePresentationTest` comprueba el mapeo de cada motivo a su cadena.
- [x] **E19. `-i` y `set-installer` en Root y Shizuku.** RF-507, RNF-265.
  Hecho cuando: ambos comandos pasan el paquete propio como instalador y el servicio de Shizuku valida el nombre antes de usarlo.
- [x] **E20. Sesión de `PackageInstaller` y receptor.** RF-504, RF-505.
  Hecho cuando: instalar con el sistema crea sesión con `USER_ACTION_NOT_REQUIRED`, lanza la confirmación pendiente y el resultado llega al ViewModel al reanudar.
- [x] **E21. Sondeo de disponibilidad al elegir instalador.** RF-502, RF-503.
  Hecho cuando: root se prueba con `id -u`, Shizuku con ping/permiso, y un fallo conserva el método anterior con mensaje.
- [x] **E22. Watchdog de Shizuku de 5 minutos.** RF-508.
  Hecho cuando: sin conexión del servicio el callback devuelve tiempo agotado y se desenlaza.
- [x] **E23. Guarda de auto-instalación y UI.** RF-509.
  Hecho cuando: el interruptor sigue a `installReady` y se refresca al reanudar y al cambiar método.
- [x] **E24. Cadenas en 9 locales y cierre.** RNF-269.
  Hecho cuando: los 11 textos nuevos existen en los 9 locales, los tests puros están en verde, `:app:compileIndependentDebugKotlin` compila y `MEMORY.md` está actualizado.

## Ampliación 2026-12-11: insignia de instalada

- [x] **E25. Insignia «Instalada» en el historial y en la hoja de notas.** RF-510.
  Hecho cuando: la release cuya versión coincide con `currentVersion` muestra la insignia en ambos sitios y la cadena existe en los 9 locales.

## Ampliación 2026-12-11b: detalle

- [x] **E26. Acción INSTALL y prioridad + tests.** RF-512, RNF-270.
  Hecho cuando: `UpdatePolicyTest` cubre que «instalar» gana a «descargar» y que el resto mantiene la prioridad.
- [x] **E27. Estado Downloaded y reutilización del APK.** RF-512.
  Hecho cuando: cancelar deja el APK y el pie instala desde caché; un fallo de instalación reintenta instalar y uno de descarga vuelve a descargar.
- [x] **E28. Héroe con el fallo y aviso de instalación.** RF-511, RF-513, RF-514.
  Hecho cuando: el motivo es el título con detalle en error, se ve progreso indeterminado al preparar y el porcentaje en MB coincide.
- [x] **E29. Cadenas y cierre.** RF-511…RF-514.
  Hecho cuando: «Install update» y «Waiting for the installer…» están en 9 locales y compila en verde.

## Ampliación 2026-12-11c: tarjetas del detalle al día

- [x] **E30. Tarjetas separadas, error sin duplicar y última búsqueda con fecha.** RF-515, RF-516.
  Hecho cuando: versión y última búsqueda van en tarjetas distintas, no queda fila de error de búsqueda y `lastCheckLabel` elige hora o fecha+hora con test JVM.

## Ampliación 2026-12-11d: detalle con pendiente

- [x] **E31. Versión disponible, tamaño/fecha y pie desde caché.** RF-517…RF-519.
  Hecho cuando: con pendiente la tarjeta principal dice la versión disponible, tamaño y fecha van en la fila, no se ve última búsqueda, y el pie instala si el APK está en caché.
- [x] **E32. Esquinas agrupadas del detalle.** RF-520, RNF-271.
  Hecho cuando: `GroupedShapeTest` e invariante en verde y el detalle no apila grupos de uno.
