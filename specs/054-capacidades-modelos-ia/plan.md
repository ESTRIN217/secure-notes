# Plan 054 — Insignias de capacidad en la lista de modelos IA

Spec: `spec.md` · RF-521…RF-534 · RNF-272…RNF-280

## Archivos y responsabilidades

| Archivo | Responsabilidad |
|---|---|
| `app/src/main/java/com/example/data/ai/ModelCapability.kt` | Enum de capacidad, disponibilidad, insignia, `APP_CAPABILITIES`, mapeo de Ollama y decisión de insignias. Puro: sin `android` ni `androidx`. |
| `app/src/main/java/com/example/data/ai/OnDeviceModel.kt` | Campo `capabilities` del modelo y valores del catálogo (RF-528). |
| `app/src/main/java/com/example/data/ai/OllamaService.kt` | Lee `capabilities` de `/api/show` en la misma llamada que el contexto (RF-526) y las expone en `OllamaConnectionInfo`. |
| `app/src/main/java/com/example/ui/viewmodel/AiViewModel.kt` | `ConnectionState.Connected` transporta el mapa de capacidades. |
| `app/src/main/java/com/example/ui/AiChatScreen.kt` | Compone el estado que reciben el selector y el gestor. |
| `app/src/main/java/com/example/ui/ModelSelectorSheet.kt` | `ModelSelectorState.ollamaCapabilities` y filas del selector (RF-521). |
| `app/src/main/java/com/example/ui/ModelManagerPanel.kt` | Filas on-device y Ollama del gestor, y leyenda (RF-521, RF-531). |
| `app/src/main/java/com/example/ui/settings/AiSettingsScreen.kt` | Filas on-device de Ajustes → IA (RF-521). |
| `app/src/main/java/com/example/ui/chat/ModelCapabilityBadges.kt` | Composable compartido de insignias y leyenda (RF-531, RF-532). |
| `app/src/main/res/values*/strings.xml` | Etiquetas y explicación en los 9 locales (RNF-274). |
| `app/src/test/java/com/example/data/ai/ModelCapabilityTest.kt` | Pruebas puras del mapeo, estilos, orden y catálogo (RNF-273, RNF-279, RNF-280). |

## Funciones puras

```kotlin
enum class ModelCapability { TEXT, TOOL_CALLS, IMAGE }

enum class CapabilityAvailability { USABLE, MODEL_ONLY }

data class CapabilityBadge(
    val capability: ModelCapability,
    val availability: CapabilityAvailability
)

/** Lo que la app sabe aprovechar hoy: texto y herramientas; nunca imagen (RF-524, RF-525). */
val APP_CAPABILITIES: Set<ModelCapability> = setOf(
    ModelCapability.TEXT,
    ModelCapability.TOOL_CALLS
)

/** completion → Texto, tools → Herramientas, vision → Imagen; lo desconocido se ignora (RF-526, RNF-277). */
fun ollamaCapabilities(raw: List<String>): Set<ModelCapability>

/** Orden fijo Texto, Herramientas, Imagen; normal si la app puede, atenuada si no (RF-522…RF-525, RF-533). */
fun capabilityBadges(declared: Set<ModelCapability>): List<CapabilityBadge> =
    ModelCapability.entries
        .filter { it in declared }
        .map { c ->
            CapabilityBadge(
                capability = c,
                availability = if (c in APP_CAPABILITIES) {
                    CapabilityAvailability.USABLE
                } else {
                    CapabilityAvailability.MODEL_ONLY
                }
            )
        }
```

Nada de esto recibe «hoy» ni `Context`: no depende del entorno.

## Algoritmo de datos

1. `OnDeviceModel.capabilities` se declara en el catálogo: `TEXT_ONLY` por defecto y
   `TEXT_AND_TOOLS` en los 12 modelos de RF-528. Un importado conserva el defecto.
2. `testConnection` pide `/api/show` **una vez por modelo** y de la misma respuesta
   extrae `context_length` y `capabilities`; un fallo en un modelo no tumba el test.
3. `ConnectionState.Connected` y `ModelSelectorState` llevan
   `ollamaCapabilities: Map<String, Set<ModelCapability>>` indexado por nombre de
   modelo. Sin conexión probada el mapa está vacío: sin insignias (RF-534).
4. Cada fila llama a `capabilityBadges(...)`: on-device con `model.capabilities`,
   Ollama con `ollamaCapabilities[modelName].orEmpty()`.
5. La leyenda se pinta solo si alguna insignia renderizada es `MODEL_ONLY` (RF-531).

## Interfaz

- Insignia normal: `Surface` con `secondaryContainer` / `onSecondaryContainer`.
- Insignia atenuada: `Surface` transparente con borde `outlineVariant`, texto
  `onSurfaceVariant` y `clearAndSetSemantics` con la explicación (RF-532).
- Filas de insignias con `FlowRow` (espaciado 4 dp) para no desbordar en el selector
  (RNF-275).
- Leyenda: una línea `labelSmall` con el mismo texto de la explicación.

## Decisiones justificadas

- **El enum vive en `data/ai`, no en `ui`.** Lo necesitan el catálogo y el parser de
  Ollama, no solo el dibujo. Alternativa descartada: un enum en `ui/chat`, que obligaría
  a la capa de datos a depender de la de interfaz.
- **Vídeo no se define.** No hay fuente que lo declare; un valor muerto viola el stack
  mínimo. Alternativa descartada: dejarlo preparado para el futuro.
- **El criterio on-device es la plantilla del GGUF.** Es el archivo que la app ejecuta.
  Alternativa descartada: la ficha comercial, que habría marcado SmolLM2 pese a que su
  plantilla no declara herramientas.
- **La lista del catálogo se fija en una prueba.** Añadir un modelo sin revisar sus
  capacidades rompe el test. Alternativa descartada: confiar en el valor por defecto.
- **Un solo `CapabilityBadges`.** Ya hay dos `Chip` privados duplicados; no se añade un
  tercer dialecto.
- **`APP_CAPABILITIES` es el único interruptor.** El día que se puedan enviar imágenes,
  las atenuadas pasan a normales sin tocar la lista declarada (RF-525).
- **La imagen nunca es normal.** Una prueba fija que `APP_CAPABILITIES` no la contiene
  (RNF-279).

## Estrategia de tests

- Puras, sin Robolectric, en `:app` flavor `independent`:
  `./gradlew :app:testIndependentDebugUnitTest --tests "com.example.data.ai.ModelCapabilityTest"`.
- Casos: mapeo de las tres cadenas, desconocidas y vacías; orden; normal vs atenuada;
  imagen siempre atenuada; mapa del catálogo igual a RF-528; sin vídeo en el enum.
- La suite completa (`./gradlew test`) no se usa aquí: en este host aarch64 aborta en
  los screenshot tests con Robolectric nativo. CI la cubre en x86_64.
- Compilación de lo tocado: `./gradlew :app:compileIndependentDebugKotlin`.
