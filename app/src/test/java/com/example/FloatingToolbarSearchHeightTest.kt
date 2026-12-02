package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.testing.JUnit4RuleExtension
import com.example.ui.EditorToolbarContainer
import com.example.ui.ToolbarMaxHeight
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.robolectric.annotation.Config
import org.robolectric.junit.jupiter.RobolectricExtension

/**
 * La barra flotante no debe crecer en modo SEARCH hasta ocupar todo el espacio:
 * altura acotada por [ToolbarMaxHeight] con insets de IME.
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class FloatingToolbarSearchHeightTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    private val fakeIme = object : WindowInsets {
        override fun getLeft(density: Density, layoutDirection: LayoutDirection) = 0
        override fun getTop(density: Density) = 0
        override fun getRight(density: Density, layoutDirection: LayoutDirection) = 0
        override fun getBottom(density: Density) = 150
    }

    @Test
    fun `search mode keeps toolbar height bounded`() {
        composeTestRule.rule.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize()) {
                    Scaffold(bottomBar = {
                        EditorToolbarContainer(
                            modifier = Modifier
                                .windowInsetsPadding(fakeIme)
                                .testTag("toolbar"),
                            activeTextStyles = emptySet(),
                            isSpeaking = false,
                            aiEnabled = true,
                            showAiPanel = false,
                            canUndo = false,
                            canRedo = false,
                            onUndo = {}, onRedo = {}, onToggleTag = {}, onClearFormatting = {},
                            onOpenMoreFormatting = {}, onOpenPalette = {}, onTtsToggle = {},
                            onOpenDrawing = {}, onOpenAttachments = {}, onOpenAi = {},
                            onToggleAiPanel = {}, onToggleKeyboard = {}, onOpenbgFontColor = {},
                            onOpenInlineLink = {}, onOpenEquation = {},
                            searchQuery = "", onSearchQueryChange = {}, matchCount = 0,
                            currentMatchIndex = 0, onPreviousMatch = {}, onNextMatch = {},
                            caseSensitive = false, onCaseSensitiveChange = {},
                            fullWord = false, onFullWordChange = {}, decreaseIndent = {},
                            pasteFromClipboard = {}, insertCurrentDate = {}, applyTagWithVal = { _, _ -> },
                            onOpenFontSizeSheet = {}, onConvertBlock = {}, onDeleteBlock = {},
                            onMoveBlockUp = {}, onMoveBlockDown = {}
                        )
                    }) { }
                }
            }
        }
        val before = composeTestRule.rule.onNodeWithTag("toolbar").fetchSemanticsNode().size.height
        val maxPx = ToolbarMaxHeight.value * composeTestRule.rule.density.density
        assertTrue(before <= maxPx, "MAIN toolbar $before > max $maxPx")

        composeTestRule.rule.onNodeWithContentDescription("Search").performClick()

        val after = composeTestRule.rule.onNodeWithTag("toolbar").fetchSemanticsNode().size.height
        assertTrue(after <= maxPx, "SEARCH toolbar $after > max $maxPx")
    }
}
