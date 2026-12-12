package com.estrin217.editordecodigo

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.estrin217.editordecodigo.ui.theme.groupedCardShape
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Enmienda 053b, RNF-270: la forma agrupada local del editor (no puede importar la de `:app`).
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
