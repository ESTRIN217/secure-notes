# Tareas — Spec 103 — Mejorar la captura de crashes

- [x] **T1. Pruebas puras en rojo.** RF-1, RF-2, RF-4, RNF-1
  - `SalidasDelSistemaTest`: conservar el informe del manejador en el mismo fallo, no conservarlo
    si es viejo, si no hay informe o si el motivo no es `App crash`; texto de respaldo para
    `App crash` sin traza.
  - `CrashStoreTest`: `ultimaModificacion` sin informe, con informe y tras consumir.
  - `CrashInvariantsTest`: instalación en `attachBaseContext` y comprobación antes de guardar.
  - Hecho cuando: las pruebas nuevas fallan por símbolos inexistentes, no por otra causa.

- [x] **T2. Lógica pura y almacén.** RF-1, RF-2, RF-4, RNF-1
  - `SalidaDelSistema.kt`: `MOTIVO_CRASH_APP`, tolerancia, `conservarInformeDelManejador`,
    `SIN_TRAZA_CRASH_APP` y uso en `trazaDe`.
  - `CrashStore.kt`: `ultimaModificacion()`.
  - Hecho cuando: `SalidasDelSistemaTest` y `CrashStoreTest` en verde.

- [x] **T3. Recolección de salidas sin pisar el informe del manejador.** RF-1, RF-2, RF-4, RF-5
  - `SystemExitReports.recoger` consulta la marca del informe pendiente, conserva si corresponde y
    marca la salida como vista; en otro caso guarda como antes.
  - Hecho cuando: compila y el invariante de orden en `CrashInvariantsTest` está en verde.

- [x] **T4. Instalación temprana del manejador.** RF-3
  - `SecureNotesApplication.attachBaseContext` instala el manejador tras `super`; `onCreate` solo
    crea el canal y anuncia.
  - Hecho cuando: invariantes de `CrashInvariantsTest` en verde.

- [x] **T5. Cierre: pruebas dirigidas, spec 020 y memoria.** RF-1…RF-5, RNF-3
  - Ejecutar las pruebas puras dirigidas de crash y actualizar estado de la spec, la nota de
    enmienda en la 020 y `MEMORY.md`.
  - Hecho cuando: pruebas en verde y documentación actualizada.

Verificación local (2026-12-27): `./gradlew :app:testIndependentDebugUnitTest` dirigido a
`CrashInvariantsTest`, `CrashIssueUrlTest`, `CrashMarkerTest`, `CrashReportTextTest`,
`CrashStoreTest` y `SalidasDelSistemaTest` — BUILD SUCCESSFUL. Queda pendiente la comprobación en
dispositivo de que un crash real conserva la traza del manejador.
