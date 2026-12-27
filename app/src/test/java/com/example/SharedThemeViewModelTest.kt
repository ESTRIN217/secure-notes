package com.example
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
/**
 * Spec 108, RF-5: el tema tiene que salir del mismo `ThemeViewModel` de proceso en todas las pantallas.
 *
 * Si una Activity vuelve a construir el suyo, el cambio de tema en Ajustes deja de llegarle y el bug que
 * arregla esta spec reaparece sin que ninguna prueba de comportamiento lo note en este host.
 */
class SharedThemeViewModelTest {
    private companion object {
        const val RAIZ = "src/main/java/com/example"
        const val PIEZA = "$RAIZ/ui/theme/SharedThemeViewModel.kt"
        const val FACTORIA = "$RAIZ/ui/viewmodel/ViewModelFactories.kt"
        const val CLASE = "$RAIZ/ui/viewmodel/ThemeViewModel.kt"
        val PANTALLAS = listOf(
            "$RAIZ/MainActivity.kt",
            "$RAIZ/SettingsActivity.kt",
            "$RAIZ/ui/settings/SettingsApp.kt",
            "$RAIZ/MarkupEditorActivity.kt",
            "$RAIZ/CrashReportActivity.kt",
        )
        /** Construcción directa del `ViewModel`, sin confundirla con `rememberSharedThemeViewModel()`. */
        val CONSTRUCCION = Regex("(?<![A-Za-z])ThemeViewModel\\(")
        /** Quita comentarios y literales con un recorrido lineal: un KDoc no cuenta como construcción. */
        fun sinComentariosNiTextos(path: String): String {
            val fichero = File(path)
            assertTrue(fichero.exists(), "Falta $path: el inventario del tema compartido está desactualizado")
            val fuente = fichero.readText()
            val salida = StringBuilder(fuente.length)
            var i = 0
            var estado = 0
            while (i < fuente.length) {
                val c = fuente[i]
                when (estado) {
                    0 -> when {
                        fuente.startsWith("//", i) -> { i += 2; estado = 1 }
                        fuente.startsWith("/*", i) -> { i += 2; estado = 2 }
                        c == '"' -> { i++; estado = 3 }
                        else -> { salida.append(c); i++ }
                    }
                    1 -> if (c == '\n') { salida.append(c); i++; estado = 0 } else i++
                    2 -> if (fuente.startsWith("*/", i)) { i += 2; estado = 0 } else {
                        if (c == '\n') salida.append(c)
                        i++
                    }
                    else -> when {
                        c == '\\' -> i += 2
                        c == '"' -> { i++; estado = 0 }
                        c == '\n' -> { salida.append(c); i++; estado = 0 }
                        else -> i++
                    }
                }
            }
            return salida.toString()
        }
    }
    @Test
    fun `la pieza compartida usa el owner del proceso`() {
        val pieza = sinComentariosNiTextos(PIEZA)
        assertTrue(pieza.contains("viewModelStoreOwner = application"), "la pieza compartida debe usar SecureNotesApplication como owner")
        assertTrue(pieza.contains("SecureNotesApplication"), "la pieza compartida debe resolver el owner del proceso")
    }
    @Test
    fun `cada pantalla con tema usa la pieza compartida y no crea un ThemeViewModel local`() {
        PANTALLAS.forEach { ruta ->
            val codigo = sinComentariosNiTextos(ruta)
            assertTrue(
                codigo.contains("rememberSharedThemeViewModel()"),
                "$ruta debe obtener el tema con rememberSharedThemeViewModel()",
            )
            assertFalse(
                CONSTRUCCION.containsMatchIn(codigo),
                "$ruta no puede construir un ThemeViewModel propio",
            )
        }
    }
    @Test
    fun `solo la factoria construye el ThemeViewModel`() {
        val construcciones = File(RAIZ).walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.path != FACTORIA && it.path != CLASE }
            .filter { CONSTRUCCION.containsMatchIn(sinComentariosNiTextos(it.path)) }
            .map { it.path }
            .toList()
        assertTrue(construcciones.isEmpty(), "solo ViewModelFactories.kt puede construir ThemeViewModel: $construcciones")
    }
}
