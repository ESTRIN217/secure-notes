package com.estrin217.editormarkup

import com.estrin217.editormarkup.syntax.SupportedLanguage
import com.estrin217.editormarkup.ui.NewFileTemplate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NewFileTemplateTest {

    @Test
    fun `every language produces its template`() {
        for (language in SupportedLanguage.entries) {
            val content = NewFileTemplate.initialContent(language)
            if (language == SupportedLanguage.PLAIN_TEXT) {
                assertEquals("", content)
            } else {
                assertFalse(content.isEmpty(), "la plantilla de $language está vacía")
            }
        }
    }

    @Test
    fun `known templates keep their content`() {
        assertTrue(NewFileTemplate.initialContent(SupportedLanguage.KOTLIN).contains("fun main()"))
        assertTrue(NewFileTemplate.initialContent(SupportedLanguage.JSON).contains("\"name\": \"app\""))
    }
}
