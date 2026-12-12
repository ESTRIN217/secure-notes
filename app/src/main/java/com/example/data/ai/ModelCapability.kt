package com.example.data.ai

/**
 * Capacidad que un modelo puede declarar (spec 054, RF-522…RF-525).
 *
 * El orden de las entradas es el orden de las insignias (RF-533): no se reordena sin cambiar la spec.
 * No hay `VIDEO` a propósito: ni hay fuente que lo declare ni soporte real (RF-530).
 */
enum class ModelCapability { TEXT, TOOL_CALLS, IMAGE }

/** Si la app puede aprovechar una capacidad declarada (spec 054, RF-524, RF-525). */
enum class CapabilityAvailability { USABLE, MODEL_ONLY }

/** Insignia ya decidida: capacidad y si la app puede usarla. */
data class CapabilityBadge(
    val capability: ModelCapability,
    val availability: CapabilityAvailability
)

/**
 * Lo que la app puede usar hoy (spec 054, RF-525, RNF-279): texto y herramientas.
 * La imagen no está porque el chat no puede enviar imágenes. Es el único interruptor: cuando
 * se puedan enviar, basta con añadirla aquí y las insignias atenuadas pasan a normales.
 */
val APP_CAPABILITIES: Set<ModelCapability> = setOf(
    ModelCapability.TEXT,
    ModelCapability.TOOL_CALLS
)

/** Un modelo que solo genera texto: el defecto del catálogo y de un modelo importado. */
val TEXT_ONLY: Set<ModelCapability> = setOf(ModelCapability.TEXT)

/** Texto y herramientas: la plantilla del GGUF declara formato de llamada a herramientas. */
val TEXT_AND_TOOLS: Set<ModelCapability> = setOf(ModelCapability.TEXT, ModelCapability.TOOL_CALLS)

/**
 * Traduce las cadenas de `capabilities` de `/api/show` (spec 054, RF-526):
 * `completion` → texto, `tools` → herramientas, `vision` → imagen. Lo demás se ignora:
 * una capacidad desconocida no se inventa (RF-527).
 */
fun ollamaCapabilities(raw: List<String>): Set<ModelCapability> =
    raw.mapNotNull(::toModelCapability).toSet()

private fun toModelCapability(raw: String): ModelCapability? = when (raw.lowercase()) {
    "completion" -> ModelCapability.TEXT
    "tools" -> ModelCapability.TOOL_CALLS
    "vision" -> ModelCapability.IMAGE
    else -> null
}

/**
 * Decide qué insignias se pintan y con qué estilo (spec 054, RF-522…RF-525, RF-533).
 * Orden fijo por el orden del enum; normal si la app puede usarla, atenuada si el modelo
 * la declara pero la app todavía no.
 */
fun capabilityBadges(declared: Set<ModelCapability>): List<CapabilityBadge> =
    ModelCapability.entries
        .filter { it in declared }
        .map { capability ->
            CapabilityBadge(
                capability = capability,
                availability = if (capability in APP_CAPABILITIES) {
                    CapabilityAvailability.USABLE
                } else {
                    CapabilityAvailability.MODEL_ONLY
                }
            )
        }
