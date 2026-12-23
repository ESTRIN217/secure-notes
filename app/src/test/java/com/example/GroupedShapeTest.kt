package com.example

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.example.ui.gridCardShape
import com.estrin217.tema.components.badgeShape
import com.example.ui.settings.controlShape
import com.estrin217.tema.components.groupedCardShape
import com.estrin217.tema.components.groupedRowShape
import com.example.ui.settings.panelShape
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Spec 048/049: las esquinas de los grupos, en vertical y en horizontal. JVM puro; es la parte
 * que ninguna prueba de comportamiento puede ver.
 */
class GroupedShapeTest {

    @Test
    fun `the shape scale has one value per role`() {
        assertEquals(RoundedCornerShape(28.dp), panelShape)
        assertEquals(RoundedCornerShape(10.dp), badgeShape)
        assertEquals(RoundedCornerShape(14.dp), controlShape)
    }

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

    @Test
    fun `grid corners are outer only at the grid boundary`() {
        val outer = 22.dp
        val inner = 6.dp
        assertEquals(
            RoundedCornerShape(topStart = outer, topEnd = inner, bottomStart = inner, bottomEnd = inner),
            gridCardShape(0, 4)
        )
        assertEquals(
            RoundedCornerShape(topStart = inner, topEnd = outer, bottomStart = inner, bottomEnd = inner),
            gridCardShape(1, 4)
        )
        assertEquals(
            RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = inner),
            gridCardShape(2, 4)
        )
        assertEquals(
            RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = inner, bottomEnd = outer),
            gridCardShape(3, 4)
        )
    }

    @Test
    fun `grid middle rows are fully inner`() {
        assertEquals(RoundedCornerShape(6.dp), gridCardShape(2, 6))
        assertEquals(RoundedCornerShape(6.dp), gridCardShape(3, 6))
    }

    @Test
    fun `an odd last row keeps the full outer shape`() {
        assertEquals(
            RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
            gridCardShape(4, 5)
        )
    }

    @Test
    fun `a single grid card is fully rounded`() {
        assertEquals(RoundedCornerShape(22.dp), gridCardShape(0, 1))
    }
}
