# Plan — Spec 103 — Mejorar la captura de crashes

## Archivos y responsabilidades

| Fichero | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/example/crash/SalidaDelSistema.kt` | Puro: motivo `App crash` constante, decidir si se conserva el informe del manejador, texto de respaldo sin traza. | RF-1, RF-2, RNF-1 |
| `app/src/main/java/com/example/crash/CrashStore.kt` | Puro: exponer la última modificación del informe pendiente. | RF-1, RNF-1 |
| `app/src/main/java/com/example/crash/SystemExitReports.kt` | Android: consultar la marca del informe pendiente antes de sobrescribir; si se conserva, marcar la salida como vista y no escribir. | RF-1, RF-2, RF-4, RF-5 |
| `app/src/main/java/com/example/SecureNotesApplication.kt` | Android: instalar el manejador en `attachBaseContext`, después de `super`. | RF-3 |
| `app/src/test/java/com/example/SalidasDelSistemaTest.kt` | Pruebas puras de conservación y texto de respaldo. | RF-1, RF-2, RF-4, RNF-1 |
| `app/src/test/java/com/example/CrashStoreTest.kt` | Prueba pura de `ultimaModificacion`. | RF-1, RNF-1 |
| `app/src/test/java/com/example/CrashInvariantsTest.kt` | Invariantes de instalación temprana y orden de comprobación antes de guardar. | RF-3, RNF-3 |

## Funciones puras

```kotlin
// SalidaDelSistema.kt
const val MOTIVO_CRASH_APP = "App crash"
const val TOLERANCIA_MISMO_FALLO_MS = 10_000L
const val SIN_TRAZA_CRASH_APP =
    "Android did not keep a Java stack trace for this app crash. " +
        "The uncaught-exception handler did not record a report before the process died."

fun conservarInformeDelManejador(
    motivo: String,
    marcaInforme: Long?,
    marcaSalida: Long,
    toleranciaMs: Long = TOLERANCIA_MISMO_FALLO_MS
): Boolean

fun trazaDe(salida: SalidaDelSistema): String  // usa SIN_TRAZA_CRASH_APP si es App crash sin traza

// CrashStore.kt
fun ultimaModificacion(): Long?  // null si no hay informe pendiente o la marca no es válida
```

`conservarInformeDelManejador` exige motivo `App crash`, marca no nula y `abs(marcaInforme - marcaSalida) <= toleranciaMs`.
La tolerancia cubre el tiempo entre la escritura sincrónica del manejador y la muerte del proceso; no
se usa para decidir entre dos fallos distintos separados por más de diez segundos.

## Algoritmo en `SystemExitReports.recoger`

1. Leer salidas y elegir la última no vista con `SalidasDelSistema.elegirLaUltima`.
2. Obtener `almacen = CrashReporter.almacenDe(context)`.
3. Leer `marcaInforme = almacen.ultimaModificacion()` (solo devuelve valor si hay informe pendiente).
4. Si `SalidasDelSistema.conservarInformeDelManejador(nueva.motivo, marcaInforme, nueva.marcaTiempo)`:
   guardar `nueva.marcaTiempo` en la marca de salidas y devolver `false` sin tocar el informe.
5. En cualquier otro caso, guardar el informe construido y la marca, y devolver `true`.

## Arranque

`SecureNotesApplication.attachBaseContext(base)` llama a `super.attachBaseContext(base)` y después a
`CrashReporter.instalar(this)`. `onCreate()` conserva `CrashNotifier.crearCanal(this)` y
`CrashNotifier.anunciar(this)` en ese orden, sin reinstalar el manejador.

## Decisiones justificadas

- **Comparar `lastModified` del informe con el timestamp de la salida**, en vez de mirar solo «hay
  informe pendiente»: así un informe viejo no impide registrar un crash nuevo sin informe del
  manejador. Alternativa descartada: conservar siempre que haya pendiente, que perdería el último
  fallo.
- **No cambiar el formato del informe**: el texto de respaldo va en el campo de traza existente,
  como ya hace `SIN_TRAZA`. Alternativa descartada: añadir metadatos nuevos al formato.
- **Instalar en `attachBaseContext` y no en un bloque `init`**: ahí `this` ya es un `Context`
  utilizable para resolver `filesDir` si el proceso muere después. Alternativa descartada:
  quedarse en `onCreate`, que deja fuera la inicialización de `ContentProvider` como
  `ShizukuProvider`.

## Estrategia de tests

- `SalidasDelSistemaTest`: conservar con el mismo instante, conservar en el límite de tolerancia,
  no conservar con informe viejo, no conservar sin informe, no conservar para ANR/nativo, texto de
  respaldo específico para `App crash` sin traza y genérico para otros motivos.
- `CrashStoreTest`: `ultimaModificacion` es `null` sin fichero y tras consumir; devuelve la marca
  cuando hay informe.
- `CrashInvariantsTest`: `CrashReporter.instalar(this)` está en `attachBaseContext` después de
  `super.attachBaseContext`; `SystemExitReports` decide con `conservarInformeDelManejador` antes de
  `guardar`; `onCreate` sigue creando el canal antes de anunciar.
- Comandos dirigidos: `./gradlew :app:testIndependentDebugUnitTest --tests ...` para las cuatro
  clases puras.
