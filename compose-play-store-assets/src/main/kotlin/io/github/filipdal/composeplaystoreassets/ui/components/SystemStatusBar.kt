package io.github.filipdal.composeplaystoreassets.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig

/**
 * A generic phone status bar: a clock on the start side, and wifi, signal and battery icons on
 * the end side. Made for the `statusBar` slot of [DeviceMockup]:
 *
 * ```
 * DeviceMockup(statusBar = { SystemStatusBar() }) {
 *     YourScreen()
 * }
 * ```
 *
 * The glyphs are plain shapes drawn in code, with no vendor-specific styling. Every size (padding,
 * text, icons) is derived from the height of the bar, so the bar looks the same at any
 * [DisplayConfig.statusBarHeight] from about 24 to 52 dp. The text size is fixed in dp, so it does
 * not grow with [DisplayConfig.fontScale] and always fits the bar.
 *
 * The bar fills the width it is given. Its height is 24.dp unless the incoming constraints fix it,
 * as the [DeviceMockup] slot does (to [DisplayConfig.statusBarHeight]), or [modifier] sets one.
 *
 * @param modifier Modifier applied to the bar.
 * @param time Text of the clock.
 * @param contentColor Color of the clock and the icons. Defaults to near-black in light mode and
 *   near-white in dark mode, following [isSystemInDarkTheme], which inside a [DeviceMockup]
 *   returns [DisplayConfig.isDarkMode]. Inactive signal bars, wifi bands and the battery
 *   remainder use this color at reduced alpha.
 * @param backgroundColor Color drawn behind the whole bar. Transparent by default, so the screen
 *   content shows through, as with an edge-to-edge app.
 * @param signalLevel Number of filled signal bars, 0 to 4; `null` hides the signal icon. Values
 *   outside the range are clamped.
 * @param wifiLevel Number of filled wifi bands, 0 to 3; `null` hides the wifi icon. Values outside
 *   the range are clamped.
 * @param batteryLevel Battery charge from 0 to 1, shown as the fill of the battery outline. Values
 *   outside the range are clamped.
 * @param isCharging Whether a charging bolt is drawn on the battery.
 */
@Composable
public fun SystemStatusBar(
    modifier: Modifier = Modifier,
    time: String = "12:30",
    contentColor: Color = if (isSystemInDarkTheme()) DarkThemeContentColor else LightThemeContentColor,
    backgroundColor: Color = Color.Transparent,
    signalLevel: Int? = 4,
    wifiLevel: Int? = 3,
    batteryLevel: Float = 0.8f,
    isCharging: Boolean = false,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(DefaultStatusBarHeight)
            .background(backgroundColor),
    ) {
        val barHeight = maxHeight
        val iconSize = barHeight * IconSizeRatio
        val textSize = with(LocalDensity.current) { (barHeight * TextSizeRatio).toSp() }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = barHeight * HorizontalPaddingRatio),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = time,
                style = TextStyle(color = contentColor, fontSize = textSize, fontWeight = FontWeight.Medium),
                maxLines = 1,
                softWrap = false,
            )
            Box(modifier = Modifier.weight(1f))
            Row(
                horizontalArrangement = Arrangement.spacedBy(barHeight * IconSpacingRatio),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (wifiLevel != null) {
                    WifiIcon(level = wifiLevel.coerceIn(0, MaxWifiLevel), color = contentColor, size = iconSize)
                }
                if (signalLevel != null) {
                    SignalIcon(level = signalLevel.coerceIn(0, MaxSignalLevel), color = contentColor, size = iconSize)
                }
                BatteryIcon(
                    level = batteryLevel.coerceIn(0f, 1f),
                    isCharging = isCharging,
                    color = contentColor,
                    size = iconSize,
                )
            }
        }
    }
}

/** Four bars of increasing height, the first [level] of them filled. */
@Composable
private fun SignalIcon(level: Int, color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val gap = this.size.width * 0.1f
        val barWidth = (this.size.width - gap * (MaxSignalLevel - 1)) / MaxSignalLevel
        val radius = CornerRadius(barWidth * 0.25f)
        for (index in 0 until MaxSignalLevel) {
            val barHeight = this.size.height * (index + 1) / MaxSignalLevel
            drawRoundRect(
                color = if (index < level) color else color.copy(alpha = color.alpha * InactiveAlpha),
                topLeft = Offset(index * (barWidth + gap), this.size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = radius,
            )
        }
    }
}

/** A quarter-circle fan pointing up, filled from its tip outwards up to [level] of 3 bands. */
@Composable
private fun WifiIcon(level: Int, color: Color, size: Dp) {
    // A 90 degree fan of radius r is r * sqrt(2) wide.
    Canvas(modifier = Modifier.size(width = size * 1.42f, height = size)) {
        val tip = Offset(this.size.width / 2f, this.size.height)
        val radius = this.size.height
        drawFan(tip, radius, color.copy(alpha = color.alpha * InactiveAlpha))
        if (level > 0) drawFan(tip, radius * WifiBandRadii[level - 1], color)
    }
}

private fun DrawScope.drawFan(tip: Offset, radius: Float, color: Color) {
    drawArc(
        color = color,
        startAngle = 225f,
        sweepAngle = 90f,
        useCenter = true,
        topLeft = Offset(tip.x - radius, tip.y - radius),
        size = Size(radius * 2f, radius * 2f),
    )
}

/**
 * A horizontal battery outline with a terminal on the end, filled to [level]. When [isCharging],
 * a bolt is drawn in the middle, with a gap cut into the fill around it so it stays visible.
 */
@Composable
private fun BatteryIcon(level: Float, isCharging: Boolean, color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(width = size * 1.9f, height = size)) {
        val stroke = this.size.height * 0.1f
        val bodyHeight = this.size.height * 0.8f
        val terminalWidth = this.size.height * 0.12f
        val body = Rect(
            left = stroke / 2f,
            top = (this.size.height - bodyHeight) / 2f + stroke / 2f,
            right = this.size.width - terminalWidth - stroke / 2f,
            bottom = (this.size.height + bodyHeight) / 2f - stroke / 2f,
        )
        val bodyRadius = CornerRadius(bodyHeight * 0.25f)
        drawRoundRect(
            color = color,
            topLeft = body.topLeft,
            size = body.size,
            cornerRadius = bodyRadius,
            style = Stroke(width = stroke),
        )
        val terminalHeight = bodyHeight * 0.4f
        drawRoundRect(
            color = color,
            topLeft = Offset(this.size.width - terminalWidth, (this.size.height - terminalHeight) / 2f),
            size = Size(terminalWidth, terminalHeight),
            cornerRadius = CornerRadius(terminalWidth / 2f),
        )

        val inner = body.deflate(stroke * 1.25f)
        val bolt = boltPath(center = body.center, height = body.height * 0.95f)
        val drawFill = {
            if (level > 0f) {
                drawRoundRect(
                    color = color,
                    topLeft = inner.topLeft,
                    size = Size(inner.width * level, inner.height),
                    cornerRadius = CornerRadius(stroke * 0.5f),
                )
            }
        }
        if (isCharging) {
            // Leave a gap around the bolt in the fill, then draw the bolt itself.
            clipPath(boltPath(center = body.center, height = body.height * 1.45f), ClipOp.Difference) {
                drawFill()
            }
            drawPath(bolt, color)
        } else {
            drawFill()
        }
    }
}

/** A lightning bolt [height] tall, centered on [center]. */
private fun boltPath(center: Offset, height: Float): Path {
    val width = height * 0.6f
    val left = center.x - width / 2f
    val top = center.y - height / 2f
    return Path().apply {
        moveTo(left + width * 0.62f, top)
        lineTo(left, top + height * 0.58f)
        lineTo(left + width * 0.45f, top + height * 0.58f)
        lineTo(left + width * 0.38f, top + height)
        lineTo(left + width, top + height * 0.42f)
        lineTo(left + width * 0.55f, top + height * 0.42f)
        close()
    }
}

private val DefaultStatusBarHeight = 24.dp

// Default content colors of the system bars, also used by SystemNavigationBar.
internal val LightThemeContentColor = Color(0xFF1F1F1F)
internal val DarkThemeContentColor = Color(0xFFF2F2F2)

private const val InactiveAlpha = 0.3f
private const val MaxSignalLevel = 4
private const val MaxWifiLevel = 3
private val WifiBandRadii = floatArrayOf(0.45f, 0.72f, 1f)

// Sizes relative to the bar height: at 24 dp the padding is 14 dp, the clock 13.5 dp, icons 12 dp.
private const val HorizontalPaddingRatio = 0.6f
private const val TextSizeRatio = 0.56f
private const val IconSizeRatio = 0.5f
private const val IconSpacingRatio = 0.25f

@Preview(widthDp = 760, heightDp = 800)
@Composable
private fun SystemStatusBarPreview() {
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
        for (isDarkMode in listOf(false, true)) {
            DeviceMockup(
                modifier = Modifier.width(350.dp),
                displayConfig = DisplayConfig.Phone.copy(isDarkMode = isDarkMode, statusBarHeight = 32.dp),
                frameConfig = frame,
                statusBar = { SystemStatusBar(isCharging = isDarkMode) },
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
