package com.example

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.example.ui.settings.groupedCardShape
import com.example.ui.settings.groupedRowShape
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 048/049: las esquinas de los grupos, en vertical y en horizontal. JVM puro; es la parte
 * que ninguna prueba de comportamiento puede ver.
 */
class GroupedShapeTest {

    @Test
    fun `a single card is fully rounded in both directions`() {
        val outer = RoundedCornerShape(22.dp)
        assertEquals(outer, groupedCardShape(0, 1))
        assertEquals(outer, groupedRowShape(0, 1))
    }

    @Test
    fun `vertical groups round only the outer corners`() {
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

    @Test
    fun `horizontal groups round only the outer sides`() {
        assertEquals(
            RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 6.dp, bottomEnd = 6.dp),
            groupedRowShape(0, 2)
        )
        assertEquals(
            RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp),
            groupedRowShape(1, 2)
        )
    }
}
