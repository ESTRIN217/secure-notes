package com.example.ui.editor

import com.example.data.model.BlockType
import com.example.data.model.TextSegment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Spec 078. Las decisiones de los atajos Markdown son puras: aquí se prueban el texto y el
 * cursor resultantes, sin Robolectric (que no corre en este host).
 */
class MarkdownShortcutsTest {

    private fun segments(text: String) = listOf(TextSegment(text = text))

    private fun shortcut(
        text: String,
        inserted: IntRange,
        cursor: Int = text.length,
        blockType: BlockType = BlockType.TEXT,
        canConvertBlock: Boolean = true
    ): MarkdownShortcut = markdownShortcutAfterEdit(
        segments = segments(text),
        cursor = cursor,
        inserted = inserted,
        blockType = blockType,
        canConvertBlock = canConvertBlock
    )

    /** Se acaba de teclear [typed] al final de [text] (marcas inline). */
    private fun typedAtEnd(
        text: String,
        typed: String,
        blockType: BlockType = BlockType.TEXT,
        canConvertBlock: Boolean = true
    ) = shortcut(text, (text.length - typed.length) until text.length, blockType = blockType, canConvertBlock = canConvertBlock)

    /** Se acaba de teclear [marker] al inicio de [text] (marcas de bloque). */
    private fun typedAtStart(
        text: String,
        marker: String,
        blockType: BlockType = BlockType.TEXT,
        canConvertBlock: Boolean = true
    ) = shortcut(text, 0 until marker.length, cursor = marker.length, blockType = blockType, canConvertBlock = canConvertBlock)

    private fun inlineText(shortcut: MarkdownShortcut): String =
        (shortcut as MarkdownShortcut.Inline).segments.joinToString("") { it.text }

    // ── Bloque ─────────────────────────────────────────────────────────────

    @Test
    fun `el espacio tras la almohadilla convierte el bloque en titulo`() {
        val shortcut = typedAtStart("# ", "# ") as MarkdownShortcut.Block

        assertEquals(BlockType.HEADING1, shortcut.type)
        assertEquals(0, shortcut.cursor)
        assertTrue(shortcut.segments.isEmpty())
    }

    @Test
    fun `conserva lo ya escrito y desplaza el cursor`() {
        val shortcut = typedAtStart("# hola", "# ") as MarkdownShortcut.Block

        assertEquals(BlockType.HEADING1, shortcut.type)
        assertEquals("hola", shortcut.segments.joinToString("") { it.text })
        assertEquals(0, shortcut.cursor)
    }

    @Test
    fun `con el cursor al final el contenido queda antes`() {
        val shortcut = shortcut("# hola", 0 until 2, cursor = 6) as MarkdownShortcut.Block

        assertEquals("hola", shortcut.segments.joinToString("") { it.text })
        assertEquals(4, shortcut.cursor)
    }

    @Test
    fun `los niveles de titulo van de h1 a h4`() {
        assertEquals(BlockType.HEADING2, (typedAtStart("## ", "## ") as MarkdownShortcut.Block).type)
        assertEquals(BlockType.HEADING3, (typedAtStart("### ", "### ") as MarkdownShortcut.Block).type)
        assertEquals(BlockType.HEADING4, (typedAtStart("#### ", "#### ") as MarkdownShortcut.Block).type)
    }

    @Test
    fun `h5 y h6 no tienen tipo de bloque y quedan literales`() {
        assertEquals(MarkdownShortcut.None, typedAtStart("##### ", "##### "))
        assertEquals(MarkdownShortcut.None, typedAtStart("###### ", "###### "))
    }

    @Test
    fun `sin espacio no hay titulo`() {
        assertEquals(MarkdownShortcut.None, shortcut("#palabra", 0 until 8))
    }

    @Test
    fun `un espacio tecleado antes no dispara la marca`() {
        // El espacio de "# " ya estaba; ahora se escribe detrás.
        assertEquals(MarkdownShortcut.None, shortcut("# hola", 4 until 6, cursor = 6))
    }

    @Test
    fun `vineta, numerada y cita`() {
        assertEquals(BlockType.BULLET_LIST, (typedAtStart("- hola", "- ") as MarkdownShortcut.Block).type)
        assertEquals(BlockType.BULLET_LIST, (typedAtStart("* hola", "* ") as MarkdownShortcut.Block).type)
        assertEquals(BlockType.BULLET_LIST, (typedAtStart("+ hola", "+ ") as MarkdownShortcut.Block).type)
        assertEquals(BlockType.NUMBERED_LIST, (typedAtStart("1. uno", "1. ") as MarkdownShortcut.Block).type)
        assertEquals(BlockType.QUOTE, (typedAtStart("> cita", "> ") as MarkdownShortcut.Block).type)
    }

    @Test
    fun `solo el 1 crea lista numerada`() {
        assertEquals(MarkdownShortcut.None, shortcut("2. dos", 0 until 3))
    }

    @Test
    fun `una vineta con corchetes se convierte en tarea`() {
        val unchecked = shortcut("[ ] comprar", 0 until 4, cursor = 4, blockType = BlockType.BULLET_LIST)
            as MarkdownShortcut.Block
        assertEquals(BlockType.CHECKLIST_ITEM, unchecked.type)
        assertEquals("comprar", unchecked.segments.joinToString("") { it.text })
        assertTrue(unchecked.meta.isEmpty())

        val checked = shortcut("[x] hecho", 0 until 4, cursor = 4, blockType = BlockType.BULLET_LIST)
            as MarkdownShortcut.Block
        assertEquals(BlockType.CHECKLIST_ITEM, checked.type)
        assertEquals("true", checked.meta["checked"])
    }

    @Test
    fun `los corchetes fuera de una vineta no son tarea`() {
        assertEquals(MarkdownShortcut.None, shortcut("[ ] hola", 0 until 4, cursor = 4))
    }

    @Test
    fun `un pegado de la marca completa convierte en cadena`() {
        val shortcut = shortcut("- [ ] hola", 0 until 10) as MarkdownShortcut.Block

        assertEquals(BlockType.CHECKLIST_ITEM, shortcut.type)
        assertEquals("hola", shortcut.segments.joinToString("") { it.text })
        assertEquals(4, shortcut.cursor)
    }

    @Test
    fun `sin destino de bloque no convierte`() {
        assertEquals(MarkdownShortcut.None, typedAtStart("# ", "# ", canConvertBlock = false))
    }

    @Test
    fun `un bloque no convertible no cambia de tipo`() {
        assertEquals(MarkdownShortcut.None, typedAtStart("# ", "# ", blockType = BlockType.CALLOUT))
    }

    // ── Inline ────────────────────────────────────────────────────────────

    @Test
    fun `negrita con dos asteriscos y con dos guiones bajos`() {
        val bold = typedAtEnd("**hola**", "**hola**") as MarkdownShortcut.Inline
        assertEquals("hola", inlineText(bold))
        assertTrue(bold.segments.all { it.bold })
        assertEquals(4, bold.cursor)

        val underscored = typedAtEnd("__hola__", "__hola__") as MarkdownShortcut.Inline
        assertEquals("hola", inlineText(underscored))
        assertTrue(underscored.segments.all { it.bold })
    }

    @Test
    fun `cursiva con un asterisco y con un guion bajo`() {
        val italic = typedAtEnd("*hola*", "*hola*") as MarkdownShortcut.Inline
        assertEquals("hola", inlineText(italic))
        assertTrue(italic.segments.all { it.italic })

        val underscored = typedAtEnd("_hola_", "_hola_") as MarkdownShortcut.Inline
        assertEquals("hola", inlineText(underscored))
        assertTrue(underscored.segments.all { it.italic })
    }

    @Test
    fun `tachado y codigo`() {
        val strike = typedAtEnd("~~hola~~", "~~hola~~") as MarkdownShortcut.Inline
        assertEquals("hola", inlineText(strike))
        assertTrue(strike.segments.all { it.strikethrough })

        val code = typedAtEnd("`hola`", "`hola`") as MarkdownShortcut.Inline
        assertEquals("hola", inlineText(code))
        assertTrue(code.segments.all { it.code })

        val double = typedAtEnd("``a``", "``a``") as MarkdownShortcut.Inline
        assertEquals("a", inlineText(double))
        assertTrue(double.segments.all { it.code })
    }

    @Test
    fun `el enlace conserva el texto y el destino`() {
        val link = typedAtEnd("[hola](https://x.dev)", "[hola](https://x.dev)") as MarkdownShortcut.Inline

        assertEquals("hola", inlineText(link))
        assertEquals("https://x.dev", link.segments.single().linkUrl)
        assertEquals(4, link.cursor)
    }

    @Test
    fun `solo convierte el tramo recien completado`() {
        val shortcut = typedAtEnd("hola **mundo**", "**mundo**") as MarkdownShortcut.Inline

        assertEquals("hola mundo", inlineText(shortcut))
        assertTrue(shortcut.segments.last().bold)
        assertTrue(!shortcut.segments.first().bold)
    }

    @Test
    fun `la apertura puede ser anterior al rango insertado`() {
        // Solo se teclea el segundo asterisco del cierre.
        val shortcut = shortcut("hola **mundo** fin", 13 until 14, cursor = 14) as MarkdownShortcut.Inline

        assertEquals("hola mundo fin", inlineText(shortcut))
        assertTrue(shortcut.segments.single { it.text == "mundo" }.bold)
    }

    @Test
    fun `una marca vieja ya completa no se convierte al seguir escribiendo`() {
        assertEquals(MarkdownShortcut.None, shortcut("**viejo** fin", 9 until 10, cursor = 10))
    }

    @Test
    fun `el espacio de la marca puede ser el unico caracter insertado`() {
        val shortcut = shortcut("# hola", 1 until 2, cursor = 2) as MarkdownShortcut.Block

        assertEquals(BlockType.HEADING1, shortcut.type)
        assertEquals(0, shortcut.cursor)
    }

    @Test
    fun `sin cerrar no convierte`() {
        assertEquals(MarkdownShortcut.None, typedAtEnd("**hola", "**hola"))
        assertEquals(MarkdownShortcut.None, typedAtEnd("hola*", "*"))
    }

    @Test
    fun `la multiplicacion no es cursiva`() {
        assertEquals(MarkdownShortcut.None, typedAtEnd("2 * 3 * 4", "* 4"))
    }

    @Test
    fun `el enfasis pegado a letras no aplica`() {
        assertEquals(MarkdownShortcut.None, typedAtEnd("a*b*c", "*c"))
    }

    @Test
    fun `el enfasis entre espacios si aplica`() {
        val shortcut = typedAtEnd("a *b* c", "* c") as MarkdownShortcut.Inline

        assertEquals("a b c", inlineText(shortcut))
        assertTrue(shortcut.segments.single { it.text == "b" }.italic)
    }

    @Test
    fun `una marca escapada no convierte`() {
        assertEquals(MarkdownShortcut.None, typedAtEnd("\\*hola\\*", "\\*hola\\*"))
        assertEquals(MarkdownShortcut.None, typedAtEnd("\\**hola**", "\\**hola**"))
    }

    @Test
    fun `anidado convierte el exterior y luego el interior`() {
        val shortcut = typedAtEnd("**a *b* c**", "**a *b* c**") as MarkdownShortcut.Inline

        assertEquals("a b c", inlineText(shortcut))
        val b = shortcut.segments.single { it.text == "b" }
        assertTrue(b.bold && b.italic)
        assertTrue(shortcut.segments.all { it.bold })
    }

    @Test
    fun `borrar no convierte`() {
        val shortcut = shortcut("**hola*", IntRange.EMPTY, cursor = 7)

        assertEquals(MarkdownShortcut.None, shortcut)
    }

    @Test
    fun `sin caracteres disparadores se descarta`() {
        assertEquals(MarkdownShortcut.None, typedAtEnd("hola", "a"))
    }
}
