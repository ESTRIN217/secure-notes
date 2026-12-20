package com.example

import com.example.crash.SalidaDelSistema
import com.example.crash.SalidasDelSistema
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pruebas de la decisión de qué salida del sistema se informa (spec 020).
 *
 * Puras: la parte que habla con `ApplicationExitInfo` es otra, y esta es la que decide.
 */
class SalidasDelSistemaTest {

    private fun salida(
        marcaTiempo: Long,
        motivo: String = "ANR",
        descripcion: String = "Input dispatching timed out",
        traza: String? = "marco del sistema"
    ) = SalidaDelSistema(motivo, marcaTiempo, descripcion, traza)

    @Test
    fun `elige la mas nueva de las que no se han visto`() {
        val elegida = SalidasDelSistema.elegirLaUltima(
            listOf(salida(10), salida(30), salida(20)),
            ultimaVista = 5
        )

        assertEquals(30L, elegida?.marcaTiempo)
    }

    @Test
    fun `una salida ya vista no vuelve a informarse`() {
        assertNull(SalidasDelSistema.elegirLaUltima(listOf(salida(10)), ultimaVista = 10))
    }

    @Test
    fun `sin salidas no hay nada que informar`() {
        assertNull(SalidasDelSistema.elegirLaUltima(emptyList(), ultimaVista = -1))
    }

    @Test
    fun `la traza lleva la descripcion del sistema y lo que guardo`() {
        val traza = SalidasDelSistema.trazaDe(salida(1))

        assertTrue(traza.contains("Input dispatching timed out"), traza)
        assertTrue(traza.contains("marco del sistema"), traza)
    }

    @Test
    fun `sin traza lo dice en vez de dejar un hueco`() {
        val traza = SalidasDelSistema.trazaDe(salida(1, descripcion = "").copy(traza = null))

        assertEquals(SalidasDelSistema.SIN_TRAZA, traza)
    }
}
