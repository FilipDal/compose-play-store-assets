package com.github.filipdal.composeplaystoreassets.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Defines the configuration of a simulated display for asset generation.
 * This configures the environment (density, dimensions, dark mode, font scale)
 * that the app screen content will render within.
 *
 * @param screenWidth The width of the simulated screen in DP (e.g., 360.dp for a phone).
 * @param screenHeight The height of the simulated screen in DP (e.g., 800.dp for a phone).
 * @param densityDpi The density of the simulated screen in DPI (e.g., 440 for xxhdpi).
 * @param isDarkMode The UI mode for the simulated device.
 * @param fontScale The font scale for the simulated device (e.g., 1.0f for default, 1.3f for larger text).
 */
@Immutable
data class DisplayConfig(
    val screenWidth: Dp,
    val screenHeight: Dp,
    val densityDpi: Int,
    val isDarkMode: Boolean = false,
    val fontScale: Float = 1.0f
) {
    companion object {
        val Phone = DisplayConfig(
            screenWidth = 360.dp,
            screenHeight = 800.dp,
            densityDpi = 440,
        )

        val Tablet7 = DisplayConfig(
            screenWidth = 600.dp,
            screenHeight = 960.dp,
            densityDpi = 320,
        )

        val Tablet10 = DisplayConfig(
            screenWidth = 800.dp,
            screenHeight = 1280.dp,
            densityDpi = 160,
        )
    }
}
