package com.example.data.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

/**
 * La identidad de instancia de [DataBlock] (spec 073a): clave estable de composición y de
 * alturas, fuera de la igualdad por contenido para no cambiar cómo se comparan los bloques.
 *
 * Es **pura** y no toca JSON ni `android`: solo construye bloques y compara.
 */
class DataBlockIdentityTest {

    @Test
    fun `dos construcciones iguales tienen identidades distintas`() {
        val a = DataBlock(type = BlockType.TEXT, content = "hola")
        val b = DataBlock(type = BlockType.TEXT, content = "hola")
        assertNotEquals(a.id, b.id)
        assertEquals(a, b)
    }

    @Test
    fun `copy conserva la identidad y duplicate la renueva`() {
        val block = DataBlock(type = BlockType.TEXT, content = "hola")
        assertEquals(block.id, block.copy(content = "otro").id)
        assertNotEquals(block.id, block.duplicate().id)
        assertEquals(block, block.duplicate())
    }

    @Test
    fun `la igualdad y el hash ignoran la identidad`() {
        val a = DataBlock(type = BlockType.TABLE, meta = mapOf("table" to "x"))
        val b = a.copy(id = DataBlock.nextBlockId())
        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
    }
}
