# Plan — Spec 049

## Archivos y responsabilidades
- `ui/settings/SettingsDestination.kt`: nuevo destino `UPDATE_DETAIL("update_detail")` (no categoría).
- `ui/settings/SettingsCategoryCatalog.kt`: catálogo 12 → 11 entradas; `UPDATE` con resumen que
  menciona notas de versión. RF-397, RF-401.
- `ui/settings/SettingsSearchIndex.kt`: términos del changelog fusionados en `UPDATE` y en
  `UPDATE_DETAIL`; sin clave `CHANGELOG`. RF-401.
- `ui/settings/SettingsApp.kt`: `UPDATE` y `CHANGELOG` → resumen; `UPDATE_DETAIL` → detalle. RF-397, RF-398.
- `ui/settings/UpdateOverviewScreen.kt` (nuevo): resumen con tarjeta superior, ajustes, compartir APK,
  historial y hoja de notas. RF-397, RF-400, RF-402.
- `ui/settings/UpdateInfoScreen.kt`: pasa a ser solo el detalle (estado, versión, última búsqueda,
  botón de búsqueda, descarga). RF-398, RF-399, RF-403.
- `ui/settings/ChangelogSheet.kt`: se convierte en la hoja modal de notas de una release; desaparece
  `ChangelogScreen`. RF-400.
- `ui/viewmodel/UpdaterViewModel.kt`: estado de releases (`releases`, `isLoadingReleases`,
  `releasesError`) y `loadReleases()`; expone la hora de última comprobación para la tarjeta. RF-397, RF-403.
- `res/values*/strings.xml`: claves nuevas en 9 locales y borrado de las que queden sin uso. RNF-236.
- `app/src/test/...`: catálogo/índice actualizados y pruebas puras de etiquetas. RF-404.

## Funciones puras (con tests)
- `ui/settings/UpdatePresentation.kt`: `lastCheckLabel(timestamp, neverLabel, format)` y
  `releaseNotesTitle(version, appName)` reciben el formateador y las etiquetas como parámetros: son
  puros y se prueban sin `Context` ni Robolectric. La composición solo pasa
  `CachedDateFormatters::timeOnly` y `stringResource`. RF-404, RNF-238.

## Algoritmo (pseudocódigo)
```
UPDATE -> UpdateOverviewScreen(updater, onOpenDetail = { navigate(UPDATE_DETAIL) })
  tarjeta: SettingsActionRow(titulo = "Actualización de la aplicación",
                             subtitle = estado + version, onClick = onOpenDetail)
  ajustes: SettingsSwitchRow(auto, notificaciones)   // se mueven desde UpdateInfoScreen
  compartir: SettingsActionRow -> ACTION_SEND con FileProvider (cache-path)
  historial: itemsIndexed(viewModel.releases) {
      SettingsActionRow(version, date, onClick = { showNotesSheet(release) })
  }
  hoja: ModalBottomSheet { ReleaseNotes(release) }   // MarkdownEngine una vez en el resumen

UPDATE_DETAIL -> UpdateInfoScreen(updater)
  titulo = upToDate | searching | updateAvailable
  ProgressIndicator lineal mientras isChecking
  tarjetas: version+arch | lastCheckLabel
  boton inferior: Buscar actualizaciones (enabled = !isChecking)
  si hasUpdate: seccion de descarga actual
```

## Decisiones justificadas
- **Dos pantallas, no una** (alternativa descartada: todo en una sola): es lo que muestran las tres
  grabaciones de referencia y mantiene el detalle como destino compartido por deep link.
- **Conservar `CHANGELOG` como alias** (alternativa: borrar el enum): evita romper atajos o intents
  externos que aún envíen `extra = "changelog"`.
- **Releases en el ViewModel** (alternativa: `LaunchedEffect` en el Composable): la red y el estado
  derivado viven fuera de la interfaz; el Composable solo pinta.
- **Hoja modal para las notas** (alternativa: notas inline): coincide con la grabación y evita una
  `LazyColumn` anidada; el motor Markdown se provee una sola vez (spec 018).
- **Compartir APK con el `FileProvider` existente** (alternativa: nueva dependencia de compartir):
  ya hay `cache-path` y un patrón de `ACTION_SEND` en `BackupRestoreScreen`.

## Estrategia de tests
1. Tests rojos nuevos en `UpdatePresentationTest` y ajustes en catálogo/índice.
2. Implementar y verificar en verde con `./gradlew :app:testIndependentDebugUnitTest --tests ...`.
3. Compilar ambos flavors (el resumen es común; compartir APK no es flavor-specific).
4. Verificación visual en dispositivo pendiente: tarjeta, hoja de notas y barra de búsqueda.

## Cobertura de RF
| Parte del plan | RF |
|---|---|
| Catálogo, índice y alias | 397, 401 |
| Resumen y hoja de notas | 397, 400, 402 |
| Detalle y progreso | 398, 399, 403 |
| ViewModel de releases | 397, 403 |
| Funciones puras y tests | 404 |

## Enmienda 2026-12-09b: revisión de diseño

- `ui/settings/UpdatePresentation.kt`: `releaseAgeDays(date, today)` (pura, `today` como parámetro) y
  `releaseSubtitle(date, ageDays, ageLabel)` con la etiqueta inyectada. RF-494, RNF-267.
- `ui/settings/SettingsComponents.kt`: `SettingsSwitchRow` gana `enabled` (por defecto `true`).
  RF-493.
- `ui/settings/UpdateOverviewScreen.kt`: icono y tinte por estado + insignia de versión pendiente;
  orden comprobar → instalar → notificar con iconos distintos; auto-instalación deshabilitada sin
  permiso; antigüedad en el historial; `LoadingIndicator` expresivo en la carga. RF-491…RF-494.
- `ui/settings/UpdateInfoScreen.kt`: versión pendiente visible; una sola barra expresiva; tarjeta
  única de versión/tamaño/última búsqueda con insignia de arquitectura; pie con variante de
  contorno al cancelar y sin `navigationBarsPadding` duplicado; `PullToRefreshBox`; reintento de
  descarga. RF-495…RF-501.
- `res/values*/strings.xml`: `update_retry_download` y el plural `update_release_age_days` en 9
  locales. RNF-268.
- `app/src/test/.../UpdatePresentationTest.kt`: casos de edad relativa (misma fecha, ayer, N días,
  fecha inválida). RNF-267.

## Cobertura de RF de la enmienda
| Parte del plan | RF |
|---|---|
| Entrada de estado y orden de ajustes | 491, 492 |
| Interruptor deshabilitado sin permiso | 493 |
| Antigüedad del historial | 494, RNF-267 |
| Detalle: versión, progreso, pie, pull-to-refresh, tarjeta | 495…500 |
| Reintento de descarga | 501 |
| Cadenas en 9 locales | RNF-268 |

## Enmienda 2026-12-10b: instaladores verificados

- `data/updates/UpdatePolicy.kt`: `InstallFailure` (motivo común), `installFailureFromOutput(salida)`
  (pura) y `canInstallWithoutPrompt(método, permisoAndroid, shizukuConcedido)` (pura). RF-506,
  RF-509, RNF-269.
- `data/updates/AppInstaller.kt`: Root y Shizuku instalan con `-i <paquete>` y `pm set-installer`;
  el sistema pasa a sesión de `PackageInstaller` con `IntentSender` a un receptor; watchdog de
  Shizuku. RF-504, RF-507, RF-508.
- `data/updates/UpdateInstallReceiver.kt` (nuevo, declarado en el manifest): lanza la confirmación
  pendiente, guarda el fallo en preferencias y limpia al cancelar. RF-505, RF-506.
- `ui/viewmodel/UpdaterViewModel.kt`: sondeo de root/Shizuku al elegir método, mensaje de error,
  `installReady` y recogida del resultado de la sesión. RF-502, RF-503, RF-505, RF-509.
- `ui/settings/UpdateOverviewScreen.kt` y `UpdateInfoScreen.kt`: toast del mensaje, interruptor
  según `installReady`, recogida del resultado al reanudar y títulos de fallo traducidos. RF-502,
  RF-503, RF-506, RF-509.
- `res/values*/strings.xml`: motivos de fallo y mensajes de disponibilidad en 9 locales. RNF-269.

| Parte del plan | RF |
|---|---|
| Sondeo al elegir método | 502, 503 |
| Sesión del sistema y receptor | 504, 505 |
| Motivos de fallo traducidos | 506, RNF-269 |
| `-i`/`set-installer` | 507 |
| Watchdog de Shizuku | 508 |
| Guarda de auto-instalación | 509 |
