package io.github.filipdal.composeplaystoreassets.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceGeometryTest {

    private fun frame(thickness: Int, cornerRadius: Int) = FrameConfig(
        frameColor = Color.Black,
        frameThickness = thickness.dp,
        frameCornerRadius = cornerRadius.dp,
        shadowSize = 0.dp,
    )

    @Test
    fun `device size without frame is the screen size`() {
        assertEquals(DpSize(360.dp, 800.dp), deviceSize(DisplayConfig.Phone, frameConfig = null))
    }

    @Test
    fun `device size adds frame thickness on every side`() {
        assertEquals(
            DpSize(400.dp, 840.dp),
            deviceSize(DisplayConfig.Phone, frame(thickness = 20, cornerRadius = 40)),
        )
    }

    @Test
    fun `inner corner radius is outer radius minus frame thickness`() {
        assertEquals(28.dp, innerCornerRadius(frame(thickness = 12, cornerRadius = 40)))
    }

    @Test
    fun `inner corner radius is never negative`() {
        assertEquals(0.dp, innerCornerRadius(frame(thickness = 36, cornerRadius = 20)))
    }
}
