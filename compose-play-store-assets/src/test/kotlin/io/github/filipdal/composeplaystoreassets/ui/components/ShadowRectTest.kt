package io.github.filipdal.composeplaystoreassets.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Test

class ShadowRectTest {

    private val size = Size(width = 100f, height = 200f)

    @Test
    fun `horizontal offset moves only left and right edges`() {
        val rect = shadowRect(size, Offset(x = 20f, y = 0f))

        assertEquals(Rect(left = 20f, top = 0f, right = 120f, bottom = 200f), rect)
    }

    @Test
    fun `vertical offset moves only top and bottom edges`() {
        val rect = shadowRect(size, Offset(x = 0f, y = 30f))

        assertEquals(Rect(left = 0f, top = 30f, right = 100f, bottom = 230f), rect)
    }

    @Test
    fun `uneven offset keeps content size`() {
        val rect = shadowRect(size, Offset(x = -8f, y = 16f))

        assertEquals(Rect(left = -8f, top = 16f, right = 92f, bottom = 216f), rect)
        assertEquals(size, rect.size)
    }

    @Test
    fun `zero offset matches content bounds`() {
        assertEquals(Rect(Offset.Zero, size), shadowRect(size, Offset.Zero))
    }
}
