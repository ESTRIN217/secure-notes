package com.estrin217.tema.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 083: la forma agrupada vive en `:tema` y la comparten `:app` y `:editor-markup`.
 * JVM puro; es la parte que ninguna prueba de comportamiento vería.
 */
class GroupedShapesTest {

    @Test
    fun `a single card is fully rounded`() {
        assertEquals(RoundedCornerShape(22.dp), groupedCardShape(0, 1))
    }

    @Test
    fun `group edges round only the outer corners`() {
        assertEquals(
            RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
            groupedCardShape(0, 3)
        )
        assertEquals(RoundedCornerShape(6.dp), groupedCardShape(1, 3))
        assertEquals(
            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
            groupedCardShape(2, 3)
        )
    }
}
