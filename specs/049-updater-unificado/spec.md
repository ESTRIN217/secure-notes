# Spec 049 — Actualizaciones con historial integrado

Estado: **implementada y verificada en dispositivo** (2026-12-01)

## Contexto y objetivo
La spec 044 dejó dos entradas independientes en «Aplicación e información»: «Actualizaciones»
(`UpdateInfoScreen`, con ajustes, comprobación, descarga y un bloque de changelog plegable solo
cuando hay update) y «Registro de cambios» (`ChangelogScreen`, lista de releases de GitHub). Las
capturas y grabaciones de referencia muestran otro flujo: una pantalla «Actualizaciones» con una
tarjeta superior, ajustes y «Registros de cambios»; al pulsar la tarjeta se abre «Actualización de
la aplicación» con versión, última búsqueda y botón «Buscar actualizaciones»; al pulsar una release
se abre una hoja con sus notas Markdown.

Esta spec fusiona el changelog en el updater siguiendo ese flujo y retira la entrada separada.

## Usuarios
- Usuario que quiere ver el estado de la app, los ajustes y las notas de versión en un mismo sitio.
- Usuario que viene de un deep link antiguo a «changelog» y debe seguir llegando a la información.
- Mantenedor que quiere un único sitio para el historial de releases y su presentación.

## Historias de usuario
- HU-1. Como usuario, quiero una sola entrada de actualizaciones que incluya el historial, para no
  buscar en dos pantallas.
- HU-2. Como usuario, quiero abrir el detalle de actualización para ver la versión y cuándo se buscó
  por última vez, y lanzar una búsqueda desde ahí.
- HU-3. Como usuario, quiero pulsar una versión del historial y leer sus notas sin salir de ajustes.

## Definiciones
- **Resumen**: pantalla `Actualizaciones`: tarjeta de detalle, ajustes, compartir APK e historial.
- **Detalle**: pantalla `Actualización de la aplicación`: estado, versión, última búsqueda, botón de
  búsqueda y, si hay update, opciones de descarga/instalación.
- **Alias**: destino `CHANGELOG` conservado para deep links; abre el resumen.

## Requisitos funcionales
- RF-397: EL SISTEMA muestra una sola entrada «Actualizaciones» en «Aplicación e información» y su
  resumen contiene tarjeta de detalle, ajustes de actualización e historial de versiones.
- RF-398: CUANDO se pulsa la tarjeta de detalle, EL SISTEMA abre el detalle con versión actual,
  arquitectura, hora de la última búsqueda completada y botón «Buscar actualizaciones».
- RF-399: MIENTRAS se está buscando, EL SISTEMA muestra el estado «Buscando actualizaciones…», un
  indicador lineal de progreso y el botón deshabilitado; al terminar vuelve al estado anterior.
- RF-400: CUANDO se pulsa una release del historial, EL SISTEMA abre una hoja modal con sus notas en
  Markdown, con el motor provisto una sola vez para toda la pantalla.
- RF-401: EL SISTEMA conserva `SettingsDestination.CHANGELOG` como alias que abre el resumen; no
  aparece en el catálogo de la lista ni en el índice de búsqueda como entrada propia.
- RF-402: EL SISTEMA permite compartir el APK instalado desde el resumen usando el `FileProvider`
  ya declarado, sin permisos ni dependencias nuevas.
- RF-403: EL SISTEMA conserva la lógica de comprobación, descarga, checksum, permisos de instalación
  y notificaciones exactamente como está.
- RF-404: EL SISTEMA actualiza los tests del catálogo y del índice, y añade pruebas puras para las
  etiquetas de presentación que se extraigan.

## Requisitos no funcionales
- RNF-236: Sin dependencias nuevas. Todo texto visible sale de `strings.xml` en los 9 locales.
- RNF-237: La lista usa `LazyColumn` única con `key`/`contentType` estables; no hay `LazyColumn`
  anidada ni un motor Markdown por release.
- RNF-238: La hora se formatea con `CachedDateFormatters`; no se crea `SimpleDateFormat` en composición.
- RNF-239: Se siguen los componentes compartidos de la spec 048 (`SettingsSectionHeader`,
  `SettingsActionRow`, `SettingsSwitchRow`, `SettingsGroupedCard`) y los tokens MD3 Expressive.

## Casos límite
- Sin releases cargadas: estado de carga, error o vacío dentro de la misma lista, nunca una hoja vacía.
- Sin búsqueda previa: la tarjeta de última búsqueda muestra el texto de «nunca» en vez de una hora.
- Deep link con extra `changelog`: abre el resumen; con `update_detail`: abre el detalle.
- El botón de búsqueda con una actualización disponible conserva el comportamiento actual de abrir
  la página de releases (no lanza una segunda comprobación innecesaria).

## Fuera de alcance
- «Nightly builds» (no existe en la app).
- Cambios en el formato de releases de GitHub ni en la lógica de descarga/instalación.

## Criterios de finalización
- Spec implementada con catálogo de 11 entradas y `CHANGELOG` como alias.
- `./gradlew :app:compileIndependentDebugKotlin`, `:app:compileFullDebugKotlin`, invariantes y
  tests puros en verde. ✅ Verificada en dispositivo (2026-12-01): resumen, detalle, hoja de notas
  y barra de búsqueda.

## Dudas abiertas
- Ninguna. Estructura, entrada del catálogo y vía SDD aprobadas el 2026-12-01.
