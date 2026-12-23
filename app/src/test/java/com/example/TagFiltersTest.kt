package com.example

import com.example.data.model.MeetingTags
import com.example.data.model.Note
import com.example.data.model.Tag
import com.example.data.model.visibleTagFilters
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Fila de filtros de la lista principal: las etiquetas de la app solo mientras se usan. JVM puro. */
class TagFiltersTest {

    private fun note(vararg tags: String) = Note(
        title = "n",
        content = "c",
        tagsJson = tags.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
    )

    private val trabajo = Tag("Trabajo", "#42A5F5")

    @Test
    fun `la etiqueta de reunion se anade cuando una nota la lleva y falta en la tabla`() {
        val visible = visibleTagFilters(listOf(trabajo), listOf(note(MeetingTags.MEETING)))

        assertEquals(listOf("Trabajo", "Reunión"), visible.map { it.name })
    }

    @Test
    fun `la etiqueta de formato se oculta cuando ninguna nota la lleva`() {
        val formato = Tag(MeetingTags.FORMAT, "#AB47BC")

        val visible = visibleTagFilters(listOf(trabajo, formato), listOf(note("Trabajo")))

        assertEquals(listOf("Trabajo"), visible.map { it.name })
    }

    @Test
    fun `si la etiqueta ya existe conserva su color`() {
        val reunion = Tag(MeetingTags.MEETING, "#123456")

        val visible = visibleTagFilters(listOf(reunion), listOf(note(MeetingTags.MEETING)))

        assertEquals("#123456", visible.single().colorHex)
    }

    @Test
    fun `sin notas de reunion ni formato no se anade nada`() {
        assertEquals(listOf(trabajo), visibleTagFilters(listOf(trabajo), listOf(note())))
    }

    @Test
    fun `las etiquetas normales no cambian`() {
        val personal = Tag("Personal", "#66BB6A")

        val visible = visibleTagFilters(listOf(trabajo, personal), listOf(note("Trabajo")))

        assertEquals(listOf("Trabajo", "Personal"), visible.map { it.name })
    }
}
