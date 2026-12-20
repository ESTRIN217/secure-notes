package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import com.example.data.model.TableData
import com.example.testing.JUnit4RuleExtension
import com.example.ui.EditableTableBlock
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.robolectric.annotation.Config
import org.robolectric.junit.jupiter.RobolectricExtension

/**
 * Navegación entre celdas de la tabla con las flechas (spec 074a).
 *
 * Reproduce el camino completo: `cellMoveFor` → `tableMove` → `focusCell` → petición de foco
 * del campo destino. Sirve para distinguir un fallo del código de uno de entrega de teclas en
 * el dispositivo.
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class TableCellNavigationTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    private fun setTable() {
        composeTestRule.rule.setContent {
            MaterialTheme {
                EditableTableBlock(
                    tableData = TableData(
                        rows = listOf(
                            listOf("uno", "dos"),
                            listOf("tres", "cuatro")
                        )
                    ),
                    onChange = {}
                )
            }
        }
    }

    private fun celda(texto: String) =
        composeTestRule.rule.onNode(hasSetTextAction() and hasText(texto))

    @Test
    fun `la flecha derecha pasa a la celda siguiente al final del texto`() {
        setTable()
        val primera = celda("uno")
        primera.requestFocus()
        primera.performTextInputSelection(TextRange(3))
        composeTestRule.rule.waitForIdle()

        primera.performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.rule.waitForIdle()

        celda("dos").assertIsFocused()
    }

    @Test
    fun `la flecha izquierda vuelve a la celda anterior al principio del texto`() {
        setTable()
        val segunda = celda("dos")
        segunda.requestFocus()
        segunda.performTextInputSelection(TextRange(0))
        composeTestRule.rule.waitForIdle()

        segunda.performKeyInput { pressKey(Key.DirectionLeft) }
        composeTestRule.rule.waitForIdle()

        celda("uno").assertIsFocused()
    }
}
