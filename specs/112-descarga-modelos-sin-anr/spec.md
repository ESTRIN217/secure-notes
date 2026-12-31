# Spec 112 — Descarga de modelos sin ANR ni archivos parciales
Estado: implementada

## Contexto y objetivo

Al descargar un modelo GGUF desde Ajustes, `ModelDownloader` publica progreso cada 32 KB y la pantalla de IA recoge ese estado en el `item` que pinta el panel del modelo y toda la lista de modelos. Cada emisión recompone y vuelve a medir textos de todo el bloque; con un modelo de cientos de MB el hilo principal se satura y entra en GC, hasta provocar un ANR de input al intentar salir.

Además, la descarga escribe directamente en el `.gguf` final, no comprueba cancelación en el bucle y la validación solo mira la cabecera mágica: un archivo a medias parece descargado y puede intentar cargarse al entrar al asistente. Cada `AiViewModel` tiene su propio `ModelDownloader`, así que Ajustes y el asistente no comparten estado.

## Requisitos funcionales

- RF-1: `ModelDownloader` publica como máximo un progreso cada 200 ms (función/clase pura con prueba), manteniendo el estado inicial y los estados finales.
- RF-2: La pantalla de IA solo recolecta `downloadState` en los composables pequeños de progreso y botones de descarga; el panel completo y la lista de modelos no se recomponen con cada actualización de progreso.
- RF-3: La descarga escribe en `<archivo>.part` y solo renombra al `.gguf` final al completar, validar cabecera y comprobar que se recibieron todos los bytes anunciados por `Content-Length` cuando existe.
- RF-4: Cancelar o salir de Ajustes cancela la llamada HTTP, detiene el bucle de escritura, borra el `.part` y deja el estado en `Idle`; nunca borra un `.gguf` ya completado.
- RF-5: El `ModelDownloader` es único por proceso (en `SecureNotesApplication`); Ajustes y asistente comparten estado de descarga y no pueden lanzar dos descargas simultáneas.
- RF-6: `onCleared()` de un `AiViewModel` solo suelta la referencia que ese ViewModel pudo haber tomado del modelo; no descarga los pesos que otro ViewModel mantiene.
- RF-7: Los `.part` no aparecen como modelos descargados ni importados.

## Requisitos no funcionales

- RNF-1: Las reglas de throttling, sufijo `.part` y completitud son puras y se prueban en JVM sin Android.
- RNF-2: Sin dependencias nuevas; se conservan las cadenas existentes en los nueve locales.
- RNF-3: `assembleIndependentDebug` y las pruebas dirigidas deben quedar en verde.

## Casos límite

- Cancelación del `viewModelScope` mientras el hilo IO está bloqueado en `read()`: la cancelación del `Call` desbloquea la lectura y se limpia el temporal.
- Cancelar después de completar: no afecta al archivo final.
- Servidor que cierra la conexión antes de `Content-Length`: el temporal se descarta y la descarga falla.
- Archivo existente con cabecera GGUF válida: se reutiliza sin descargar.

## Fuera de alcance

- Descargas en segundo plano con notificación o servicio.
- Cambios de interfaz, textos o catálogo de modelos.
- Reanudar descargas interrumpidas.

## Criterios de finalización

- Pruebas puras de throttling, completitud y `.part` pasan.
- `:app:compileIndependentDebugKotlin` y pruebas dirigidas verdes.
- `MEMORY.md` actualizado.
