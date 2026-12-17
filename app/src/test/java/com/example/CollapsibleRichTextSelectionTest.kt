package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.TextSegment
import com.example.testing.JUnit4RuleExtension
import com.example.ui.EditableCollapsibleBlock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.robolectric.annotation.Config
import org.robolectric.junit.jupiter.RobolectricExtension

/**
 * Spec 064. El contenido del desplegable se edita con el campo compartido: la selección tiene que
 * llegar a la barra para que el formato se aplique al rango (antes se editaba como markup).
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class CollapsibleRichTextSelectionTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    @Test
    fun `collapsible content reports the selection`() {
        val ranges = mutableListOf<IntRange>()
        composeTestRule.rule.setContent {
            MaterialTheme {
                EditableCollapsibleBlock(
                    summary = "resumen",
                    content = listOf(TextSegment("hola mundo")),
                    onChange = { _, _ -> },
                    onSelectionChange = { ranges += it }
                )
            }
        }

        val expandir = ApplicationProvider.getApplicationContext<Context>().getString(R.string.cd_expand)
        composeTestRule.rule.onNodeWithContentDescription(expandir).performClick()
        composeTestRule.rule.waitForIdle()

        val campo = composeTestRule.rule.onAllNodes(hasSetTextAction())[1]
        campo.requestFocus()
        campo.performTextInputSelection(TextRange(0, 4))
        composeTestRule.rule.waitForIdle()

        assertEquals(0..4, ranges.lastOrNull(), "el contenido del desplegable no informó la selección: $ranges")
    }
}
