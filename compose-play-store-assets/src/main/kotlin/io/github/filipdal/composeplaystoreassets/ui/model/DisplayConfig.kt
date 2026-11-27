package io.github.filipdal.composeplaystoreassets.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.filipdal.composeplaystoreassets.ui.components.DeviceMockup

/**
 * Describes the simulated display that [DeviceMockup] renders its screen content in.
 *
 * Every field changes only what the screen content of a [DeviceMockup] sees; nothing outside the
 * mockup is affected. The resources of `LocalContext` inside the mockup use the same configuration
 * as `LocalConfiguration`, so resource qualifiers (`night`, density, `sw`/`w`/`h` dp, orientation)
 * follow these fields too.
 *
 * @param screenWidth Width of the screen area in dp (e.g. 360.dp for a phone). The content is laid
 *   out in exactly this many dp horizontally, so `BoxWithConstraints` and `Modifier.fillMaxWidth`
 *   see this width. It also sets `LocalConfiguration.screenWidthDp` (rounded) and, together with
 *   [screenHeight], the aspect ratio of the mockup, `smallestScreenWidthDp` and `orientation`.
 * @param screenHeight Height of the screen area in dp (e.g. 800.dp for a phone). Same effects as
 *   [screenWidth] for the vertical axis and `LocalConfiguration.screenHeightDp`.
 * @param densityDpi Value reported as `LocalConfiguration.densityDpi` (e.g. 440 for xxhdpi), for
 *   content that reads it, and used to pick density-qualified resources (such as
 *   `drawable-xxhdpi`). It does not change the pixel size of the rendered output: the mockup
 *   scales its content to whatever pixel width it is given, so `LocalDensity.density` inside the
 *   mockup is derived from that width and [screenWidth], not from this value.
 * @param isDarkMode Sets the night bits of `LocalConfiguration.uiMode` to `UI_MODE_NIGHT_YES` or
 *   `UI_MODE_NIGHT_NO`, so `isSystemInDarkTheme()` returns this value inside the mockup, and
 *   resources resolved through `LocalContext` use their `night` variants (such as `values-night`
 *   or `drawable-night`) when it is `true`.
 * @param fontScale Font scale of the simulated device (e.g. 1.0f for default, 1.3f for larger
 *   text). Applied to `LocalDensity.fontScale`, so `sp` sizes scale accordingly, and reported as
 *   `LocalConfiguration.fontScale`.
 * @param statusBarHeight Height of the simulated status bar in dp, reported to the content as the
 *   top inset of `WindowInsets.statusBars` (and therefore of `systemBars`, `safeDrawing` and
 *   `safeContent`). Edge-to-edge content that pads by these insets, such as a material3 `Scaffold`,
 *   starts this far below the top of the screen. Nothing is drawn in the bar area unless a
 *   `statusBar` is passed to [DeviceMockup], which is then drawn at this height (for example
 *   [io.github.filipdal.composeplaystoreassets.ui.components.SystemStatusBar]). `0.dp` means no
 *   status bar. Defaults to 24.dp.
 * @param navigationBarHeight Height of the simulated navigation bar in dp, reported as the bottom
 *   inset of `WindowInsets.navigationBars` (and of `systemBars`, `safeDrawing`, `safeContent`).
 *   Nothing is drawn in the bar area unless a `navigationBar` is passed to [DeviceMockup], which
 *   is then drawn at this height (for example
 *   [io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBar]). Defaults to
 *   24.dp, the size of the gesture navigation handle area; three-button navigation usually uses
 *   48.dp. `0.dp` means no navigation bar.
 */
@Immutable
public data class DisplayConfig(
    val screenWidth: Dp,
    val screenHeight: Dp,
    val densityDpi: Int,
    val isDarkMode: Boolean = false,
    val fontScale: Float = 1.0f,
    val statusBarHeight: Dp = 24.dp,
    val navigationBarHeight: Dp = 24.dp,
) {
    public companion object {
        public val Phone: DisplayConfig = DisplayConfig(
            screenWidth = 360.dp,
            screenHeight = 800.dp,
            densityDpi = 440,
        )

        public val Tablet7: DisplayConfig = DisplayConfig(
            screenWidth = 600.dp,
            screenHeight = 960.dp,
            densityDpi = 320,
        )

        public val Tablet10: DisplayConfig = DisplayConfig(
            screenWidth = 800.dp,
            screenHeight = 1280.dp,
            densityDpi = 160,
        )
    }
}
