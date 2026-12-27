# Spec 103 — Mejorar la captura de crashes

Estado: implementada (verificación local; pendiente comprobar en dispositivo)

> Amplía la spec 020. El manejador de excepciones ya escribía el informe con la traza real, pero la
> recolección de salidas del sistema (`REASON_CRASH`) lo sobrescribía al arrancar con un informe sin
> traza. Además, el manejador se instalaba en `Application.onCreate`, después de inicializar los
> proveedores de contenido.

## Contexto y objetivo

Un dispositivo con la versión `4.2.0-Beta.25122026 (DEBUG)` mostró un informe de fallo con
`Thread: system`, `Reason: App crash` y la traza `crash` / `The system did not keep a trace for this
exit.`, aunque el log de `adb` tenía la excepción completa de `SettingsActivity`. El informe bueno
del manejador se había escrito en el arranque del proceso que murió, pero al relanzar la app la
lectura de `ApplicationExitInfo` lo sustituyó por el informe del sistema, que no conserva la traza
Java de un crash de app.

El objetivo es que el informe del manejador nunca se pierda frente a un cierre del sistema del
mismo fallo, que el caso sin informe del manejador explique lo ocurrido y que el manejador se
instale lo antes posible dentro del proceso.

## Usuarios

- Quien mantiene la app y necesita la traza real para diagnosticar un crash.
- Quien usa la app y recibe un aviso de fallo sin una traza útil.

## Historias de usuario

- HU-1. Como mantenedor, quiero que el informe de un crash de app conserve la traza Java escrita
  por el manejador, para poder diagnosticar el fallo.
- HU-2. Como mantenedor, quiero que un crash ocurrido durante la inicialización temprana también
  deje informe, para no depender de que el fallo ocurra después de `onCreate`.

## Definiciones

- **Informe del manejador**: informe escrito por el manejador de excepciones no capturadas en el
  momento del fallo, con la traza Java.
- **Salida del sistema**: cierre leído de `ApplicationExitInfo` en el siguiente arranque.
- **Crash de app**: salida del sistema con motivo `App crash` (`REASON_CRASH`).
- **Mismo fallo**: el informe pendiente del manejador y la salida del sistema tienen marcas de
  tiempo dentro de la tolerancia de un mismo cierre.

## Requisitos funcionales

- RF-1: SI una salida del sistema es un crash de app y existe un informe pendiente escrito en el
  mismo instante del cierre (dentro de la tolerancia), ENTONCES EL SISTEMA conserva ese informe sin
  sobrescribirlo y marca la salida como vista.
- RF-2: SI una salida del sistema es un crash de app y no hay un informe pendiente correspondiente
  (no existe, está vacío o es anterior a la tolerancia), ENTONCES EL SISTEMA escribe un informe de
  respaldo que explica que Android no conservó la traza Java y que el manejador no dejó informe.
- RF-3: EL SISTEMA instala el manejador de excepciones no capturadas antes de que se inicialicen
  los proveedores de contenido y de que se ejecute el resto del arranque de la aplicación.
- RF-4: EL SISTEMA mantiene el comportamiento anterior para ANR, crashes nativos, señales y demás
  salidas informables: se escriben como último fallo aunque hubiera otro informe pendiente.
- RF-5: CUANDO se conserva un informe pendiente por RF-1, EL SISTEMA no pierde la marca de la
  salida ya vista ni vuelve a anunciar un informe nuevo.

## Requisitos no funcionales

- RNF-1: La decisión de conservar o no un informe, la construcción del texto de respaldo y la
  lectura de la marca de tiempo del informe son lógica pura y se prueban sin `Context` ni
  Robolectric.
- RNF-2: Cero dependencias nuevas. El formato del informe y los textos visibles no cambian.
- RNF-3: Las pruebas puras dirigidas del registro de fallos quedan en verde y los invariantes de
  fuentes reflejan la instalación temprana y la no sobrescritura.

## Casos límite

- Un informe pendiente de un crash antiguo y una salida de crash de app nueva fuera de la
  tolerancia: gana el último fallo; se escribe el informe de respaldo.
- Un informe pendiente sin marca de tiempo válida (`0` o fichero ausente): no se considera del
  mismo fallo.
- Un ANR o crash nativo con la misma marca que un informe pendiente: se escribe el del sistema,
  porque aporta su propia traza.
- El manejador no pudo escribir el informe (fallo antes de instalarse o error de disco): el informe
  de respaldo explica el motivo en vez de decir solo que el sistema no conservó traza.

## Fuera de alcance

- Cambiar el formato del informe, la pantalla, la notificación o el envío a GitHub.
- Añadir historial de fallos.
- Recuperar trazas Java de `ApplicationExitInfo` (Android no las guarda).
- Cambiar el arreglo del crash de `SettingsActivity` (ya corregido en `60ab0f5`).

## Criterios de finalización

- El informe del manejador no es sustituido por un `App crash` del sistema del mismo instante.
- El caso sin informe del manejador muestra un texto explicativo.
- El manejador se instala en `attachBaseContext` antes de `onCreate` y de los proveedores.
- Pruebas puras e invariantes actualizados en verde.
- `MEMORY.md` actualizado.
