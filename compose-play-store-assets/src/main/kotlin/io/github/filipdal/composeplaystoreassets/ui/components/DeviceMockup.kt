package io.github.filipdal.composeplaystoreassets.ui.components

import android.content.res.Configuration
import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders [screenContent] inside a simulated device that matches [displayConfig], optionally
 * surrounded by a device frame described by [frameConfig].
 *
 * The mockup fills the width it is given and keeps the aspect ratio of the whole device (screen
 * plus frame on every side). Everything inside the mockup is measured in *device dp*:
 * [LocalDensity] is overridden so that the screen area is exactly [DisplayConfig.screenWidth] dp
 * wide and [DisplayConfig.screenHeight] dp tall, whatever the pixel size of the mockup is. The
 * frame thickness, corner radius and shadow of [frameConfig] use the same device dp, so they keep
 * their proportions relative to the screen.
 *
 * [screenContent] additionally sees the simulated device environment:
 * - [isSystemInDarkTheme] returns [DisplayConfig.isDarkMode];
 * - [LocalConfiguration] is a copy of the host configuration with the `uiMode` night bits,
 *   `densityDpi`, `screenWidthDp`, `screenHeightDp`, `smallestScreenWidthDp`, `orientation` and
 *   `fontScale` taken from [displayConfig] (see [DisplayConfig] for what each field affects);
 * - when a frame is drawn, the content is clipped to the inner rounded corners of the frame.
 *
 * Only composition locals are overridden: Android resources loaded through `LocalContext` (for
 * example `values-night` qualifiers) still resolve against the host configuration.
 *
 * @param modifier Modifier applied to the outer aspect-ratio container.
 * @param displayConfig Simulated screen size, density, dark mode and font scale.
 * @param frameConfig Optional device frame drawn around the screen content. Pass `null` to
 *   render screen content without any frame or shadow.
 * @param screenContent Content rendered inside the simulated screen viewport.
 */
@Composable
public fun DeviceMockup(
    modifier: Modifier = Modifier,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    val deviceSize = deviceSize(displayConfig, frameConfig)
    BoxWithConstraints(
        modifier = modifier.aspectRatio(deviceSize.width / deviceSize.height)
    ) {
        val hostDensity = LocalDensity.current
        val requiredDensityScale =
            with(hostDensity) { this@BoxWithConstraints.maxWidth.toPx() } / deviceSize.width.value
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = requiredDensityScale,
                fontScale = displayConfig.fontScale
            ),
        ) {
            if (frameConfig == null) {
                SimulatedScreen(
                    displayConfig = displayConfig,
                    modifier = Modifier.matchParentSize(),
                    content = screenContent,
                )
                return@CompositionLocalProvider
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .fakeShadow(
                        color = frameConfig.shadowColor,
                        cornersRadius = frameConfig.frameCornerRadius,
                        offset = frameConfig.shadowOffset,
                        blurRadius = frameConfig.shadowSize
                    )
                    .border(
                        width = frameConfig.frameThickness,
                        color = frameConfig.frameColor,
                        shape = RoundedCornerShape(frameConfig.frameCornerRadius)
                    )
                    .padding(frameConfig.frameThickness)
            ) {
                SimulatedScreen(
                    displayConfig = displayConfig,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(innerCornerRadius(frameConfig))),
                    content = screenContent,
                )
            }
        }
    }
}

/**
 * Hosts [content] in the screen area and provides the [LocalConfiguration] (and therefore
 * [isSystemInDarkTheme]) of the simulated device.
 */
@Composable
private fun SimulatedScreen(
    displayConfig: DisplayConfig,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val hostConfiguration = LocalConfiguration.current
    val configuration = remember(hostConfiguration, displayConfig) {
        simulatedConfiguration(hostConfiguration, displayConfig)
    }
    CompositionLocalProvider(LocalConfiguration provides configuration) {
        Box(modifier = modifier, content = content)
    }
}

/**
 * Returns a copy of [base] describing the device in [displayConfig]. [base] is not modified.
 */
internal fun simulatedConfiguration(base: Configuration, displayConfig: DisplayConfig): Configuration {
    val widthDp = displayConfig.screenWidth.value.roundToInt()
    val heightDp = displayConfig.screenHeight.value.roundToInt()
    return Configuration(base).apply {
        val nightBits = if (displayConfig.isDarkMode) {
            Configuration.UI_MODE_NIGHT_YES
        } else {
            Configuration.UI_MODE_NIGHT_NO
        }
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightBits
        densityDpi = displayConfig.densityDpi
        screenWidthDp = widthDp
        screenHeightDp = heightDp
        smallestScreenWidthDp = min(widthDp, heightDp)
        orientation = if (widthDp > heightDp) {
            Configuration.ORIENTATION_LANDSCAPE
        } else {
            Configuration.ORIENTATION_PORTRAIT
        }
        fontScale = displayConfig.fontScale
    }
}

/**
 * Outer size of the simulated device in device dp: the screen plus [FrameConfig.frameThickness]
 * on every side, or just the screen when [frameConfig] is `null`.
 */
internal fun deviceSize(displayConfig: DisplayConfig, frameConfig: FrameConfig?): DpSize {
    val frameThickness = frameConfig?.frameThickness ?: 0.dp
    return DpSize(
        width = displayConfig.screenWidth + frameThickness * 2,
        height = displayConfig.screenHeight + frameThickness * 2,
    )
}

/**
 * Corner radius of the screen area inside a frame: the outer radius minus the frame thickness,
 * so the clipped content follows the inner edge of the border.
 */
internal fun innerCornerRadius(frameConfig: FrameConfig): Dp =
    (frameConfig.frameCornerRadius - frameConfig.frameThickness).coerceAtLeast(0.dp)

/**
 * Draws a blurred, rounded-rectangle shadow behind the composable without affecting layout.
 *
 * This modifier was primarily created as a workaround for Roborazzi screenshot tests,
 * where standard Compose shadows (via `Modifier.shadow`) often fail to render properly.
 */
internal fun Modifier.fakeShadow(
    color: Color = Color.Black.copy(alpha = 0.3f),
    cornersRadius: Dp = 0.dp,
    offset: DpOffset = DpOffset(x = 0.dp, y = 0.dp),
    blurRadius: Dp = 0.dp,
) = drawBehind {
    drawIntoCanvas { canvas ->
        val paint = Paint()
        val frameworkPaint = paint.asFrameworkPaint()
        if (blurRadius != 0.dp) {
            frameworkPaint.maskFilter = (BlurMaskFilter(blurRadius.toPx(), BlurMaskFilter.Blur.NORMAL))
        }
        frameworkPaint.color = color.toArgb()

        val shadowRect = shadowRect(size, Offset(offset.x.toPx(), offset.y.toPx()))
        val cornerRadius = cornersRadius.toPx()

        canvas.drawRoundRect(
            left = shadowRect.left,
            top = shadowRect.top,
            right = shadowRect.right,
            bottom = shadowRect.bottom,
            radiusX = cornerRadius,
            radiusY = cornerRadius,
            paint = paint,
        )
    }
}

/**
 * Returns the bounds of a shadow for content of [size], translated by [offset] (in pixels):
 * the x offset moves the left and right edges, the y offset moves the top and bottom edges.
 */
internal fun shadowRect(size: Size, offset: Offset): Rect =
    Rect(offset = offset, size = size)

@Preview
@Composable
private fun DeviceMockupPreview() {
    DeviceMockup(
        modifier = Modifier
            .background(Color.DarkGray)
            .padding(40.dp),
        frameConfig = FrameConfig(
            frameColor = Color.Black,
            frameThickness = 20.dp,
            frameCornerRadius = 48.dp,
            shadowSize = 16.dp,
            shadowOffset = DpOffset(4.dp, 4.dp),
            shadowColor = Color.White
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .align(Alignment.Center)
        ) {
            BasicText(
                modifier = Modifier.align(Alignment.Center),
                text = "Device mockup",
                color = { Color.Black }
            )
        }
    }
}
