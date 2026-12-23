package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.testing.JUnit4RuleExtension
import com.example.ui.FloatingToolbarSlot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.extension.RegisterExtension
import org.robolectric.annotation.Config
import org.robolectric.junit.jupiter.RobolectricExtension

/**
 * La barra de formato de la nota flota abajo y centrada (spec 082): no reserva altura en el layout y su
 * centro horizontal coincide con el de la pantalla.
 */
@ExtendWith(RobolectricExtension::class)
@Config(sdk = [37])
class FloatingToolbarPlacementTest {

    @RegisterExtension
    val composeTestRule = JUnit4RuleExtension(createComposeRule())

    @Test
    fun `el hueco flota centrado y pegado al borde inferior`() {
        composeTestRule.rule.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize()) {
                    FloatingToolbarSlot(visible = true) {
                        Box(
                            Modifier
                                .width(200.dp)
                                .height(60.dp)
                                .testTag("toolbar")
                        )
                    }
                }
            }
        }
        val root = composeTestRule.rule.onRoot().fetchSemanticsNode().size
        val bounds = composeTestRule.rule.onNodeWithTag("toolbar").fetchSemanticsNode().boundsInRoot
        assertEquals(root.width / 2f, bounds.center.x, 1f)
        assertEquals(root.height.toFloat(), bounds.bottom, 1f)
    }

    @Test
    fun `oculto no pinta nada`() {
        composeTestRule.rule.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize()) {
                    FloatingToolbarSlot(visible = false) {
                        Box(Modifier.size(10.dp).testTag("toolbar"))
                    }
                }
            }
        }
        composeTestRule.rule.onNodeWithTag("toolbar").assertDoesNotExist()
    }
}
