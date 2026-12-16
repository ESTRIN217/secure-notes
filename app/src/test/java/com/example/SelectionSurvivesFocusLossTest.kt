package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import com.example.data.model.TextSegment
import com.example.testing.JUnit4RuleExtension
import com.example.ui.EditableTextBlock
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.robolectric.annotation.Config
import org.robolectric.junit.jupiter.RobolectricExtension

/**
 * Spec 063. La API de estado del campo colapsa la selección al perder el foco
 * (`collapseSelectionToMax`). La barra de la topbar en tablet/PC se lleva el foco al pulsarse:
 * el rango tiene que sobrevivir para que `applyTag` pueda aplicarlo.
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class SelectionSurvivesFocusLossTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    @Test
    fun `selection survives focus loss`() {
        val ranges = mutableListOf<IntRange>()
        composeTestRule.rule.setContent {
            val focusManager = LocalFocusManager.current
            MaterialTheme {
                Column {
                    EditableTextBlock(
                        segments = listOf(TextSegment("hola mundo")),
                        onChange = {},
                        onSelectionChange = { ranges += it }
                    )
                    Button(onClick = { focusManager.clearFocus() }) {
                        Text("barra")
                    }
                }
            }
        }

        val campo = composeTestRule.rule.onNode(hasSetTextAction())
        campo.requestFocus()
        campo.performTextInputSelection(TextRange(0, 4))
        composeTestRule.rule.waitForIdle()

        composeTestRule.rule.onNodeWithText("barra").performClick()
        composeTestRule.rule.waitForIdle()

        assertEquals(0..4, ranges.lastOrNull(), "el colapso al perder el foco llegó a la barra: $ranges")
    }
}
