package com.example

import com.estrin217.tema.AppThemes
import com.example.ui.theme.isDark
import com.example.ui.theme.resolvedIsDark
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * El ajuste de modo y el tema son dos cosas distintas (spec 025, RF-171, D8).
 *
 * Antes de la spec esta decisión estaba copiada en tres Activities y en el servicio de la burbuja flotante, cada una
 * con su propio `when`. Aquí está una vez, y se puede probar sin `Context` porque **recibe** el estado del sistema
 * en vez de preguntarlo.
 */
class DarkModeTest {

    @Test
    fun `encendido es oscuro y apagado es claro, diga lo que diga el sistema`() {
        listOf(false, true).forEach { sistema ->
            assertTrue(DarkModeOption.ON.isDark(sistema), "con el modo encendido tiene que ser oscuro (sistema=$sistema)")
            assertFalse(DarkModeOption.OFF.isDark(sistema), "con el modo apagado tiene que ser claro (sistema=$sistema)")
        }
    }

    @Test
    fun `sistema sigue al sistema`() {
        assertTrue(DarkModeOption.SYSTEM.isDark(systemInDarkTheme = true), "con el sistema en oscuro")
        assertFalse(DarkModeOption.SYSTEM.isDark(systemInDarkTheme = false), "con el sistema en claro")
    }

    @Test
    fun `los tres ajustes se distinguen entre si`() {
        val enClaro = DarkModeOption.entries.map { it.isDark(systemInDarkTheme = false) }
        val enOscuro = DarkModeOption.entries.map { it.isDark(systemInDarkTheme = true) }

        assertTrue(enClaro.count { !it } == 2, "con el sistema en claro, apagado y sistema tienen que coincidir: $enClaro")
        assertTrue(enOscuro.count { it } == 2, "con el sistema en oscuro, encendido y sistema tienen que coincidir: $enOscuro")
    }

    @Test
    fun `un tema fijo manda sobre el ajuste de modo y sobre el sistema`() {
        AppThemes.all.filter { it.isDark != null }.forEach { tema ->
            DarkModeOption.entries.forEach { opcion ->
                listOf(false, true).forEach { sistema ->
                    assertEquals(
                        tema.isDark,
                        tema.resolvedIsDark(opcion, systemInDarkTheme = sistema),
                        "${tema.id} con $opcion y sistema=$sistema debería imponer su propio lado",
                    )
                }
            }
        }
    }

    @Test
    fun `el tema predeterminado sigue al ajuste de modo`() {
        assertTrue(AppThemes.default.followsSystem)
        DarkModeOption.entries.forEach { opcion ->
            listOf(false, true).forEach { sistema ->
                assertEquals(
                    opcion.isDark(sistema),
                    AppThemes.default.resolvedIsDark(opcion, systemInDarkTheme = sistema),
                    "default debe seguir al ajuste de modo con sistema=$sistema",
                )
            }
        }
    }

    @Test
    fun `el tema dinamico sigue al ajuste de modo`() {
        assertTrue(AppThemes.dynamic.followsSystem)
        DarkModeOption.entries.forEach { opcion ->
            listOf(false, true).forEach { sistema ->
                assertEquals(
                    opcion.isDark(sistema),
                    AppThemes.dynamic.resolvedIsDark(opcion, systemInDarkTheme = sistema),
                    "dynamic debe seguir al ajuste de modo con sistema=$sistema",
                )
            }
        }
    }
}
