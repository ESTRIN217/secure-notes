package com.example

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.ReadOnlyTextBlock
import com.example.ui.theme.MyApplicationTheme
import com.example.util.RichTextConverter
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.example.testing.JUnit4RuleExtension
import org.junit.jupiter.api.extension.RegisterExtension
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.junit.jupiter.RobolectricExtension
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@ExtendWith(RobolectricExtension::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [37])
class EquationScreenshotTest {

    @RegisterExtension val composeTestRule = JUnit4RuleExtension(createComposeRule())

    @Test
    fun equation_inline_readonly() {
        val segs = RichTextConverter.markupToSegments(
            "Energía <eq>E=mc^2</eq> y fracción <eq>\\frac{a}{b}</eq> fin."
        )
        composeTestRule.rule.setContent {
            MyApplicationTheme {
                ReadOnlyTextBlock(segments = segs, onActivate = {})
            }
        }
        composeTestRule.rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/equation_inline.png")
    }

    @Test
    fun equation_invalid_fallback() {
        val segs = RichTextConverter.markupToSegments("Rota <eq>\\frac{a</eq> fin.")
        composeTestRule.rule.setContent {
            MyApplicationTheme {
                ReadOnlyTextBlock(segments = segs, onActivate = {})
            }
        }
        composeTestRule.rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/equation_fallback.png")
    }
}
