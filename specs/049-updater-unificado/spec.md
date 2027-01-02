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

## Enmienda 2026-12-05

Motivo: pulido de las pantallas de actualización pedido por el usuario con capturas de referencia.
Reabre dos decisiones de la 049: el changelog vuelve al detalle (se había quedado solo en la hoja
modal) y el botón de búsqueda se queda al final del detalle.

- RF-473: EL SISTEMA muestra en «Actualización de la aplicación» un estado único por prioridad: buscando, «No se pudieron buscar actualizaciones», «Actualización pendiente» o al día, tanto en el resumen como en el detalle.
- RF-474: EL SISTEMA ofrece «Ajustes de notificaciones de Android» justo debajo del interruptor de notificaciones de actualización y abre los ajustes de notificación de la app en el sistema.
- RF-475: CUANDO hay una actualización pendiente, EL SISTEMA muestra su registro de cambios en Markdown en el detalle, antes de la descarga.
- RF-476: EL SISTEMA deja el botón de buscar actualizaciones como última entrada del detalle.
- RF-477: EL SISTEMA pinta el historial de versiones del resumen como una sola tarjeta agrupada con 2 dp entre filas, sin los 16 dp del resto de secciones.
- RF-478: CUANDO se pulsa atrás, EL SISTEMA vuelve a la pantalla anterior de ajustes (móvil y dos paneles) y solo cierra ajustes desde la raíz.
- RNF-263: la pila de navegación y la prioridad del estado son funciones puras con test JVM.
- RNF-264: las cadenas nuevas existen en los 9 locales.

### Ampliación: instalador y auto-instalación

- RF-479: EL SISTEMA permite elegir entre el instalador de Android, Root y Shizuku para instalar la actualización descargada, y muestra el método activo en «Install updates with».
- RF-480: CUANDO se elige Shizuku y falta su permiso, EL SISTEMA lo solicita a Shizuku.
- RF-481: SI el instalador elegido no está disponible (sin root, Shizuku parado o permiso denegado), ENTONCES EL SISTEMA no instala y muestra el error.
- RF-482: CUANDO el interruptor «Install updates automatically» está activo y hay una actualización pendiente con la pantalla abierta, EL SISTEMA descarga y lanza el instalador una sola vez por versión.
- RNF-265: Root y Shizuku reciben el APK por stdin de `pm install`; nunca se les pasa una ruta del directorio privado.
- RF-483: EL SISTEMA muestra «Actualización de la aplicación» como título de la barra del detalle de actualización.
- RF-484: CUANDO hay una actualización pendiente, EL SISTEMA muestra el tamaño del APK en el detalle; si la release no lo publica, no muestra la fila.
- RF-485: EL SISTEMA mantiene el botón de buscar actualizaciones fijo al pie del detalle, siempre visible.
- RF-486: EL SISTEMA muestra en ese botón la acción del estado: buscar, reintentar, descargar, cancelar descarga o preparando instalación; se deshabilita mientras busca o prepara.

### Ampliación 2026-12-09: flavor, descarga visible y estado persistido

- RF-487: EL SISTEMA elige el APK del flavor en uso (`full`/`independent`) según `BuildConfig.HAS_ON_DEVICE_AI` antes de aplicar la preferencia por ABI.
- RF-488: MIENTRAS se descarga una actualización, EL SISTEMA muestra el estado y el progreso de la descarga en el detalle.
- RF-489: EL SISTEMA coloca el tamaño de la actualización y la última búsqueda en una misma fila.
- RF-490: EL SISTEMA restaura al abrir Ajustes la última actualización detectada, aunque la comprobación se hiciera de fondo y solo dejara una notificación.
- RNF-266: el APK del flavor no se sirve en ABI equivocada si existe el del flavor correcto; sin coincidencia de flavor se conserva la release completa.

Fuera de alcance de la enmienda: «Nightly builds» y cualquier método de instalación que no sea
Android, Root o Shizuku.

### Enmienda 2026-12-09b: revisión de diseño del updater

Motivo: revisión de diseño UI de las dos pantallas del updater usando las de Metrolist como
referencia. No cambia la lógica de comprobación, descarga ni instalación.

- RF-491: EL SISTEMA muestra la entrada de actualización del resumen con icono y color según su
  estado (pendiente, error, buscando o al día) y, si hay versión pendiente, su número como insignia.
- RF-492: EL SISTEMA ordena los ajustes del resumen como comprobar, instalar y notificar, y cada
  fila lleva un icono distinto y acorde con su función.
- RF-493: SI el instalador elegido es el de Android y falta el permiso de instalar apps
  desconocidas, ENTONCES EL SISTEMA deshabilita el interruptor de instalación automática.
- RF-494: EL SISTEMA muestra en el historial de versiones, junto a la fecha, la antigüedad relativa
  de la release («hace N días»), omitida cuando es de hoy o la fecha no se puede interpretar.
- RF-495: EL SISTEMA muestra en el detalle la versión pendiente cuando hay actualización, sin
  dejar de mostrar la versión actual.
- RF-496: EL SISTEMA usa un único indicador de progreso expresivo en el detalle: búsqueda
  indeterminada o porcentaje de descarga, con el estado en texto.
- RF-497: EL SISTEMA presenta versión, tamaño y última búsqueda como filas de una sola tarjeta,
  con la arquitectura como insignia.
- RF-498: EL SISTEMA ofrece cancelar la descarga como acción de contorno en el pie y el resto de
  acciones como botón relleno.
- RF-499: EL SISTEMA permite lanzar una nueva búsqueda con el gesto de tirar hacia abajo en el
  detalle.
- RF-500: EL SISTEMA no duplica el inset de la barra de navegación en el pie del detalle.
- RF-501: SI falla una descarga, ENTONCES EL SISTEMA ofrece reintentar la descarga, no una nueva
  búsqueda.
- RNF-267: la antigüedad relativa de una release es una función pura con test JVM que recibe la
  fecha de hoy como parámetro.
- RNF-268: las cadenas y plurales nuevos existen en los 9 locales.

Fuera de alcance de la enmienda: cambiar la agrupación del historial (RF-477), el selector de
instalador en hoja modal y la lógica de descarga/instalación.

Estado de la enmienda: implementada y verificada (2026-12-10).

### Enmienda 2026-12-10b: instaladores verificados y sistema con sesión

Motivo: comparación del flujo «Install updates with» con Metrolist. La elección no comprobaba
disponibilidad, el instalador del sistema no devolvía resultado y root/Shizuku no reclamaban la
autoría de la instalación. No cambia la comprobación ni la descarga.

- RF-502: CUANDO se elige Root, EL SISTEMA comprueba el acceso ejecutando `id -u` y solo guarda el
  método si devuelve 0; si no, conserva el anterior e informa.
- RF-503: CUANDO se elige Shizuku, EL SISTEMA comprueba que corre y pide su permiso si falta, y
  solo guarda el método con el permiso concedido; si no, conserva el anterior e informa.
- RF-504: EL SISTEMA instala con el instalador del sistema mediante una sesión de
  `PackageInstaller` con `USER_ACTION_NOT_REQUIRED` cuando la plataforma lo permite, y recibe el
  resultado de la sesión.
- RF-505: CUANDO se cancela el diálogo del instalador, EL SISTEMA vuelve al estado de descarga
  disponible y no deja «preparando instalación» colgado.
- RF-506: SI la instalación falla, ENTONCES EL SISTEMA muestra un motivo traducido (cancelada,
  bloqueada, conflicto, incompatible, inválida, almacenamiento, tiempo agotado o genérica) con el
  detalle del sistema.
- RF-507: EL SISTEMA instala con Root o Shizuku pasando su propio paquete como instalador (`-i`) y
  reclamando la autoría de la actualización (`pm set-installer`) antes de instalar.
- RF-508: SI el servicio de Shizuku no responde, ENTONCES EL SISTEMA abandona a los 5 minutos con
  error de tiempo agotado.
- RF-509: EL SISTEMA deshabilita la instalación automática salvo que el método elegido pueda
  instalar sin diálogo.
- RNF-269: el mapeo de la salida del instalador a un motivo y el de motivo a cadena son funciones
  puras con test JVM.

Fuera de alcance: notificaciones del resultado de la instalación (el resultado se recoge al volver
a la app) y el diálogo de confirmación cuando el paquete no es dueño de sus actualizaciones.

Estado de la enmienda 2026-12-10b: implementada (2026-12-11); verificación en dispositivo pendiente
(root, Shizuku y sesión del sistema no se pueden probar sin dispositivo).

### Ampliación 2026-12-11: insignia de versión instalada

- RF-510: EL SISTEMA marca con la insignia «Instalada» la release del historial de versiones cuya
  versión coincide con la instalada, tanto en la fila del historial como en la hoja de notas.

### Ampliación 2026-12-11b: detalle tras la comparación con Metrolist

- RF-511: SI falla la descarga o la instalación, ENTONCES EL SISTEMA muestra el motivo como estado
  principal del detalle con su detalle técnico en color de error.
- RF-512: CUANDO se cancela o falla una instalación, EL SISTEMA conserva el APK descargado y el pie
  ofrece instalarlo sin volver a descargarlo.
- RF-513: MIENTRAS se prepara la instalación, EL SISTEMA muestra un progreso indeterminado y el aviso
  de que se espera al instalador.
- RF-514: EL SISTEMA muestra el porcentaje en MB de la descarga con el mismo valor que el
  porcentaje del estado.
- RNF-270: la acción del pie «instalar» y su prioridad sobre el resto de acciones es una función
  pura con test JVM.

### Ampliación 2026-12-11c: tarjetas del detalle al día

- RF-515: EL SISTEMA muestra la versión actual y la última búsqueda en tarjetas separadas, con la
  arquitectura como insignia solo en la de versión.
- RF-516: SI la última búsqueda no fue hoy, ENTONCES EL SISTEMA muestra fecha y hora en lugar de
  solo la hora.
- La fila de error de búsqueda se retira: RF-511 ya la deja como estado principal y RF-486 da el
  reintento en el pie.

### Ampliación 2026-12-11d: detalle con pendiente

- RF-517: CUANDO hay actualización pendiente, EL SISTEMA muestra la versión disponible como tarjeta
  principal del detalle, con el tamaño y la fecha de la release en tarjetas separadas.
- RF-518: MIENTRAS hay actualización pendiente, EL SISTEMA no muestra la tarjeta de última búsqueda.
- RF-519: CUANDO el APK ya está descargado, EL SISTEMA muestra «Instalar actualización» en el pie y
  lo instala sin volver a descargarlo.
- RF-520: EL SISTEMA pinta las tarjetas apiladas del detalle como un solo grupo (22.dp por fuera y
  6.dp en las uniones) y las tarjetas laterales con la misma regla en horizontal.
- RNF-271: una invariante de fuentes impide volver a apilar grupos de uno en el detalle, y las
  formas agrupadas tienen test puro en JVM.

Estado de las ampliaciones del 2026-12-11: implementadas y verificadas.

### Enmienda 2027-01-02 (spec 113): updater solo en `full`

Motivo: la variante `independent` se publica en F-Droid e IzzyOnDroid, donde el updater propio
sobra y arrastra permisos/componentes de instalación. Decisión aprobada por el usuario: desactivar
el updater en esa variante y conservarlo en `full`.

- RF-521: EL SISTEMA solo muestra y permite el updater cuando `BuildConfig.HAS_UPDATER` es `true`
  (`full`); con `false` (`independent`) oculta la entrada del catálogo y la búsqueda, y los deep
  links `update`, `update_detail` y `changelog` caen al hub.
- RF-522: CON `HAS_UPDATER = false`, EL SISTEMA no crea el canal de notificaciones del updater, no
  lanza la comprobación silenciosa, no pide permiso de notificaciones para actualizaciones ni
  restaura pendientes; `UpdaterViewModel` no sondea Shizuku al construirse y sus métodos de red,
  descarga, instalación y notificación salen sin hacer nada.
- RF-523: `REQUEST_INSTALL_PACKAGES`, `ShizukuProvider` y `UpdateInstallReceiver` solo se declaran
  en el flavor `full`.
- RNF-272: la visibilidad y resolución de destinos del updater son funciones puras con test JVM.
- RNF-273: `full` conserva sin cambios el comportamiento descrito en esta spec.

Detalle completo en `specs/113-updater-solo-full-y-publicacion/spec.md`.
