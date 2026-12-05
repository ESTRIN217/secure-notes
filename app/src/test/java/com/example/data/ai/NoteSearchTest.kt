package com.example.data.ai

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Búsqueda mejorada de notas (spec 051, RF-457). El caso real: el modelo tradujo la consulta a
 * «note of welcome» y la nota de bienvenida no aparecía porque la coincidencia era por subcadena.
 * JUnit 5 puro, sin Robolectric.
 */
class NoteSearchTest {

    private val bienvenida = SearchableNote(
        1,
        "¡Te damos la bienvenida a Secure Notes! 🚀",
        "Este es tu espacio seguro para pensamientos, ideas y notas.",
        lastModified = 100
    )
    private val compras = SearchableNote(
        7, "Compras de diciembre", "pan, leche y café", lastModified = 200
    )
    private val cifrada = SearchableNote(9, "[Encrypted]", "", lastModified = 300)

    @Test
    fun `los tokens pierden acentos, vacias y plural`() {
        assertEquals(listOf("bienvenida"), searchTokens("¡La bienvenida!"))
        assertEquals(listOf("compra", "diciembre"), searchTokens("Compras de DICIEMBRE"))
        assertEquals(emptyList<String>(), searchTokens("de la of the"))
    }

    @Test
    fun `una consulta en espanol encuentra la nota por su titulo`() {
        val hits = rankNotes("busca la nota de bienvenida", listOf(bienvenida, compras, cifrada))
        assertEquals(1, hits.first().id)
        assertTrue(hits.first().score > 0)
    }

    @Test
    fun `los acentos no importan`() {
        val notas = listOf(SearchableNote(2, "Café y leche", "", 0))
        assertEquals(2, rankNotes("cafe", notas).single().id)
    }

    @Test
    fun `el titulo puntua mas que el contenido`() {
        val enTitulo = SearchableNote(3, "Seguridad", "", 0)
        val enContenido = SearchableNote(4, "Otra", "habla de seguridad", 0)
        assertEquals(3, rankNotes("seguridad", listOf(enContenido, enTitulo)).first().id)
    }

    @Test
    fun `una consulta traducida sin coincidencia lista las notas disponibles`() {
        val mensaje = searchNotesMessage("note of welcome", listOf(bienvenida, compras, cifrada))
        assertTrue(mensaje.startsWith("No exact match"))
        assertTrue(mensaje.contains("bienvenida"))
        assertTrue(mensaje.contains("get_note"))
    }

    @Test
    fun `sin notas se dice que no hay notas`() {
        assertEquals("No notes yet.", searchNotesMessage("hola", emptyList()))
    }

    @Test
    fun `se respeta el maximo de resultados`() {
        val notas = (1..10).map { SearchableNote(it, "Nota común $it", "", it.toLong()) }
        assertEquals(2, rankNotes("comun", notas, maxResults = 2).size)
        assertEquals(2, searchNotesMessage("comun", notas, maxResults = 2).lines().size)
    }

    @Test
    fun `el maximo cero no devuelve coincidencias`() {
        assertTrue(rankNotes("bienvenida", listOf(bienvenida), maxResults = 0).isEmpty())
    }
}
