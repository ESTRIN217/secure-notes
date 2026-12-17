package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import com.example.data.model.TextSegment
import com.example.testing.JUnit4RuleExtension
import com.example.ui.EditableChecklistBlock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.robolectric.annotation.Config
import org.robolectric.junit.jupiter.RobolectricExtension

/**
 * La lista de tareas edita su texto con el campo compartido: la selección tiene que llegar a la
 * barra de herramientas para que el formato se aplique al rango (antes se descartaba).
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class ChecklistRichTextSelectionTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    @Test
    fun `checklist reports the selection to the toolbar`() {
        val ranges = mutableListOf<IntRange>()
        composeTestRule.rule.setContent {
            MaterialTheme {
                EditableChecklistBlock(
                    segments = listOf(TextSegment("comprar leche")),
                    isChecked = false,
                    globalIndex = 0,
                    onChange = {},
                    onToggle = {},
                    onSelectionChange = { ranges += it }
                )
            }
        }

        val campo = composeTestRule.rule.onNode(hasSetTextAction())
        campo.requestFocus()
        campo.performTextInputSelection(TextRange(0, 7))
        composeTestRule.rule.waitForIdle()

        assertEquals(0..7, ranges.lastOrNull(), "la tarea no informó la selección: $ranges")
    }
}
