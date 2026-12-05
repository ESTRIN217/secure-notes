package com.example

import com.example.data.ai.OnDeviceModel
import com.example.data.ai.estimateMinRamMb
import com.example.data.ai.estimateRecommendedRamMb
import com.example.data.ai.importedModelFrom
import com.example.data.ai.isImportedModel
import com.example.data.ai.mergeOnDeviceModels
import com.example.data.ai.paramsLabelFromFileName
import com.example.data.ai.resolveModelByPath
import com.example.data.ai.uniqueFileName
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Spec 052: reglas puras de los modelos importados (RNF-262). JVM puro.
 */
class ImportedModelsTest {

    private fun catalogModel(id: String, fileName: String) = OnDeviceModel(
        id = id,
        displayName = id,
        paramsLabel = "1B",
        minRamMb = 1024,
        recommendedRamMb = 2048,
        fileSizeMb = 700,
        huggingFaceRepo = "org/repo",
        ggufFileName = fileName
    )

    @Test
    fun `un importado se identifica por el nombre de fichero`() {
        val model = importedModelFrom("Qwen3.5-2B-Q4_K_M.gguf", 1222L * 1024 * 1024)

        assertEquals("imported:Qwen3.5-2B-Q4_K_M.gguf", model.id)
        assertEquals("Qwen3.5-2B-Q4_K_M", model.displayName)
        assertEquals("2B", model.paramsLabel)
        assertEquals("Q4_K_M", model.quantLabel)
        assertEquals(1222, model.fileSizeMb)
        assertEquals("Qwen3.5-2B-Q4_K_M.gguf", model.ggufFileName)
        assertEquals("", model.huggingFaceRepo)
    }

    @Test
    fun `el tamaño en MB se redondea hacia arriba y nunca es cero`() {
        assertEquals(1, importedModelFrom("a.gguf", 1).fileSizeMb)
        assertEquals(1, importedModelFrom("a.gguf", 1024 * 1024).fileSizeMb)
        assertEquals(2, importedModelFrom("a.gguf", 1024 * 1024 + 1).fileSizeMb)
    }

    @Test
    fun `solo los construidos son importados`() {
        assertTrue(isImportedModel(importedModelFrom("a.gguf", 1024)))
        assertTrue(!isImportedModel(catalogModel("qwen", "qwen.gguf")))
    }

    @Test
    fun `la lista combinada conserva el catalogo y añade los importados ordenados`() {
        val catalog = listOf(catalogModel("grande", "grande.gguf"), catalogModel("pequeño", "pequeño.gguf"))
        val imported = listOf(
            importedModelFrom("b.gguf", 900L * 1024 * 1024),
            importedModelFrom("a.gguf", 100L * 1024 * 1024)
        )

        val merged = mergeOnDeviceModels(catalog, imported)

        assertEquals(catalog.map { it.id }, merged.take(2).map { it.id })
        assertEquals(listOf("imported:a.gguf", "imported:b.gguf"), merged.drop(2).map { it.id })
    }

    @Test
    fun `un importado con el nombre de un modelo del catalogo no duplica`() {
        val catalog = listOf(catalogModel("qwen", "qwen.gguf"))
        val merged = mergeOnDeviceModels(catalog, listOf(importedModelFrom("qwen.gguf", 1024)))

        assertEquals(1, merged.size)
        assertEquals("qwen", merged.single().id)
    }

    @Test
    fun `la ruta guardada se resuelve por nombre de fichero`() {
        val models = listOf(catalogModel("qwen", "qwen.gguf"), importedModelFrom("otro.gguf", 1024))

        assertEquals("imported:otro.gguf", resolveModelByPath(models, "/data/files/models/otro.gguf")?.id)
        assertEquals("qwen", resolveModelByPath(models, "/data/files/models/qwen.gguf")?.id)
        assertNull(resolveModelByPath(models, ""))
        assertNull(resolveModelByPath(models, "/data/files/models/desconocido.gguf"))
    }

    @Test
    fun `los nombres repetidos reciben un sufijo unico`() {
        val taken = setOf("modelo.gguf", "modelo (2).gguf")

        assertEquals("otro.gguf", uniqueFileName(taken, "otro.gguf"))
        assertEquals("modelo (3).gguf", uniqueFileName(taken, "modelo.gguf"))
        assertEquals("sin-extension (2)", uniqueFileName(setOf("sin-extension"), "sin-extension"))
    }

    @Test
    fun `la rama estimada crece con el tamanio y siempre supera el fichero`() {
        val small = estimateMinRamMb(508)
        val big = estimateMinRamMb(2614)

        assertTrue(small >= 508)
        assertTrue(big > small)
        assertEquals(1024, small)
        assertTrue(estimateRecommendedRamMb(508) >= 2 * small)
    }

    @Test
    fun `la etiqueta de parametros se deduce del nombre y cae a GGUF`() {
        assertEquals("2B", paramsLabelFromFileName("Qwen3.5-2B-Q4_K_M.gguf"))
        assertEquals("360M", paramsLabelFromFileName("smollm2-360m-instruct-q4_k_m.gguf"))
        assertEquals("E4B", paramsLabelFromFileName("gemma-4-E4B-it-Q4_K_M.gguf"))
        assertEquals("1B", paramsLabelFromFileName("llama-3.2-1b-instruct-q4_k_m.gguf"))
        assertEquals("GGUF", paramsLabelFromFileName("Phi-4-mini-instruct-Q4_K_M.gguf"))
    }
}
