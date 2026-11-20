package io.github.filipdal.composeplaystoreassets.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig

/**
 * Renders [screenContent] inside a simulated device viewport that matches [displayConfig].
 *
 * The composable calculates the density scale needed to fill the available width at the target
 * screen width, then overrides [LocalDensity] so that composables designed for a specific device
 * size render at the correct pixel density regardless of the host display.
 *
 * @param modifier Modifier applied to the outer aspect-ratio container.
 * @param displayConfig Target device dimensions, pixel density, and font scale.
 * @param frameConfig Optional device frame drawn around the screen content. Pass `null` to
 *   render screen content without any frame or shadow.
 * @param screenContent Content rendered inside the simulated screen viewport.
 */
@Composable
fun DeviceMockup(
    modifier: Modifier = Modifier,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(displayConfig.screenWidth.value / displayConfig.screenHeight.value)
    ) {
        val density = LocalDensity.current
        val requiredDensityScale = with(density) { this@BoxWithConstraints.maxWidth.toPx() } / displayConfig.screenWidth.value
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = requiredDensityScale,
                fontScale = displayConfig.fontScale
            ),
        ) {
            if (frameConfig == null) {
                screenContent()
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
                screenContent()
            }
        }
    }
}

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

