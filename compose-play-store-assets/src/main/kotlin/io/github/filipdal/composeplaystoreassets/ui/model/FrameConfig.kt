package io.github.filipdal.composeplaystoreassets.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset

/**
 * Defines the visual properties of a device frame mockup.
 *
 * All sizes are in the device dp of the simulated display, i.e. relative to
 * [DisplayConfig.screenWidth].
 *
 * @param frameColor The color of the device frame.
 * @param frameThickness The thickness of the device frame border in DP. The frame is drawn around
 *   the screen area, so it adds twice this value to the overall width and height of the mockup.
 * @param frameCornerRadius The corner radius of the outer device frame in DP. The screen content is
 *   clipped to this radius minus [frameThickness].
 * @param shadowSize The size of the shadow cast (blur radius) by the device frame in DP.
 * @param shadowOffset Shifts the shadow position relative to the frame. Positive x moves it right; positive y moves it down.
 * @param shadowColor The color of the shadow.
 */
@Immutable
public data class FrameConfig(
    val frameColor: Color,
    val frameThickness: Dp,
    val frameCornerRadius: Dp,
    val shadowSize: Dp,
    val shadowOffset: DpOffset = DpOffset.Zero,
    val shadowColor: Color = Color.Black.copy(alpha = 0.25f)
)