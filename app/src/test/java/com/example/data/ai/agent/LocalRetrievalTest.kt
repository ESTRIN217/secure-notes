package com.example.data.ai.agent

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Recuperación local sobre notas (spec 051, RF-441, RF-442, RNF-247, RNF-248). TF-IDF propio,
 * determinista y sin persistencia: ni un fichero ni una dependencia nueva. JUnit 5 puro.
 */
class LocalRetrievalTest {

    private fun documentos(vararg pares: Pair<String, String>) =
        pares.map { (id, texto) -> RetrievalDocument(id, texto) }

    @Test
    fun `tokeniza sin stopwords ni mayusculas`() {
        assertEquals(
            listOf("compras", "hoy", "2026"),
            tokenize("Las Compras de hoy, 2026")
        )
    }

    @Test
    fun `ordena por similitud`() {
        val indice = buildTfidfIndex(
            documentos("1" to "compras del mercado", "2" to "recetas de cocina")
        )
        val resultados = query(indice, "compras")
        assertEquals("1", resultados.first().documentId)
        assertEquals(1, resultados.size)
    }

    @Test
    fun `como maximo tres fragmentos con identificador`() {
        val indice = buildTfidfIndex(
            documentos("1" to "nota", "2" to "nota", "3" to "nota", "4" to "nota", "5" to "nota")
        )
        val resultados = query(indice, "nota")
        assertEquals(3, resultados.size)
        assertEquals(listOf("1", "2", "3"), resultados.map { it.documentId })
        assertTrue(resultados.all { it.text == "nota" })
    }

    @Test
    fun `es determinista`() {
        val documentos = documentos("1" to "compras y recetas", "2" to "viaje a la playa")
        assertEquals(query(buildTfidfIndex(documentos), "compras"), query(buildTfidfIndex(documentos), "compras"))
    }

    @Test
    fun `sin coincidencias no devuelve fragmentos`() {
        val indice = buildTfidfIndex(documentos("1" to "recetas de cocina"))
        assertTrue(query(indice, "inexistente").isEmpty())
    }

    @Test
    fun `un indice vacio no devuelve fragmentos`() {
        assertTrue(query(buildTfidfIndex(emptyList()), "compras").isEmpty())
    }

    @Test
    fun `el fragmento se centra en el termino buscado`() {
        val texto = "texto sin importancia ".repeat(8) + "compras importantísimas"
        val indice = buildTfidfIndex(documentos("7" to texto))
        val fragmento = query(indice, "compras", maxChunkChars = 30).single().text
        assertTrue(fragmento.contains("compras"))
        assertTrue(fragmento.length <= 30)
    }

    @Test
    fun `un tope de resultados cero no consulta`() {
        val indice = buildTfidfIndex(documentos("1" to "compras"))
        assertTrue(query(indice, "compras", maxResults = 0).isEmpty())
    }
}
