package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.pressKey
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
 * Salto con flechas desde un campo de texto (spec 074).
 *
 * Reproduce el camino de la foto previa a la tecla: con el cursor a media línea pero en la única
 * línea del bloque, subir o bajar debe salir del bloque; un bloque de varias líneas solo sale
 * desde su primera/última línea.
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class BlockArrowNavigationTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    private fun setField(
        text: String,
        onPrevious: () -> Unit = {},
        onNext: () -> Unit = {}
    ) {
        composeTestRule.rule.setContent {
            MaterialTheme {
                EditableTextBlock(
                    segments = listOf(TextSegment(text)),
                    onChange = {},
                    onMoveToPreviousBlock = onPrevious,
                    onMoveToNextBlock = onNext
                )
            }
        }
    }

    private fun campo() = composeTestRule.rule.onNode(hasSetTextAction())

    @Test
    fun `bajar en la unica linea sale del bloque aunque el cursor no este al final`() {
        var next = 0
        setField("uno", onNext = { next++ })
        campo().requestFocus()
        campo().performTextInputSelection(TextRange(1))
        composeTestRule.rule.waitForIdle()

        campo().performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.rule.waitForIdle()

        assertEquals(1, next)
    }

    @Test
    fun `subir en la unica linea sale del bloque aunque el cursor no este al inicio`() {
        var previous = 0
        setField("uno", onPrevious = { previous++ })
        campo().requestFocus()
        campo().performTextInputSelection(TextRange(1))
        composeTestRule.rule.waitForIdle()

        campo().performKeyInput { pressKey(Key.DirectionUp) }
        composeTestRule.rule.waitForIdle()

        assertEquals(1, previous)
    }

    @Test
    fun `bajar desde la primera linea de un bloque largo no sale`() {
        var next = 0
        setField("uno\ndos\ntres", onNext = { next++ })
        campo().requestFocus()
        campo().performTextInputSelection(TextRange(2))
        composeTestRule.rule.waitForIdle()

        campo().performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.rule.waitForIdle()

        assertEquals(0, next)
    }

    @Test
    fun `bajar desde la ultima linea de un bloque largo sale`() {
        var next = 0
        setField("uno\ndos\ntres", onNext = { next++ })
        campo().requestFocus()
        campo().performTextInputSelection(TextRange(11))
        composeTestRule.rule.waitForIdle()

        campo().performKeyInput { pressKey(Key.DirectionDown) }
        composeTestRule.rule.waitForIdle()

        assertEquals(1, next)
    }
}
