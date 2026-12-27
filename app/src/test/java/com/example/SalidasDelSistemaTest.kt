package com.example

import com.example.crash.SalidaDelSistema
import com.example.crash.SalidasDelSistema
import com.example.crash.TipoDeSalida
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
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

    @Test
    fun `una traza de texto normal no se toca`() {
        val texto = "\"main\" prio=5 tid=1 Native\n  #00 pc 1234 libc.so"

        assertEquals(texto, SalidasDelSistema.textoImprimible(texto))
    }

    @Test
    fun `el ruido binario se vuelve un espacio y lo legible se queda`() {
        val tombstone = "SIGABRT\u0000\u0001\u007fterminating due to uncaught exception\uFFFD\u0002 #00 pc 1234 libc.so"

        val limpio = SalidasDelSistema.textoImprimible(tombstone)

        assertTrue(limpio.contains("SIGABRT"), limpio)
        assertTrue(limpio.contains("terminating due to uncaught exception"), limpio)
        assertTrue(limpio.contains("#00 pc 1234 libc.so"), limpio)
        assertTrue(limpio.none { it.isISOControl() && it != '\n' && it != '\t' }, limpio)
    }

    @Test
    fun `una racha de ruido no deja cien espacios`() {
        assertEquals("a b", SalidasDelSistema.textoImprimible("a\u0000\u0001\u0002b"))
    }

    // ── Qué cierres se informan ───────────────────────────────────────────────────────────

    @Test
    fun `una muerte por falta de memoria no se informa`() {
        assertNull(SalidasDelSistema.motivoInformable(TipoDeSalida.LOW_MEMORY))
    }

    @Test
    fun `una senal SIGKILL no se informa`() {
        assertNull(SalidasDelSistema.motivoInformable(TipoDeSalida.SIGNALED, SalidasDelSistema.SENAL_SIGKILL))
    }

    @Test
    fun `una senal que no es SIGKILL se informa con su numero`() {
        assertEquals("Killed by signal (11)", SalidasDelSistema.motivoInformable(TipoDeSalida.SIGNALED, 11))
    }

    @Test
    fun `un crash de app, uno nativo y un ANR si se informan`() {
        assertNotNull(SalidasDelSistema.motivoInformable(TipoDeSalida.CRASH))
        assertNotNull(SalidasDelSistema.motivoInformable(TipoDeSalida.CRASH_NATIVE))
        assertNotNull(SalidasDelSistema.motivoInformable(TipoDeSalida.ANR))
    }

    @Test
    fun `el uso excesivo, la dependencia muerta y lo desconocido no se informan`() {
        listOf(
            TipoDeSalida.EXCESSIVE_RESOURCE_USAGE,
            TipoDeSalida.DEPENDENCY_DIED,
            TipoDeSalida.OTHER
        ).forEach { tipo -> assertNull(SalidasDelSistema.motivoInformable(tipo), tipo.name) }
    }

    // ── No pisar el informe del manejador (spec 103) ─────────────────────────────────────

    @Test
    fun `conserva el informe del manejador si es del mismo crash de app`() {
        val motivo = SalidasDelSistema.MOTIVO_CRASH_APP

        assertTrue(SalidasDelSistema.conservarInformeDelManejador(motivo, 1_000_000L, 1_000_000L))
        assertTrue(SalidasDelSistema.conservarInformeDelManejador(motivo, 1_000_000L, 1_005_000L))
        assertTrue(
            SalidasDelSistema.conservarInformeDelManejador(
                motivo,
                1_000_000L,
                1_000_000L + SalidasDelSistema.TOLERANCIA_MISMO_FALLO_MS
            )
        )
    }

    @Test
    fun `no conserva si el informe pendiente es de un fallo anterior`() {
        val motivo = SalidasDelSistema.MOTIVO_CRASH_APP
        val salida = 1_000_000L + SalidasDelSistema.TOLERANCIA_MISMO_FALLO_MS + 1L

        assertFalse(SalidasDelSistema.conservarInformeDelManejador(motivo, 1_000_000L, salida))
    }

    @Test
    fun `no conserva si no hay informe del manejador`() {
        assertFalse(
            SalidasDelSistema.conservarInformeDelManejador(
                SalidasDelSistema.MOTIVO_CRASH_APP,
                null,
                1_000_000L
            )
        )
    }

    @Test
    fun `no conserva un informe del manejador para ANR ni crash nativo`() {
        assertFalse(SalidasDelSistema.conservarInformeDelManejador("ANR", 1_000_000L, 1_000_000L))
        assertFalse(SalidasDelSistema.conservarInformeDelManejador("Native crash", 1_000_000L, 1_000_000L))
    }

    @Test
    fun `un crash de app sin traza explica que el manejador no dejo informe`() {
        val traza = SalidasDelSistema.trazaDe(
            salida(1, motivo = SalidasDelSistema.MOTIVO_CRASH_APP, descripcion = "", traza = null)
        )

        assertEquals(SalidasDelSistema.SIN_TRAZA_CRASH_APP, traza)
        assertTrue(traza.contains("uncaught-exception handler"), traza)
    }
}
