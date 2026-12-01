package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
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
class GreetingScreenshotTest {

  @RegisterExtension val composeTestRule = JUnit4RuleExtension(createComposeRule())

  @Test
  fun greeting_screenshot() {
    composeTestRule.rule.setContent {
      MaterialTheme {
        Text("Visor PDF")
      }
    }

    composeTestRule.rule.waitForIdle()
    composeTestRule.rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
