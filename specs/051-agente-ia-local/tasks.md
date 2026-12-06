# Tareas — Spec 051

Orden de dependencia. **Una sola tarea por ejecución**: test en rojo → código → test en verde →
marcar la casilla → parar. Spec y plan ya aprobados (2026-12-03); no se vuelven a abrir sin `/sdd-change`.
Este host (`aarch64`) solo verifica pruebas JVM puras y `compileIndependentDebugKotlin`; el build
`full` y la prueba en dispositivo los hace el usuario.

- [x] **T1. `AgentModel` + `AgentPolicy` puros.** `data/ai/agent/`: tipos de invocación,
  observación, salida, evento y resultado; decisiones de tope (5 pasos / 3 invocaciones),
  `requiresConfirmation` y `capObservation`. RF-425, RF-426, RF-431, RF-440; RNF-245.
  - `AgentPolicyTest` (rojo→verde): tope, recorte de observaciones y `create_note` como única
    herramienta que exige confirmación. Sin `android`.
  - Hecho cuando: el test pasa sin Robolectric y el ViewModel aún no los usa.
  - **Verificado 2026-12-03**: rojo por `Unresolved reference` → verde, 7 tests / 0 fallos
    (`:app:testIndependentDebugUnitTest --tests com.example.data.ai.agent.AgentPolicyTest`).

- [x] **T2. `AgentGrammar` + `AgentProtocol` puros.** GBNF determinista con alternativas
  `tool`/`final` y nombres acotados a los activos; parser tolerante de respaldo y limpieza de
  marcas de protocolo en la respuesta final. RF-427, RF-436, RF-437, RF-439, RF-445; RNF-246.
  - `AgentGrammarTest` + `AgentProtocolTest` (rojo→verde): gramática con/sin nombres,
    JSON válido, varias invocaciones, JSON roto, etiquetas heredadas, respuesta sin marcas.
  - Hecho cuando: ambos tests pasan y la gramática no contiene ningún nombre deshabilitado.
  - **Verificado 2026-12-03**: rojo por `Unresolved reference` → verde; `AgentProtocolTest` 10/10 y
    `AgentPolicyTest` 7/7. La GBNF se valida en el motor al activarla (no compilable aquí).

- [x] **T3. `JsonStringStreamDecoder` puro.** Decodificación incremental del campo `final` con
  buffers para escapes y sin emitir caracteres de control. RF-435; RNF-255.
  - `JsonStringStreamDecoderTest` (rojo→verde): cortes del stream en todas las posiciones de
    `\"`, `\\`, `\n`, `\t`, `\uXXXX`; salida igual a decodificar el JSON completo.
  - Hecho cuando: el test pasa con cortes en cada posición y el streaming actual sigue intacto.
  - **Verificado 2026-12-03**: rojo → verde; 8/8 (`JsonStringStreamDecoderTest`), agentes puros 25/25.

- [x] **T4. `AgentLoop` puro.** Bucle inyectado con `step`/`execute`/`confirm`/`onEvent`/
  `isCancelled`, tope de pasos e invocaciones, eventos de traza y retorno `DONE`/`LIMITED`/
  `CANCELLED`/`ERROR`. RF-425…429, RF-432…434, RF-444; RNF-245.
  - `AgentLoopTest` (rojo→verde): un paso final, dos pasos con herramienta, dos invocaciones con
    ids distintos, error que se recupera, rechazo, cancelación y bucle infinito cortado en 5.
  - Hecho cuando: el test pasa sin Android y ningún contador vive en el ViewModel.
  - **Verificado 2026-12-03**: rojo → verde; 10/10 (`AgentLoopTest`), agentes puros 35/35. El tope
    de invocaciones es **por paso** y el recorte se aplica al texto completo de la observación.

- [x] **T5. `LocalRetrieval` puro.** Tokenización, índice TF-IDF en memoria y consulta de hasta 3
  fragmentos con id de nota. RF-441, RF-442; RNF-247, RNF-248.
  - `LocalRetrievalTest` (rojo→verde): ranking, `k=3`, determinismo, documento extenso truncado,
    índice vacío; ningún fichero escrito.
  - Hecho cuando: el test pasa y la función no puede persistir nada (sin `Context`, sin `File`).
  - **Verificado 2026-12-03**: rojo → verde; 8/8 (`LocalRetrievalTest`), agentes puros 43/43.

- [x] **T6. GBNF nativo en el binding `lib/`.** `new_sampler(temp, grammar)` con
  `common_params_sampling.grammar`, JNI `nativeSetGrammar` / `nativeClearGrammar` con liberación del
  sampler anterior y `try/catch` C++, reflejo en `InferenceEngine`/`InferenceEngineImpl`, reenvío en
  `LlamaCppEngine` full y no-ops en independent. RF-436, RF-444; RNF-246, RNF-251.
  - Hecho cuando: `compileIndependentDebugKotlin` pasa; el cambio nativo queda descrito en
    `MEMORY.md` y la compilación `full` + prueba en dispositivo se anotan como verificadas por el
    usuario (o pendientes si aún no las ha hecho). **`$HOME/llama.cpp` no se modifica.**
  - **Verificado 2026-12-03**: `compileIndependentDebugKotlin` ✅, `compileFullDebugKotlin` ✅ y
    `:lib:externalNativeBuildDebug` ✅; `libai-chat.so` exporta **16** JNI (antes 14, ahora
    `nativeSetGrammar`/`nativeClearGrammar`). Queda pendiente la prueba en dispositivo.

- [x] **T7. Tool calls nativas en `OllamaService`.** `streamAgentStep` sobre NDJSON con fuses de
  fragmentos, ids nativos preservados, mensajes `assistant.tool_calls` y `tool` con `tool_call_id`,
  catálogo reenviado en cada paso; `execute`/`executeStreaming` intactos. RF-428, RF-438, RF-445.
  - `OllamaAgentStepTest` (rojo→verde): NDJSON falso con varias tool calls parciales, id distinto
    por invocación y cuerpo JSON con `tools` en la segunda petición. Sin red.
  - Hecho cuando: el test pasa y el protocolo `TOOL_CALLS:` ya no es la ruta del chat.

- [x] **T8. Adaptadores de backend.** `OllamaAgentAdapter` y `OnDeviceAgentAdapter` implementan
  `step`: catálogo en el primer prompt on-device, observaciones solas en los pasos siguientes,
  gramática activa por paso y retirada en `finally`; respuesta final transmitida o decodificada según backend.
  RF-435…439, RF-444, RF-445.
  - Pruebas con dobles escritos a mano (rojo→verde): prompt del primer paso con catálogo, segundo
    paso sin historial duplicado, gramática limpia al terminar y al cancelar.
  - Hecho cuando: los tests pasan sin dispositivo y el system prompt no cambia durante el turno.

- [x] **T9. Cableado en `AiViewModel`.** Sustituir el bloque `TOOL_CALLS:` por `AgentLoop`;
  estados `_agentTrace`, `_pendingConfirmation`, `_agentLimited`; `approvePending` /
  `rejectPending`; cancelación que retira gramática y descarta confirmación; recuperación TF-IDF
  desde notas descifradas inyectada antes del primer paso; sin escrituras nuevas en Room.
  RF-425, RF-427, RF-431…434, RF-441, RF-442, RF-444; RNF-250…252.
  - Hecho cuando: `compileIndependentDebugKotlin` pasa, no queda `TOOL_CALLS:` en el ViewModel,
    no hay DAO/`CipherService` en un Composable y la traza se guarda en la fila del asistente.
  - **Verificado 2026-12-03**: ambos flavors compilan; `data/ai` 114/114. El bucle sustituye el
    round-trip, pub traza/confirmación/límite, inyecta RAG y retira la gramática al cancelar.

- [x] **T10. UI, recursos, invariantes y cierre.** `AgentTraceTimeline` y `AgentConfirmationCard`
  (puros + Composable), cableado en `AiChatScreen`, strings nuevos en los 9 locales sin apóstrofes
  crudos, invariantes de fuente (cinco `register(`, un solo parser, un solo anfitrión del modelo,
  8192 fijo, traza sin Room), verificación disponible en este host y `MEMORY.md`.
  RF-430, RF-431, RF-434, RF-443; RNF-249, RNF-253, RNF-254.
  - Hecho cuando: tests de invariantes en verde, `Text(` sin literales nuevos, 9/9 claves por
    locale, `compileIndependentDebugKotlin` ✅ y memoria actualizada con lo que queda pendiente de
    dispositivo/CI.
  - **Verificado 2026-12-03**: `data/ai` 121/121 (6 invariantes nuevos), ambos flavors compilan;
    11 claves × 9 locales y JNI nativo compilado en T6. Pendiente: prueba en dispositivo y CI.

**No incluido en tareas:** cambios en las cinco herramientas, subagentes, slash commands,
persistencia del índice RAG, modificar `$HOME/llama.cpp`, cambiar `AIService` ni tocar los cambios
locales del usuario en `MEMORY.md` / `ChatHistoryViewModel.kt` (spec 051, fuera de alcance).
