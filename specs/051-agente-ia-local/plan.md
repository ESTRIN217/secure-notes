# Plan 051 — Agente IA local

Estado: **aprobado** (2026-12-03). Cubre RF-425…RF-445 y RNF-245…RNF-255 de `spec.md`.

## Decisiones (D1…D10, con la alternativa descartada)

- **D1. El bucle vive en una pieza pura inyectada.** `AgentLoop` recibe `step`, `execute`, `confirm`,
  `onEvent` y `cancelled` como parámetros; no conoce Android, ViewModel ni red. *Descartada:* un
  `while` dentro de `AiViewModel` (hoy 1363 líneas): no se podría probar sin Robolectric y cada
  cambio de regla obligaría a recompilar la app. RF-425, RF-426, RF-429, RNF-245.
- **D2. On-device: una sola gramática con dos alternativas.** `root ::= invocación | final`, con la
  lista de nombres activos generada dentro de la GBNF. *Descartada:* gramática solo para invocaciones
  y segunda generación en texto libre — duplica inferencia y presiona los 8192 tokens de KV (RF-440);
  y texto libre con parser — los modelos de 2–3 B no respetan el formato de forma fiable. RF-436,
  RF-437, RF-439.
- **D3. GBNF se activa en el binding vendorizado, no en el motor.** `common_params_sampling` ya trae
  el campo `grammar`, la capa `common` ya compila con `add_subdirectory` y `common_sampler_init` ya
  construye el sampler de gramática. Basta con añadir un JNI `setGrammar`/`clearGrammar` en `lib/`
  que reconstruya `g_sampler` y capturar excepciones C++. *Descartada:* parchear `$HOME/llama.cpp`
  (regla permanente: el motor externo no se toca ni se vendoriza) y meter GBNF en Kotlin puro
  (no puede forzar logits). RF-436, RF-444, RNF-246, RNF-251.
- **D4. Streaming on-device se decodifica carácter a carácter.** Como la gramática obliga a JSON, el
  campo `final` se publica con un decodificador incremental de strings JSON; los escapes se emiten
  solo completos. *Descartada:* publicar el JSON entero al terminar (rompe RF-435) y publicar el JSON
  crudo en la burbuja. RF-435, RNF-255.
- **D5. Ollama usa tool calls nativas de verdad.** Se conserva el `id` del modelo, se envía el
  mensaje `assistant` con `tool_calls` y cada observación como mensaje `tool` con su `tool_call_id`,
  y el catálogo se reanuncia en cada paso. *Descartada:* reutilizar el protocolo de texto
  `TOOL_CALLS:` actual, que genera ids sintéticos, pierde el catálogo en la segunda petición y solo
  funciona en el camino no streaming. RF-428, RF-438.
- **D6 (enmendada 2026-12-04). La traza se persiste en la conversación.** Se serializa en una columna
  anulable del turno del asistente (migración 11→12) y se pinta dentro de la burbuja, encima del
  texto; el índice RAG sigue solo en memoria. *Descartada:* una tabla nueva de pasos — exigiría
  claves foráneas y consultas adicionales para algo que pertenece a una sola fila. RF-434, RF-442,
  RNF-252.
- **D7. RAG TF-IDF propio en memoria.** Se construye sobre notas ya descifradas (`_availableNotes`),
  sin dependencias y sin fichero de índice. *Descartada:* ObjectBox/embeddings (principio 1:
  dependencias nuevas) y persistir el índice (texto en claro aunque las notas estén cifradas).
  RF-441, RF-442, RNF-247, RNF-248.
- **D8. Aprobación para escribir.** `create_note` pasa por `confirm` antes de ejecutarse; rechazar
  inyecta una observación. *Descartada:* ejecutar directamente — el interruptor global de la 042
  controla el anuncio de herramientas, no da consentimiento para una escritura concreta. RF-431,
  RF-432, RF-433.
- **D9. Topes y cancelación centralizados.** `maxSteps = 5`, `maxCallsPerStep = 3` y la retirada de
  gramática en `finally` viven en el bucle puro y en el adaptador on-device. *Descartada:* contadores
  repartidos entre ViewModel y UI (se pierden al rotar y no son verificables). RF-426, RF-433,
  RF-444.
- **D10. La interfaz `AIService` no cambia.** `executeStreaming` sigue sirviendo a in-place y se
  añade `OllamaService.streamAgentStep(...)` para el bucle; on-device usa un adaptador propio.
  *Descartada:* ampliar `AIService` con eventos de agente — obligaría a tocar todas las pantallas y
  los dobles de test que hoy usan la implementación por defecto. RF-427, RF-435.

## Archivos y responsabilidades

### Núcleo puro (`app/src/main/java/com/example/data/ai/agent/`)

| Archivo | Responsabilidad | RF |
|---|---|---|
| `AgentModel.kt` | `AgentInvocation`, `AgentObservation`, `AgentOutput` (Final/Calls), `AgentEvent`, `AgentTurn`, `AgentOutcome` | 425, 427, 434 |
| `AgentPolicy.kt` | `requiresConfirmation(name)`, `limitReached(step, maxSteps)`, `maxCallsPerStep`, `capObservation(text, chars)` | 426, 431, 440 |
| `AgentGrammar.kt` | `buildAgentGrammar(activeNames)`: GBNF determinista con alternativas `tool`/`final` y nombres acotados | 436, 437, 445 |
| `AgentProtocol.kt` | `parseAgentText`(respaldo tolerante), `parseStructuredJson`, `answerWithoutProtocol` | 427, 439 |
| `JsonStringStreamDecoder.kt` | Emite caracteres legibles de un string JSON parcial; buffers para `\"`, `\\`, `\n`, `\uXXXX` | 435, RNF-255 |
| `AgentLoop.kt` | Bucle inyectado: decidir → confirmar/ejecutar → observar → repetir; eventos y tope | 425, 426, 428, 429, 433, 444 |
| `LocalRetrieval.kt` | `tokenize`, `buildTfidfIndex(documents)`, `query(index, text, maxResults)` con similitud coseno; devuelve id de nota y fragmento | 441, RNF-247 |

Regla: estos ficheros **no importan** `android`, `androidx`, Compose ni recursos. Lo único sensible
al instante (`get_datetime`) ya recibe `Instant` desde fuera y no cambia; ninguna función pura lee el
reloj ni el sistema de archivos.

### Backend Ollama (`app/src/main/java/com/example/data/ai/`)

- `OllamaService.kt`: nuevo `streamAgentStep(request): Flow<AgentStreamEvent>` sobre el mismo NDJSON
  de `executeStreaming`, fusionando fragmentos de `tool_calls` por índice; `buildChatRequest` pasa a
  respetar `tool_call_id` y `tool_calls` en los mensajes `assistant`/`tool`; `parseToolCalls` conserva
  el `id` nativo. `execute`/`executeStreaming` siguen intactos para in-place. RF-428, RF-438.
- `OllamaAgentAdapter.kt`: implementa el `step` del bucle con el catálogo de herramientas activas
  (`ToolRegistry.getSpecsForApi(disabled)`) en cada petición. RF-438, RF-445.

### Backend on-device

- `lib/src/main/cpp/ai_chat.cpp`: `new_sampler(temp, grammar)` asigna
  `sparams.grammar = common_grammar(COMMON_GRAMMAR_TYPE_USER, gbnf)` y libera el sampler anterior;
  JNI `nativeSetGrammar(String)` y `nativeClearGrammar()` con `try/catch (const std::exception&)`
  que devuelve código de error. RF-436, RF-444, RNF-246.
- `lib/.../InferenceEngine.kt`, `InferenceEngineImpl.kt`: `setGrammar(gbnf)` /
  `clearGrammar()` en el dispatcher de inferencia, con los `external fun` nuevos.
- `app/src/full/.../LlamaCppEngine.kt`: reenvía los métodos al engine; la gramática se activa antes
  de `sendUserPrompt` y se retira al finalizar o cancelar.
- `app/src/independent/.../LlamaCppEngine.kt` y el `AiModelHost` independent: no-ops para que el
  flavor sin motor siga compilando. RF-436, RNF-251.
- `app/src/main/.../OnDeviceService.kt` + `OnDeviceAgentAdapter.kt`: el primer paso lleva el catálogo
  en el texto de usuario; los pasos siguientes llevan **solo** la observación (el KV ya acumula el
  resto, `LlamaCppEngine.resolvePrompts` `:105-113`); el system prompt no cambia durante el turno
  para no recargar pesos. RF-436, RF-437, RF-440.

### ViewModel e interfaz

- `AiViewModel.kt`: sustituye el bloque `:1133-1158` por una llamada al bucle; publica
  `_agentTrace`, `_pendingConfirmation`, `_agentLimited`; `approvePending()` / `rejectPending()`;
  `cancelGeneration()` retira la gramática y descarta la confirmación; RAG construye el índice en
  `Dispatchers.Default` desde notas descifradas y lo inyecta como `<contexto>` antes del primer paso.
  No se añaden escrituras en Room ni nuevos campos de conversación. RF-425, RF-431…434, RF-441.
- `ui/chat/AgentTraceTimeline.kt`: línea de tiempo de eventos (pensando / herramienta / observación /
  respuesta), con nombres accesibles y `ReduceMotion`; solo pinta. RF-430, RF-434, RNF-249.
- `ui/chat/AgentConfirmationCard.kt`: tarjeta Aprobar/Rechazar con título y fragmento recortados por
  una función pura; sin lógica de base de datos. RF-431, RF-432, RNF-250.
- `AiChatScreen.kt`: recoge los tres estados nuevos y compone las dos piezas; `ToolsSheet` queda
  intacto como superficie de configuración. RF-430, RF-434.
- `values*/strings.xml` (9 locales): etiquetas de la traza, de la tarjeta y del estado de límite.

## Algoritmo (pseudocódigo)

```text
run(step, execute, confirm, onEvent, isCancelled, maxSteps=5, maxCalls=3):
  onEvent(Thinking)
  var history = []
  repeat maxSteps times:
    if isCancelled(): return Turn(CANCELLED, "", events)
    output = step(StepInput(history, catalog, observation, grammar))
    onEvent(Step(output))
    if output is Final:
       onEvent(Answer(output.text)); return Turn(DONE, output.text, events)
    calls = output.calls.take(maxCalls)
    if calls is empty:
       onEvent(Answer(output.text)); return Turn(DONE, output.text, events)
    for call in calls:
       if name not active:           result = "Error: tool not available"
       else if requiresConfirmation(name):
           if confirm(call) == false: result = "User rejected the action"
           else:                      result = execute(call)
       else:                          result = execute(call)
       onEvent(Tool(call)); onEvent(Observation(capObservation(result)))
       history += Observation(result, id = call.id)
  onEvent(LimitReached)
  return Turn(LIMITED, bestAvailableText, events)
```

La cancelación y el error entran por `isCancelled()` y por excepciones del `step`; en ambos casos el
adaptador on-device retira la gramática en `finally`. El texto final de la burbuja se publica desde
el `step` que devuelve `Final`: en on-device, vía `JsonStringStreamDecoder`; en Ollama, vía el flujo de
`streamAgentStep`.

## Interfaz mínima (firmas orientativas)

```kotlin
data class AgentInvocation(val id: String, val name: String, val args: Map<String, Any>)
data class AgentObservation(val id: String, val result: String, val isError: Boolean = false)
sealed interface AgentOutput {
    data class Final(val text: String) : AgentOutput
    data class Calls(val invocations: List<AgentInvocation>, val text: String = "") : AgentOutput
}
data class AgentStepInput(
    val userText: String, val catalog: String, val grammar: String?,
    val observation: String?, val maxTokens: Int
)
data class AgentEvent(val kind: Kind, val name: String? = null, val detail: String? = null)
enum class AgentOutcome { DONE, LIMITED, CANCELLED, ERROR }
data class AgentTurn(val outcome: AgentOutcome, val answer: String)

class AgentLoop {
    suspend fun run(
        step: suspend (AgentStepInput) -> AgentOutput,
        execute: suspend (AgentInvocation) -> String,
        confirm: suspend (AgentInvocation) -> Boolean,
        onEvent: (AgentEvent) -> Unit,
        isCancelled: () -> Boolean,
        maxSteps: Int = 5,
        maxCalls: Int = 3
    ): AgentTurn
}
```

## Estrategia de tests

**Nuevos, puros (JVM, sin Robolectric):**

| Test | Casos | RF |
|---|---|---|
| `AgentGrammarTest` | gramática determinista; contiene `tool` y `final`; incluye solo nombres activos; cambia al cambiar el conjunto | 436, 437, 445 |
| `AgentProtocolTest` | JSON válido, varias invocaciones, JSON roto, etiquetas heredadas, salida final sin marcas | 427, 439 |
| `JsonStringStreamDecoderTest` | cortes del stream en cada posición de `\"`, `\\`, `\n`, `\t`, `\uXXXX`; sin caracteres de control | 435, RNF-255 |
| `AgentPolicyTest` | tope en 5 pasos, 3 invocaciones, truncamiento de observaciones, `create_note` requiere confirmación | 426, 431, 440 |
| `AgentLoopTest` | un paso final; dos pasos con herramienta; dos invocaciones con ids distintos; error recuperado; rechazo; cancelación; bucle infinito cortado | 425…429, 432, 433 |
| `LocalRetrievalTest` | ranking con TF-IDF, `k=3`, determinismo, ids de nota, texto vacío, documento extenso truncado | 441 |
| `OllamaAgentStepTest` | NDJSON falso con fragmentos de `tool_calls`, id nativo, mensajes `assistant.tool_calls` y `tool` con id | 428, 438 |
| `AgentInvariantsTest` | cinco registros; ViewModel sin `TOOL_CALLS:`; un solo anfitrión del modelo; 8192 no derivado; traza sin Room | 443, RNF-252, RNF-254 |

**Comprobación aquí (`linux/aarch64`):** tests puros dirigidos y `./gradlew compileIndependentDebugKotlin`
— la suite completa con Roborazzi `GraphicsMode.NATIVE` aborta en este host. **En dispositivo:**
compilación `full` (NDK + `$HOME/llama.cpp`) y prueba de la gramática y del streaming on-device;
**CI `x86_64`:** `./gradlew test` en verde con los 9 locales sincronizados. Ningún test instrumentado
nuevo.

**Invariantes de fuente adicionales:** el análisis de salidas solo existe en `AgentProtocol`/
`AgentGrammar`; `AiViewModel` no contiene el prefijo `TOOL_CALLS:`; `ToolRegistry` sigue con cinco
`register(`; `LLAMA_CPP_CONTEXT_TOKENS` sigue siendo 8192. El escáner elimina primero comentarios y
literales, como en `BackupSettingsInvariantsTest`.

## Cobertura RF → pieza

| RF | Pieza |
|---|---|
| 425, 426, 428, 429, 433, 444 | `AgentLoop` + adaptadores (`finally` para gramática) |
| 427, 439 | `AgentProtocol`, `OllamaAgentAdapter` |
| 430, 434, RNF-249 | `AgentEvent` → `AgentTraceTimeline` + `AiChatScreen` |
| 431, 432 | `AgentPolicy.requiresConfirmation` + `AgentConfirmationCard` + ViewModel |
| 435, RNF-255 | `streamAgentStep` / `JsonStringStreamDecoder` + `TokenPacer` existente |
| 436, 437, 445 | `AgentGrammar` + JNI `setGrammar` + catálogo on-device |
| 438 | `OllamaService.streamAgentStep` + mensajes nativos con id |
| 440 | `AgentPolicy.capObservation` + adaptador on-device |
| 441, 442 | `LocalRetrieval` + ViewModel (sin persistencia) |
| 443, RNF-254 | `ToolRegistry` (cinco registros) + invariantes de fuente |
| RNF-245…248, 250…253 | funciones puras, cero deps, privacidad, UI tonta, `AiModelHost`, verificación |

## Notas de entrega

- El árbol de trabajo tiene cambios locales del usuario en `MEMORY.md` y
  `ChatHistoryViewModel.kt` (filtro de chats vacíos); esta spec no los toca ni depende de ellos.
- Al terminar cada tarea se marca en `tasks.md` y se actualiza `MEMORY.md`; la fase de tareas se
  redacta solo después de aprobar este plan.
