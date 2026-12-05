package com.example.data.ai

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.ZoneId

/**
 * El formato de las dos respuestas nuevas (spec 043, RF-310, RF-311, RNF-197, RNF-198):
 * [getDatetimeResult] y [getInfoResult] son puros — reciben el instante, la zona, la versión y la
 * nota como parámetros — y se prueban sin reloj del sistema ni Robolectric.
 *
 * El wire format reproduce a llama.cpp: `{result, timezone}` con ISO local y zona IANA, y
 * `{note, os}` sin cwd ni identificadores.
 */
class ToolFormatTest {

    private val instant = Instant.parse("2026-08-17T12:05:09Z")

    @Test
    fun `get_datetime con desplazamiento positivo y zona IANA`() {
        assertEquals("""{"result":"2026-08-17T14:05:09+02:00","timezone":"Europe/Madrid"}""", getDatetimeResult(instant, ZoneId.of("Europe/Madrid")))
    }

    @Test
    fun `get_datetime con desplazamiento negativo`() {
        assertEquals("""{"result":"2026-08-17T08:05:09-04:00","timezone":"America/New_York"}""", getDatetimeResult(instant, ZoneId.of("America/New_York")))
    }

    @Test
    fun `get_datetime en UTC lleva +00-00 y no Z`() {
        val resultado = getDatetimeResult(instant, ZoneId.of("UTC"))
        assertEquals("""{"result":"2026-08-17T12:05:09+00:00","timezone":"UTC"}""", resultado)
        assertFalse(resultado.contains('Z'))
    }

    @Test
    fun `get_datetime respeta medianoche y cambio de ano`() {
        assertEquals("""{"result":"2026-01-01T00:30:00+01:00","timezone":"Europe/Madrid"}""", getDatetimeResult(Instant.parse("2025-12-31T23:30:00Z"), ZoneId.of("Europe/Madrid")))
    }

    @Test
    fun `get_datetime usa el desplazamiento vigente en la fecha`() {
        val invierno = getDatetimeResult(
            Instant.parse("2026-01-17T12:05:09Z"), ZoneId.of("Europe/Madrid")
        )
        val verano = getDatetimeResult(instant, ZoneId.of("Europe/Madrid"))
        assertEquals("""{"result":"2026-01-17T13:05:09+01:00","timezone":"Europe/Madrid"}""", invierno)
        assertEquals("""{"result":"2026-08-17T14:05:09+02:00","timezone":"Europe/Madrid"}""", verano)
    }

    @Test
    fun `get_info lleva app version os y motores disponibles`() {
        val resultado = getInfoResult(
            appName = "Secure Notes",
            appVersion = "4.1.0",
            osVersion = "14",
            api = 34,
            llamaCppVersion = "b5000",
            ollamaVersion = "0.5.7"
        )
        assertEquals(
            "Secure Notes 4.1.0, Android 14 (API 34), llama.cpp b5000, Ollama 0.5.7",
            resultado
        )
        assertFalse(resultado.contains("cwd"))
        assertFalse(resultado.contains("imei"))
    }

    @Test
    fun `get_info omite las versiones no disponibles`() {
        val resultado = getInfoResult("Secure Notes", "4.1.0", "14", 34)
        assertEquals("Secure Notes 4.1.0, Android 14 (API 34)", resultado)
    }

    @Test
    fun `get_info escapa comillas y contrabarras`() {
        val resultado = getInfoResult("Secure \"Notes\"", "4.1.0", "14", 34, llamaCppVersion = """b5\6""")
        assertEquals(
            "Secure \"Notes\" 4.1.0, Android 14 (API 34), llama.cpp b5\\6",
            resultado
        )
    }
}
