package com.example

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Invariantes de la spec 026: la lista de notas usa **una sola** regla de selección y el atrás cierra el modo.
 *
 * Son pruebas **puras** que leen el texto de los ficheros, con las dos reglas del proyecto (ver `MEMORY.md`):
 * cada recorrido **quita comentarios antes de buscar** —para que el propio comentario que explica la regla no
 * dé verde— y **se autocomprueba**, para que un recorrido vacío no pase por vacío.
 *
 * Lo que se comprueba aquí es el **cableado**, que es justo lo que las pruebas puras de la decisión
 * (`NoteSelectionTest`) no ven. El gesto real en pantalla no se puede probar sin Robolectric, que no se ejecuta
 * en esta plataforma: va al guion de dispositivo (`plan.md`).
 */
class NoteSelectionInvariantsTest {

    private companion object {
        const val PIEZA_PURA = "src/main/java/com/example/ui/NoteSelection.kt"
        const val PANTALLA = "src/main/java/com/example/ui/MainListScreen.kt"

        /** Piso de cualquier recorrido: si baja de aquí, el recorrido está roto, no el código. */
        const val MINIMO_DE_LINEAS = 12

        private val COMENTARIOS_KOTLIN = Regex("/\\*.*?\\*/|//[^\\n]*", RegexOption.DOT_MATCHES_ALL)
    }

    /** Lee **quitando comentarios**, para que un KDoc que explica por qué algo **no** está no dé verde. */
    private fun leerCodigo(ruta: String, etiqueta: String): String {
        val fichero = File(ruta)
        assertTrue(fichero.exists(), "no existe $etiqueta ($ruta)")
        val texto = fichero.readText()
        assertTrue(texto.lines().size >= MINIMO_DE_LINEAS, "$etiqueta ($ruta) solo tiene ${texto.lines().size} líneas")
        return texto.replace(COMENTARIOS_KOTLIN, "")
    }

    private fun entre(texto: String, inicio: String, fin: String): String {
        val desde = texto.indexOf(inicio)
        assertTrue(desde >= 0, "no está «$inicio» en el recorrido")
        val hasta = texto.indexOf(fin, desde)
        assertTrue(hasta > desde, "no está «$fin» después de «$inicio»")
        return texto.substring(desde, hasta)
    }

    private fun veces(texto: String, patron: String): Int = Regex(patron).findAll(texto).count()

    @Test
    fun `la pieza de seleccion es pura`() {
        val codigo = leerCodigo(PIEZA_PURA, "la pieza de selección")

        assertFalse(codigo.contains("import android"), "la pieza importa android")
        assertFalse(codigo.contains("import androidx"), "la pieza importa androidx")
        assertTrue(codigo.contains("fun isActive(selected: Set<Int>)"), "no está la condición de selección activa")
        assertTrue(codigo.contains("fun toggle(selected: Set<Int>, noteId: Int)"), "no está la alternancia")
    }

    @Test
    fun `la pantalla no reescribe la condicion de seleccion`() {
        val codigo = leerCodigo(PANTALLA, "la pantalla")

        assertFalse(codigo.contains("selectedNoteIds.isNotEmpty()"), "la pantalla vuelve a comprobar si hay selección")
        assertFalse(codigo.contains("selectedNoteIds.isEmpty()"), "la pantalla vuelve a comprobar si no hay selección")
    }

    @Test
    fun `el toque y la pulsacion larga alternan en las dos listas`() {
        val codigo = leerCodigo(PANTALLA, "la pantalla")
        // El recorte va de la primera llamada a NoteCardItem hasta la primera línea que ya no es de las
        // listas, para no incluir las acciones por lotes (que sí limpian la selección al terminar y deben
        // seguir haciéndolo).
        val tarjetas = entre(codigo, "NoteCardItem(", "if (showCreateTagDialog) {")

        // Dos llamadas a NoteCardItem (cuadrícula y lista) × dos gestos = cuatro alternancias.
        assertEquals(4, veces(tarjetas, "NoteSelection\\.toggle\\("), "no se alterna en los cuatro gestos")
        // Solo los dos toques preguntan si hay modo selección.
        assertEquals(2, veces(tarjetas, "NoteSelection\\.isActive\\("), "el toque no pregunta por el modo")
        assertFalse(tarjetas.contains("selectedNoteIds = emptySet()"), "algún gesto de la tarjeta sigue vaciando la selección")
    }

    @Test
    fun `atras cierra el modo antes de navegar`() {
        val codigo = leerCodigo(PANTALLA, "la pantalla")
        val atras = entre(codigo, "BackHandler(", "val sortedNotes")

        assertTrue(atras.contains("enabled = NoteSelection.isActive(selectedNoteIds)"), "el atrás no se habilita con la selección activa")
        assertTrue(atras.contains("if (NoteSelection.isActive(selectedNoteIds))"), "el atrás no pregunta por el modo")

        val limpia = atras.indexOf("selectedNoteIds = emptySet()")
        val navega = atras.indexOf("viewModel.currentSection.value = com.example.data.model.NavigationSection.HOME")
        assertTrue(limpia >= 0, "el atrás no cierra el modo")
        assertTrue(navega > limpia, "el atrás no conserva la navegación")
    }
}
