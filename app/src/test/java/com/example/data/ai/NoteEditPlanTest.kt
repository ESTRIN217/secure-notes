package com.example.data.ai

import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Contenido resultante de una edición del agente (spec 055, RF-541/RF-542, RNF-282).
 * JUnit puro: la decisión vive en un fichero sin `android`.
 */
class NoteEditPlanTest {

    private val actual = DataBlock.serialize(
        listOf(
            DataBlock(type = BlockType.TEXT, richTextJson = "[]"),
            DataBlock(type = BlockType.IMAGE, content = "imagen.png")
        )
    )

    private fun bloques(json: String): List<DataBlock> = DataBlock.deserialize(json) ?: emptyList()

    @Test
    fun `reemplazar descarta los bloques anteriores y convierte el markdown`() {
        val lista = bloques(editedNoteContent(actual, "Nuevo texto", append = false))
        assertTrue(lista.none { it.type == BlockType.IMAGE })
        assertEquals(BlockType.TEXT, lista.first().type)
    }

    @Test
    fun `anadir conserva los bloques existentes y suma al final`() {
        val lista = bloques(editedNoteContent(actual, "Añadido", append = true))
        assertTrue(lista.any { it.type == BlockType.IMAGE && it.content == "imagen.png" })
        assertTrue(lista.size > 2)
        assertEquals(BlockType.TEXT, lista.first().type)
    }

    @Test
    fun `anadir sobre contenido legacy lo migra sin perder lo representable`() {
        val lista = bloques(editedNoteContent("<b>viejo</b>", "nuevo", append = true))
        assertTrue(lista.size >= 2)
        assertEquals(BlockType.TEXT, lista.first().type)
    }

    @Test
    fun `anadir markdown vacio no cambia los bloques`() {
        assertEquals(bloques(actual), bloques(editedNoteContent(actual, "", append = true)))
    }

    @Test
    fun `reemplazar con markdown vacio deja la nota sin bloques`() {
        assertTrue(bloques(editedNoteContent(actual, "", append = false)).isEmpty())
    }

    @Test
    fun `un titulo vacio no borra el titulo`() {
        val cambio = proposedNoteEdit("Compras", actual, "", null, append = false)
        assertEquals(null, cambio)
    }

    @Test
    fun `sin cambios efectivos no hay propuesta`() {
        assertEquals(null, proposedNoteEdit("Compras", actual, null, "   ", append = true))
    }

    @Test
    fun `titulo y contenido pueden cambiar a la vez`() {
        val cambio = proposedNoteEdit("Compras", actual, "Mercado", "Nuevo", append = false)
        assertEquals("Mercado", cambio?.first)
        assertTrue(bloques(cambio?.second.orEmpty()).none { it.type == BlockType.IMAGE })
    }

    @Test
    fun `append se propaga a la conversion`() {
        val cambio = proposedNoteEdit("Compras", actual, null, "Añadido", append = true)
        assertTrue(bloques(cambio?.second.orEmpty()).any { it.type == BlockType.IMAGE })
    }
}
