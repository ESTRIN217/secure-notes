# Spec 108 — El tema se comparte en toda la app
Estado: implementada
## Contexto y objetivo
Al cambiar el tema en Ajustes, el tema nuevo solo se pinta en la propia pantalla de Ajustes. El resto
de la app (lista de notas, ajustes ya abiertos desde main, editor Markup y pantalla de fallos) sigue
con el tema anterior hasta reiniciar o recrear la pantalla. La causa es que cada Activity crea su
propio `ThemeViewModel`, y el cambio de una instancia no llega a las demás. El objetivo es que
elegir un tema lo aplique de inmediato en toda la app, igual que ya se comparte el `NotesViewModel`.
## Usuarios
- Quien cambia el tema en Ajustes y vuelve a la lista de notas esperando verlo aplicado.
## Historias de usuario
- HU-1. Como usuario, quiero que al elegir un tema en Ajustes se aplique al instante en el resto de
  pantallas de la app sin tener que reiniciarla.
- HU-2. Como mantenedor, quiero que todas las pantallas lean el mismo `ThemeViewModel` para que no
  vuelva a haber copias divergentes.
## Requisitos funcionales
- RF-1: `MainActivity`, `SettingsActivity`, `SettingsApp`, `MarkupEditorActivity` y
  `CrashReportActivity` obtendrán el tema del mismo `ThemeViewModel` de alcance proceso
  (`SecureNotesApplication` como `ViewModelStoreOwner`), no de instancias propias por Activity.
- RF-2: CUANDO se elija un tema en Ajustes, EL SISTEMA actualizará el flujo compartido y todas las
  pantallas que lo observan pintarán el tema nuevo al reanudarse o recomponerse, sin reiniciar.
- RF-3: EL TEMA seguirá guardándose en preferencias mediante `ThemeViewModel.setAppTheme`, de modo
  que las pantallas que leen la preferencia al abrirse (`PdfViewerActivity`,
  `SingleNoteConfigActivity`) y los servicios/widgets sigan viendo el tema elegido.
- RF-4: LAS pantallas `PdfViewerActivity` y `SingleNoteConfigActivity` conservarán su lectura
  puntual de preferencias al abrirse; no se añadirá un `ThemeViewModel` donde no hacía falta.
- RF-5: UNA prueba pura de fuentes vigilará que las Activities con `ThemeViewModel` usen la pieza
  compartida y no vuelvan a construir instancias locales.
## Requisitos no funcionales
- RNF-1: Cero dependencias nuevas.
- RNF-2: La pieza de obtención del `ThemeViewModel` compartido será una función Compose pequeña y
  reutilizable; no se duplicará la factoría en cada Activity.
- RNF-3: Pruebas puras dirigidas de `:app` y compilación `independentDebug` en verde.
## Casos límite
- Volver de Ajustes a `MainActivity` con el tema nuevo debe repintar la lista al reanudar la
  Activity, sin recrearla.
- Abrir el editor Markup o el informe de fallos después de cambiar el tema debe mostrar el tema nuevo.
- Una Activity que se recrea (rotación) recupera el mismo `ThemeViewModel` del proceso con el tema
  vigente.
## Fuera de alcance
- Añadir temas nuevos o cambiar colores.
- Hacer reactivas las lecturas puntuales de `PdfViewerActivity` o `SingleNoteConfigActivity`.
- Cambiar el formato de preferencias o de copias de seguridad.
## Criterios de finalización
- Todas las Activities con tema comparten el mismo `ThemeViewModel` de proceso.
- Prueba de invariantes de fuentes en verde y compilación de `:app` en verde.
- `MEMORY.md` actualizado.
