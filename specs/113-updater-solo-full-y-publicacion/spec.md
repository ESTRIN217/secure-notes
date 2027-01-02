# Spec 113 — Updater solo en `full` y preparación de publicación en F-Droid/IzzyOnDroid
Estado: implementada

## Contexto y objetivo

La variante que se publica en F-Droid e IzzyOnDroid es `independent`. En ella el updater propio
sobra: la tienda gestiona las actualizaciones, el APK de GitHub no es instalable encima por el
conflicto de firma y el flujo arrastra permisos y un proveedor de Shizuku que un revisor puede
cuestionar. El usuario decidió desactivar el updater en esa variante; `full` lo conserva porque se
distribuye por GitHub Releases.

Además, la ficha de Fastlane dice «Requires Android 13 or later» cuando `minSdk = 28` (Android 9+),
y `docs/RELEASE.md` sigue en 4.2.0 con el estado antiguo de las solicitudes.

Objetivo: apagar el updater solo en `independent`, retirar de esa variante sus permisos/componentes
de instalación y dejar la metadata y la documentación listas para reenviar la inclusión.

## Requisitos funcionales

- RF-1: `BuildConfig.HAS_UPDATER` vale `true` en el flavor `full` y `false` en `independent`.
- RF-2: CON `HAS_UPDATER = false`, el catálogo de Ajustes no muestra la entrada «Actualizaciones»,
  la búsqueda no la ofrece, y los destinos `UPDATE`, `UPDATE_DETAIL` y `CHANGELOG` recibidos por
  deep link caen al hub. La decisión vive en funciones puras y probadas: `settingsCategories(hasUpdater)`,
  `isUpdaterDestination(destination)` y `resolveSettingsDestination(destination, hasUpdater)`.
- RF-3: CON `HAS_UPDATER = false`, `MainActivity` no crea el canal de notificaciones del updater, no
  lanza la comprobación silenciosa, no pide permiso de notificaciones para actualizaciones ni abre
  Ajustes por `EXTRA_OPEN_UPDATE`. `UpdaterViewModel` no restaura actualizaciones pendientes, no
  sondea Shizuku al construirse y sus métodos de red, descarga, instalación y notificación salen sin
  hacer nada.
- RF-4: En `full` el updater conserva íntegro su comportamiento (comprobación, notificaciones,
  descarga con checksum, instalación Android/root/Shizuku e historial de releases).
- RF-5: `REQUEST_INSTALL_PACKAGES`, el `ShizukuProvider` exportado y `UpdateInstallReceiver` se
  declaran solo en el manifiesto de `full`; el manifiesto de `independent` no los incluye.
- RF-6: La descripción de Fastlane corrige el requisito a Android 9+ y aclara que la variante de
  F-Droid no lleva updater propio.
- RF-7: `docs/RELEASE.md` refleja la versión 4.3.0 / código 7, el cierre real de la MR !60929 y de
  la issue #1052, el YAML actualizado y borradores listos para reenviar a F-Droid e IzzyOnDroid
  (plantillas, declaración de uso de IA, instrucciones de build y justificaciones).

## Requisitos no funcionales

- RNF-1: Las reglas de visibilidad y resolución de destinos del updater son puras y se prueban en
  JVM sin `Context` ni Robolectric.
- RNF-2: Sin dependencias nuevas y sin cadenas visibles nuevas (no hacen falta traducciones).
- RNF-3: `assembleIndependentDebug` y `assembleFullDebug` compilan; las pruebas dirigidas quedan en
  verde.
- RNF-4: Se añaden invariantes de fuentes/manifiestos para evitar que la bandera, el filtrado o la
  separación de manifiestos se pierdan en silencio.

## Casos límite

- Deep link antiguo `changelog` o `update_detail` en `independent`: cae al hub, no a una pantalla
  vacía.
- Preferencias de una instalación `full` previa con una actualización pendiente: en `independent`
  el estado no se restaura ni genera notificación.
- `full` conserva la misma experiencia, incluido el alias `CHANGELOG` y el destino `UPDATE`.
- El updater también queda inaccesible desde búsqueda porque el índice se recorre sobre el catálogo
  filtrado.

## Fuera de alcance

- Quitar las librerías de Shizuku del classpath de `independent` (siguen compartiendo código con
  `full`; el manifiesto ya no declara su proveedor).
- Cambiar `usesCleartextTraffic` o la Network Security Configuration.
- Condicionar el plugin de Google Services por flavor.
- Enviar la MR o la issue a las tiendas (se dejan los textos listos en la documentación).

## Criterios de finalización

- Pruebas puras de catálogo/destinos e invariantes de flavor y manifiestos en verde.
- `:app:assembleIndependentDebug` y `:app:assembleFullDebug` compilan.
- `MEMORY.md` actualizado.
