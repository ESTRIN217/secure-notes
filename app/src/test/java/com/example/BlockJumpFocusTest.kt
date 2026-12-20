package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.BlockType
import com.example.data.model.DataBlock
import com.example.testing.JUnit4RuleExtension
import com.example.ui.BlockEditor
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.robolectric.annotation.Config
import org.robolectric.junit.jupiter.RobolectricExtension

/**
 * El salto entre bloques de la spec 074, de punta a punta dentro de [BlockEditor]: la flecha
 * mueve el foco real al bloque vecino y deja el cursor en el borde que toca.
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class BlockJumpFocusTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    private val blocks = mutableStateOf(
        listOf(
            DataBlock(type = BlockType.TEXT, content = "uno"),
            DataBlock(type = BlockType.TEXT, content = "dos"),
            DataBlock(type = BlockType.TEXT, content = "tres")
        )
    )
    private val active = mutableIntStateOf(0)

    private fun setEditor() {
        composeTestRule.rule.setContent {
            MaterialTheme {
                BlockEditor(
                    blocks = blocks.value,
                    onBlocksChange = { blocks.value = it },
                    activeBlockIndex = active.intValue,
                    onActiveBlockChange = { active.intValue = it },
                    attachments = emptyList(),
                    noteId = 1,
                    onNavigateToMediaViewer = { _, _ -> },
                    onNavigateToDrawing = { _, _ -> },
                    pendingTagInsert = remember { mutableStateOf<String?>(null) }
                )
            }
        }
    }

    private fun campo(texto: String) =
        composeTestRule.rule.onNode(hasSetTextAction() and hasText(texto))

    @Test
    fun `bajar desde el primer bloque enfoca el segundo`() {
        setEditor()
        campo("uno").requestFocus()
        campo("uno").performTextInputSelection(TextRange(1))
        composeTestRule.rule.waitForIdle()

        campo("uno").performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.rule.waitForIdle()

        campo("dos").assertIsFocused()
    }

    @Test
    fun `la flecha derecha no saca el foco del bloque`() {
        setEditor()
        campo("uno").requestFocus()
        campo("uno").performTextInputSelection(TextRange(0))
        composeTestRule.rule.waitForIdle()

        campo("uno").performKeyInput { pressKey(Key.DirectionRight) }
        composeTestRule.rule.waitForIdle()

        campo("uno").assertIsFocused()
    }

    @Test
    fun `subir desde el segundo bloque enfoca el primero`() {
        active.intValue = 1
        setEditor()
        campo("dos").requestFocus()
        campo("dos").performTextInputSelection(TextRange(1))
        composeTestRule.rule.waitForIdle()

        campo("dos").performKeyInput { pressKey(Key.DirectionUp) }
        composeTestRule.rule.waitForIdle()

        campo("uno").assertIsFocused()
    }
}
