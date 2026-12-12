package com.example.data.ai

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Insignias de capacidad (spec 054, RF-522…RF-525, RF-533, RNF-273, RNF-277, RNF-279):
 * el mapeo de lo que declara Ollama y la decisión normal/atenuada son piezas puras.
 *
 * JUnit puro, sin Robolectric: viven en un fichero sin `android` a propósito.
 */
class ModelCapabilityTest {

    @Test
    fun `ollama mapea las capacidades conocidas`() {
        val resultado = ollamaCapabilities(listOf("completion", "tools", "vision"))
        assertEquals(setOf(ModelCapability.TEXT, ModelCapability.TOOL_CALLS, ModelCapability.IMAGE), resultado)
    }

    @Test
    fun `ollama ignora desconocidas y duplicadas`() {
        val resultado = ollamaCapabilities(listOf("completion", "thinking", "tools", "completion"))
        assertEquals(setOf(ModelCapability.TEXT, ModelCapability.TOOL_CALLS), resultado)
    }

    @Test
    fun `ollama sin datos no declara nada`() {
        assertTrue(ollamaCapabilities(emptyList()).isEmpty())
    }

    @Test
    fun `el orden es texto, herramientas, imagen`() {
        val declaradas = setOf(ModelCapability.IMAGE, ModelCapability.TEXT, ModelCapability.TOOL_CALLS)
        val orden = capabilityBadges(declaradas).map { it.capability }
        assertEquals(listOf(ModelCapability.TEXT, ModelCapability.TOOL_CALLS, ModelCapability.IMAGE), orden)
    }

    @Test
    fun `imagen queda atenuada y texto y herramientas normales`() {
        val declaradas = setOf(ModelCapability.TEXT, ModelCapability.TOOL_CALLS, ModelCapability.IMAGE)
        val estilos = capabilityBadges(declaradas).associate { it.capability to it.availability }
        assertEquals(CapabilityAvailability.USABLE, estilos[ModelCapability.TEXT])
        assertEquals(CapabilityAvailability.USABLE, estilos[ModelCapability.TOOL_CALLS])
        assertEquals(CapabilityAvailability.MODEL_ONLY, estilos[ModelCapability.IMAGE])
    }

    @Test
    fun `sin declaracion no hay insignias`() {
        assertTrue(capabilityBadges(emptySet()).isEmpty())
    }

    @Test
    fun `la app nunca declara imagen`() {
        assertFalse(ModelCapability.IMAGE in APP_CAPABILITIES)
        assertTrue(capabilityBadges(setOf(ModelCapability.IMAGE)).all {
            it.availability == CapabilityAvailability.MODEL_ONLY
        })
    }

    @Test
    fun `el catalogo on-device declara herramientas solo donde la plantilla las soporta`() {
        // Spec 054, RF-528/RNF-280. Consulta modelo por modelo a la plantilla del GGUF publicado
        // (`huggingface.co/api/models/<repo>?expand[]=gguf`, campo `chat_template`).
        // Cambiar el catálogo obliga a volver a revisarlo: este mapa es el contrato.
        val esperado = mapOf(
            "smollm2-360m" to false,
            "smollm2-1.7b" to false,
            "smollm3-3b" to true,
            "qwen2.5-0.5b" to true,
            "qwen3-0.6b" to true,
            "qwen3.5-0.8b" to true,
            "qwen2.5-1.5b" to true,
            "qwen3.5-2b" to true,
            "qwen3-1.7b" to true,
            "qwen3.5-4b" to true,
            "gemma3-1b" to false,
            "gemma3-2b" to false,
            "gemma4-e2b" to true,
            "gemma2-2b" to false,
            "gemma4-e4b" to true,
            "llama3.2-1b" to false,
            "llama3.2-3b" to false,
            "deepseek-r1-distill-qwen-1.5b" to true,
            "phi3-mini" to false,
            "phi3.5-mini" to false,
            "phi4-mini" to true
        )
        val actual = MODEL_CATALOG.associate { it.id to (ModelCapability.TOOL_CALLS in it.capabilities) }
        assertEquals(esperado, actual)
        assertTrue(MODEL_CATALOG.all { ModelCapability.TEXT in it.capabilities })
    }
}
