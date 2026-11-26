package io.github.filipdal.composeplaystoreassets.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
import kotlin.math.min
import kotlin.math.sqrt

/** How a [SystemNavigationBar] looks. */
public enum class SystemNavigationBarStyle {
    /**
     * Gesture navigation: a single rounded handle in the middle of the bar. Goes with the default
     * [DisplayConfig.navigationBarHeight] of 24.dp.
     */
    Gesture,

    /**
     * Three-button navigation: a back triangle, a home circle and a recents square, evenly spaced
     * around the middle of the bar. Usually used with a [DisplayConfig.navigationBarHeight] of
     * 48.dp.
     */
    ThreeButton,
}

/**
 * A generic phone navigation bar, either a gesture handle or three buttons (see
 * [SystemNavigationBarStyle]). Made for the `navigationBar` slot of [DeviceMockup]:
 *
 * ```
 * DeviceMockup(
 *     statusBar = { SystemStatusBar() },
 *     navigationBar = { SystemNavigationBar() },
 * ) {
 *     YourScreen()
 * }
 * ```
 *
 * [SystemNavigationBarStyle.Gesture] goes with the default [DisplayConfig.navigationBarHeight] of
 * 24.dp. [SystemNavigationBarStyle.ThreeButton] needs a taller bar and usually goes with
 * `DisplayConfig.Phone.copy(navigationBarHeight = 48.dp)`, which also makes edge-to-edge content
 * leave 48 dp for it.
 *
 * The glyphs are plain shapes drawn in code, with no vendor-specific styling. Every size (the
 * handle, the buttons, their spacing and stroke width) is derived from the height of the bar, so
 * the bar keeps its proportions at any [DisplayConfig.navigationBarHeight].
 *
 * The bar fills the width it is given. Its height is 24.dp for [SystemNavigationBarStyle.Gesture]
 * and 48.dp for [SystemNavigationBarStyle.ThreeButton] unless the incoming constraints fix it, as
 * the [DeviceMockup] slot does (to [DisplayConfig.navigationBarHeight]), or [modifier] sets one.
 *
 * @param modifier Modifier applied to the bar.
 * @param style Gesture handle or three buttons.
 * @param contentColor Color of the handle or the buttons. Defaults to near-black in light mode and
 *   near-white in dark mode, following [isSystemInDarkTheme], which inside a [DeviceMockup]
 *   returns [DisplayConfig.isDarkMode]. Same defaults as [SystemStatusBar].
 * @param backgroundColor Color drawn behind the whole bar. Transparent by default, so the screen
 *   content shows through, as with an edge-to-edge app.
 */
@Composable
public fun SystemNavigationBar(
    modifier: Modifier = Modifier,
    style: SystemNavigationBarStyle = SystemNavigationBarStyle.Gesture,
    contentColor: Color = if (isSystemInDarkTheme()) DarkThemeContentColor else LightThemeContentColor,
    backgroundColor: Color = Color.Transparent,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(style.defaultHeight)
            .background(backgroundColor),
    ) {
        when (style) {
            SystemNavigationBarStyle.Gesture -> drawGestureHandle(contentColor)
            SystemNavigationBarStyle.ThreeButton -> drawThreeButtons(contentColor)
        }
    }
}

private val SystemNavigationBarStyle.defaultHeight: Dp
    get() = when (this) {
        SystemNavigationBarStyle.Gesture -> 24.dp
        SystemNavigationBarStyle.ThreeButton -> 48.dp
    }

/** A horizontal pill in the middle of the bar. */
private fun DrawScope.drawGestureHandle(color: Color) {
    val handleWidth = min(size.height * HandleWidthRatio, size.width * MaxHandleWidthFraction)
    val handleHeight = size.height * HandleThicknessRatio
    drawRoundRect(
        color = color,
        topLeft = Offset((size.width - handleWidth) / 2f, (size.height - handleHeight) / 2f),
        size = Size(handleWidth, handleHeight),
        cornerRadius = CornerRadius(handleHeight / 2f),
    )
}

/**
 * Back, home and recents outlines, each [ButtonGlyphRatio] of the bar height across, with their
 * centers [ButtonSpacingRatio] of the bar height apart (less if the bar is too narrow) and the home
 * button in the middle.
 */
private fun DrawScope.drawThreeButtons(color: Color) {
    val glyph = size.height * ButtonGlyphRatio
    val strokeWidth = size.height * ButtonStrokeRatio
    val stroke = Stroke(width = strokeWidth, join = StrokeJoin.Round)
    val spacing = min(size.height * ButtonSpacingRatio, size.width / 3f)
    val centerY = size.height / 2f
    val centerX = size.width / 2f

    // Back: an isosceles triangle pointing to the start, as wide as it is tall times sqrt(3) / 2.
    val backCenter = Offset(centerX - spacing, centerY)
    val triangleHeight = glyph - strokeWidth
    val triangleWidth = triangleHeight * sqrt(3f) / 2f
    val back = Path().apply {
        moveTo(backCenter.x - triangleWidth / 2f, backCenter.y)
        lineTo(backCenter.x + triangleWidth / 2f, backCenter.y - triangleHeight / 2f)
        lineTo(backCenter.x + triangleWidth / 2f, backCenter.y + triangleHeight / 2f)
        close()
    }
    drawPath(back, color, style = stroke)

    // Home: a circle.
    drawCircle(
        color = color,
        radius = (glyph - strokeWidth) / 2f,
        center = Offset(centerX, centerY),
        style = stroke,
    )

    // Recents: a rounded square, a little smaller than the circle so they look the same size.
    val square = glyph * RecentsSizeRatio - strokeWidth
    drawRoundRect(
        color = color,
        topLeft = Offset(centerX + spacing - square / 2f, centerY - square / 2f),
        size = Size(square, square),
        cornerRadius = CornerRadius(square * 0.12f),
        style = stroke,
    )
}

// Gesture handle relative to the bar height: at 24 dp it is 108 x 4 dp.
private const val HandleWidthRatio = 4.5f
private const val HandleThicknessRatio = 1f / 6f
private const val MaxHandleWidthFraction = 0.6f

// Buttons relative to the bar height: at 48 dp the glyphs are about 17 dp, 106 dp apart.
private const val ButtonGlyphRatio = 0.36f
private const val ButtonStrokeRatio = 0.045f
private const val ButtonSpacingRatio = 2.2f
private const val RecentsSizeRatio = 0.85f

@Preview(widthDp = 980, heightDp = 520)
@Composable
private fun SystemNavigationBarPreview() {
    val frame = FrameConfig(
        frameColor = Color.Black,
        frameThickness = 12.dp,
        frameCornerRadius = 36.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )
    Row(
        modifier = Modifier
            .background(Color.LightGray)
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        for (style in SystemNavigationBarStyle.entries) {
            for (isDarkMode in listOf(false, true)) {
                val navigationBarHeight = if (style == SystemNavigationBarStyle.ThreeButton) 48.dp else 24.dp
                DeviceMockup(
                    modifier = Modifier.width(220.dp),
                    displayConfig = DisplayConfig.Phone.copy(
                        isDarkMode = isDarkMode,
                        navigationBarHeight = navigationBarHeight,
                    ),
                    frameConfig = frame,
                    statusBar = { SystemStatusBar() },
                    navigationBar = { SystemNavigationBar(style = style) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isSystemInDarkTheme()) Color(0xFF121212) else Color.White),
                    )
                }
            }
        }
    }
}
