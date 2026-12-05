package com.example.ui.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Enmienda a la spec 049: pila de navegación de ajustes. JVM puro. */
class SettingsBackStackTest {

    @Test
    fun `apila el destino actual`() {
        assertEquals(listOf("update"), pushBackStack(emptyList(), "update"))
        assertEquals(listOf("update", "update_detail"), pushBackStack(listOf("update"), "update_detail"))
    }

    @Test
    fun `no apila dos veces seguidas el mismo destino`() {
        assertEquals(listOf("update"), pushBackStack(listOf("update"), "update"))
    }

    @Test
    fun `desapila y devuelve el anterior`() {
        val (rest, previous) = popBackStack(listOf("update", "update_detail"))

        assertEquals(listOf("update"), rest)
        assertEquals("update_detail", previous)
    }

    @Test
    fun `una pila vacia no tiene anterior`() {
        val (rest, previous) = popBackStack(emptyList())

        assertEquals(emptyList<String>(), rest)
        assertNull(previous)
    }
}
