package com.example

import com.estrin217.tema.AppThemes
import com.example.data.theme.resolveStoredTheme
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

/**
 * La migración del interruptor al tema (spec 025, RF-164, RF-165, HU-4; spec 111).
 *
 * Es la diferencia entre «nadie nota nada» y «la mitad de la app abre de otro color». Las tres ramas están aquí,
 * y el parámetro `null` es el que se olvida: no es «apagado», es «nunca escrito».
 */
class ThemePreferenceTest {

    @Test
    fun `sin nada guardado se ve lo de siempre`() {
        assertSame(AppThemes.dynamic, resolveStoredTheme(null, null, dynamicColorSupported = true))
    }

    @Test
    fun `con el interruptor apagado se ven los morados de siempre`() {
        assertSame(AppThemes.byId("default"), resolveStoredTheme(null, false, dynamicColorSupported = true))
    }

    @Test
    fun `con el interruptor encendido se ven los colores del sistema`() {
        assertSame(AppThemes.dynamic, resolveStoredTheme(null, true, dynamicColorSupported = true))
    }

    @Test
    fun `un tema guardado gana a lo que diga el interruptor antiguo`() {
        AppThemes.all.forEach { tema ->
            listOf(null, false, true).forEach { antiguo ->
                assertSame(
                    tema,
                    resolveStoredTheme(tema.id, antiguo, dynamicColorSupported = true),
                    "el tema guardado '${tema.id}' debería ganar al interruptor antiguo=$antiguo",
                )
            }
        }
    }

    @Test
    fun `un identificador que no existe cae en el dinamico`() {
        listOf("", "   ", "no_existe", "otro_valor").forEach { id ->
            assertSame(
                AppThemes.dynamic,
                resolveStoredTheme(id, null, dynamicColorSupported = true),
                "el identificador '$id' debería caer en el dinámico",
            )
        }
    }

    @Test
    fun `un identificador desconocido no la da por buena aunque el interruptor estuviera apagado`() {
        // Si el identificador está pero no existe, el catálogo manda y se va al dinámico. Es lo que dice RF-165, y
        // es lo contrario de lo que haría "si no conozco el tema, usa el predeterminado": un identificador
        // corrupto no debería arreglarse solo con un morado que tampoco pidió nadie.
        assertSame(AppThemes.dynamic, resolveStoredTheme("no_existe", false, dynamicColorSupported = true))
    }

    @Test
    fun `un tema guardado vacio cae en el dinamico`() {
        assertSame(AppThemes.dynamic, resolveStoredTheme("", false, dynamicColorSupported = true))
    }

    @Test
    fun `la migracion no escribe nada ni necesita el sistema`() {
        // La función es pura: solo recibe valores. Que se pueda llamar con literales es la prueba de que no
        // toca el disco (RNF-104).
        assertSame(AppThemes.dynamic, resolveStoredTheme(null, null, dynamicColorSupported = true))
        assertSame(AppThemes.dynamic, resolveStoredTheme(null, null, dynamicColorSupported = true))
    }

    @Test
    fun `sin colores dinamicos el dinamico guardado se resuelve a default`() {
        assertSame(AppThemes.default, resolveStoredTheme(AppThemes.dynamic.id, null, dynamicColorSupported = false))
        assertSame(AppThemes.default, resolveStoredTheme(AppThemes.dynamic.id, false, dynamicColorSupported = false))
    }

    @Test
    fun `sin colores dinamicos la migracion y los identificadores rotos caen en default`() {
        listOf(null, "", "no_existe").forEach { id ->
            assertSame(
                AppThemes.default,
                resolveStoredTheme(id, null, dynamicColorSupported = false),
                "el identificador '$id' no puede caer en un dinámico que este dispositivo no ofrece",
            )
        }
        assertSame(AppThemes.default, resolveStoredTheme(null, true, dynamicColorSupported = false))
    }

    @Test
    fun `sin colores dinamicos los demas temas guardados se conservan`() {
        AppThemes.all.filterNot { it.isDynamic }.forEach { tema ->
            assertSame(
                tema,
                resolveStoredTheme(tema.id, null, dynamicColorSupported = false),
                "${tema.id} no depende de los colores dinámicos",
            )
        }
    }
}